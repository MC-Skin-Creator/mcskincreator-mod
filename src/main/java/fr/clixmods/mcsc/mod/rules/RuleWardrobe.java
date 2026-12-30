/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.rules;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.account.ShownToOthers;
import fr.clixmods.mcsc.mod.account.SignedSkins;
import fr.clixmods.mcsc.mod.account.SkinPreparation;
import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.project.CurrentProject;
import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.project.SkinLibrary;
import fr.clixmods.mcsc.mod.remote.McscApi;
import fr.clixmods.mcsc.mod.skin.GameSkins;
import fr.clixmods.mcsc.mod.skin.ManagedTexture;
import fr.clixmods.mcsc.mod.skin.PreviewSkin;
import fr.clixmods.mcsc.mod.skin.SkinLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * The skins of the player's rules, ready to be worn, and the one worn right now.
 *
 * <p>Each skin is composed off the client thread and uploaded once, when the rules or the
 * skin itself change. Changing skin while playing is then choosing another texture, which
 * costs nothing. With no rule, or the switch off, {@link #tick} is the test of one field.
 *
 * <p>It replaces what this client draws. The other players go on seeing the skin of the
 * account, unless the player asked for more, see {@link ShownToOthers}. {@code skin/AppliedSkin} asks it, after
 * the editor's own preview and before a skin applied during this session.
 *
 * <p>Everything runs on the client thread, but for the reading and the composing.
 */
public final class RuleWardrobe {
    /** How long a rule that is being tried is worn: ten seconds. */
    private static final int TRIAL_TICKS = 200;
    private static final int TICKS_PER_SECOND = 20;

    /** A skin ready to be worn, the document it was composed from, and what Mojang can sign. */
    private record Ready(ManagedTexture texture, SkinLook look, JsonObject made, SkinPreparation.Wanted sheet) {
    }

    private static final Map<String, Ready> READY = new HashMap<>();
    /** The skins that could not be made, for the window that lists the rules. */
    private static final Set<String> FAILED = new HashSet<>();
    private static final RuleChooser CHOOSER = new RuleChooser();

    /** Nothing to decide and nothing worn. False until the rules were read. */
    private static boolean idle;
    /** Rises with each refresh, so what an older one composed is dropped. */
    private static int generation;
    private static int seenRevision;
    /** The connection the last tick was on: another one is another world. */
    private static WeakReference<Object> connection = new WeakReference<>(null);

    private static SkinRule trial;
    private static int trialLeft;

    private static SkinRule worn;
    private static SkinLook look;
    private static UUID wearer;

    private RuleWardrobe() {
    }

    // ------------------------------------------------------------------ what is worn

    /**
     * What {@code id} wears because of a rule, or null. Asked for every player on every
     * frame, and the miss is the test of one field.
     */
    public static SkinLook worn(UUID id) {
        SkinLook now = look;
        if (now == null) {
            return null;
        }
        Minecraft client = Minecraft.getInstance();
        // Back on the title screen nothing ticks any more, and nothing is happening either.
        // The menus know the player by their account, a server may know them by another id.
        return client.player != null && (id.equals(wearer) || id.equals(GameSkins.localId(client))) ? now : null;
    }

    /** The rule worn at the moment, or null: also when the player is in no world. */
    public static SkinRule wornRule() {
        return look != null && Minecraft.getInstance().player != null ? worn : null;
    }

    /** Whether the skin of a rule could not be made the last time it was needed. */
    public static boolean failed(String skinId) {
        return FAILED.contains(skinId);
    }

    /** Whether this version of the game has equipment made of {@code material}. */
    public static boolean exists(Condition.Material material) {
        return SituationReader.exists(material);
    }

    /** Once a tick of the player on this client, from {@code mixin/AbstractClientPlayerMixin}. */
    public static void tick(LocalPlayer player) {
        if (idle) {
            if (ShownToOthers.showing()) {
                ShownToOthers.tick(player, null, List.of());
            }
            return;
        }
        SkinRules rules = SkinRules.get();
        if (connection.get() != player.connection) {
            connection = new WeakReference<>(player.connection);
            CHOOSER.reset();
            refresh();
        } else if (seenRevision != rules.revision()) {
            CHOOSER.reset();
            refresh();
        }
        if (idle) {
            return;
        }

        wearer = player.getUUID();
        if (trial != null && READY.containsKey(trial.skinId())) {
            wear(trial);
            if (trialLeft % TICKS_PER_SECOND == 0) {
                say(player, Component.translatable("automatic.mcskincreator.trying",
                        trialLeft / TICKS_PER_SECOND, Component.keybind("key.togglePerspective")));
            }
            if (--trialLeft > 0) {
                return;
            }
            // Whatever holds now is worn at once, rather than the usual skin for a second.
            trial = null;
            CHOOSER.reset();
            refresh();
        }
        // A rule that is only being tried is nobody else's business: they are told nothing of it.
        wear(rules.active().isEmpty() ? null
                : CHOOSER.tick(rules.active(), SituationReader.of(player), rule -> READY.containsKey(rule.skinId())));
        if (rules.shown() || ShownToOthers.showing()) {
            Ready now = worn == null || !rules.shown() ? null : READY.get(worn.skinId());
            ShownToOthers.tick(player, now == null ? null : now.sheet().look(), rules.shown() ? looks() : List.of());
        }
    }

    private static List<String> looks() {
        return READY.values().stream().map(ready -> ready.sheet().look()).toList();
    }

    /** The skins of the rules that Mojang has not signed yet, each once. */
    public static List<SkinPreparation.Wanted> unsigned() {
        UUID account = GameSkins.localId(Minecraft.getInstance());
        Map<String, SkinPreparation.Wanted> missing = new LinkedHashMap<>();
        for (Ready ready : READY.values()) {
            if (SignedSkins.get().of(account, ready.sheet().look()) == null) {
                missing.putIfAbsent(ready.sheet().look(), ready.sheet());
            }
        }
        return List.copyOf(missing.values());
    }

    private static void wear(SkinRule rule) {
        worn = rule;
        Ready ready = rule == null ? null : READY.get(rule.skinId());
        look = ready == null ? null : ready.look();
    }

    /** A line over the hotbar, gone after a moment. */
    private static void say(LocalPlayer player, Component text) {
        //? if >=26.1 {
        /*player.sendOverlayMessage(text);
        *///?} else {
        player.displayClientMessage(text, true);
        //?}
    }

    // ------------------------------------------------------------------ trying a rule

    /** Wears the skin of {@code rule} for a moment, whatever is happening and even with the switch off. */
    public static void tryOn(SkinRule rule) {
        trial = rule;
        trialLeft = TRIAL_TICKS;
        refresh();
    }

    // ------------------------------------------------------------------ making the skins

    /**
     * Makes the skins the rules need and lets go of the others. Called when the rules
     * change and when the editor closes, since a skin may have been edited there; a skin
     * that has not changed since is not made again.
     */
    public static void refresh() {
        SkinRules rules = SkinRules.get();
        seenRevision = rules.revision();
        int turn = ++generation;

        Set<String> wanted = new HashSet<>();
        rules.active().forEach(rule -> wanted.add(rule.skinId()));
        if (trial != null) {
            wanted.add(trial.skinId());
        }
        idle = wanted.isEmpty();
        FAILED.clear();
        for (String id : List.copyOf(READY.keySet())) {
            if (!wanted.contains(id)) {
                discard(id);
            }
        }
        if (idle) {
            wear(null);
            return;
        }

        CurrentProject.State state = CurrentProject.get();
        SavedSkin editing = state == null ? null : state.project();
        Map<String, JsonObject> made = new HashMap<>();
        READY.forEach((id, ready) -> made.put(id, ready.made()));
        SkinLibrary library = new SkinLibrary(Platform.configDir().resolve("mcskincreator").resolve("skins"));
        McscApi api = McscApi.shared();
        Supplier<CompletableFuture<Catalog>> catalog = once(api::catalog);

        // One after the other: the pixels of a whole category are in memory while a skin is
        // composed from it.
        CompletableFuture<Void> line = CompletableFuture.completedFuture(null);
        for (String id : wanted) {
            line = line.thenComposeAsync(before -> make(id, editing, library, made.get(id), catalog, api, turn))
                    .exceptionally(failure -> {
                        MCSkinCreatorClient.LOGGER.warn("Could not make the automatic skin {}", id, failure);
                        Minecraft.getInstance().execute(() -> missing(id, turn));
                        return null;
                    });
        }
    }

    private static CompletableFuture<Void> make(String id, SavedSkin editing, SkinLibrary library, JsonObject made,
                                                Supplier<CompletableFuture<Catalog>> catalog, McscApi api, int turn) {
        // The editor may still be writing the skin it has just been closed on.
        Optional<SavedSkin> skin = editing != null && editing.id().equals(id)
                ? Optional.of(editing) : library.find(id);
        if (skin.isEmpty()) {
            Minecraft.getInstance().execute(() -> missing(id, turn));
            return CompletableFuture.completedFuture(null);
        }
        JsonObject document = skin.get().data();
        if (document.equals(made)) {
            return CompletableFuture.completedFuture(null);
        }
        return RuleSkin.compose(skin.get(), catalog, api).thenAccept(composed ->
                Minecraft.getInstance().execute(() -> keep(id, composed, document, turn)));
    }

    private static void keep(String id, RuleSkin composed, JsonObject document, int turn) {
        if (turn != generation) {
            return;
        }
        ManagedTexture texture = new ManagedTexture("automatic");
        try {
            NativeImage image = PreviewSkin.decode(composed.sheet());
            try {
                texture.upload(image);
            } catch (RuntimeException | Error failure) {
                image.close();
                throw failure;
            }
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not upload the automatic skin {}", id, cause);
            missing(id, turn);
            return;
        }
        SkinRule before = worn;
        discard(id);
        READY.put(id, new Ready(texture, new SkinLook(texture.id(), null, composed.model()), document,
                new SkinPreparation.Wanted(SkinPreparation.look(composed.sheet(), composed.model()),
                        composed.sheet(), composed.model())));
        if (before != null && before.skinId().equals(id)) {
            // Worn right now: the new version takes the place of the old one on the spot.
            wear(before);
        }
    }

    /** A skin that was deleted, or could not be made: its rules leave their turn to the others. */
    private static void missing(String id, int turn) {
        if (turn != generation) {
            return;
        }
        discard(id);
        FAILED.add(id);
        if (trial != null && trial.skinId().equals(id)) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                say(player, Component.translatable("automatic.mcskincreator.try_failed"));
            }
            trial = null;
            CHOOSER.reset();
            idle = SkinRules.get().active().isEmpty();
        }
    }

    private static void discard(String id) {
        Ready ready = READY.remove(id);
        if (ready == null) {
            return;
        }
        if (look == ready.look()) {
            wear(null);
        }
        ready.texture().close();
    }

    /** The catalogue is asked for by the first skin that needs it, and once for all of them. */
    private static <T> Supplier<T> once(Supplier<T> source) {
        return new Supplier<>() {
            private T value;

            @Override
            public synchronized T get() {
                if (this.value == null) {
                    this.value = source.get();
                }
                return this.value;
            }
        };
    }
}
