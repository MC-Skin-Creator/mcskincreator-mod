/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.motion;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.engine.Composition;
import org.junit.jupiter.api.Test;

/**
 * The effects against the site's own pictures, byte for byte.
 *
 * <p>{@code site-motion.json} is the site's {@code src/testing/motion-vectors.json}, which its
 * {@code motion.spec.ts} writes: the fingerprint of every effect at several moments, speeds and
 * strengths, over a layer both sides build from the same formula.
 */
class MotionPaintTest {
    private static JsonObject site() throws IOException {
        try (Reader reader = new InputStreamReader(
                MotionPaintTest.class.getResourceAsStream("/site-motion.json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static int[] sample() {
        int[] sheet = new int[Composition.BYTES];
        for (int texel = 0; texel < sheet.length / 4; texel++) {
            sheet[texel * 4] = texel * 37 & 255;
            sheet[texel * 4 + 1] = texel * 91 + 17 & 255;
            sheet[texel * 4 + 2] = texel * 53 + 101 & 255;
            sheet[texel * 4 + 3] = texel % 11 == 0 ? 0 : texel % 7 == 0 ? 128 : 255;
        }
        return sheet;
    }

    private static int[] plain(int red, int green, int blue) {
        int[] sheet = new int[Composition.BYTES];
        for (int at = 0; at < sheet.length; at += 4) {
            sheet[at] = red;
            sheet[at + 1] = green;
            sheet[at + 2] = blue;
            sheet[at + 3] = 255;
        }
        return sheet;
    }

    private static String sha256(int[] sheet) throws NoSuchAlgorithmException {
        byte[] bytes = new byte[sheet.length];
        for (int index = 0; index < sheet.length; index++) {
            bytes[index] = (byte) sheet[index];
        }
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static Motion motion(String id, double speed, double strength) {
        JsonObject motion = new JsonObject();
        motion.addProperty("effect", id);
        motion.addProperty("speed", speed);
        motion.addProperty("strength", strength);
        JsonObject layer = new JsonObject();
        layer.add(Motion.FIELD, motion);
        return Motion.read(layer);
    }

    @Test
    void everyEffectOfTheSiteIsKnownWithItsCycle() throws IOException {
        JsonObject cycles = site().getAsJsonObject("cycle");
        assertEquals(Motion.Effect.values().length, cycles.size());
        cycles.entrySet().forEach(effect -> assertEquals(effect.getValue().getAsInt(),
                Motion.Effect.byId(effect.getKey()).cycle(), effect.getKey()));
    }

    @Test
    void theEffectsDrawTheSitesOwnBytes() throws Exception {
        int[] source = sample();
        int[] out = new int[Composition.BYTES];
        for (JsonElement element : site().getAsJsonArray("cases")) {
            JsonObject expected = element.getAsJsonObject();
            Motion motion = motion(expected.get("effect").getAsString(),
                    expected.get("speed").getAsDouble(), expected.get("strength").getAsDouble());
            MotionPaint.paint(source, motion, motion.phase(expected.get("frame").getAsLong()),
                    expected.get("slim").getAsBoolean(), out);
            assertEquals(expected.get("sha256").getAsString(), sha256(out), expected.toString());
        }
        assertArrayEquals(sample(), source);
    }

    /** The same stack as the site's, opacity and order included. */
    private static MovingSheet stack() {
        return MovingSheet.of(List.of(
                new MovingSheet.Part(plain(198, 148, 112), 1, null),
                new MovingSheet.Part(sample(), 0.6, motion("flames", 1.5, 0.7)),
                new MovingSheet.Part(sample(), 1, motion("stars", 0.5, 0.35))), false);
    }

    @Test
    void aWholeStackDrawsTheSitesOwnBytes() throws Exception {
        for (JsonElement element : site().getAsJsonArray("stack")) {
            JsonObject expected = element.getAsJsonObject();
            assertEquals(expected.get("sha256").getAsString(),
                    sha256(stack().at(expected.get("frame").getAsLong())), expected.toString());
        }
    }

    @Test
    void aStackComesBackFromItsFileAsItWas() {
        MovingSheet read = MovingSheet.read(JsonParser.parseString(stack().json().toString()).getAsJsonObject());
        assertArrayEquals(stack().at(13), read.at(13));
        assertArrayEquals(stack().rest(), read.rest());
        assertFalse(Arrays.equals(stack().at(13), stack().at(14)));
    }

    @Test
    void theSkinAtRestKnowsNothingOfTheEffects() {
        int[] still = Composition.composite(List.of(
                new Composition.ComposedLayer(true, 1, plain(198, 148, 112)),
                new Composition.ComposedLayer(true, 0.6, sample()),
                new Composition.ComposedLayer(true, 1, sample())));
        byte[] rest = stack().rest();
        for (int index = 0; index < still.length; index++) {
            assertEquals((byte) still[index], rest[index]);
        }
    }

    @Test
    void aStackWithoutAnyEffectDoesNotMove() {
        assertNull(MovingSheet.of(List.of(new MovingSheet.Part(sample(), 1, null)), false));
        assertEquals(List.of(), MovingSheet.painters(null));
    }

    @Test
    void anEffectThisVersionDoesNotKnowIsCarriedAlong() {
        JsonObject layer = JsonParser.parseString("{\"motion\":{\"effect\":\"lava\"},\"other\":1}").getAsJsonObject();
        assertNull(Motion.read(layer));
        assertNotNull(layer.get(Motion.FIELD));
        JsonObject changed = Motion.put(layer, Motion.of(Motion.Effect.SHINE));
        assertEquals(new Motion(Motion.Effect.SHINE, 1, 0.8), Motion.read(changed));
        assertEquals(1, changed.get("other").getAsInt());
        assertNull(Motion.read(layer), "the fields handed in are never written into");
        assertFalse(Motion.put(changed, null).has(Motion.FIELD));
    }

    /** What another player draws from the flat skin is what this one draws from the layers. */
    @Test
    void theEffectsComeOutTheSameOnTheFlatSkin() {
        int[] shirt = new int[Composition.BYTES];
        int[] hat = new int[Composition.BYTES];
        for (int texel = 0; texel < shirt.length / 4; texel++) {
            shirt[texel * 4] = 40;
            shirt[texel * 4 + 1] = texel & 255;
            shirt[texel * 4 + 3] = texel % 3 == 0 ? 255 : 0;
            hat[texel * 4 + 2] = 200;
            hat[texel * 4 + 3] = texel % 5 == 0 ? 255 : 0;
        }
        MovingSheet sheet = MovingSheet.of(List.of(
                new MovingSheet.Part(plain(198, 148, 112), 1, null),
                new MovingSheet.Part(shirt, 1, motion("rainbow", 1, 1)),
                new MovingSheet.Part(hat, 1, motion("shine", 2, 0.5))), true);
        String sent = sheet.flat().toString();
        assertTrue(sent.length() < 1700, "two effects take " + sent.length() + " characters");

        long millis = 1_798_880_000_123L;
        byte[] here = new byte[Composition.BYTES];
        sheet.paint(here, millis);
        byte[] there = sheet.rest();
        FlatMotion.read(JsonParser.parseString(sent), true).paint(there, millis);
        assertArrayEquals(here, there);
    }

    @Test
    void whatAnotherGameSendsIsNotBelieved() {
        for (String sent : List.of("null", "{}", "[]", "[1]", "[{\"effect\":\"stars\"}]",
                "[{\"effect\":\"stars\",\"texels\":\"!\"}]", "[{\"effect\":\"stars\",\"texels\":\"AAAA\"}]",
                "[{\"effect\":\"lava\",\"texels\":\"" + "A".repeat(683) + "=\"}]")) {
            assertNull(FlatMotion.read(JsonParser.parseString(sent), false), sent);
        }
    }

    @Test
    void settingsOutOfBoundsComeBackInside() {
        assertEquals(new Motion(Motion.Effect.PULSE, 3, 0), motion("pulse", 99, -4));
    }
}
