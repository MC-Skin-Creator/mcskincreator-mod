/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.particle;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.scene.PosedState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * The particles around the player of this client: as the 3D accessories, they live in a
 * small file here, only this client draws them, and applying a skin puts on its own.
 */
public final class PlayerParticles {
    private static final String FILE_NAME = "particles.json";
    private static final String WEARER = "player";

    private static volatile UUID wearer;
    private static volatile List<Particles> applied = List.of();
    private static boolean loaded;

    /** The edit in progress, on the character in the world, while the editor looks at them. */
    private static volatile UUID editor;
    private static volatile List<Particles> edited = List.of();

    private PlayerParticles() {
    }

    /** Nothing for anybody but the player of this client. */
    public static List<Particles> of(UUID id) {
        load();
        UUID editing = editor;
        if (editing != null && editing.equals(id)) {
            return edited;
        }
        UUID owner = wearer;
        return owner != null && owner.equals(id) ? applied : List.of();
    }

    /** What to draw on a render state: the mod's own figure carries it. */
    public static List<Particles> on(Object state) {
        if (state instanceof PosedState posed) {
            return posed.particles;
        }
        //? if >=1.21.9 {
        if (state instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState avatar) {
            return onEntity(avatar.id);
        }
        //?} elif >=1.21.2 {
        /*if (state instanceof net.minecraft.client.renderer.entity.state.PlayerRenderState avatar) {
            return onEntity(avatar.id);
        }
        *///?}
        return List.of();
    }

    /**
     * What to draw on an entity of the world. Nothing around an invisible player,
     * whom it would give away, nor around one who sleeps.
     */
    public static List<Particles> onEntity(int entity) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.getId() != entity) {
            return List.of();
        }
        List<Particles> particles = of(player.getUUID());
        return player.isInvisible() || player.isSpectator() || player.isSleeping()
                ? List.of() : particles;
    }

    /** Puts these on for good and remembers it. */
    public static void wear(UUID id, List<Particles> particles) {
        load();
        applied = particles;
        wearer = id;
        write(file(), id, particles);
    }

    /** Shows these around {@code id} until {@link #stopPreviewing()}. */
    public static void preview(UUID id, List<Particles> particles) {
        edited = particles;
        editor = id;
    }

    public static void stopPreviewing() {
        editor = null;
        edited = List.of();
    }

    private static Path file() {
        return Platform.configDir().resolve("mcskincreator").resolve(FILE_NAME);
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Path file = file();
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            UUID id = UUID.fromString(json.get(WEARER).getAsString());
            applied = Particles.read(json);
            wearer = id;
        } catch (IOException | JsonParseException | IllegalStateException | IllegalArgumentException
                 | NullPointerException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the particles from {}", file, cause);
        }
    }

    private static void write(Path file, UUID id, List<Particles> particles) {
        JsonObject json = Particles.put(new JsonObject(), particles);
        json.addProperty(WEARER, id.toString());
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, json.toString(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not write the particles to {}", file, cause);
        }
    }
}
