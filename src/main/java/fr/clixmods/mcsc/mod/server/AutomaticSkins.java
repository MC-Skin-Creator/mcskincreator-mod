/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.mojang.authlib.properties.Property;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import fr.clixmods.mcsc.mod.MCSkinCreator;
import fr.clixmods.mcsc.mod.Platform;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Shows everyone the skin a player's rules have put on, on a server that allows it.
 *
 * <p>Two more words of the mod's command. {@code keep} brings a skin in, as the property
 * Mojang signed when that skin was on the account, in {@link SkinParts}. {@code wear} puts one
 * of those on, or the usual skin back. Mojang is asked nothing.
 *
 * <p>The player is believed about nothing here either: a skin is kept only once
 * {@link SignedSkin} has found Mojang's signature on it, for that very account. So a player
 * can wear what their account has worn, and nothing else. {@link WearPlan} bounds how often.
 *
 * <p>A server that refuses, see {@link ServerSettings}, does not list the two words, and the
 * mod on the player's side then sends nothing at all.
 */
final class AutomaticSkins {
    /** How many skins are kept for a player; the first in is the first out. */
    private static final int MOST_KEPT = 16;
    /** How many signatures one connection can have checked. */
    private static final int MOST_CHECKED = 64;

    /** What is known of a player since they joined. The server thread's alone. */
    private static final class Wearer {
        private final WeakReference<Object> connection;
        private final SkinParts incoming = new SkinParts();
        private final Map<SkinRequest, Property> kept = new LinkedHashMap<>();
        private final WearPlan plan = new WearPlan();
        private int checked;
        /** What they asked to wear, and what they are shown with; null is the usual skin. */
        private SkinRequest wanted;
        private SkinRequest worn;
        /** The property they had before the first of these, put back after the last. */
        private Property usual;

        private Wearer(Object connection) {
            this.connection = new WeakReference<>(connection);
        }
    }

    private static final Map<UUID, Wearer> WEARERS = new HashMap<>();

    private AutomaticSkins() {
    }

    static void addTo(LiteralArgumentBuilder<CommandSourceStack> command) {
        if (!ServerSettings.at(Platform.configDir().resolve("mcskincreator").resolve(ServerSettings.FILE_NAME))
                .automaticSkins()) {
            return;
        }
        command.then(Commands.literal(SkinRequest.KEEP)
                .then(SkinRefresh.word("index")
                        .then(SkinRefresh.word("count")
                                .then(SkinRefresh.word("part").executes(AutomaticSkins::keep)))));
        command.then(Commands.literal(SkinRequest.WEAR)
                .then(Commands.literal(SkinRequest.USUAL)
                        .executes(context -> wear(context.getSource().getPlayerOrException(), null)))
                .then(SkinRefresh.word("texture")
                        .then(SkinRefresh.word("model").executes(AutomaticSkins::wearKept))));
    }

    private static Wearer of(ServerPlayer player) {
        MinecraftServer server = SkinChange.level(player).getServer();
        WEARERS.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        Wearer known = WEARERS.get(player.getUUID());
        if (known == null || known.connection.get() != player.connection) {
            // They joined again, with the skin of their account.
            known = new Wearer(player.connection);
            WEARERS.put(player.getUUID(), known);
        }
        return known;
    }

    // ------------------------------------------------------------------ keeping

    private static int keep(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Wearer wearer = of(player);
        int index;
        int count;
        try {
            index = Integer.parseInt(context.getArgument("index", String.class));
            count = Integer.parseInt(context.getArgument("count", String.class));
        } catch (NumberFormatException malformed) {
            return 0;
        }
        Optional<SkinParts.Signed> whole = wearer.incoming.add(index, count, context.getArgument("part", String.class));
        if (whole.isEmpty()) {
            return 1;
        }
        if (wearer.checked >= MOST_CHECKED) {
            return 0;
        }
        wearer.checked++;
        Property property = new Property(Profiles.TEXTURES, whole.get().value(), whole.get().signature());
        MinecraftServer server = SkinChange.level(player).getServer();
        UUID id = player.getUUID();
        // Off the server's thread: the library may have to fetch Mojang's keys first.
        SkinRefresh.LOOKUPS.execute(() -> {
            try {
                SignedSkin skin = SignedSkin.verified(whole.get().value(), id, () -> Profiles.signed(server, property));
                if (skin.texture() != null) {
                    server.execute(() -> kept(server, id, wearer, new SkinRequest(skin.texture(), skin.model()), property));
                }
            } catch (SignedSkin.RefusedException refused) {
                MCSkinCreator.LOGGER.warn("Refused an automatic skin of {}: {}", id, refused.getMessage());
            } catch (RuntimeException failure) {
                MCSkinCreator.LOGGER.warn("Could not check an automatic skin of {}", id, failure);
            }
        });
        return 1;
    }

    private static void kept(MinecraftServer server, UUID id, Wearer wearer, SkinRequest name, Property property) {
        if (!wearer.kept.containsKey(name) && wearer.kept.size() >= MOST_KEPT) {
            wearer.kept.remove(wearer.kept.keySet().iterator().next());
        }
        wearer.kept.put(name, property);
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null && of(player) == wearer && name.equals(wearer.wanted)) {
            // Asked for while it was being checked.
            wear(player, name);
        }
    }

    // ------------------------------------------------------------------ wearing

    private static int wearKept(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        SkinRequest name = SkinRequest.parse(context.getArgument("texture", String.class),
                context.getArgument("model", String.class)).orElse(null);
        return name == null ? 0 : wear(player, name);
    }

    private static int wear(ServerPlayer player, SkinRequest name) {
        Wearer wearer = of(player);
        wearer.wanted = name;
        MinecraftServer server = SkinChange.level(player).getServer();
        UUID id = player.getUUID();
        OptionalLong wait = wearer.plan.ask(System.currentTimeMillis());
        if (wait.isPresent()) {
            if (wait.getAsLong() == 0) {
                show(server, id, wearer);
            } else {
                SkinRefresh.LOOKUPS.schedule(() -> server.execute(() -> show(server, id, wearer)),
                        wait.getAsLong(), TimeUnit.MILLISECONDS);
            }
        }
        return 1;
    }

    private static void show(MinecraftServer server, UUID id, Wearer wearer) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        boolean here = player != null && player.connection == wearer.connection.get();
        SkinRequest name = wearer.wanted;
        boolean change = here && !Objects.equals(name, wearer.worn) && (name == null || wearer.kept.containsKey(name));
        if (change) {
            if (wearer.worn == null) {
                wearer.usual = Profiles.textures(player.getGameProfile());
            }
            wearer.worn = name;
            try {
                SkinChange.apply(player, name == null ? wearer.usual : wearer.kept.get(name));
            } catch (RuntimeException failure) {
                MCSkinCreator.LOGGER.error("Could not show the automatic skin of {}", id, failure);
            }
        }
        wearer.plan.due(change, System.currentTimeMillis());
    }

    // ------------------------------------------------------------------ the usual skin

    /** The skin of the account, as it was last read: not the one a rule has put over it. */
    static Property usual(ServerPlayer player) {
        Wearer wearer = WEARERS.get(player.getUUID());
        return covered(player, wearer) ? wearer.usual : Profiles.textures(player.getGameProfile());
    }

    /** The account has a new skin: shown now, or once the rule that covers it no longer holds. */
    static void setUsual(ServerPlayer player, Property textures) {
        Wearer wearer = WEARERS.get(player.getUUID());
        if (covered(player, wearer)) {
            wearer.usual = textures;
        } else {
            SkinChange.apply(player, textures);
        }
    }

    private static boolean covered(ServerPlayer player, Wearer wearer) {
        return wearer != null && wearer.worn != null && wearer.connection.get() == player.connection;
    }
}
