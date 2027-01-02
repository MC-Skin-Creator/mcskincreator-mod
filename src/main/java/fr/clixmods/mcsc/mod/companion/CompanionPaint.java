/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.companion;

import java.util.Map;

/**
 * The 64 by 64 texture of a creature, painted rather than shipped: the website's own, byte for
 * byte, in any colours.
 */
public final class CompanionPaint {
    public static final int SIZE = 64;

    private static final int WHITE = 0xFFFFFF;
    private static final int BLACK = 0x1C1A22;

    private CompanionPaint() {
    }

    /**
     * @param colors one for each of {@link Companion#KEYS}
     * @return straight-alpha RGBA, {@value #SIZE} by {@value #SIZE}
     */
    public static byte[] rgba(CompanionModels.Model model, Map<String, Integer> colors) {
        byte[] out = new byte[SIZE * SIZE * 4];
        for (CompanionModels.Bone bone : model.bones()) {
            for (CompanionModels.Box box : bone.boxes()) {
                for (CompanionModels.Face face : CompanionModels.Face.values()) {
                    paint(out, box, face, colors);
                }
            }
        }
        return out;
    }

    /** The rectangle of a face: the unfolding of every part of the game. */
    static int[] rect(CompanionModels.Box box, CompanionModels.Face face) {
        int u = box.uv()[0];
        int v = box.uv()[1];
        int w = box.size()[0];
        int h = box.size()[1];
        int d = box.size()[2];
        return switch (face) {
            case TOP -> new int[] {u + d, v, w, d};
            case BOTTOM -> new int[] {u + d + w, v, w, d};
            case RIGHT -> new int[] {u, v + d, d, h};
            case FRONT -> new int[] {u + d, v + d, w, h};
            case LEFT -> new int[] {u + d + w, v + d, d, h};
            case BACK -> new int[] {u + d + w + d, v + d, w, h};
        };
    }

    private static void paint(byte[] out, CompanionModels.Box box, CompanionModels.Face face,
                              Map<String, Integer> colors) {
        int[] rect = rect(box, face);
        boolean side = face != CompanionModels.Face.TOP && face != CompanionModels.Face.BOTTOM;
        for (int j = 0; j < rect[3]; j++) {
            for (int i = 0; i < rect[2]; i++) {
                int color = colors.get(box.key());
                CompanionModels.Coat coat = box.coat();
                boolean drawn = true;
                for (CompanionModels.Mark mark : box.marks()) {
                    char texel = mark.face() == face ? at(mark, i, j) : '.';
                    switch (texel) {
                        case '.' -> { }
                        case 'x' -> drawn = false;
                        case 'w' -> {
                            color = WHITE;
                            coat = CompanionModels.Coat.PLAIN;
                        }
                        case 'k' -> {
                            color = BLACK;
                            coat = CompanionModels.Coat.PLAIN;
                        }
                        case 'm' -> color = colors.get("main");
                        case 'b' -> color = colors.get("belly");
                        case 'a' -> color = colors.get("accent");
                        default -> color = colors.get("eye");
                    }
                }
                if (!drawn) {
                    continue;
                }
                int x = rect[0] + i;
                int y = rect[1] + j;
                double tone = tone(coat, side, i, j, rect[3], x, y);
                int to = (y * SIZE + x) * 4;
                out[to] = (byte) shade(color >> 16 & 0xFF, tone);
                out[to + 1] = (byte) shade(color >> 8 & 0xFF, tone);
                out[to + 2] = (byte) shade(color & 0xFF, tone);
                out[to + 3] = (byte) 0xFF;
            }
        }
    }

    private static char at(CompanionModels.Mark mark, int i, int j) {
        int row = j - mark.y();
        int column = i - mark.x();
        return row < 0 || row >= mark.rows().size() || column < 0 || column >= mark.rows().get(row).length()
                ? '.' : mark.rows().get(row).charAt(column);
    }

    private static double tone(CompanionModels.Coat coat, boolean side, int i, int j, int height, int x, int y) {
        double grain = noise(x, y, 11) - 0.5;
        double low = side && height > 1 ? (double) j / (height - 1) - 0.5 : 0;
        return switch (coat) {
            case FUR -> grain * 0.2 - low * 0.14;
            case FEATHER -> ((i + 2 * j) % 4 == 0 ? -0.1 : 0) + grain * 0.08 - low * 0.12;
            case SCALE -> ((i + j) % 2 != 0 ? -0.05 : 0.05) + grain * 0.06 - low * 0.14;
            case METAL -> side && j == 0 ? 0.16 : grain * 0.04 - low * 0.2;
            case PLAIN -> grain * 0.05 - low * 0.08;
        };
    }

    /** A channel made lighter by a positive tone, darker by a negative one. */
    static int shade(int channel, double tone) {
        long shaded = Math.round(tone >= 0 ? channel + (255 - channel) * tone : channel * (1 + tone));
        return (int) Math.max(0, Math.min(255, shaded));
    }

    /**
     * The site's own noise. JavaScript works it out in doubles and folds them to 32 bits
     * between two products, rounding included, hence the products in double here.
     */
    static double noise(int x, int y, int seed) {
        int h = (int) (long) ((double) x * 374761393 + (double) y * 668265263 + (double) seed * 1442695041);
        h = (int) (long) ((double) (h ^ h >>> 13) * 1274126177);
        h ^= h >>> 16;
        return (h & 0xFFFFFFFFL) / 4294967295.0;
    }
}
