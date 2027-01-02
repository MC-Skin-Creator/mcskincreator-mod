/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.glow;

import java.util.Arrays;
import java.util.Base64;

/**
 * Which texels of a skin glow and how much, in one short string: what a {@link GlowSheet} is
 * without its colours, which are the skin's own.
 *
 * <p>In base64: one bit per texel, 512 bytes, row by row and lowest bit first; then the glow
 * of the texels that are set, in the same order. When they all glow alike, which is nearly
 * always, that is one byte. Otherwise that byte is 0 and four bits each follow, lower half
 * first. That is 684 characters most of the time and 3416 at the very most.
 *
 * <p>Nothing of the client is used here, so that a server can check a mask as well.
 */
public final class GlowMask {
    public static final int TEXELS = 64 * 64;
    private static final int BITS = TEXELS / 8;
    private static final int LEVELS = 15;

    private GlowMask() {
    }

    /** @param sheet a {@link GlowSheet}; null, or one where nothing glows, gives null */
    public static String encode(byte[] sheet) {
        if (sheet == null) {
            return null;
        }
        byte[] glow = new byte[TEXELS];
        int lit = 0;
        boolean alike = true;
        byte[] bits = new byte[BITS];
        for (int texel = 0; texel < TEXELS; texel++) {
            byte alpha = sheet[texel * 4 + 3];
            if (alpha != 0) {
                bits[texel >> 3] |= (byte) (1 << (texel & 7));
                glow[lit] = alpha;
                alike &= alpha == glow[0];
                lit++;
            }
        }
        if (lit == 0) {
            return null;
        }
        byte[] mask = Arrays.copyOf(bits, BITS + (alike ? 1 : 1 + (lit + 1) / 2));
        if (alike) {
            mask[BITS] = glow[0];
        } else {
            for (int index = 0; index < lit; index++) {
                // Never down to 0: the texel is said to glow.
                int level = Math.max(1, Math.round((glow[index] & 0xFF) * LEVELS / 255.0F));
                mask[BITS + 1 + index / 2] |= (byte) (level << (index % 2 * 4));
            }
        }
        return Base64.getEncoder().encodeToString(mask);
    }

    /** @return the glow of each texel, 0 to 255 as a byte, or null for anything but a mask */
    public static byte[] decode(String field) {
        if (field == null || field.length() > (BITS + 1 + TEXELS / 2 + 2) / 3 * 4) {
            return null;
        }
        byte[] mask;
        try {
            mask = Base64.getDecoder().decode(field);
        } catch (IllegalArgumentException notBase64) {
            return null;
        }
        if (mask.length <= BITS) {
            return null;
        }
        int lit = 0;
        for (int index = 0; index < BITS; index++) {
            lit += Integer.bitCount(mask[index] & 0xFF);
        }
        boolean alike = mask.length == BITS + 1;
        if (lit == 0 || alike == (mask[BITS] == 0) || !alike && mask.length != BITS + 1 + (lit + 1) / 2) {
            return null;
        }
        byte[] glow = new byte[TEXELS];
        int index = 0;
        for (int texel = 0; texel < TEXELS; texel++) {
            if ((mask[texel >> 3] >> (texel & 7) & 1) != 0) {
                int level = alike ? 0 : mask[BITS + 1 + index / 2] >> (index % 2 * 4) & LEVELS;
                glow[texel] = alike ? mask[BITS] : (byte) (level * 255 / LEVELS);
                index++;
            }
        }
        return glow;
    }

    /** The sheet to draw: the colours of {@code skin}, a 64x64 RGBA buffer, where it glows. */
    public static byte[] over(byte[] glow, byte[] skin) {
        byte[] sheet = new byte[TEXELS * 4];
        for (int texel = 0; texel < TEXELS; texel++) {
            if (glow[texel] != 0 && skin[texel * 4 + 3] != 0) {
                System.arraycopy(skin, texel * 4, sheet, texel * 4, 3);
                sheet[texel * 4 + 3] = glow[texel];
            }
        }
        return sheet;
    }
}
