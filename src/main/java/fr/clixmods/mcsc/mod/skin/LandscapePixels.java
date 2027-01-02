/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

import fr.clixmods.mcsc.mod.scene.CoverCrop;

/**
 * A landscape decoded, cropped to the scene and resampled to its exact size.
 *
 * <p>The game's own image reader takes PNG alone, and nine landscapes in PNG weigh four
 * times what they do in JPEG, so Java's reader does it. The resampling is here too
 * because the game draws an interface texture without smoothing: a picture stretched by
 * 1.4 on the graphics card comes out with some of its pixels twice as wide as others.
 *
 * <p>Pure computation, for a worker thread: nothing here touches the game, nor the part
 * of AWT that opens a display.
 *
 * @param argb {@code width * height} opaque pixels, row by row
 */
public record LandscapePixels(int width, int height, int[] argb) {
    /**
     * Reads a picture and makes it {@code width} by {@code height}, undistorted: what
     * does not fit the proportions is cut off evenly on both sides.
     */
    public static LandscapePixels read(InputStream stream, int width, int height) throws IOException {
        // The memory stream, because the default one goes through a temporary file.
        BufferedImage picture = ImageIO.read(new MemoryCacheImageInputStream(stream));
        if (picture == null) {
            throw new IOException("not a picture Java can read");
        }
        CoverCrop crop = CoverCrop.of(picture.getWidth(), picture.getHeight(), width, height);
        int[] source = picture.getRGB(crop.x(), crop.y(), crop.width(), crop.height(),
                null, 0, crop.width());
        return new LandscapePixels(width, height,
                resample(source, crop.width(), crop.height(), width, height));
    }

    /** The same pixels at another size, smoothly. */
    public LandscapePixels resized(int width, int height) {
        return new LandscapePixels(width, height,
                resample(this.argb, this.width, this.height, width, height));
    }

    /** One direction at a time, which is the same result for far fewer reads. */
    private static int[] resample(int[] source, int sourceWidth, int sourceHeight, int width, int height) {
        float[] rows = new float[width * sourceHeight * 3];
        Weights across = Weights.of(sourceWidth, width);
        for (int y = 0; y < sourceHeight; y++) {
            for (int x = 0; x < width; x++) {
                float red = 0;
                float green = 0;
                float blue = 0;
                for (int tap = 0; tap < across.taps; tap++) {
                    int pixel = source[y * sourceWidth + across.index[x * across.taps + tap]];
                    float weight = across.weight[x * across.taps + tap];
                    red += weight * (pixel >> 16 & 0xFF);
                    green += weight * (pixel >> 8 & 0xFF);
                    blue += weight * (pixel & 0xFF);
                }
                int at = (y * width + x) * 3;
                rows[at] = red;
                rows[at + 1] = green;
                rows[at + 2] = blue;
            }
        }

        int[] result = new int[width * height];
        Weights down = Weights.of(sourceHeight, height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float red = 0;
                float green = 0;
                float blue = 0;
                for (int tap = 0; tap < down.taps; tap++) {
                    int at = (down.index[y * down.taps + tap] * width + x) * 3;
                    float weight = down.weight[y * down.taps + tap];
                    red += weight * rows[at];
                    green += weight * rows[at + 1];
                    blue += weight * rows[at + 2];
                }
                result[y * width + x] = 0xFF000000 | Math.round(red) << 16
                        | Math.round(green) << 8 | Math.round(blue);
            }
        }
        return result;
    }

    /**
     * For each target pixel, which source pixels it is made of and in what shares: the
     * two nearest when enlarging, as many as it covers when shrinking.
     */
    private record Weights(int taps, int[] index, float[] weight) {
        static Weights of(int source, int target) {
            double step = (double) source / target;
            double reach = Math.max(1.0, step);
            int taps = (int) Math.ceil(reach * 2) + 1;
            int[] index = new int[target * taps];
            float[] weight = new float[target * taps];
            for (int position = 0; position < target; position++) {
                double centre = (position + 0.5) * step - 0.5;
                int first = (int) Math.ceil(centre - reach);
                double total = 0;
                for (int tap = 0; tap < taps; tap++) {
                    total += share(first + tap, centre, reach);
                }
                for (int tap = 0; tap < taps; tap++) {
                    index[position * taps + tap] = Math.max(0, Math.min(source - 1, first + tap));
                    weight[position * taps + tap] = (float) (share(first + tap, centre, reach) / total);
                }
            }
            return new Weights(taps, index, weight);
        }

        private static double share(int pixel, double centre, double reach) {
            return Math.max(0, 1 - Math.abs(pixel - centre) / reach);
        }
    }
}
