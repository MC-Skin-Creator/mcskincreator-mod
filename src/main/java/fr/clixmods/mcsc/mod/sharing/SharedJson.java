/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.OptionalInt;
import java.util.regex.Pattern;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;

/**
 * Reading JSON that came over the network, from somebody who may have written it to do harm.
 *
 * <p>Numbers are the trap: Gson keeps them as text, and {@code getAsInt} on
 * {@code 1e999999999} works the whole number out. Go through {@link #integer}.
 */
public final class SharedJson {
    private static final int MAX_DEPTH = 16;
    private static final Pattern INTEGER = Pattern.compile("-?[0-9]{1,9}");

    private SharedJson() {
    }

    /** @return the object {@code data} holds, or null when it is not one, or nests too deep */
    static JsonObject object(byte[] data) {
        String text = new String(data, StandardCharsets.UTF_8);
        try {
            if (!isSound(text)) {
                return null;
            }
            return JsonParser.parseString(text) instanceof JsonObject object ? object : null;
        } catch (IOException | RuntimeException malformed) {
            return null;
        }
    }

    /** @return the text, or null when it is not a string or does not match the whole of {@code allowed} */
    public static String text(JsonElement value, Pattern allowed) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            return null;
        }
        String text = value.getAsString();
        return allowed.matcher(text).matches() ? text : null;
    }

    /** @return the whole number, or empty when it is not one or is out of bounds */
    public static OptionalInt integer(JsonElement value, int min, int max) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()
                || !INTEGER.matcher(value.getAsString()).matches()) {
            return OptionalInt.empty();
        }
        int number = Integer.parseInt(value.getAsString());
        return number < min || number > max ? OptionalInt.empty() : OptionalInt.of(number);
    }

    // Walked token by token before anything is built from it: older versions of Gson build
    // nested arrays by recursion, and accept much that is not JSON.
    private static boolean isSound(String text) throws IOException {
        try (JsonReader reader = new JsonReader(new StringReader(text))) {
            int depth = 0;
            while (true) {
                switch (reader.peek()) {
                    case BEGIN_ARRAY -> {
                        reader.beginArray();
                        depth++;
                    }
                    case BEGIN_OBJECT -> {
                        reader.beginObject();
                        depth++;
                    }
                    case END_ARRAY -> {
                        reader.endArray();
                        depth--;
                    }
                    case END_OBJECT -> {
                        reader.endObject();
                        depth--;
                    }
                    case NAME -> reader.nextName();
                    case STRING, NUMBER -> reader.nextString();
                    case BOOLEAN -> reader.nextBoolean();
                    case NULL -> reader.nextNull();
                    case END_DOCUMENT -> {
                        return true;
                    }
                }
                if (depth > MAX_DEPTH) {
                    return false;
                }
            }
        }
    }
}
