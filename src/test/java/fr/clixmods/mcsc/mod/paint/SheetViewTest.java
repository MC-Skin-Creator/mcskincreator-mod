/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.paint;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How close the texture is looked at, and where. */
class SheetViewTest {
    private static SheetView view() {
        SheetView view = new SheetView(6);
        view.frame(100, 50, 300, 400);
        return view;
    }

    @Test
    void atRestTheWholeTextureIsCentredInItsFrame() {
        SheetView view = view();

        assertEquals(4, view.texel());
        assertEquals(100 + (300 - 256) / 2, view.originX());
        assertEquals(50 + (400 - 256) / 2, view.originY());
        assertArrayEquals(new int[] {0, 0}, view.texelAt(view.originX(), view.originY()));
        assertArrayEquals(new int[] {63, 63}, view.texelAt(view.originX() + 255.9, view.originY() + 255.9));
        assertNull(view.texelAt(view.originX() - 0.1, view.originY()));
        assertNull(view.texelAt(view.originX() + 256, view.originY()));
    }

    @Test
    void theWheelKeepsTheTexelUnderThePointer() {
        // A frame the texture fills: in a larger one it stays centred until it does.
        SheetView view = new SheetView(6);
        view.frame(100, 50, 64 * 4 + 12, 64 * 4 + 12);
        double x = view.originX() + 40 * 4 + 2;
        double y = view.originY() + 20 * 4 + 2;
        int texel = view.texel();
        while (!view.isClosest()) {
            view.wheel(1, x, y);
            assertTrue(view.texel() > texel, "every notch is seen");
            texel = view.texel();
            assertArrayEquals(new int[] {40, 20}, view.texelAt(x, y));
        }
        assertEquals(1600, view.percent());
    }

    @Test
    void zoomingOutEndsOnTheWholeTexture() {
        SheetView view = view();
        view.wheel(1, 110, 60);
        view.wheel(1, 110, 60);
        for (int notch = 0; notch < 10; notch++) {
            view.wheel(-1, 390, 440);
        }
        assertTrue(view.isFitted());
        assertEquals(view().originX(), view.originX());
        assertEquals(view().originY(), view.originY());
    }

    @Test
    void theTextureCannotBeLostOffTheFrame() {
        SheetView view = view();
        view.step(true);
        view.step(true);
        view.step(true);
        view.pan(10_000, 10_000);
        assertEquals(100 + 6, view.originX());
        assertEquals(50 + 6, view.originY());
        view.pan(-10_000, -10_000);
        assertEquals(100 + 300 - 6, view.originX() + 64 * view.texel());

        view.fit();
        assertEquals(100, view.percent());
        assertEquals(view().originX(), view.originX());
    }

    @Test
    void aFrameWithNoRoomIsNoTrouble() {
        SheetView view = new SheetView(6);
        view.frame(0, 0, 0, 0);
        view.wheel(1, 0, 0);
        view.step(true);
        assertNull(view.texelAt(0, 0));
        assertEquals(1, view.texel());
    }
}
