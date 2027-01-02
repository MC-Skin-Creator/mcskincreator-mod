/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * What a client asks a server and what it is answered. Every exchange is a question and its
 * answer, both of them words, carried as the completions of a command: see
 * {@link ServerSharing}.
 *
 * <pre>
 * wear {"protocol": 1, "look": {...}}     ok, or wait, or no
 * seen NUMBER                             {"protocol": 1, "number": N, "players": {"UUID": {...}}},
 *                                         or wait
 * </pre>
 *
 * <p>The second answers what changed since that number, up to the one in the answer: with too
 * much for one answer, the rest is in the next. An empty look takes off whatever that player
 * wore.
 *
 * <p>The protocol's number only changes when a side that does not know of the change would
 * misread the message, and a new {@link LookField} is no such change.
 */
final class SharingMessages {
    static final int PROTOCOL = 1;

    static final String WEAR = "wear ";
    static final String SEEN = "seen ";

    static final String OK = "ok";
    static final String WAIT = "wait";
    static final String NO = "no";

    /** One player's message, in characters. The game itself carries 32500 in a question. */
    static final int LONGEST_LOOK = 16 * 1024;

    /** An answer. The game disconnects whoever is sent a completion of more than 32767. */
    static final int LONGEST_ANSWER = 30_000;

    private static final Pattern PLAYER =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    private SharingMessages() {
    }

    /** What changed on the server, and the number to ask from next time. */
    record News(int number, Map<UUID, SharedLook> players) {
    }

    /** What follows {@link #WEAR}. */
    static String wearing(JsonObject look) {
        JsonObject message = message();
        message.add("look", look);
        return message.toString();
    }

    /** @return the look a player sent, or null when the message is not one */
    static SharedLook worn(String sent) {
        JsonObject message = read(sent, LONGEST_LOOK);
        return message != null && message.get("look") instanceof JsonObject look ? SharedLook.read(look) : null;
    }

    /** An answer to {@link #SEEN}, from the looks as {@link SharedLook#document()} gives them. */
    static String news(int number, JsonObject players) {
        JsonObject message = message();
        message.addProperty("number", number);
        message.add("players", players);
        return message.toString();
    }

    /** @return what a server answered, or null when it makes no sense here */
    static News news(String answer) {
        JsonObject message = read(answer, Short.MAX_VALUE);
        if (message == null || !(message.get("players") instanceof JsonObject said)) {
            return null;
        }
        int number = SharedJson.integer(message.get("number"), 0, Integer.MAX_VALUE).orElse(-1);
        if (number < 0) {
            return null;
        }
        Map<UUID, SharedLook> players = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> one : said.entrySet()) {
            if (PLAYER.matcher(one.getKey()).matches() && one.getValue() instanceof JsonObject look) {
                players.put(UUID.fromString(one.getKey()), SharedLook.read(look));
            }
        }
        return new News(number, players);
    }

    private static JsonObject message() {
        JsonObject message = new JsonObject();
        message.addProperty("protocol", PROTOCOL);
        return message;
    }

    private static JsonObject read(String text, int longest) {
        JsonObject message = text.length() > longest ? null : SharedJson.object(text);
        return message != null && SharedJson.integer(message.get("protocol"), PROTOCOL, PROTOCOL).isPresent()
                ? message : null;
    }
}
