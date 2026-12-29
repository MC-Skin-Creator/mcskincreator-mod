/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.skin.SkinLook;
import fr.clixmods.mcsc.mod.ui.StudioScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;

/**
 * The studio: characters in the player's skins, stood in the world to make a picture of.
 *
 * <p>This is what outlives the studio's screen. The scene belongs to the world the player is
 * in: it is read on the way in, its characters are put in the client's level by
 * {@link StudioFigure}, and they stay there while the player walks around and plays. On the
 * way out every texture is let go of.
 *
 * <p>Called once a tick and by nothing else. With nobody placed that is two comparisons.
 *
 * <p><strong>Nothing leaves this client.</strong> No packet is sent, no entity reaches the
 * integrated server, and so the same thing works in a world of one's own and on any server.
 */
public final class Studio {
    private static final long STARTED = System.nanoTime();

    /** How long the key waits for a player in mid-jump to land, in ticks. */
    private static final int PATIENCE = 30;

    /** One at a time and in order, so an older scene is never written over a newer one. */
    private static final ExecutorService FILES = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "mcskincreator-studio");
        thread.setDaemon(true);
        return thread;
    });

    private static final StudioFile KEPT = new StudioFile(
            Platform.configDir().resolve("mcskincreator").resolve("studio"));

    /** The key that opens the studio, in the game's own controls. */
    private static KeyMapping key;

    /** The level the figures are in: a new one is made on every change of dimension. */
    private static ClientLevel level;
    private static String place;
    private static StudioScene scene = new StudioScene();
    private static final StudioSkins SKINS = new StudioSkins();
    private static final Map<String, StudioFigure> FIGURES = new HashMap<>();
    private static StudioFigure ghost;
    /** Whether the scene kept for this place has been read: before that there is none to open. */
    private static boolean read;
    private static int shownRevision;
    private static int savedRevision;
    /** Ticks left to open the studio in, once asked for. */
    private static int wanted;

    private Studio() {
    }

    /** Asks for the studio, as the key does: from a screen that is about to close. */
    public static void ask() {
        wanted = PATIENCE;
    }

    /** Called once by the entry point. */
    public static void register() {
        Platform.registerKey(Studio::key);
        Platform.onClientTick(() -> tick(Minecraft.getInstance()));
    }

    /** The studio's key. Made on first need: some loaders ask for it before there is a game. */
    public static KeyMapping key() {
        if (key == null) {
            //? if >=1.21.9 {
            KeyMapping.Category category = KeyMapping.Category.MISC;
            //?} else {
            /*String category = "key.categories.misc";
            *///?}
            key = new KeyMapping("key.mcskincreator.studio", InputConstants.KEY_K, category);
        }
        return key;
    }

    /** The clock the animated poses run on, in seconds. */
    static float clock() {
        // Brought back to zero every hour, before a float is too coarse to count frames.
        return (System.nanoTime() - STARTED) / 1_000_000 % 3_600_000 / 1000.0F;
    }

    // ------------------------------------------------------------------ once a tick

    public static void tick(Minecraft client) {
        if (client.level != level) {
            moved(client);
        }
        if (level == null) {
            return;
        }
        while (key().consumeClick()) {
            wanted = PATIENCE;
        }
        if (wanted > 0) {
            wanted--;
            if (read && canOpen(client)) {
                wanted = 0;
                StudioScreen.open(client);
            }
        }
        if (scene.revision() != shownRevision) {
            show();
        }
    }

    /** The game has another level under it: a world was entered, left, or changed dimension. */
    private static void moved(Minecraft client) {
        // The old level is gone with everything in it.
        FIGURES.values().forEach(StudioFigure::leave);
        FIGURES.clear();
        if (ghost != null) {
            ghost.leave();
            ghost = null;
        }
        level = client.level;
        wanted = 0;
        if (level == null) {
            save();
            SKINS.close();
            scene = new StudioScene();
            shownRevision = savedRevision = 0;
            place = null;
            return;
        }
        String here = StudioPlace.of(client);
        if (here.equals(place)) {
            show();
            return;
        }
        // From one server straight to another, with no menu in between.
        save();
        SKINS.close();
        scene = new StudioScene();
        shownRevision = savedRevision = 0;
        place = here;
        read = false;
        CompletableFuture.supplyAsync(() -> KEPT.read(here), FILES).thenAcceptAsync(kept -> {
            if (here.equals(place) && !read) {
                SKINS.addAll(kept.skins());
                scene = new StudioScene(kept.actors());
                read = true;
                show();
            }
        }, client::execute);
    }

    /**
     * Whether the player can leave their own eyes. They stop sending their position while
     * they do, so a server that last heard of them in mid-air would take them for flying and
     * throw them out; and a blinded player does not get to see around.
     */
    private static boolean canOpen(Minecraft client) {
        LocalPlayer player = client.player;
        return player != null && player.isAlive() && !player.isSleeping()
                && !player.hasEffect(MobEffects.BLINDNESS) && !player.hasEffect(MobEffects.DARKNESS)
                && (player.onGround() || player.isInWater() || player.isPassenger()
                || player.getAbilities().mayfly);
    }

    // ------------------------------------------------------------------ the figures

    /** Brings the level in line with the scene. */
    private static void show() {
        shownRevision = scene.revision();
        if (level == null) {
            return;
        }
        Set<String> gone = new HashSet<>(FIGURES.keySet());
        for (StudioActor actor : scene.in(dimension())) {
            gone.remove(actor.id());
            stand(FIGURES.computeIfAbsent(actor.id(), id -> new StudioFigure(level, id)), actor);
        }
        for (String id : gone) {
            FIGURES.remove(id).leave();
        }
    }

    private static void stand(StudioFigure figure, StudioActor actor) {
        boolean fresh = figure.spot() == null;
        SkinLook look = SKINS.look(actor.look().skin(), actor.look().slim());
        figure.stand(actor.spot(), actor.stance(), look);
        figure.wear(actor.look().equipment(), level.registryAccess());
        if (fresh) {
            figure.enter(level);
        }
    }

    /**
     * Shows a character where they would stand, or no longer. They are drawn as they will be
     * and not see-through: the game's own see-through player is too faint to be seen by day.
     *
     * @param actor   the character as they would be, or null for none
     * @param outline the colour of the line that tells them from those already placed
     */
    public static void ghost(StudioActor actor, Integer outline) {
        if (actor == null) {
            if (ghost != null) {
                ghost.leave();
                ghost = null;
            }
            return;
        }
        if (level == null) {
            return;
        }
        if (ghost == null) {
            ghost = new StudioFigure(level, "ghost");
            ghost.outline(outline);
        }
        stand(ghost, actor);
    }

    /** Draws a line of this colour around one character, or none for null. */
    public static void outline(String id, Integer color) {
        StudioFigure figure = FIGURES.get(id);
        if (figure != null) {
            figure.outline(color);
        }
    }

    // ------------------------------------------------------------------ for the screen

    public static StudioScene scene() {
        return scene;
    }

    public static String dimension() {
        //? if >=1.21.11 {
        return level.dimension().identifier().toString();
        //?} else {
        /*return level.dimension().location().toString();
        *///?}
    }

    /** The characters standing in this dimension. */
    public static List<StudioActor> here() {
        return level == null ? List.of() : scene.in(dimension());
    }

    /** Takes a skin into the scene, and answers what to call it by. */
    public static String skin(byte[] rgba) {
        return SKINS.add(rgba);
    }

    /** Whether the character holds something, or wears a piece of armour. */
    public static boolean armed(StudioActor actor, boolean hands) {
        return StudioItems.holdsAny(actor.look().equipment(), hands ? StudioItems.HANDS : StudioItems.ARMOR);
    }

    /** Gives the character what the player holds, or wears, or takes it off them. */
    public static void arm(LocalPlayer player, StudioActor actor, boolean hands, boolean equipped) {
        List<EquipmentSlot> slots = hands ? StudioItems.HANDS : StudioItems.ARMOR;
        JsonObject worn = actor.look().equipment();
        JsonObject changed = equipped ? StudioItems.copy(worn, player, slots, level.registryAccess())
                : StudioItems.without(worn, slots);
        scene.change(actor.id(), standing -> standing.with(standing.look().equipped(changed)));
    }

    /** Shows a change on the very next frame rather than at the next tick. */
    public static void refresh() {
        if (scene.revision() != shownRevision) {
            show();
        }
    }

    /** Where the figures are looked for: the player, when there is one. */
    static Vec3 anchor(Minecraft client) {
        return client.player.getEyePosition();
    }

    /** Writes the scene down when it has changed. */
    public static void save() {
        if (place == null || scene.revision() == savedRevision) {
            return;
        }
        savedRevision = scene.revision();
        String here = place;
        List<StudioActor> actors = scene.actors();
        Map<String, byte[]> skins = SKINS.of(actors.stream().map(actor -> actor.look().skin()).toList());
        FILES.execute(() -> {
            try {
                KEPT.write(here, actors, skins);
            } catch (IOException | RuntimeException cause) {
                MCSkinCreatorClient.LOGGER.warn("Could not keep the studio scene of {}", here, cause);
            }
        });
    }
}
