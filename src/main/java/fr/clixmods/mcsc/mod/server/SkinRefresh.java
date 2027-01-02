/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import com.mojang.authlib.properties.Property;
import com.mojang.brigadier.CommandDispatcher;
//? if <26.4 {
import com.mojang.brigadier.arguments.StringArgumentType;
//?}
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import fr.clixmods.mcsc.mod.MCSkinCreator;
import fr.clixmods.mcsc.mod.sharing.ServerSharing;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
//? if >=26.4 {
/*import net.minecraft.commands.arguments.StringArgument;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The server's half of the mod: shows everyone the skin a player has just applied, without
 * them having to reconnect.
 *
 * <p>A server hands out the profile it was given when a player joined, so a change on the
 * account stays unseen until they come back. Here the player asks, through the command of
 * {@link SkinRequest}, and the server reads their profile from Mojang again.
 *
 * <p>The player is believed about nothing. The request carries no picture and no profile;
 * the account looked up is the one they are connected with, never one they name; and what
 * comes back is put on them only signed by Mojang for that very account, see
 * {@link SignedSkin}. {@link LookupPlan} bounds what all their requests can cost.
 *
 * <p>The lookups happen on a thread of their own, one at a time, and step back onto the
 * server's before anything is decided.
 */
public final class SkinRefresh {
    private static final Map<UUID, LookupPlan> PLANS = new ConcurrentHashMap<>();

    /** The server the plans belong to: a game that hosts its own worlds runs several in turn. */
    private static volatile MinecraftServer current;

    private static final ScheduledExecutorService LOOKUPS =
            Executors.newSingleThreadScheduledExecutor(task -> {
                Thread thread = new Thread(task, "mcskincreator-profiles");
                thread.setDaemon(true);
                return thread;
            });

    private SkinRefresh() {
    }

    /** Adds the command, for every player: each can only refresh their own skin. */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> command = Commands.literal(SkinRequest.COMMAND)
                .then(Commands.literal(SkinRequest.REFRESH)
                        // Typed by hand, after changing skin on a website for instance.
                        .executes(context -> ask(context.getSource().getPlayerOrException(), null))
                        // Sent by the mod.
                        .then(word("texture")
                                .then(word("model")
                                        .executes(SkinRefresh::askFor))));
        LookExchange.addTo(command);
        ServerSharing.addTo(command);
        dispatcher.register(command);
    }

    /** One word. 26.4 takes the game's own arguments alone, and a server given another does not start. */
    private static RequiredArgumentBuilder<CommandSourceStack, String> word(String name) {
        //? if >=26.4 {
        /*return Commands.argument(name, StringArgument.word());
        *///?} else {
        return Commands.argument(name, StringArgumentType.word());
        //?}
    }

    private static int askFor(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        SkinRequest wanted = SkinRequest.parse(context.getArgument("texture", String.class),
                context.getArgument("model", String.class)).orElse(null);
        return wanted == null ? 0 : ask(player, wanted);
    }

    /** {@code wanted} is null when the player typed the command, and then they get an answer. */
    private static int ask(ServerPlayer player, SkinRequest wanted) {
        boolean tell = wanted == null;
        // Mojang numbers its accounts with random UUIDs. A server in offline mode makes up
        // others out of the names, which Mojang knows nothing of - and behind a proxy the
        // server is in offline mode too, but is given the real one.
        if (player.getUUID().version() != 4) {
            if (tell) {
                say(player, "offline", "This server does not know your Minecraft account: it cannot look up your skin.");
            }
            return 0;
        }
        MinecraftServer server = SkinChange.level(player).getServer();
        if (server != current) {
            PLANS.clear();
            current = server;
        }
        long now = System.currentTimeMillis();
        PLANS.values().removeIf(plan -> plan.stale(now));
        LookupPlan plan = PLANS.computeIfAbsent(player.getUUID(), id -> new LookupPlan());
        if (tell) {
            if (plan.spent(now)) {
                say(player, "too_many", "You have asked too many times. Try again later.");
                return 0;
            }
            say(player, "looking", "Looking up your skin...");
        }
        plan.ask(wanted, tell, now).ifPresent(wait ->
                look(server, player.getUUID(), Profiles.name(player.getGameProfile()), wait));
        return 1;
    }

    private static void look(MinecraftServer server, UUID id, String name, long wait) {
        LOOKUPS.schedule(() -> {
            Property found = null;
            SignedSkin skin = null;
            try {
                found = Profiles.fetch(server, id, name);
                if (found != null) {
                    Property signed = found;
                    skin = SignedSkin.verified(Profiles.value(found), id, () -> Profiles.signed(server, signed));
                }
            } catch (SignedSkin.RefusedException refused) {
                MCSkinCreator.LOGGER.warn("Refused the skin of {}: {}", name, refused.getMessage());
            } catch (RuntimeException failure) {
                MCSkinCreator.LOGGER.warn("Could not look up the skin of {}", name, failure);
            }
            Property textures = found;
            SignedSkin read = skin;
            server.execute(() -> answered(server, id, textures, read));
        }, wait, TimeUnit.MILLISECONDS);
    }

    private static void answered(MinecraftServer server, UUID id, Property textures, SignedSkin found) {
        LookupPlan plan = PLANS.get(id);
        if (plan == null || server != current) {
            return;
        }
        long now = System.currentTimeMillis();
        plan.looked(now);
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            // Gone: the profile they come back with will be the new one.
            plan.end();
            return;
        }
        Property worn = Profiles.textures(player.getGameProfile());
        boolean seen = found != null && found.looksLike(worn == null ? null : SignedSkin.read(Profiles.value(worn)));
        SkinRequest wanted = plan.wanted();
        if (found != null && (wanted == null ? !seen : found.answers(wanted))) {
            plan.end();
            if (!seen) {
                try {
                    SkinChange.apply(player, textures);
                    MCSkinCreator.LOGGER.info("Showing everyone the new skin of {}",
                            Profiles.name(player.getGameProfile()));
                } catch (RuntimeException failure) {
                    MCSkinCreator.LOGGER.error("Could not show the new skin of {}",
                            Profiles.name(player.getGameProfile()), failure);
                    return;
                }
            }
            if (plan.tell()) {
                say(player, "shown", "The other players now see your current skin.");
            }
            return;
        }
        OptionalLong again = plan.again(now);
        if (again.isPresent()) {
            look(server, id, Profiles.name(player.getGameProfile()), again.getAsLong());
        } else if (plan.tell()) {
            say(player, "unchanged", "Minecraft's servers have no new skin for you.");
        }
    }

    /** In the player's language when they have the mod, in English otherwise. */
    private static void say(ServerPlayer player, String key, String english) {
        player.sendSystemMessage(Component.translatableWithFallback("server.mcskincreator." + key, english));
    }
}
