/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.motion;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * The effect that runs over one layer, and how the project's document says so, on the layer:
 * {@code "motion": {"effect": "flames", "speed": 1, "strength": 0.8}}.
 *
 * @param speed    times the effect's own pace
 * @param strength from 0 to 1
 */
public record Motion(Effect effect, double speed, double strength) {
    /** The field of a layer. */
    public static final String FIELD = "motion";

    /** Pictures per second: the game's own tick. */
    public static final int FRAMES_PER_SECOND = 20;

    public static final double MIN_SPEED = 0.25;
    public static final double MAX_SPEED = 3;

    /** The effects, in the order they are offered. The identifiers and the cycles are the site's. */
    public enum Effect {
        FLAMES("flames", 48), RAINBOW("rainbow", 80), STARS("stars", 120), SHINE("shine", 60), PULSE("pulse", 40);

        private final String id;
        private final int cycle;

        Effect(String id, int cycle) {
            this.id = id;
            this.cycle = cycle;
        }

        public String id() {
            return this.id;
        }

        /** How many pictures one cycle takes at speed 1. */
        public int cycle() {
            return this.cycle;
        }

        static Effect byId(String id) {
            for (Effect effect : values()) {
                if (effect.id.equals(id)) {
                    return effect;
                }
            }
            return null;
        }
    }

    public Motion {
        speed = Math.max(MIN_SPEED, Math.min(MAX_SPEED, speed));
        strength = Math.max(0, Math.min(1, strength));
    }

    /** One just picked. */
    public static Motion of(Effect effect) {
        return new Motion(effect, 1, 0.8);
    }

    /** @return what a layer's fields say, or null for a still layer and for an effect this version does not know */
    public static Motion read(JsonObject fields) {
        return parse(fields.get(FIELD));
    }

    /** One effect, written as {@link #json} writes it, or null. */
    static Motion parse(JsonElement json) {
        if (!(json instanceof JsonObject motion)) {
            return null;
        }
        JsonElement id = motion.get("effect");
        Effect effect = id != null && id.isJsonPrimitive() ? Effect.byId(id.getAsString()) : null;
        return effect == null ? null : new Motion(effect, number(motion, "speed", 1), number(motion, "strength", 0.8));
    }

    /** A copy of a layer's fields with this effect, or with none when {@code motion} is null. */
    public static JsonObject put(JsonObject fields, Motion motion) {
        JsonObject copy = fields.deepCopy();
        copy.remove(FIELD);
        if (motion != null) {
            copy.add(FIELD, motion.json());
        }
        return copy;
    }

    JsonObject json() {
        JsonObject entry = new JsonObject();
        entry.addProperty("effect", this.effect.id);
        entry.addProperty("speed", this.speed);
        entry.addProperty("strength", this.strength);
        return entry;
    }

    /** The number of the picture to show at {@code millis} of the computer's clock. */
    static long frame(long millis) {
        return Math.floorDiv(millis * FRAMES_PER_SECOND, 1000L);
    }

    /** Where the effect stands at the n-th picture, from 0 to 1. */
    double phase(long frame) {
        double cycles = frame * this.speed / this.effect.cycle;
        return cycles - Math.floor(cycles);
    }

    private static double number(JsonObject json, String key, double fallback) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
                ? value.getAsDouble() : fallback;
    }
}
