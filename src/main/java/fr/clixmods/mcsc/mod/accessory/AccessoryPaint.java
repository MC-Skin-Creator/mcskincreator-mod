/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

import java.util.Map;

/**
 * The 64 by 64 texture of an accessory in the colours it is worn in, painted rather than
 * shipped: one grain per material, the same one the website paints, byte for byte.
 */
public final class AccessoryPaint {
    public static final int SIZE = 64;

    private static final double[] FOLDS = {0.05, 0, -0.07, 0.01};

    private AccessoryPaint() {
    }

    /** @return straight-alpha RGBA, {@value #SIZE} by {@value #SIZE} */
    public static byte[] rgba(Accessories.Accessory accessory, Map<String, Integer> colors) {
        byte[] out = new byte[SIZE * SIZE * 4];
        for (Accessories.Bone bone : accessory.bones()) {
            paint(bone, accessory, colors, out);
        }
        return out;
    }

    private static void paint(Accessories.Bone bone, Accessories.Accessory accessory,
                              Map<String, Integer> colors, byte[] out) {
        for (Accessories.Box box : bone.boxes()) {
            int color = color(box.key(), accessory, colors);
            int u = box.uv()[0];
            int v = box.uv()[1];
            int w = box.size()[0];
            int h = box.size()[1];
            int d = box.size()[2];
            // The unfolding of every part of the game: the two caps, then the four sides.
            face(out, color, box.material(), false, u + d, v, w, d);
            face(out, color, box.material(), false, u + d + w, v, w, d);
            face(out, color, box.material(), true, u, v + d, d, h);
            face(out, color(box.front(), accessory, colors), box.material(), true, u + d, v + d, w, h);
            face(out, color, box.material(), true, u + d + w, v + d, d, h);
            face(out, color, box.material(), true, u + d + w + d, v + d, w, h);
        }
        for (Accessories.Bone child : bone.children()) {
            paint(child, accessory, colors, out);
        }
    }

    private static int color(String key, Accessories.Accessory accessory, Map<String, Integer> colors) {
        Integer chosen = colors.get(key);
        return chosen != null ? chosen : accessory.colors().get(key);
    }

    private static void face(byte[] out, int color, Accessories.Material material, boolean side,
                             int x, int y, int width, int height) {
        for (int j = 0; j < height; j++) {
            for (int i = 0; i < width; i++) {
                double tone = tone(material, side, i, j, height, x + i, y + j);
                int at = ((y + j) * SIZE + x + i) * 4;
                out[at] = shade(color >> 16 & 0xFF, tone);
                out[at + 1] = shade(color >> 8 & 0xFF, tone);
                out[at + 2] = shade(color & 0xFF, tone);
                out[at + 3] = (byte) 0xFF;
            }
        }
    }

    private static double tone(Accessories.Material material, boolean side, int i, int j,
                               int height, int x, int y) {
        double grain = noise(x, y, 7) - 0.5;
        // Darker towards the bottom.
        double low = side && height > 1 ? (double) j / (height - 1) - 0.5 : 0;
        return switch (material) {
            case FUR -> grain * 0.16 - 0.04;
            case FELT -> grain * 0.1 - low * 0.16;
            case WOOD -> grain * 0.22 - low * 0.12;
            // Folds down the cloth, and no gradient: lengths of a cape follow one another.
            case CLOTH -> grain * 0.05 + FOLDS[i & 3];
            // Barbs on both sides of a shaft.
            case FEATHER -> grain * 0.05 + ((i & 1) != 0 ? -0.05 : 0.03) + (j % 3 == 2 ? -0.05 : 0) - low * 0.12;
            case MEMBRANE -> grain * 0.08 - low * 0.22;
            case METAL -> side && i == 0 && j == 0 ? 0.55 : grain * 0.06 - low * 0.35;
        };
    }

    private static byte shade(int channel, double tone) {
        long shaded = Math.round(tone >= 0 ? channel + (255 - channel) * tone : channel * (1 + tone));
        return (byte) Math.max(0, Math.min(255, shaded));
    }

    /**
     * The site's own noise. JavaScript works it out in doubles and folds them to 32 bits
     * between two products, rounding included, hence the products in double here.
     */
    private static double noise(int x, int y, int seed) {
        int h = (int) (long) ((double) x * 374761393 + (double) y * 668265263 + (double) seed * 1442695041);
        h = (int) (long) ((double) (h ^ h >>> 13) * 1274126177);
        h ^= h >>> 16;
        return (h & 0xFFFFFFFFL) / 4294967295.0;
    }
}
