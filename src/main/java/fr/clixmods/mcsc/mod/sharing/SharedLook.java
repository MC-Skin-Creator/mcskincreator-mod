/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * What one player wears on top of their skin, as the others are told: a JSON object with one
 * field per {@link LookField}. A field that is unknown, too long or malformed is left out and
 * the rest stands.
 */
public final class SharedLook {
    public static final SharedLook EMPTY = new SharedLook(new JsonObject(), Map.of());

    private final JsonObject document;
    private final Map<LookField<?>, Object> values;

    private SharedLook(JsonObject document, Map<LookField<?>, Object> values) {
        this.document = document;
        this.values = values;
    }

    /** Reads a document nobody vouches for. Only what the fields recognised is kept. */
    public static SharedLook read(JsonObject sent) {
        JsonObject document = new JsonObject();
        Map<LookField<?>, Object> values = new HashMap<>();
        for (LookField<?> field : LookFields.ALL) {
            JsonElement value = sent.get(field.name());
            if (value == null) {
                continue;
            }
            try {
                JsonElement checked = field.check().apply(value);
                if (checked != null && checked.toString().length() <= field.maxLength()) {
                    values.put(field, field.read().apply(checked));
                    document.add(field.name(), checked);
                }
            } catch (RuntimeException malformed) {
                // One field nobody can read is not worth the others.
            }
        }
        return values.isEmpty() ? EMPTY : new SharedLook(document, values);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(LookField<T> field) {
        return (T) this.values.getOrDefault(field, field.none());
    }

    public boolean isEmpty() {
        return this.values.isEmpty();
    }

    /** The document to pass on. Not to be written into. */
    JsonObject document() {
        return this.document;
    }
}
