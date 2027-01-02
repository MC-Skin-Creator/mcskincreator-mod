/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.scene;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.style.Palette;

/**
 * The backdrop the player chose and the colour of the flat one, kept from one game to
 * the next in a file of their own.
 *
 * <p>A preference of this machine, as on the site: it is neither in the project nor in
 * its history, so an undo never changes the scenery.
 *
 * <p>Changing a value only changes it here. {@link #save()} writes the file, and only
 * when something did change: a dragged colour slider is a change per frame.
 */
public final class BackdropSettings {
    public static final String FILE_NAME = "backdrop.json";

    /** The scene's own dark, which is the ground until the player picks another. */
    public static final int DEFAULT_COLOR = Palette.VOID & 0xFFFFFF;

    private final Path file;
    private SceneBackdrop backdrop = SceneBackdrop.PANEL;
    private int color = DEFAULT_COLOR;
    private boolean changed;

    private BackdropSettings(Path file) {
        this.file = file;
    }

    /** The settings kept in {@code file}. What it does not say, or says wrong, is the default. */
    public static BackdropSettings at(Path file) {
        BackdropSettings settings = new BackdropSettings(file);
        settings.read();
        return settings;
    }

    /** Settings that are never written down, for an editor with no game under it. */
    public static BackdropSettings unsaved() {
        return new BackdropSettings(null);
    }

    public SceneBackdrop backdrop() {
        return this.backdrop;
    }

    public void setBackdrop(SceneBackdrop backdrop) {
        this.changed |= this.backdrop != backdrop;
        this.backdrop = backdrop;
    }

    /** The flat backdrop's colour, {@code 0xRRGGBB}. */
    public int color() {
        return this.color;
    }

    public void setColor(int rgb) {
        this.changed |= this.color != rgb;
        this.color = rgb;
    }

    private void read() {
        if (!Files.isRegularFile(this.file)) {
            return;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(this.file, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            SceneBackdrop kept = SceneBackdrop.byId(string(json, "backdrop"));
            if (kept != null) {
                this.backdrop = kept;
            }
            Rgb.parse(string(json, "color")).ifPresent(rgb -> this.color = rgb);
        } catch (IOException | JsonParseException | IllegalStateException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the backdrop from {}", this.file, cause);
        }
    }

    /** Writes the settings down, if there is anything new to write. */
    public void save() {
        if (!this.changed || this.file == null) {
            return;
        }
        this.changed = false;
        JsonObject json = new JsonObject();
        json.addProperty("backdrop", this.backdrop.id());
        json.addProperty("color", Rgb.format(this.color));
        try {
            Files.createDirectories(this.file.getParent());
            Files.writeString(this.file, json.toString(), StandardCharsets.UTF_8);
        } catch (IOException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not write the backdrop to {}", this.file, cause);
        }
    }

    private static String string(JsonObject json, String key) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }
}
