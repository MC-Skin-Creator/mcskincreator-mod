/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.glow;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Base64;

import org.junit.jupiter.api.Test;

/** The glow as it travels: small, bounded, and refused when it is anything else. */
class GlowMaskTest {
    /** A red sheet whose first texels glow as given. */
    private static byte[] sheet(int... glow) {
        byte[] sheet = new byte[GlowMask.TEXELS * 4];
        for (int texel = 0; texel < glow.length; texel++) {
            sheet[texel * 4] = (byte) 200;
            sheet[texel * 4 + 3] = (byte) glow[texel];
        }
        return sheet;
    }

    @Test
    void one_intensity_comes_back_exactly() {
        String mask = GlowMask.encode(sheet(0, 204, 0, 204));

        assertEquals(684, mask.length());
        byte[] glow = GlowMask.decode(mask);
        assertArrayEquals(new byte[] {0, (byte) 204, 0, (byte) 204, 0}, Arrays.copyOf(glow, 5));
    }

    @Test
    void several_intensities_come_back_within_a_step() {
        int[] asked = {255, 1, 0, 128, 90};
        byte[] glow = GlowMask.decode(GlowMask.encode(sheet(asked)));

        for (int texel = 0; texel < asked.length; texel++) {
            assertTrue(Math.abs((glow[texel] & 0xFF) - asked[texel]) <= 17, "texel " + texel);
            assertEquals(asked[texel] == 0, glow[texel] == 0);
        }
        // Two of them, which fit in the one byte of a single intensity.
        glow = GlowMask.decode(GlowMask.encode(sheet(255, 51)));
        assertArrayEquals(new byte[] {(byte) 255, 51, 0}, Arrays.copyOf(glow, 3));
    }

    @Test
    void a_whole_skin_stays_small() {
        int[] glow = new int[GlowMask.TEXELS];
        for (int texel = 0; texel < glow.length; texel++) {
            glow[texel] = 1 + texel % 255;
        }
        String mask = GlowMask.encode(sheet(glow));

        assertEquals(3416, mask.length());
        assertEquals(GlowMask.TEXELS, GlowMask.decode(mask).length);
    }

    @Test
    void no_glow_is_no_mask() {
        assertNull(GlowMask.encode(null));
        assertNull(GlowMask.encode(sheet()));
    }

    @Test
    void anything_else_is_refused() {
        byte[] bits = new byte[513];
        bits[0] = 1;
        assertNull(GlowMask.decode(null));
        assertNull(GlowMask.decode(""));
        assertNull(GlowMask.decode("not base64!"));
        assertNull(GlowMask.decode(Base64.getEncoder().encodeToString(new byte[513])), "nothing lit");
        assertNull(GlowMask.decode(Base64.getEncoder().encodeToString(Arrays.copyOf(bits, 40))), "cut short");
        assertNull(GlowMask.decode(Base64.getEncoder().encodeToString(bits)), "lit at nothing");
        assertNull(GlowMask.decode(Base64.getEncoder().encodeToString(Arrays.copyOf(bits, 600))), "too long");
        assertNull(GlowMask.decode("A".repeat(20000)));
    }

    @Test
    void the_colours_are_the_skins() {
        byte[] skin = sheet(255, 255);
        byte[] glow = new byte[GlowMask.TEXELS];
        glow[1] = 100;
        glow[2] = 100;
        byte[] sheet = GlowMask.over(glow, skin);

        assertArrayEquals(new byte[] {0, 0, 0, 0, (byte) 200, 0, 0, 100, 0, 0, 0, 0},
                Arrays.copyOf(sheet, 12), "only where there is skin to glow");
    }
}
