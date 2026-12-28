/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.paint;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.catalog.Rgb;

/**
 * The colours painted with or picked, the latest first.
 *
 * <p>A preference of this machine and not part of a project, as on the site: a list of
 * {@code #rrggbb} in a file of its own beside the saved skins.
 */
public final class RecentColors {
    public static final int MAX = 24;

    private final Path file;
    private final List<Integer> colors = new ArrayList<>();
    private boolean changed;

    /** @param file where they are kept, or null to keep them for this opening alone */
    public RecentColors(Path file) {
        this.file = file;
        if (file != null && Files.isRegularFile(file)) {
            read();
        }
    }

    private void read() {
        try {
            for (JsonElement entry : JsonParser.parseString(Files.readString(this.file)).getAsJsonArray()) {
                Rgb.parse(entry.getAsString()).ifPresent(rgb -> {
                    if (this.colors.size() < MAX && !this.colors.contains(rgb)) {
                        this.colors.add(rgb);
                    }
                });
            }
        } catch (IOException | RuntimeException cause) {
            // A row of swatches is not worth an error: it fills again as they draw.
            MCSkinCreatorClient.LOGGER.warn("Unreadable recent colours in {}", this.file, cause);
        }
    }

    public List<Integer> all() {
        return Collections.unmodifiableList(this.colors);
    }

    /** @return false when it was the latest already, and nothing moved */
    public boolean note(int rgb) {
        Integer color = rgb & 0xFFFFFF;
        if (!this.colors.isEmpty() && this.colors.get(0).equals(color)) {
            return false;
        }
        this.colors.remove(color);
        this.colors.add(0, color);
        while (this.colors.size() > MAX) {
            this.colors.remove(this.colors.size() - 1);
        }
        this.changed = true;
        return true;
    }

    /** Writes them down, when there is anything new to write. */
    public void save() {
        if (!this.changed || this.file == null) {
            return;
        }
        this.changed = false;
        JsonArray written = new JsonArray();
        this.colors.forEach(rgb -> written.add(Rgb.format(rgb)));
        try {
            Files.createDirectories(this.file.getParent());
            Files.writeString(this.file, written.toString());
        } catch (IOException cause) {
            MCSkinCreatorClient.LOGGER.warn("Writing the recent colours to {} failed", this.file, cause);
        }
    }
}
