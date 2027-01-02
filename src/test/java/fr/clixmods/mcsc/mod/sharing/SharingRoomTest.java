/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** A server and its players, without the game. */
class SharingRoomTest {
    private static final class Client {
        private final UUID id;
        private final boolean hasMod;
        private final List<byte[]> received = new ArrayList<>();

        private Client(boolean hasMod) {
            this(UUID.randomUUID(), hasMod);
        }

        private Client(UUID id, boolean hasMod) {
            this.id = id;
            this.hasMod = hasMod;
        }

        /** The last thing heard of {@code other}: a hat, "" for nothing worn, null for never heard of. */
        private String sees(Client other) {
            String seen = null;
            for (byte[] data : this.received) {
                SharingMessages.FromServer message = SharingMessages.fromServer(data);
                if (other.id.equals(message.player())) {
                    var worn = message.look().get(LookFields.ACCESSORIES);
                    seen = worn.isEmpty() ? "" : worn.get(0).id();
                }
            }
            return seen;
        }
    }

    private final List<Client> online = new ArrayList<>();
    private final SharingRoom<Client> room = new SharingRoom<>(new SharingRoom.Wire<>() {
        @Override
        public boolean reaches(Client player) {
            return player.hasMod;
        }

        @Override
        public void greet(Client player, byte[] message) {
            assertTrue(player.hasMod);
            player.received.add(message);
        }

        @Override
        public void send(Client player, byte[] message) {
            assertTrue(player.hasMod);
            player.received.add(message);
        }
    });

    private Client join(boolean hasMod) {
        Client client = new Client(hasMod);
        this.online.add(client);
        tick(1);
        return client;
    }

    private void tick(int times) {
        for (int i = 0; i < times; i++) {
            this.online.forEach(client -> this.room.present(client, client.id));
            this.room.endTick();
        }
    }

    private void wear(Client client, String hat) {
        String worn = hat == null ? "" : "\"accessories\": [{\"id\": \"" + hat + "\"}]";
        send(client, "{\"protocol\": 1, \"look\": {" + worn + "}}");
    }

    private void send(Client client, String message) {
        this.room.receive(client, client.id, message.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("a player is greeted once, and not at all without the mod")
    void greets() {
        Client with = join(true);
        Client without = join(false);
        tick(50);
        assertEquals(1, with.received.size());
        assertNull(SharingMessages.fromServer(with.received.get(0)).player());
        assertTrue(without.received.isEmpty());
    }

    @Test
    @DisplayName("the others see a hat put on, changed and taken off, and whoever comes later sees it too")
    void shows() {
        Client first = join(true);
        Client second = join(true);
        Client without = join(false);
        wear(first, null);
        wear(second, null);
        assertNull(second.sees(first), "nothing worn is nothing to tell");

        wear(first, "santa-hat");
        assertEquals("santa-hat", second.sees(first));
        assertNull(first.sees(first));
        Client late = join(true);
        assertNull(late.sees(first), "not before they have answered");
        wear(late, null);
        assertEquals("santa-hat", late.sees(first));

        wear(first, "elf-hat");
        assertEquals("elf-hat", second.sees(first));
        wear(first, null);
        assertEquals("", second.sees(first));
        assertTrue(without.received.isEmpty());
    }

    @Test
    @DisplayName("whoever leaves is forgotten")
    void forgets() {
        Client first = join(true);
        Client second = join(true);
        wear(second, null);
        wear(first, "santa-hat");
        this.online.remove(first);
        tick(1);
        assertEquals("", second.sees(first));
        Client late = join(true);
        wear(late, null);
        assertNull(late.sees(first));
    }

    @Test
    @DisplayName("somebody back at once keeps what they came back with")
    void comesBack() {
        Client watching = join(true);
        wear(watching, null);
        Client before = join(true);
        wear(before, "santa-hat");
        Client after = new Client(before.id, true);
        this.online.remove(before);
        this.online.add(after);
        wear(after, "elf-hat");
        tick(3);
        assertEquals("elf-hat", watching.sees(after));
    }

    @Test
    @DisplayName("a flood is held back, and its last message still counts")
    void holdsBack() {
        Client noisy = join(true);
        Client other = join(true);
        wear(other, null);
        int before = other.received.size();
        for (int i = 0; i < 1000; i++) {
            wear(noisy, "santa-hat");
        }
        wear(noisy, "elf-hat");
        assertEquals(SharingRoom.BURST, other.received.size() - before);
        assertEquals("santa-hat", other.sees(noisy));
        tick(SharingRoom.REFILL_TICKS);
        assertEquals("elf-hat", other.sees(noisy));
        assertEquals(SharingRoom.BURST + 1, other.received.size() - before);
    }

    @Test
    @DisplayName("rubbish changes nothing, and nobody speaks for somebody else")
    void ignoresRubbish() {
        Client first = join(true);
        Client second = join(true);
        wear(second, null);
        wear(first, "santa-hat");
        send(first, "rubbish");
        assertEquals("santa-hat", second.sees(first));
        send(first, "{\"protocol\": 1, \"player\": \"" + second.id + "\", \"look\": {\"accessories\": [{\"id\": \"elf-hat\"}]}}");
        assertEquals("elf-hat", second.sees(first));
        assertNull(first.sees(second));
    }
}
