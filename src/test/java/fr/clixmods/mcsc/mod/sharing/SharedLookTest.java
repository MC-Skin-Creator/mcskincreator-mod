/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SharedLookTest {
    private static final UUID PLAYER = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");

    private static SharedLook sent(String look) {
        return SharingMessages.worn("{\"protocol\": 1, \"look\": " + look + "}");
    }

    @Test
    @DisplayName("a hat goes from one player to another with its colours")
    void goesThrough() {
        SharedLook look = sent("{\"accessories\": [{\"id\": \"santa-hat\", \"colors\": {\"main\": \"#123456\"}}]}");
        JsonObject players = new JsonObject();
        players.add(PLAYER.toString(), look.document());
        SharingMessages.News received = SharingMessages.news(SharingMessages.news(7, players));
        assertEquals(7, received.number());
        var worn = received.players().get(PLAYER).get(LookFields.ACCESSORIES);
        assertEquals(1, worn.size());
        assertEquals("santa-hat", worn.get(0).id());
        assertEquals(0x123456, worn.get(0).colors().get("main"));
        assertTrue(worn.get(0).visible());
    }

    @Test
    @DisplayName("a field and a hat of a later version harm nothing, and the hat is passed on")
    void laterVersions() {
        SharedLook look = sent("{\"wings\": {\"span\": 3}, \"accessories\": [{\"id\": \"crown-of-2030\"}, {\"id\": \"elf-hat\"}]}");
        assertEquals(1, look.get(LookFields.ACCESSORIES).size());
        assertTrue(look.document().toString().contains("crown-of-2030"));
        assertEquals(1, look.document().size());
    }

    @Test
    @DisplayName("only what was recognised is passed on")
    void cleans() {
        SharedLook look = sent("{\"accessories\": [{\"id\": \"elf-hat\", \"note\": \"hello\", \"colors\":"
                + " {\"main\": \"red\", \"bell\": \"#00ff00\", \"a b\": \"#00ff00\"}}, {\"id\": \"../../etc\"}, 3, null]}");
        assertEquals("{\"accessories\":[{\"id\":\"elf-hat\",\"colors\":{\"bell\":\"#00ff00\"}}]}",
                look.document().toString());
    }

    @Test
    @DisplayName("no more entries than a player could wear")
    void bounded() {
        SharedLook look = sent("{\"accessories\": [" + "{\"id\": \"elf-hat\"},".repeat(200) + "{\"id\": \"elf-hat\"}]}");
        assertEquals(8, look.document().getAsJsonArray("accessories").size());
    }

    @Test
    @DisplayName("what is not a message is no message")
    void refuses() {
        for (String wrong : new String[] {"", "{", "[]", "3", "{}", "{\"protocol\": 1}", "{\"look\": {}}",
                "{\"protocol\": 1, \"look\": []}", "{\"protocol\": 2, \"look\": {}}",
                "{\"protocol\": 1e999999999, \"look\": {}}", "{\"protocol\": \"1\", \"look\": {}}",
                "{'protocol': 1, 'look': {}}", "{\"protocol\": 1, \"look\": {}} {}",
                "{\"protocol\": 1, \"look\": {\"a\": " + "[".repeat(6000) + "]".repeat(6000) + "}}",
                "{\"protocol\": 1, \"look\": {\"a\": \"" + "x".repeat(SharingMessages.LONGEST_LOOK) + "\"}}"}) {
            assertNull(SharingMessages.worn(wrong), () -> wrong.substring(0, Math.min(60, wrong.length())));
        }
        assertNotNull(sent("{}"));
    }

    @Test
    @DisplayName("a client does not take a server's word either")
    void distrustsTheServer() {
        for (String wrong : new String[] {"", "hello", "{\"protocol\": 1}", "{\"protocol\": 1, \"number\": 3}",
                "{\"protocol\": 1, \"number\": -3, \"players\": {}}", "{\"protocol\": 2, \"number\": 3, \"players\": {}}"}) {
            assertNull(SharingMessages.news(wrong), wrong);
        }
        SharingMessages.News news = SharingMessages.news("{\"protocol\": 1, \"number\": 3, \"players\": {\"1-2-3-4-5\": {}, \""
                + PLAYER + "\": {\"accessories\": [{\"id\": \"elf-hat\", \"note\": 1}, 3]}}}");
        assertEquals(1, news.players().size());
        assertEquals(1, news.players().get(PLAYER).get(LookFields.ACCESSORIES).size());
    }

    @Test
    void wholeNumbersOnly() {
        assertEquals(12, SharedJson.integer(new JsonPrimitive(12), 0, 20).getAsInt());
        assertTrue(SharedJson.integer(new JsonPrimitive(21), 0, 20).isEmpty());
        assertTrue(SharedJson.integer(new JsonPrimitive(1.5), 0, 20).isEmpty());
        assertTrue(SharedJson.integer(new JsonPrimitive("12"), 0, 20).isEmpty());
        assertTrue(SharedJson.integer(null, 0, 20).isEmpty());
        assertEquals(Integer.MAX_VALUE, SharedJson.integer(new JsonPrimitive(Integer.MAX_VALUE), 0, Integer.MAX_VALUE).getAsInt());
        assertTrue(SharedJson.integer(new JsonPrimitive(9_999_999_999L), 0, Integer.MAX_VALUE).isEmpty());
    }
}
