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
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.IntUnaryOperator;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.style.Metrics;

/**
 * How wide the player wants the two side columns, and how wide this window lets them be.
 *
 * <p>The two are kept apart. What was chosen is remembered as it was chosen; what is
 * drawn is that width brought within what the window can give, worked out again on every
 * layout by {@link #fit}. A column narrowed by a small window therefore comes back to
 * its width in a large one.
 *
 * <p>A preference of this machine, in a file of the config folder: neither the project
 * nor its history knows about it.
 */
public final class PanelWidths {
    public static final String FILE_NAME = "mcskincreator-layout.json";
    private static final int VERSION = 1;
    /** No width chosen: the column takes the interface's own. */
    private static final int DEFAULT = 0;

    /** The two columns that can be resized. */
    public enum Side {
        LIBRARY(Metrics.LIBRARY_MIN_WIDTH, Metrics::libraryWidth, Metrics.LIBRARY_MAX_WIDTH),
        LAYERS(Metrics.LAYERS_MIN_WIDTH, Metrics::layersWidth, Metrics.LAYERS_MAX_WIDTH);

        private final int narrowest;
        private final IntUnaryOperator original;
        private final int widest;

        Side(int narrowest, IntUnaryOperator original, int widest) {
            this.narrowest = narrowest;
            this.original = original;
            this.widest = widest;
        }

        /** The width the column has on a screen this wide while the player has chosen none. */
        private int original(int screenWidth) {
            return this.original.applyAsInt(screenWidth);
        }
    }

    /** What each column gets in one window. */
    public record Columns(int library, int layers) {
    }

    /** Where the choice is written down, or null to keep it in memory alone. */
    private final Path file;
    private int library = DEFAULT;
    private int layers = DEFAULT;
    /** The column resized last, which is served first when the window cannot hold both. */
    private Side latest = Side.LIBRARY;

    private PanelWidths(Path file) {
        this.file = file;
    }

    /** The original widths, and nothing written anywhere: what the tests lay out with. */
    public static PanelWidths unsaved() {
        return new PanelWidths(null);
    }

    /** The widths kept in this folder, or the original ones when there are none to read. */
    public static PanelWidths in(Path folder) {
        PanelWidths widths = new PanelWidths(folder.resolve(FILE_NAME));
        widths.read();
        return widths;
    }

    public void choose(Side side, int width) {
        set(side, Math.max(side.narrowest, Math.min(side.widest, width)));
        this.latest = side;
    }

    /** Back to the width the interface was drawn with. */
    public void reset(Side side) {
        set(side, DEFAULT);
    }

    private void set(Side side, int width) {
        if (side == Side.LIBRARY) {
            this.library = width;
        } else {
            this.layers = width;
        }
    }

    private int wanted(Side side, int screenWidth) {
        int chosen = side == Side.LIBRARY ? this.library : this.layers;
        return chosen == DEFAULT ? side.original(screenWidth)
                : Math.max(side.narrowest, Math.min(side.widest, chosen));
    }

    /**
     * What each column gets in a window this wide, the scene keeping
     * {@link Metrics#MIN_SCENE_WIDTH} whatever was chosen.
     *
     * <p>When both choices do not fit, the column resized last is served first, but it
     * never pushes the other below its original width. The caller lays columns out only
     * where the two original widths fit, so there is always an answer.
     */
    public Columns fit(int screenWidth, boolean libraryFolded, boolean layersFolded) {
        int room = screenWidth - Metrics.MIN_SCENE_WIDTH;
        if (libraryFolded || layersFolded) {
            int beside = room - Metrics.COLLAPSED_WIDTH;
            return new Columns(
                    libraryFolded ? Metrics.COLLAPSED_WIDTH : Math.min(wanted(Side.LIBRARY, screenWidth), beside),
                    layersFolded ? Metrics.COLLAPSED_WIDTH : Math.min(wanted(Side.LAYERS, screenWidth), beside));
        }
        Side other = this.latest == Side.LIBRARY ? Side.LAYERS : Side.LIBRARY;
        int first = Math.min(wanted(this.latest, screenWidth),
                room - Math.min(wanted(other, screenWidth), other.original(screenWidth)));
        int second = Math.min(wanted(other, screenWidth), room - first);
        return this.latest == Side.LIBRARY ? new Columns(first, second) : new Columns(second, first);
    }

    private void read() {
        if (!Files.isRegularFile(this.file)) {
            return;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(this.file, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            this.library = width(json.get("library"));
            this.layers = width(json.get("layers"));
            JsonElement last = json.get("latest");
            if (last != null && last.isJsonPrimitive() && "layers".equals(last.getAsString())) {
                this.latest = Side.LAYERS;
            }
        } catch (IOException | JsonParseException | IllegalStateException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the panel widths from {}", this.file, cause);
        }
    }

    /** A number that is not a width is no choice at all; one out of bounds is brought in later. */
    private static int width(JsonElement value) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            return DEFAULT;
        }
        return Math.max(DEFAULT, value.getAsInt());
    }

    /**
     * Writes the choice down, beside the file and then into place, so a game that stops
     * halfway leaves the previous one. A width left alone is not written: it follows the
     * interface's own if that ever changes.
     */
    public void save() {
        if (this.file == null) {
            return;
        }
        JsonObject json = new JsonObject();
        json.addProperty("v", VERSION);
        if (this.library != DEFAULT) {
            json.addProperty("library", this.library);
        }
        if (this.layers != DEFAULT) {
            json.addProperty("layers", this.layers);
        }
        json.addProperty("latest", this.latest == Side.LIBRARY ? "library" : "layers");
        try {
            Files.createDirectories(this.file.getParent());
            Path partial = this.file.resolveSibling(FILE_NAME + ".tmp");
            Files.writeString(partial, json.toString(), StandardCharsets.UTF_8);
            try {
                Files.move(partial, this.file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(partial, this.file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not write the panel widths to {}", this.file, cause);
        }
    }
}
