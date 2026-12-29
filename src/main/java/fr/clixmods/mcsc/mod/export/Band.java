/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

/**
 * A picture drawn larger than it is and scaled down, a strip at a time: that is how the
 * exports get smooth edges, since a cuboid's edge on the pixel grid is a staircase.
 *
 * <p>A strip at a time because the large version need not exist: a 2048 pixel render
 * with nine samples a pixel would be a quarter of a gigabyte of heap, taken from the game.
 */
final class Band {
    /** Draws the part of a picture that falls in {@code band}, in sample coordinates. */
    interface Painter {
        void paint(Band band);
    }

    private static final int ROWS = 32;

    final int width;
    final int top;
    final int height;
    final int[] argb;
    /** One over the distance to the eye of what each sample shows: larger is nearer. */
    final float[] near;

    private Band(int width, int top, int height) {
        this.width = width;
        this.top = top;
        this.height = height;
        this.argb = new int[width * height];
        this.near = new float[width * height];
    }

    /** @param samples how many samples a pixel is wide, and tall */
    static Picture draw(int width, int height, int samples, Painter painter) {
        Picture picture = new Picture(width, height);
        for (int row = 0; row < height; row += ROWS) {
            int rows = Math.min(ROWS, height - row);
            Band band = new Band(width * samples, row * samples, rows * samples);
            painter.paint(band);
            band.shrink(picture, row, rows, samples);
        }
        return picture;
    }

    private void shrink(Picture picture, int row, int rows, int samples) {
        int count = samples * samples;
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < picture.width(); x++) {
                int alpha = 0;
                int red = 0;
                int green = 0;
                int blue = 0;
                for (int j = 0; j < samples; j++) {
                    int index = (y * samples + j) * this.width + x * samples;
                    for (int i = 0; i < samples; i++, index++) {
                        int sample = this.argb[index];
                        int cover = sample >>> 24;
                        alpha += cover;
                        red += (sample >>> 16 & 0xFF) * cover;
                        green += (sample >>> 8 & 0xFF) * cover;
                        blue += (sample & 0xFF) * cover;
                    }
                }
                if (alpha > 0) {
                    picture.argb()[(row + y) * picture.width() + x] =
                            (alpha + count / 2) / count << 24
                            | (red + alpha / 2) / alpha << 16
                            | (green + alpha / 2) / alpha << 8
                            | (blue + alpha / 2) / alpha;
                }
            }
        }
    }
}
