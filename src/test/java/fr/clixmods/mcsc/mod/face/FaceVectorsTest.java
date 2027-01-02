/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.face;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.function.IntPredicate;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The mod's animated face against the site's, on six hundred little faces both of them draw
 * from the same formula.
 *
 * <p>{@code site-face.json} is the site's {@code face.vectors.json}, and {@link #fingerprint}
 * its {@code testing/face-vectors.ts}. When the site changes the calculation, the file is
 * copied again and the Java follows.
 */
class FaceVectorsTest {
    private static final int[] PALETTE = {0xffffff, 0x240303, 0x159f25, 0xf2f2f2, 0x4a413e,
            0xf75200, 0x1f1f1f, 0xa4deff, 0xc68e6a, 0x8a5735};
    private static final int SKIN = 8;
    private static final int HAIR = 4;
    private static final int[][] STATES = {{0, 0, 0, 0}, {-1, 0, 0, 0}, {1, 0, 0, 1}, {0, -1, 0, 2},
            {0, 1, 0, 0}, {0, 0, 1, 1}, {-1, 0, 1, 2}, {0, 0, 2, 1}, {1, 0, 2, 0}};
    private static final int SEED = 0x811c9dc5;

    private static JsonObject site() throws IOException {
        try (Reader reader = new InputStreamReader(
                FaceVectorsTest.class.getResourceAsStream("/site-face.json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    @DisplayName("reads and draws every face as the site does")
    void faces() throws IOException {
        List<Integer> wrong = new ArrayList<>();
        List<Long> expected = site().getAsJsonArray("cases").asList().stream().map(v -> v.getAsLong()).toList();
        for (int face = 0; face < expected.size(); face++) {
            if (fingerprint(face) != expected.get(face)) {
                wrong.add(face);
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    @DisplayName("glances, blinks and speaks at the site's instants")
    void clock() throws IOException {
        JsonObject clock = site().getAsJsonObject("clock");
        for (FaceAnim.Pace pace : FaceAnim.Pace.values()) {
            int print = SEED;
            for (int ms = 0; ms < 600000; ms += 37) {
                FaceClock.State eyes = FaceClock.eyes(ms, pace);
                for (int value : new int[] {eyes.dx() + 1, eyes.dy() + 1, eyes.lid(),
                        FaceClock.mouth(ms, pace, FaceAnim.Move.TALK), FaceClock.mouth(ms, pace, FaceAnim.Move.SMILE)}) {
                    print = step(print, value);
                }
            }
            assertEquals(clock.get(pace.name().toLowerCase(Locale.ROOT)).getAsLong(), print & 0xFFFFFFFFL, pace.name());
        }
    }

    @Test
    @DisplayName("a face at rest is the layer itself")
    void rest() {
        int[] rgba = new int[16384];
        put(rgba, 777, 0);
        put(rgba, 778, 1);
        FaceReader.Eyes eyes = FaceReader.eyes(rgba, null, FaceAnim.Eyes.DEFAULT);
        assertArrayEquals(new int[] {778}, eyes.pupil());
        assertSame(rgba, FaceArtist.eyes(rgba, rgba, eyes, 2, true, FaceClock.State.REST));
    }

    private static int step(int hash, int value) {
        return (hash ^ value) * 0x01000193;
    }

    private static void put(int[] rgba, int texel, int color) {
        rgba[texel * 4] = PALETTE[color] >> 16;
        rgba[texel * 4 + 1] = PALETTE[color] >> 8 & 255;
        rgba[texel * 4 + 2] = PALETTE[color] & 255;
        rgba[texel * 4 + 3] = 255;
    }

    private static int drawn(int face, int salt, int bound) {
        return (int) (FaceClock.draw(face * 4096 + salt, 7) % bound);
    }

    private static long fingerprint(int face) {
        int[] rgba = new int[16384];
        int[] below = new int[16384];
        int[] kinds = new int[4096];
        int role = face % 3;
        int over = drawn(face, 5, 5) == 0 && role != 2 ? 32 : 0;
        boolean keyed = drawn(face, 6, 3) == 0;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int texel = (y + 8) * 64 + x + 8;
                if (role == 2) {
                    put(rgba, texel, y < 2 ? HAIR : SKIN);
                }
                if (drawn(face, 7, 4) != 0) {
                    put(below, texel, SKIN);
                }
            }
        }
        List<Integer> eyeTexels = new ArrayList<>();
        List<Integer> mouthTexels = new ArrayList<>();
        if (role != 1) {
            int width = 1 + drawn(face, 0, 3);
            int height = 1 + drawn(face, 1, 3);
            int left = drawn(face, 2, 2);
            int top = 9 + drawn(face, 3, 4);
            boolean mirror = drawn(face, 4, 4) > 0;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int cell = y * 8 + x;
                    int color = drawn(face, 10 + cell, 12);
                    if (color > 9) {
                        continue;
                    }
                    for (int column : new int[] {8 + left + x, mirror ? 15 - left - x : 12 + left + x}) {
                        int texel = (top + y) * 64 + column + over;
                        put(rgba, texel, color);
                        kinds[texel] = keyed ? drawn(face, 40 + cell, 4) : 0;
                        eyeTexels.add(texel);
                    }
                }
            }
        }
        if (role != 0) {
            int width = 1 + drawn(face, 70, 3);
            int height = 1 + drawn(face, 71, 3);
            int top = 13 + drawn(face, 72, 3);
            for (int y = top; y < top + height && y < 16; y++) {
                for (int x = 0; x < width; x++) {
                    int cell = (y - top) * 8 + x;
                    int color = drawn(face, 80 + cell, 11);
                    if (color > 9) {
                        continue;
                    }
                    for (int column : new int[] {11 - x, 12 + x}) {
                        int texel = y * 64 + column + over;
                        put(rgba, texel, color);
                        if (keyed) {
                            kinds[texel] = drawn(face, 110 + cell, 5) == 4 ? 4 : 0;
                        }
                        mouthTexels.add(texel);
                    }
                }
            }
        }
        boolean manual = drawn(face, 9, 4) == 0;
        FaceAnim.Eyes setEyes = manual ? new FaceAnim.Eyes(every(eyeTexels, index -> index / 2 % 2 == 0),
                every(eyeTexels, index -> index / 2 % 2 == 1), 1, FaceAnim.Pace.NORMAL, true) : FaceAnim.Eyes.DEFAULT;
        FaceAnim.Mouth setMouth = manual ? new FaceAnim.Mouth(every(mouthTexels, index -> true),
                FaceAnim.Move.TALK, FaceAnim.Pace.NORMAL) : FaceAnim.Mouth.DEFAULT;
        int look = drawn(face, 8, 3);
        boolean blink = drawn(face, 60, 5) > 0;
        FaceReader.Eyes eyes = role != 1 ? FaceReader.eyes(rgba, keyed ? kinds : null, setEyes) : null;
        FaceReader.Mouth mouth = role != 0 ? FaceReader.mouth(rgba, keyed ? kinds : null, setMouth) : null;
        byte[] rest = bytes(rgba);
        byte[] effect = new byte[rest.length];
        for (int index = 0; index < rest.length; index++) {
            effect[index] = index % 4 == 3 ? rest[index] : (byte) (rest[index] ^ (index >> 2 & 63) * 3);
        }
        int print = SEED;
        for (int[] moment : STATES) {
            FaceClock.State state = new FaceClock.State(moment[0], moment[1], moment[2], moment[3]);
            int[] out = eyes == null ? rgba : FaceArtist.eyes(rgba, below, eyes, look, blink, state);
            out = mouth == null ? out : FaceArtist.mouth(out, mouth, state);
            for (int index = 512 * 4; index < 1024 * 4; index++) {
                print = step(print, out[index]);
            }
            // And over a running effect, as the site's scene draws it.
            byte[] laid = effect.clone();
            AnimatedFace.overlay(rest, bytes(out), laid);
            for (int index = 512 * 4; index < 1024 * 4; index++) {
                print = step(print, laid[index] & 0xFF);
            }
        }
        return print & 0xFFFFFFFFL;
    }

    private static byte[] bytes(int[] rgba) {
        byte[] bytes = new byte[rgba.length];
        for (int index = 0; index < bytes.length; index++) {
            bytes[index] = (byte) rgba[index];
        }
        return bytes;
    }

    private static int[] every(List<Integer> texels, IntPredicate kept) {
        TreeSet<Integer> chosen = new TreeSet<>();
        for (int index = 0; index < texels.size(); index++) {
            if (kept.test(index)) {
                chosen.add(texels.get(index));
            }
        }
        return chosen.stream().mapToInt(Integer::intValue).toArray();
    }
}
