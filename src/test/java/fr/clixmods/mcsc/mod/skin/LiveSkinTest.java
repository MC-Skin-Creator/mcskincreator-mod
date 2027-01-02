/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class LiveSkinTest {
    private static LiveSkin.Painter adding(int value, int times) {
        return new LiveSkin.Painter() {
            @Override
            public long frame(long millis) {
                return millis;
            }

            @Override
            public void paint(byte[] rgba, long millis) {
                for (int index = 0; index < rgba.length; index++) {
                    rgba[index] = (byte) (rgba[index] * times + value);
                }
            }
        };
    }

    @Test
    void thePaintersFollowOneAnotherAndTheSkinAtRestStaysAsItWas() {
        byte[] rest = {1, 2, 3, 4};
        byte[] picture = LiveSkin.picture(rest, List.of(adding(1, 1), adding(0, 10)), 0);
        assertArrayEquals(new byte[] {20, 30, 40, 50}, picture);
        assertArrayEquals(new byte[] {1, 2, 3, 4}, rest);
    }
}
