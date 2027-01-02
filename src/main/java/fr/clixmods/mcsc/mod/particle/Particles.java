/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.particle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.catalog.Rgb;

/**
 * One effect of particles around a character, and how a project's document says so:
 * {@code "particles": [{"key": "particles", "id": "snow", "visible": true, "color": "#dcefff",
 * "density": 2, "shape": "around"}]}. Several add up, under one ceiling (ParticleMotion#shares).
 *
 * @param key     this copy among the others: particles, particles-2...
 * @param density 1 to 3
 */
public record Particles(String key, String id, boolean visible, int color, int density,
                        ParticleEffects.Shape shape) {
    /** The field of a project, beside its layers. */
    public static final String FIELD = "particles";

    public static final int DENSITIES = 3;

    /** How many effects a project may hold: the site refuses more. */
    public static final int MAX = 8;

    /** An effect just picked: seen, in its own colour and at its own place. */
    public static Particles of(ParticleEffects.Effect effect, List<Particles> others) {
        return new Particles(freeKey(others), effect.id(), true, effect.color(), 2, effect.shape());
    }

    /** The key of one more, never an accessory's: they share the order of the panel. */
    public static String freeKey(List<Particles> others) {
        String key = FIELD;
        for (int copy = 2; taken(others, key); copy++) {
            key = FIELD + "-" + copy;
        }
        return key;
    }

    private static boolean taken(List<Particles> others, String key) {
        return others.stream().anyMatch(one -> one.key.equals(key));
    }

    /** What tells two copies of an effect apart: without it one is drawn on the other. */
    int copy() {
        int dash = this.key.indexOf('-');
        return dash < 0 ? 0 : Math.max(1, Integer.parseInt(this.key.substring(dash + 1))) - 1;
    }

    /** The same settings on another effect; its own place, unless the player had chosen one. */
    public Particles with(ParticleEffects.Effect effect) {
        ParticleEffects.Effect before = ParticleEffects.byId(this.id);
        boolean moved = before != null && before.shape() != this.shape;
        return new Particles(this.key, effect.id(), true, effect.color(), this.density,
                moved ? this.shape : effect.shape());
    }

    public Particles withColor(int rgb) {
        return new Particles(this.key, this.id, this.visible, rgb & 0xFFFFFF, this.density, this.shape);
    }

    public Particles withDensity(int density) {
        return new Particles(this.key, this.id, this.visible, this.color, density, this.shape);
    }

    public Particles withShape(ParticleEffects.Shape shape) {
        return new Particles(this.key, this.id, this.visible, this.color, this.density, shape);
    }

    /** The effects of a document that this version of the mod can draw. */
    public static List<Particles> read(JsonObject document) {
        List<Particles> read = new ArrayList<>();
        for (JsonElement element : entries(document)) {
            ParticleEffects.Effect effect = effect(element);
            if (effect != null && read.size() < MAX) {
                read.add(read(element.getAsJsonObject(), effect, read));
            }
        }
        return List.copyOf(read);
    }

    private static Particles read(JsonObject entry, ParticleEffects.Effect effect, List<Particles> others) {
        JsonElement visible = entry.get("visible");
        boolean hidden = visible != null && visible.isJsonPrimitive()
                && visible.getAsJsonPrimitive().isBoolean() && !visible.getAsBoolean();
        ParticleEffects.Shape shape = ParticleEffects.Shape.byId(text(entry, "shape"));
        int density = switch (text(entry, "density")) {
            case "1" -> 1;
            case "3" -> 3;
            default -> 2;
        };
        String key = text(entry, "key");
        return new Particles(key.matches("particles(-[0-9]{1,6})?") && !taken(others, key) ? key : freeKey(others),
                effect.id(), !hidden, Rgb.parse(text(entry, "color")).orElse(effect.color()),
                density, shape == null ? effect.shape() : shape);
    }

    /**
     * A copy of {@code document} with these effects in place of those it had. One this
     * version does not know stays, and so does what it does not know of one it does.
     */
    public static JsonObject put(JsonObject document, List<Particles> chosen) {
        JsonObject copy = document.deepCopy();
        Map<String, JsonObject> known = new HashMap<>();
        JsonArray unknown = new JsonArray();
        for (JsonElement element : entries(copy)) {
            if (effect(element) == null) {
                unknown.add(element);
            } else {
                known.putIfAbsent(text(element.getAsJsonObject(), "key"), element.getAsJsonObject());
            }
        }
        JsonArray entries = new JsonArray();
        for (Particles one : chosen) {
            JsonObject before = known.get(one.key);
            entries.add(one.write(before != null && one.id.equals(text(before, "id")) ? before : new JsonObject()));
        }
        entries.addAll(unknown);
        copy.remove(FIELD);
        if (entries.size() > 0) {
            copy.add(FIELD, entries);
        }
        return copy;
    }

    private JsonObject write(JsonObject entry) {
        entry.addProperty("key", this.key);
        entry.addProperty("id", this.id);
        entry.addProperty("visible", this.visible);
        entry.addProperty("color", Rgb.format(this.color));
        entry.addProperty("density", this.density);
        entry.addProperty("shape", this.shape.id());
        return entry;
    }

    private static JsonArray entries(JsonObject document) {
        return document.get(FIELD) instanceof JsonArray array ? array : new JsonArray();
    }

    private static ParticleEffects.Effect effect(JsonElement element) {
        return element instanceof JsonObject entry ? ParticleEffects.byId(text(entry, "id")) : null;
    }

    private static String text(JsonObject entry, String key) {
        JsonElement value = entry.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }
}
