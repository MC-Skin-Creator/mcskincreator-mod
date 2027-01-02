/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A landscape fills the scene without being stretched, whatever the window. */
class CoverCropTest {
    private static final int WIDTH = 1280;
    private static final int HEIGHT = 720;

    @Test
    void theWholePictureFillsABoxOfItsOwnProportions() {
        assertEquals(new CoverCrop(0, 0, WIDTH, HEIGHT), CoverCrop.of(WIDTH, HEIGHT, 640, 360));
    }

    @Test
    void aTallBoxLosesTheSidesAndAWideOneTheTopAndBottom() {
        assertEquals(new CoverCrop(280, 0, 720, 720), CoverCrop.of(WIDTH, HEIGHT, 500, 500));
        assertEquals(new CoverCrop(0, 200, 1280, 320), CoverCrop.of(WIDTH, HEIGHT, 800, 200));
    }

    /** Both directions are scaled alike, to the source pixel the rounding may cost. */
    @Test
    void nothingIsStretchedAtAnySize() {
        for (int width = 1; width <= 2600; width += 13) {
            for (int height = 1; height <= 2100; height += 17) {
                CoverCrop crop = CoverCrop.of(WIDTH, HEIGHT, width, height);
                String box = width + "x" + height + " " + crop;
                assertTrue(crop.x() >= 0 && crop.y() >= 0 && crop.width() >= 1 && crop.height() >= 1
                        && crop.x() + crop.width() <= WIDTH && crop.y() + crop.height() <= HEIGHT, box);
                assertTrue(crop.width() == WIDTH || crop.height() == HEIGHT, box);
                double scale = Math.max((double) width / WIDTH, (double) height / HEIGHT);
                assertEquals(width / scale, crop.width(), 1.0, box);
                assertEquals(height / scale, crop.height(), 1.0, box);
                assertTrue(Math.abs(WIDTH - crop.width() - 2 * crop.x()) <= 1
                        && Math.abs(HEIGHT - crop.height() - 2 * crop.y()) <= 1, "off centre: " + box);
            }
        }
    }

    @Test
    void anEmptyBoxHasNoCrop() {
        assertThrows(IllegalArgumentException.class, () -> CoverCrop.of(WIDTH, HEIGHT, 0, 100));
    }
}
