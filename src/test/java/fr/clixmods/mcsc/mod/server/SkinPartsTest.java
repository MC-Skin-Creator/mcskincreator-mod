/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import org.junit.jupiter.api.Test;

class SkinPartsTest {
    /** The sizes Mojang's have: a few hundred bytes of JSON, and a 4096-bit signature. */
    private static final SkinParts.Signed SIGNED = new SkinParts.Signed(base64(431), base64(512));

    private static String base64(int length) {
        byte[] bytes = new byte[length];
        new Random(length).nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private static Optional<SkinParts.Signed> send(SkinParts parts, List<String> texts) {
        Optional<SkinParts.Signed> whole = Optional.empty();
        for (int index = 0; index < texts.size(); index++) {
            assertTrue(whole.isEmpty());
            whole = parts.add(index, texts.size(), texts.get(index));
        }
        return whole;
    }

    @Test
    void aPropertyComesBackCharacterForCharacter() {
        assertEquals(Optional.of(SIGNED), send(new SkinParts(), SkinParts.split(SIGNED)));
    }

    @Test
    void everyPartFitsInACommandAsOneWord() {
        List<String> parts = SkinParts.split(SIGNED);
        for (int index = 0; index < parts.size(); index++) {
            String command = SkinRequest.keepCommand(index, parts.size(), parts.get(index));
            assertTrue(command.length() <= 256, command);
            assertTrue(command.matches("mcskincreator keep \\d+ \\d+ [0-9A-Za-z_.-]+"), command);
        }
    }

    @Test
    void aSkinCanFollowAnother() {
        SkinParts parts = new SkinParts();
        send(parts, SkinParts.split(SIGNED));
        SkinParts.Signed other = new SkinParts.Signed(base64(300), base64(512));
        assertEquals(Optional.of(other), send(parts, SkinParts.split(other)));
    }

    @Test
    void aMissingPartStartsOver() {
        List<String> texts = SkinParts.split(SIGNED);
        SkinParts parts = new SkinParts();
        parts.add(0, texts.size(), texts.get(0));
        for (int index = 2; index < texts.size(); index++) {
            assertTrue(parts.add(index, texts.size(), texts.get(index)).isEmpty());
        }
        assertEquals(Optional.of(SIGNED), send(parts, texts));
    }

    @Test
    void nonsenseIsNothing() {
        SkinParts parts = new SkinParts();
        assertTrue(parts.add(0, 1, "no-dot").isEmpty());
        assertTrue(parts.add(0, 1, "a.b.c").isEmpty());
        assertTrue(parts.add(0, 0, "a.b").isEmpty());
        assertTrue(parts.add(-1, 1, "a.b").isEmpty());
        assertTrue(parts.add(0, 1, "x".repeat(SkinParts.PART + 1)).isEmpty());
        for (int index = 0; index <= SkinParts.MOST; index++) {
            assertTrue(parts.add(index, SkinParts.MOST + 1, "x").isEmpty());
        }
    }

    @Test
    void whatWouldNotComeBackTheSameIsNotSent() {
        assertThrows(IllegalArgumentException.class, () -> SkinParts.split(new SkinParts.Signed("YQ", "YQ==")));
        assertThrows(IllegalArgumentException.class,
                () -> SkinParts.split(new SkinParts.Signed(base64(5000), base64(512))));
    }
}
