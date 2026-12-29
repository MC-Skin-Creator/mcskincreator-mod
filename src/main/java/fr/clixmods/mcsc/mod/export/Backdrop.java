/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

/**
 * What an exported character stands on.
 *
 * @param rgb the colour; without meaning when there is no backdrop
 */
public record Backdrop(Kind kind, int rgb) {
    /** Nothing, one colour, or that colour from lighter at the top to darker below. */
    public enum Kind {
        NONE, COLOR, GRADIENT
    }

    /** The colour of row {@code y} out of {@code height}, as ARGB. */
    int row(int y, int height) {
        return switch (this.kind) {
            case NONE -> 0;
            case COLOR -> 0xFF000000 | this.rgb;
            case GRADIENT -> fade(mix(this.rgb, 255, 0.22), mix(this.rgb, 0, 0.4), (y + 0.5) / height);
        };
    }

    /** A picture of this size with the backdrop on it. */
    Picture paint(int width, int height) {
        Picture picture = new Picture(width, height);
        for (int y = 0; y < height; y++) {
            java.util.Arrays.fill(picture.argb(), y * width, (y + 1) * width, row(y, height));
        }
        return picture;
    }

    /** Every channel moved {@code share} of the way to {@code to}, opaque. */
    static int mix(int rgb, int to, double share) {
        return fade(0xFF000000 | rgb, 0xFF000000 | to << 16 | to << 8 | to, share);
    }

    /** From one opaque colour to another. */
    static int fade(int from, int to, double share) {
        double kept = Math.max(0, Math.min(1, share));
        int mixed = 0xFF000000;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int start = from >>> shift & 0xFF;
            int end = to >>> shift & 0xFF;
            mixed |= (int) Math.round(start + (end - start) * kept) << shift;
        }
        return mixed;
    }
}
