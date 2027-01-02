/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.companion;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.catalog.Rgb;

/**
 * The creature on a character's shoulder, and how a project's document says so:
 * {@code "companion": {"id": "owl", "side": "left", "visible": true, "colors": {"main": "#c4282c"}}}.
 *
 * @param left   which of the character's shoulders it sits on
 * @param colors what was chosen by hand; every other key follows the skin
 */
public record Companion(String id, boolean left, boolean visible, Map<String, Integer> colors) {
    /** The field of a project, beside its layers. */
    public static final String FIELD = "companion";

    /** The colour keys every creature has. */
    public static final List<String> KEYS = List.of("main", "belly", "accent", "eye");

    public Companion {
        colors = Map.copyOf(colors);
    }

    /** One just picked: seen, on the left shoulder, in the colours of the skin. */
    public static Companion of(CompanionModels.Model model) {
        return new Companion(model.id(), true, true, Map.of());
    }

    /** Another creature in the same place, in the same colours. */
    public Companion as(CompanionModels.Model model) {
        return new Companion(model.id(), this.left, true, this.colors);
    }

    public Companion onOtherSide() {
        return new Companion(this.id, !this.left, this.visible, this.colors);
    }

    /** @param rgb null goes back to the colour of the skin */
    public Companion withColor(String key, Integer rgb) {
        Map<String, Integer> changed = new LinkedHashMap<>(this.colors);
        if (rgb == null) {
            changed.remove(key);
        } else {
            changed.put(key, rgb & 0xFFFFFF);
        }
        return new Companion(this.id, this.left, this.visible, changed);
    }

    /** The same one with every colour settled, which is what can be drawn without the skin at hand. */
    public Companion dressed(Map<String, Integer> skin) {
        Map<String, Integer> all = new LinkedHashMap<>(skin);
        all.putAll(this.colors);
        return new Companion(this.id, this.left, this.visible, all);
    }

    /** @return the companion of a document, or null when it has none this version can draw */
    public static Companion read(JsonObject document) {
        if (!(document.get(FIELD) instanceof JsonObject entry)) {
            return null;
        }
        String id = text(entry.get("id"));
        if (id == null || CompanionModels.byId(id) == null) {
            return null;
        }
        Map<String, Integer> colors = new LinkedHashMap<>();
        if (entry.get("colors") instanceof JsonObject chosen) {
            for (String key : KEYS) {
                String color = text(chosen.get(key));
                OptionalInt rgb = color == null ? OptionalInt.empty() : Rgb.parse(color);
                if (rgb.isPresent()) {
                    colors.put(key, rgb.getAsInt());
                }
            }
        }
        JsonElement visible = entry.get("visible");
        boolean hidden = visible != null && visible.isJsonPrimitive()
                && visible.getAsJsonPrimitive().isBoolean() && !visible.getAsBoolean();
        return new Companion(id, !"right".equals(text(entry.get("side"))), !hidden, colors);
    }

    /** A copy of {@code document} with this companion, or none when it is null. */
    public static JsonObject put(JsonObject document, Companion companion) {
        JsonObject copy = document.deepCopy();
        copy.remove(FIELD);
        if (companion != null) {
            copy.add(FIELD, companion.json());
        }
        return copy;
    }

    private JsonObject json() {
        JsonObject entry = new JsonObject();
        entry.addProperty("id", this.id);
        entry.addProperty("side", this.left ? "left" : "right");
        entry.addProperty("visible", this.visible);
        JsonObject table = new JsonObject();
        for (String key : KEYS) {
            if (this.colors.containsKey(key)) {
                table.addProperty(key, Rgb.format(this.colors.get(key)));
            }
        }
        entry.add("colors", table);
        return entry;
    }

    private static String text(JsonElement value) {
        return value != null && value.isJsonPrimitive() ? value.getAsString() : null;
    }
}
