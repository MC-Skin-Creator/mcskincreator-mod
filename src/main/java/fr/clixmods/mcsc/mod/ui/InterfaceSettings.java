/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;

/**
 * How the player wants the editor itself, as opposed to what they are making in it.
 *
 * <p>One small file of the config folder, read once per game session. A file that is
 * missing, or that somebody broke by hand, is the defaults: a preference is never worth
 * failing to open the editor for.
 */
public final class InterfaceSettings {
    private static final String FILE_NAME = "interface.json";
    private static final String SCALE = "scale";
    private static final String OTHERS = "others";

    private static InterfaceSettings current;

    private final Path file;
    private int scale;
    private boolean others;

    InterfaceSettings(Path file) {
        this.file = file;
        JsonObject stored = read(file);
        this.scale = scale(stored.get(SCALE));
        // Shown unless the file says no in so many words.
        this.others = !(stored.get(OTHERS) instanceof JsonPrimitive shown && shown.isBoolean() && !shown.getAsBoolean());
    }

    public static synchronized InterfaceSettings get() {
        if (current == null) {
            current = new InterfaceSettings(
                    Platform.configDir().resolve("mcskincreator").resolve(FILE_NAME));
        }
        return current;
    }

    /** The scale the player chose, or {@link EditorScale#AUTOMATIC}. */
    public int scale() {
        return this.scale;
    }

    /** Remembers the choice, and writes it down at once: it is one number, now and then. */
    public void setScale(int scale) {
        int chosen = Math.max(EditorScale.AUTOMATIC, scale);
        if (chosen == this.scale) {
            return;
        }
        this.scale = chosen;
        write();
    }

    /** Whether to draw what the other players of a server wear on top of their skin. */
    public boolean showsOthers() {
        return this.others;
    }

    public void setShowsOthers(boolean others) {
        if (others != this.others) {
            this.others = others;
            write();
        }
    }

    private void write() {
        JsonObject json = new JsonObject();
        json.addProperty(SCALE, this.scale);
        json.addProperty(OTHERS, this.others);
        try {
            Files.createDirectories(this.file.getParent());
            Files.writeString(this.file, json.toString(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not write the interface settings to {}",
                    this.file, cause);
        }
    }

    private static int scale(JsonElement stored) {
        try {
            return stored == null ? EditorScale.AUTOMATIC
                    : Math.max(EditorScale.AUTOMATIC, stored.getAsInt());
        } catch (RuntimeException notANumber) {
            return EditorScale.AUTOMATIC;
        }
    }

    private static JsonObject read(Path file) {
        if (!Files.isRegularFile(file)) {
            return new JsonObject();
        }
        try {
            return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the interface settings from {}",
                    file, cause);
            return new JsonObject();
        }
    }
}
