/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Pattern;

import com.google.gson.JsonObject;

/**
 * What goes over the wire, in both directions: JSON in UTF-8, and nothing around it.
 *
 * <ul>
 *   <li>server to player, once they are in: {@code {"protocol": 1}}, which says the server
 *       has the mod;</li>
 *   <li>player to server, in answer and each time a skin is applied:
 *       {@code {"protocol": 1, "look": {...}}};</li>
 *   <li>server to player: {@code {"protocol": 1, "player": "<uuid>", "look": {...}}}, where an
 *       empty look takes off whatever that player wore.</li>
 * </ul>
 *
 * <p>The number only changes when a side that does not know of the change would misread the
 * message, and a new {@link LookField} is no such change. The server names the newest it
 * speaks and the player answers in the newest both know, so a newer server has to go on
 * answering in the number it was spoken to.
 */
final class SharingMessages {
    static final int PROTOCOL = 1;

    /** A player's message. Vanilla itself refuses more than 32767 bytes that way. */
    static final int MAX_BYTES = 16 * 1024;

    /** A server's: a look, and whose it is. */
    static final int MAX_BYTES_FROM_SERVER = MAX_BYTES + 1024;

    private static final Pattern PLAYER =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    private SharingMessages() {
    }

    /** What a server said; {@code player} is null for the greeting. */
    record FromServer(UUID player, SharedLook look) {
    }

    static byte[] greeting() {
        return bytes(message());
    }

    static byte[] own(JsonObject look) {
        JsonObject message = message();
        message.add("look", look);
        return bytes(message);
    }

    static byte[] of(UUID player, SharedLook look) {
        JsonObject message = message();
        message.addProperty("player", player.toString());
        message.add("look", look.document());
        return bytes(message);
    }

    /** @return the look a player sent, or null when the message is not one */
    static SharedLook fromPlayer(byte[] data) {
        JsonObject message = read(data, MAX_BYTES);
        return message != null && protocol(message) == PROTOCOL ? look(message) : null;
    }

    /** @return what a server sent, or null when it makes no sense here */
    static FromServer fromServer(byte[] data) {
        JsonObject message = read(data, MAX_BYTES_FROM_SERVER);
        int protocol = message == null ? 0 : protocol(message);
        if (protocol < 1) {
            return null;
        }
        if (!message.has("player")) {
            return new FromServer(null, SharedLook.EMPTY);
        }
        String player = SharedJson.text(message.get("player"), PLAYER);
        SharedLook look = look(message);
        return protocol != PROTOCOL || player == null || look == null
                ? null : new FromServer(UUID.fromString(player), look);
    }

    private static JsonObject message() {
        JsonObject message = new JsonObject();
        message.addProperty("protocol", PROTOCOL);
        return message;
    }

    private static byte[] bytes(JsonObject message) {
        return message.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static JsonObject read(byte[] data, int max) {
        return data.length == 0 || data.length > max ? null : SharedJson.object(data);
    }

    private static int protocol(JsonObject message) {
        return SharedJson.integer(message.get("protocol"), 1, 1_000_000).orElse(0);
    }

    private static SharedLook look(JsonObject message) {
        return message.get("look") instanceof JsonObject look ? SharedLook.read(look) : null;
    }
}
