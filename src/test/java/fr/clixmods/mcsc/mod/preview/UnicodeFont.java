/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.preview;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The game's unicode font, for what its bitmap sheets do not carry: Chinese, Japanese, Korean.
 *
 * <p>Its glyphs are sixteen pixels tall drawn at half size, so they fill the eight pixels of a
 * line. How wide each one is comes from the size overrides of {@code unifont.json} and is
 * known without the file, which is what every layout depends on. The shapes come from
 * {@code unifont.zip}, which is not in the game's jar but among its downloaded assets: after
 * {@code ./gradlew :1.21.11:downloadAssets} they are drawn, and without it, as in the CI, each
 * is a hollow box of the right width.
 */
final class UnicodeFont {
    private static final String FONT = "minecraft/font/unifont.zip";
    private static final int ROWS = 16;
    private static final int BOX = 0xFFFE;

    private static Map<Integer, int[]> glyphs;

    private UnicodeFont() {
    }

    /** The first and last column of the glyph, out of sixteen, as {@code unifont.json} sets them. */
    private static int[] columns(int codepoint) {
        if (codepoint >= 0xAC00 && codepoint <= 0xD7AF) {
            return new int[] {1, 15};
        }
        boolean full = codepoint >= 0x3001 && codepoint <= 0x30FF || codepoint >= 0x3130 && codepoint <= 0x318F
                || codepoint >= 0x3200 && codepoint <= 0x9FFF || codepoint >= 0xF900 && codepoint <= 0xFAFF
                || codepoint >= 0xFF01 && codepoint <= 0xFF5E;
        return full ? new int[] {0, 15} : null;
    }

    static boolean covers(int codepoint) {
        return columns(codepoint) != null;
    }

    static int advance(int codepoint) {
        int[] columns = columns(codepoint);
        return (columns[1] - columns[0] + 1) / 2 + 1;
    }

    /**
     * Draws one glyph as a square of {@code 8 * unit} screen pixels.
     *
     * @param down turned a quarter clockwise, for a name written down a strip
     */
    static void draw(Raster raster, int codepoint, int deviceX, int deviceY, int unit, int argb, boolean down) {
        int[] rows = glyphs().get(codepoint);
        int left = columns(codepoint)[0];
        int size = 8 * unit;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int row = y * ROWS / size;
                int column = x * ROWS / size + left;
                int bits = rows != null ? rows[row] : row == 1 || row == 14 ? BOX >> 1 : row == 0 || row == 15 ? 0 : 0x4002;
                if (column < ROWS && (bits >> 15 - column & 1) != 0) {
                    raster.blendUnit(deviceX + (down ? PixelFont.LINE_HEIGHT * unit - 1 - y : x),
                            deviceY + (down ? x : y), 1, argb);
                }
            }
        }
    }

    private static synchronized Map<Integer, int[]> glyphs() {
        if (glyphs == null) {
            glyphs = new HashMap<>();
            Path file = file();
            if (file != null) {
                read(file);
            }
        }
        return glyphs;
    }

    private static void read(Path file) {
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(file))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (!entry.getName().endsWith(".hex")) {
                    continue;
                }
                BufferedReader lines = new BufferedReader(new InputStreamReader(zip, StandardCharsets.UTF_8));
                for (String line = lines.readLine(); line != null; line = lines.readLine()) {
                    int colon = line.indexOf(':');
                    int codepoint = Integer.parseInt(line.substring(0, colon), 16);
                    // Four digits a row: the glyphs of full width, the only ones asked for here.
                    if (line.length() - colon - 1 != ROWS * 4 || !covers(codepoint)) {
                        continue;
                    }
                    int[] rows = new int[ROWS];
                    for (int row = 0; row < ROWS; row++) {
                        rows[row] = Integer.parseInt(line.substring(colon + 1 + row * 4, colon + 5 + row * 4), 16);
                    }
                    glyphs.put(codepoint, rows);
                }
                return;
            }
        } catch (IOException failure) {
            // Boxes instead of letters, which is still a layout worth looking at.
        }
    }

    /** The font among the assets Loom downloaded, through whichever index names it, or null. */
    private static Path file() {
        String home = System.getenv("GRADLE_USER_HOME");
        Path assets = (home == null ? Path.of(System.getProperty("user.home"), ".gradle") : Path.of(home))
                .resolve("caches/fabric-loom/assets");
        try (Stream<Path> listed = Files.list(assets.resolve("indexes"))) {
            List<Path> indexes = listed.sorted().toList();
            for (Path index : indexes) {
                JsonObject objects = JsonParser.parseString(Files.readString(index))
                        .getAsJsonObject().getAsJsonObject("objects");
                if (!objects.has(FONT)) {
                    continue;
                }
                String hash = objects.getAsJsonObject(FONT).get("hash").getAsString();
                Path file = assets.resolve("objects").resolve(hash.substring(0, 2)).resolve(hash);
                if (Files.exists(file)) {
                    return file;
                }
            }
        } catch (IOException missing) {
            return null;
        }
        return null;
    }
}
