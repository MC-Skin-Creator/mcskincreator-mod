/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Where a point of the screen looks to, in the game's own angles. */
class ViewRayTest {
    private static final double SQUARE = 1;

    @Test
    void theMiddleOfTheScreenLooksAhead() {
        assertArrayEquals(new double[] {0, 0, 1}, ViewRay.towards(0, 0, 70, SQUARE, 0.5, 0.5), 1e-9);
        assertArrayEquals(new double[] {-1, 0, 0}, ViewRay.towards(90, 0, 70, SQUARE, 0.5, 0.5), 1e-9);
        assertArrayEquals(new double[] {0, -1, 0}, ViewRay.towards(30, 90, 70, SQUARE, 0.5, 0.5), 1e-9);
    }

    @Test
    void theEdgesAreHalfTheFieldOfViewAway() {
        // Facing south, the right of the screen is the west.
        double[] right = ViewRay.towards(0, 0, 90, SQUARE, 1, 0.5);
        assertArrayEquals(new double[] {-Math.sqrt(0.5), 0, Math.sqrt(0.5)}, right, 1e-9);
        double[] top = ViewRay.towards(0, 0, 90, SQUARE, 0.5, 0);
        assertArrayEquals(new double[] {0, Math.sqrt(0.5), Math.sqrt(0.5)}, top, 1e-9);
        // A wide window sees further sideways and no further up.
        assertTrue(ViewRay.towards(0, 0, 90, 2, 1, 0.5)[0] < right[0]);
        assertEquals(top[1], ViewRay.towards(0, 0, 90, 2, 0.5, 0)[1], 1e-9);
    }

    @Test
    void aPlaceIsFoundBackOnTheScreen() {
        double[] ray = ViewRay.towards(137, 22, 55, 1.78, 0.2, 0.9);
        double[] away = {ray[0] * 7, ray[1] * 7, ray[2] * 7};
        assertArrayEquals(new double[] {0.2, 0.9}, ViewRay.across(137, 22, 55, 1.78, away), 1e-6);
        assertNull(ViewRay.across(137 + 180, -22, 55, 1.78, away));
    }
}
