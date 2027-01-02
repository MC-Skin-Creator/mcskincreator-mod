/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.companion;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;

/**
 * The companion of the player of this client. Like the 3D accessories, it has nowhere to go but
 * one small file on this computer, and only this client draws it. It is set when a skin is
 * applied, so a skin applied without one lets the last one go.
 *
 * <p>What is kept and handed out here is {@linkplain Companion#dressed dressed}: every colour is
 * settled, and the skin is not needed to draw it.
 */
public final class PlayerCompanion {
    private static final String FILE_NAME = "companion.json";
    private static final String WEARER = "player";

    private static volatile UUID wearer;
    private static volatile Companion applied;
    private static boolean loaded;

    /** The edit in progress, on the character in the world, while the editor looks at them. */
    private static volatile UUID editor;
    private static volatile Companion edited;

    private PlayerCompanion() {
    }

    /** What sits on {@code id}'s shoulder: null for anybody but the player of this client. */
    public static Companion of(UUID id) {
        load();
        UUID editing = editor;
        if (editing != null && editing.equals(id)) {
            return edited;
        }
        UUID owner = wearer;
        return owner != null && owner.equals(id) ? applied : null;
    }

    /** Sets this one on the shoulder for good, in place of any other, and remembers it. */
    public static void wear(UUID id, Companion dressed) {
        load();
        applied = dressed != null && dressed.visible() ? dressed : null;
        wearer = id;
        write(file(), id, applied);
    }

    /** Shows this one on {@code id} until {@link #stopPreviewing()}. */
    public static void preview(UUID id, Companion dressed) {
        edited = dressed != null && dressed.visible() ? dressed : null;
        editor = id;
    }

    public static void stopPreviewing() {
        editor = null;
        edited = null;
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
            Companion read = Companion.read(json);
            // A colour missing from the file must not leave one to draw without.
            applied = read == null || !read.colors().keySet().containsAll(Companion.KEYS) ? null : read;
            wearer = id;
        } catch (IOException | JsonParseException | IllegalStateException | IllegalArgumentException
                | NullPointerException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the companion from {}", file, cause);
        }
    }

    private static void write(Path file, UUID id, Companion companion) {
        JsonObject json = Companion.put(new JsonObject(), companion);
        json.addProperty(WEARER, id.toString());
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, json.toString(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not write the companion to {}", file, cause);
        }
    }
}
