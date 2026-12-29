/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/** The landscape as the scene gets it: at its exact size, and undistorted. */
class LandscapePixelsTest {
    private static final int BLUE = 0xFF2040C0;
    private static final int WHITE = 0xFFFFFFFF;

    /** A 1280x720 picture, blue with a white square of 240 in the middle. */
    private static byte[] picture() throws IOException {
        BufferedImage image = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 720; y++) {
            for (int x = 0; x < 1280; x++) {
                boolean inside = x >= 520 && x < 760 && y >= 240 && y < 480;
                image.setRGB(x, y, inside ? WHITE : BLUE);
            }
        }
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        ImageIO.write(image, "png", file);
        return file.toByteArray();
    }

    @Test
    void aSquareStaysASquareInTheMiddleOfEveryScene() throws IOException {
        byte[] picture = picture();
        int[][] scenes = {{1300, 1012}, {640, 360}, {320, 700}, {1500, 300}, {2560, 1990}, {97, 211}};
        for (int[] scene : scenes) {
            int width = scene[0];
            int height = scene[1];
            LandscapePixels pixels = LandscapePixels.read(new ByteArrayInputStream(picture), width, height);
            String name = width + "x" + height;
            assertEquals(width * height, pixels.argb().length, name);

            int across = 0;
            for (int x = 0; x < width; x++) {
                across += white(pixels.argb()[height / 2 * width + x]);
            }
            int down = 0;
            for (int y = 0; y < height; y++) {
                down += white(pixels.argb()[y * width + width / 2]);
            }
            double expected = Math.min(240 * Math.max(width / 1280.0, height / 720.0), height);
            assertEquals(expected, across, 2.5, name);
            assertEquals(expected, down, 2.5, name);
            assertEquals(WHITE, pixels.argb()[height / 2 * width + width / 2], name);
        }
    }

    private static int white(int argb) {
        return (argb >> 16 & 0xFF) > 0x8F ? 1 : 0;
    }

    /** The shares of the source pixels add up: a flat colour comes out as it went in. */
    @Test
    void resamplingKeepsAColour() throws IOException {
        for (int[] scene : new int[][] {{1300, 1012}, {111, 63}}) {
            LandscapePixels pixels = LandscapePixels.read(
                    new ByteArrayInputStream(picture()), scene[0], scene[1]);
            assertEquals(BLUE, pixels.argb()[0]);
            assertEquals(BLUE, pixels.argb()[pixels.argb().length - 1]);
        }
    }

    @Test
    void somethingElseThanAPictureIsRefused() {
        IOException refusal = assertThrows(IOException.class, () -> LandscapePixels.read(
                new ByteArrayInputStream(new byte[] {1, 2, 3}), 10, 10));
        assertTrue(refusal.getMessage().contains("picture"));
    }
}
