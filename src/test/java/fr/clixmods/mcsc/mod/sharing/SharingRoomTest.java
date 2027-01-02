/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** A server and its players, without the game. */
class SharingRoomTest {
    /** A player with the mod, and what they have understood of the others. */
    private final class Client {
        private final UUID id;
        private final Object session = new Object();
        private final Map<UUID, SharedLook> looks = new HashMap<>();
        private int seen;

        private Client(UUID id) {
            this.id = id;
            online.put(id, this.session);
        }

        private String says(String question) {
            room.keepOnly(online::get, now);
            return room.answer(this.id, this.session, question, now).orElse("");
        }

        /** Puts {@code hat} on, or nothing with null, a second after the last time. */
        private void wears(String hat) {
            now += SharingRoom.BETWEEN_CHANGES;
            assertEquals(SharingMessages.OK, says(wearing(hat)));
        }

        private int looks() {
            now += SharingRoom.BETWEEN_QUESTIONS;
            SharingMessages.News news = SharingMessages.news(says(SharingMessages.SEEN + this.seen));
            this.seen = news.number();
            this.looks.putAll(news.players());
            return news.players().size();
        }

        /** What they see on {@code other}: a hat, "" for one taken off, null for never heard of. */
        private String sees(Client other) {
            looks();
            SharedLook look = this.looks.get(other.id);
            return look == null ? null : look.isEmpty() ? "" : look.get(LookFields.ACCESSORIES).get(0).id();
        }

        private void leaves() {
            online.remove(this.id, this.session);
        }
    }

    private final Map<UUID, Object> online = new HashMap<>();
    private final SharingRoom room = new SharingRoom();
    private long now = 1_000_000;

    private static String wearing(String hat) {
        return SharingMessages.WEAR + "{\"protocol\": 1, \"look\": {"
                + (hat == null ? "" : "\"accessories\": [{\"id\": \"" + hat + "\"}]") + "}}";
    }

    private Client joins() {
        return new Client(UUID.randomUUID());
    }

    @Test
    @DisplayName("the others see a hat put on, changed and taken off, and whoever comes later sees it too")
    void shows() {
        Client first = joins();
        Client second = joins();
        first.wears(null);
        assertNull(second.sees(first), "nothing worn is nothing to tell");
        first.wears("santa-hat");
        assertEquals("santa-hat", second.sees(first));
        assertNull(first.sees(first));
        assertEquals("santa-hat", joins().sees(first));
        first.wears("elf-hat");
        assertEquals("elf-hat", second.sees(first));
        first.wears(null);
        assertEquals("", second.sees(first));
    }

    @Test
    @DisplayName("what has not changed is not said again")
    void onlyNews() {
        Client first = joins();
        Client second = joins();
        first.wears("santa-hat");
        assertEquals(1, second.looks());
        assertEquals(0, second.looks());
        first.wears("santa-hat");
        assertEquals(0, second.looks());
    }

    @Test
    @DisplayName("whoever leaves is forgotten")
    void forgets() {
        Client first = joins();
        Client second = joins();
        first.wears("santa-hat");
        assertEquals("santa-hat", second.sees(first));
        first.leaves();
        assertEquals("", second.sees(first));
        now += SharingRoom.REMEMBERED + 1;
        assertNull(joins().sees(first));
    }

    @Test
    @DisplayName("somebody back at once starts with nothing, and keeps what they then put on")
    void comesBack() {
        Client watching = joins();
        Client before = joins();
        before.wears("santa-hat");
        assertEquals("santa-hat", watching.sees(before));
        Client after = new Client(before.id);
        assertEquals("", watching.sees(after));
        after.wears("elf-hat");
        assertEquals("elf-hat", watching.sees(after));
        assertEquals("elf-hat", joins().sees(after));
    }

    @Test
    @DisplayName("whoever asks too often waits")
    void waits() {
        Client noisy = joins();
        Client other = joins();
        noisy.wears("santa-hat");
        for (int i = 0; i < 100; i++) {
            assertEquals(SharingMessages.WAIT, noisy.says(wearing("elf-hat")));
        }
        assertEquals("santa-hat", other.sees(noisy));
        assertEquals(SharingMessages.WAIT, other.says(SharingMessages.SEEN + "0"));
        noisy.wears("elf-hat");
        assertEquals("elf-hat", other.sees(noisy));
    }

    @Test
    @DisplayName("rubbish changes nothing")
    void ignoresRubbish() {
        Client first = joins();
        Client second = joins();
        first.wears("santa-hat");
        now += SharingRoom.BETWEEN_CHANGES;
        assertEquals(SharingMessages.NO, first.says(SharingMessages.WEAR + "rubbish"));
        for (String wrong : new String[] {"", "wear", "seen", "seen x", "seen 99999999999", "put 3"}) {
            assertEquals("", first.says(wrong), wrong);
        }
        assertEquals("santa-hat", second.sees(first));
    }

    @Test
    @DisplayName("a number from another run of the server starts over")
    void startsOver() {
        Client first = joins();
        first.wears("santa-hat");
        Client second = joins();
        second.seen = 500;
        assertEquals("santa-hat", second.sees(first));
    }

    @Test
    @DisplayName("a crowd comes in several answers, none longer than the game carries")
    void crowd() {
        for (int i = 0; i < 1000; i++) {
            joins().wears("santa-hat");
        }
        Client late = joins();
        int answers = 0;
        while (late.looks() > 0) {
            answers++;
            now += SharingRoom.BETWEEN_QUESTIONS;
            String again = late.says(SharingMessages.SEEN + "0");
            assertTrue(again.length() <= SharingMessages.LONGEST_ANSWER, () -> again.length() + " characters");
        }
        assertEquals(1000, late.looks.size());
        assertFalse(answers < 2);
    }
}
