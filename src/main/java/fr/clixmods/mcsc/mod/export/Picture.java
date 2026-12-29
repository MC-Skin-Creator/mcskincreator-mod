/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

/**
 * An image in memory: straight-alpha ARGB, row by row.
 *
 * <p>Every export ends up as one of these. It is the mod's own rather than the game's
 * {@code NativeImage} so that a picture can be drawn on any thread, on any target, and
 * in a test with no game around it.
 */
public record Picture(int width, int height, int[] argb) {
    public Picture(int width, int height) {
        this(width, height, new int[width * height]);
    }

    public int at(int x, int y) {
        return this.argb[y * this.width + x];
    }

    /** Lays {@code argb} over the pixel; outside the picture, nothing. */
    public void over(int x, int y, int argb) {
        if (x >= 0 && y >= 0 && x < this.width && y < this.height) {
            int index = y * this.width + x;
            this.argb[index] = blend(this.argb[index], argb);
        }
    }

    /** Lays another picture over this one, its corner at {@code left, top}. */
    public void over(Picture drawn, int left, int top) {
        for (int y = 0; y < drawn.height; y++) {
            for (int x = 0; x < drawn.width; x++) {
                over(left + x, top + y, drawn.at(x, y));
            }
        }
    }

    /** {@code above} laid over {@code below}, both straight alpha. */
    public static int blend(int below, int above) {
        int aboveAlpha = above >>> 24;
        if (aboveAlpha == 0xFF || below >>> 24 == 0) {
            return above;
        }
        if (aboveAlpha == 0) {
            return below;
        }
        float cover = aboveAlpha / 255.0F;
        float kept = (below >>> 24) / 255.0F * (1 - cover);
        float alpha = cover + kept;
        int mixed = Math.round(alpha * 255) << 24;
        for (int shift = 16; shift >= 0; shift -= 8) {
            float channel = ((above >>> shift & 0xFF) * cover + (below >>> shift & 0xFF) * kept) / alpha;
            mixed |= Math.round(channel) << shift;
        }
        return mixed;
    }

    /** The same colour, its alpha multiplied by {@code cover}, 0 to 1. */
    public static int fade(int argb, double cover) {
        return (int) Math.round((argb >>> 24) * Math.max(0, Math.min(1, cover))) << 24
                | argb & 0xFFFFFF;
    }

    /** The pixels as the RGBA bytes a PNG or a texture is made from. */
    public byte[] rgba() {
        byte[] bytes = new byte[this.argb.length * 4];
        for (int index = 0; index < this.argb.length; index++) {
            int pixel = this.argb[index];
            bytes[index * 4] = (byte) (pixel >>> 16);
            bytes[index * 4 + 1] = (byte) (pixel >>> 8);
            bytes[index * 4 + 2] = (byte) pixel;
            bytes[index * 4 + 3] = (byte) (pixel >>> 24);
        }
        return bytes;
    }
}
