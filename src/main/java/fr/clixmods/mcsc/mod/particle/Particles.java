/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.particle;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.catalog.Rgb;

/**
 * The particles around a character, and how a project's document says so:
 * {@code "particles": {"id": "snow", "visible": true, "color": "#dcefff", "density": 2, "shape": "around"}}.
 *
 * @param density 1 to 3
 */
public record Particles(String id, boolean visible, int color, int density, ParticleEffects.Shape shape) {
    /** The field of a project, beside its layers. */
    public static final String FIELD = "particles";

    public static final int DENSITIES = 3;

    /** An effect just picked: seen, in its own colour and at its own place. */
    public static Particles of(ParticleEffects.Effect effect) {
        return new Particles(effect.id(), true, effect.color(), 2, effect.shape());
    }

    /** The same settings on another effect; its own place, unless the player had chosen one. */
    public Particles with(ParticleEffects.Effect effect) {
        ParticleEffects.Effect before = ParticleEffects.byId(this.id);
        boolean moved = before != null && before.shape() != this.shape;
        return new Particles(effect.id(), true, effect.color(), this.density, moved ? this.shape : effect.shape());
    }

    public Particles withColor(int rgb) {
        return new Particles(this.id, this.visible, rgb & 0xFFFFFF, this.density, this.shape);
    }

    public Particles withDensity(int density) {
        return new Particles(this.id, this.visible, this.color, density, this.shape);
    }

    public Particles withShape(ParticleEffects.Shape shape) {
        return new Particles(this.id, this.visible, this.color, this.density, shape);
    }

    /** @return null when the document has none, or one this version of the mod cannot draw */
    public static Particles read(JsonObject document) {
        if (!(document.get(FIELD) instanceof JsonObject entry)) {
            return null;
        }
        ParticleEffects.Effect effect = ParticleEffects.byId(text(entry, "id"));
        if (effect == null) {
            return null;
        }
        JsonElement visible = entry.get("visible");
        boolean hidden = visible != null && visible.isJsonPrimitive()
                && visible.getAsJsonPrimitive().isBoolean() && !visible.getAsBoolean();
        ParticleEffects.Shape shape = ParticleEffects.Shape.byId(text(entry, "shape"));
        int density = switch (text(entry, "density")) {
            case "1" -> 1;
            case "3" -> 3;
            default -> 2;
        };
        return new Particles(effect.id(), !hidden, Rgb.parse(text(entry, "color")).orElse(effect.color()),
                density, shape == null ? effect.shape() : shape);
    }

    /**
     * A copy of {@code document} with these particles, or with none when {@code chosen} is
     * null. What else the same effect says there stays as it was written.
     */
    public static JsonObject put(JsonObject document, Particles chosen) {
        JsonObject copy = document.deepCopy();
        JsonElement before = copy.remove(FIELD);
        if (chosen != null) {
            JsonObject entry = before instanceof JsonObject known && chosen.id.equals(text(known, "id"))
                    ? known : new JsonObject();
            entry.addProperty("id", chosen.id);
            entry.addProperty("visible", chosen.visible);
            entry.addProperty("color", Rgb.format(chosen.color));
            entry.addProperty("density", chosen.density);
            entry.addProperty("shape", chosen.shape.id());
            copy.add(FIELD, entry);
        }
        return copy;
    }

    private static String text(JsonObject entry, String key) {
        JsonElement value = entry.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }
}
