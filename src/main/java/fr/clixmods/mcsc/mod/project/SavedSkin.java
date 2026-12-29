/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.project;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * One entry of the player's library: a name, a date, and the project itself.
 *
 * <p>{@code data} is exactly what {@link fr.clixmods.mcsc.mod.skin.ProjectJson} writes
 * and reads. An entry lives in a file on this machine, see {@link SkinLibrary}, and
 * nowhere else; nothing here carries pixels.
 *
 * @param at when the entry last changed. The mod moves it on every write, since every
 *           project in its library is one entry that saves itself, and the date worth
 *           showing is the last change.
 */
public record SavedSkin(String id, String name, long at, JsonObject data) {
    /** A fresh identifier, also the name of the entry's file: letters, digits and dashes. */
    public static String newId() {
        return UUID.randomUUID().toString();
    }

    /**
     * {@code base}, or {@code base (2)}, {@code base (3)} and so on when the library
     * already holds an entry of that name. Two entries may share a name, but two
     * identical cards side by side say nothing about which one is which.
     */
    public static String uniqueName(String base, Collection<String> taken) {
        if (!taken.contains(base)) {
            return base;
        }
        int number = 2;
        while (taken.contains(base + " (" + number + ")")) {
            number++;
        }
        return base + " (" + number + ")";
    }

    /** {@code entries} with this one in it, in the place of the version it had there. */
    public List<SavedSkin> filedIn(List<SavedSkin> entries) {
        List<SavedSkin> filed = new ArrayList<>(entries);
        filed.removeIf(entry -> entry.id().equals(this.id));
        filed.add(this);
        return List.copyOf(filed);
    }

    /** What is written to the entry's file, besides its identifier. */
    public JsonObject body() {
        JsonObject body = new JsonObject();
        body.addProperty("name", this.name);
        body.addProperty("at", this.at);
        body.add("data", this.data);
        return body;
    }

    /** Whether {@code other} is this very entry, under the same name and with the same stack. */
    public boolean sameSkin(SavedSkin other) {
        return this.id.equals(other.id) && this.name.equals(other.name) && this.data.equals(other.data);
    }

    public SavedSkin renamedTo(String name) {
        return new SavedSkin(this.id, name, System.currentTimeMillis(), this.data);
    }

    /** One entry on its own, as the mod also writes it down: null when it is not one. */
    public static SavedSkin parseOne(JsonElement element) {
        return of(element);
    }

    /** @return the entry, or null when it carries no identifier or no project */
    static SavedSkin of(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return null;
        }
        JsonObject json = element.getAsJsonObject();
        String id = string(json, "id");
        JsonElement data = json.get("data");
        if (id.isBlank() || data == null || !data.isJsonObject()) {
            return null;
        }

        JsonElement at = json.get("at");
        long saved = at != null && at.isJsonPrimitive() && at.getAsJsonPrimitive().isNumber()
                ? at.getAsLong()
                : 0;
        return new SavedSkin(id, string(json, "name"), saved, data.getAsJsonObject());
    }

    private static String string(JsonObject json, String key) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                ? value.getAsString()
                : "";
    }
}
