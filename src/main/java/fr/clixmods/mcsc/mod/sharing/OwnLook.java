/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.accessory.PlayerAccessories;

/** What the player of this client tells the others they wear. */
final class OwnLook {
    private OwnLook() {
    }

    /** One line per {@link LookField}: the value under its name, or null for nothing. */
    static JsonObject document() {
        JsonObject document = new JsonObject();
        put(document, LookFields.ACCESSORIES, PlayerAccessories.shared());
        return document;
    }

    private static void put(JsonObject document, LookField<?> field, JsonElement value) {
        if (value != null) {
            document.add(field.name(), value);
        }
    }
}
