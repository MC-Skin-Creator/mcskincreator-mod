/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Random;
import java.util.zip.Deflater;

import org.junit.jupiter.api.Test;

class SkinImageTest {
    private static byte[] noise(int seed) {
        byte[] pixels = new byte[SkinImage.BYTES];
        new Random(seed).nextBytes(pixels);
        return pixels;
    }

    private static String packed(byte[] content) {
        Deflater deflater = new Deflater();
        deflater.setInput(content);
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        while (!deflater.finished()) {
            out.write(buffer, 0, deflater.deflate(buffer));
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
    }

    @Test
    void aSkinComesBackWhole() {
        byte[] pixels = noise(1);
        SkinImage image = SkinImage.of(pixels);
        assertArrayEquals(pixels, SkinImage.unpack(image.packed()));
        assertTrue(SkinImage.isName(image.name()));
        assertEquals(image, SkinImage.of(pixels));
    }

    @Test
    void theHeaviestSkinFitsInAQuestionAndInAnAnswer() {
        // What cannot be compressed at all, against the 32500 characters the game allows.
        String packed = SkinImage.of(noise(2)).packed();
        assertTrue(packed.length() <= SkinImage.MOST_CHARS);
        assertTrue(("mcskincreator look put " + packed).length() < 32_500);
    }

    @Test
    void anythingButOneWholeSkinIsRefused() {
        assertNull(SkinImage.unpack(packed(new byte[SkinImage.BYTES - 1])));
        assertNull(SkinImage.unpack(packed(new byte[SkinImage.BYTES + 1])));
        assertNull(SkinImage.unpack(packed(new byte[50_000_000])), "a bomb inflates no further than a skin");
        String whole = packed(new byte[SkinImage.BYTES]);
        assertNull(SkinImage.unpack(whole.substring(0, whole.length() - 8)), "cut short");
        assertNull(SkinImage.unpack("not base64!"));
        assertNull(SkinImage.unpack(""));
        assertNull(SkinImage.unpack("A".repeat(SkinImage.MOST_CHARS + 1)));
        assertThrows(IllegalArgumentException.class, () -> SkinImage.of(new byte[12]));
    }

    @Test
    void aLookIsOneWord() {
        WornLook look = new WornLook(SkinImage.of(noise(3)).name(), true);
        assertEquals(look, WornLook.parse(look.word()).orElseThrow());
        assertFalse(WornLook.parse("usual").isPresent());
        assertFalse(WornLook.parse("").isPresent());
        assertFalse(WornLook.parse("sabc").isPresent());
    }
}
