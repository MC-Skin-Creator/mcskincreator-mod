/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.looks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ReceivedLooksTest {
    @Test
    void aSkinCannotHideTheBody() {
        byte[] solid = ReceivedLooks.opaque(new byte[64 * 64 * 4]);
        assertEquals(-1, alpha(solid, 8, 8), "the face");
        assertEquals(-1, alpha(solid, 20, 20), "the torso");
        assertEquals(-1, alpha(solid, 36, 52), "the left arm");
        assertEquals(-1, alpha(solid, 20, 52), "the left leg");
        assertEquals(0, alpha(solid, 40, 8), "the hat stays as it was");
        assertEquals(0, alpha(solid, 20, 36), "and the jacket");
        assertEquals(0, alpha(solid, 4, 52), "and the left trouser");
        assertEquals(0, alpha(solid, 52, 52), "and the left sleeve");
    }

    private static byte alpha(byte[] rgba, int x, int y) {
        return rgba[(y * 64 + x) * 4 + 3];
    }
}
