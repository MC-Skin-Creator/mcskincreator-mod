/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class SharedLooksTest {
    private static final UUID ONE = new UUID(1, 1);
    private static final UUID TWO = new UUID(2, 2);
    private static final Object SESSION = "the first connection";

    private final SharedLooks looks = new SharedLooks();
    private long now = 1_790_000_000_000L;

    private static SkinImage image(int shade) {
        byte[] pixels = new byte[SkinImage.BYTES];
        java.util.Arrays.fill(pixels, (byte) shade);
        return SkinImage.of(pixels);
    }

    /** A question once every limit has passed. */
    private String ask(UUID player, String question) {
        this.now += SharedLooks.BETWEEN_CHANGES;
        return this.looks.answer(player, SESSION, question, this.now).orElse("");
    }

    private String wear(UUID player, SkinImage image) {
        return ask(player, "wear " + new WornLook(image.name(), false).word());
    }

    @Test
    void anImageIsAskedForOnceAndThenANameIsEnough() {
        SkinImage night = image(1);
        assertEquals("send", wear(ONE, night));
        assertEquals("ok", ask(ONE, "put " + night.packed()));
        assertEquals("ok", wear(ONE, night));
        assertEquals("ok", ask(ONE, "wear usual"));
        assertEquals("ok", wear(ONE, night));
    }

    @Test
    void theOthersAreToldWhatChangedAndNothingElse() {
        SkinImage night = image(1);
        ask(ONE, "put " + night.packed());
        wear(ONE, night);
        String look = "c" + night.name();
        assertEquals("1 " + ONE + "=" + look, ask(TWO, "seen 0"), "also for somebody who has just joined");
        assertEquals("1", ask(TWO, "seen 1"));
        assertEquals("1", ask(ONE, "seen 0"), "nobody is told of themselves");
        assertEquals(night.packed(), ask(TWO, "image " + night.name()));
        ask(ONE, "wear usual");
        assertEquals("2 " + ONE + "=usual", ask(TWO, "seen 1"));
        assertEquals("2 " + ONE + "=usual", ask(TWO, "seen 99"), "a number of another server");
    }

    @Test
    void anImageNobodyWearsIsNotHandedOut() {
        SkinImage night = image(1);
        ask(ONE, "put " + night.packed());
        assertEquals("-", ask(TWO, "image " + night.name()));
        assertEquals("send", wear(TWO, night), "and nobody wears the image of another without sending it");
    }

    @Test
    void whatIsNotASkinIsNotTaken() {
        assertEquals("no", ask(ONE, "put AAAA"));
        assertEquals("", ask(ONE, "wear nonsense"));
        assertEquals("", ask(ONE, "seen x"));
        assertEquals("", ask(ONE, "dance now"));
        assertEquals(Optional.empty(), this.looks.answer(ONE, SESSION, "wear", this.now));
    }

    @Test
    void nobodyChangesMoreThanOnceASecond() {
        SkinImage night = image(1);
        ask(ONE, "put " + night.packed());
        wear(ONE, night);
        assertEquals("wait", this.looks.answer(ONE, SESSION, "wear usual", this.now + 10).orElseThrow());
        assertEquals("ok", this.looks.answer(ONE, SESSION, "wear usual", this.now - 5_000_000).orElseThrow(),
                "a clock set back holds nobody");
        assertEquals("ok", this.looks.answer(TWO, SESSION, "put " + night.packed(), this.now).orElseThrow());
        assertEquals("wait", this.looks.answer(TWO, SESSION, "put " + night.packed(), this.now + 10).orElseThrow());
    }

    @Test
    void onlySoManyImagesAreKeptAndNeverTheOneWornIsDropped() {
        SkinImage first = image(100);
        ask(ONE, "put " + first.packed());
        wear(ONE, first);
        for (int shade = 0; shade < SharedLooks.KEPT; shade++) {
            assertEquals("ok", ask(ONE, "put " + image(shade).packed()));
        }
        assertEquals(first.packed(), ask(TWO, "image " + first.name()));
        assertEquals("send", wear(ONE, image(0)), "the oldest of the others went");
        assertEquals("ok", wear(ONE, image(SharedLooks.KEPT - 1)));
    }

    @Test
    void whoLeavesIsForgottenWithTheirImages() {
        SkinImage night = image(1);
        ask(ONE, "put " + night.packed());
        wear(ONE, night);
        this.looks.keepOnly(id -> id.equals(TWO) ? SESSION : null, this.now);
        assertEquals("2 " + ONE + "=usual", ask(TWO, "seen 1"));
        assertEquals("-", ask(TWO, "image " + night.name()));
        assertEquals("send", wear(ONE, night));

        this.looks.keepOnly(id -> SESSION, this.now + SharedLooks.REMEMBERED * 2);
        assertEquals("2", ask(TWO, "seen 1"), "and not talked of for ever");
    }

    @Test
    void whoComesBackAtOnceIsDrawnAsUsual() {
        SkinImage night = image(1);
        ask(ONE, "put " + night.packed());
        wear(ONE, night);
        assertEquals("1 " + ONE + "=c" + night.name(), ask(TWO, "seen 0"));
        // Gone and back between two questions: nobody saw them missing.
        this.looks.keepOnly(id -> id.equals(ONE) ? "another connection" : SESSION, this.now);
        assertEquals("2 " + ONE + "=usual", ask(TWO, "seen 1"));
        ask(ONE, "put " + night.packed());
        wear(ONE, night);
        assertEquals("3 " + ONE + "=c" + night.name(), ask(TWO, "seen 2"));
        assertTrue(ask(TWO, "seen 0").endsWith("=c" + night.name()), "the last word is the look they have");
    }

    @Test
    void aCrowdTakesSeveralAnswersAndNobodyIsMissed() {
        SkinImage night = image(1);
        int crowd = 700;
        for (int player = 1; player <= crowd; player++) {
            UUID id = new UUID(9, player);
            ask(id, "put " + night.packed());
            wear(id, night);
        }
        java.util.Set<String> told = new java.util.HashSet<>();
        String since = "0";
        int answers = 0;
        while (!since.equals(String.valueOf(crowd))) {
            String answer = ask(TWO, "seen " + since);
            assertTrue(answer.length() < 32_767, "what the game can write");
            String[] words = answer.split(" ");
            told.addAll(java.util.Arrays.asList(words).subList(1, words.length));
            since = words[0];
            assertTrue(++answers < 10, "it goes on");
        }
        assertEquals(crowd, told.size());
        assertEquals(3, answers);
    }
}
