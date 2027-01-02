/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.catalog.Rgb;

/**
 * An accessory as a character wears it, and how a project's document says so:
 * {@code "accessories": [{"id": "santa-hat", "visible": true, "colors": {"main": "#c4282c"}}]}.
 *
 * @param colors every colour key of the accessory, chosen or not
 */
public record WornAccessory(String id, boolean visible, Map<String, Integer> colors) {
    /** The field of a project, beside its layers. */
    public static final String FIELD = "accessories";

    public WornAccessory {
        colors = Map.copyOf(colors);
    }

    /** One just picked: seen, and in its own colours. */
    public static WornAccessory of(Accessories.Accessory accessory) {
        return new WornAccessory(accessory.id(), true, accessory.colors());
    }

    public WornAccessory withVisible(boolean visible) {
        return new WornAccessory(this.id, visible, this.colors);
    }

    public WornAccessory withColor(String key, int rgb) {
        Map<String, Integer> changed = new LinkedHashMap<>(this.colors);
        changed.put(key, rgb & 0xFFFFFF);
        return new WornAccessory(this.id, this.visible, changed);
    }

    /**
     * The accessories of a document that this version of the mod can draw, one per slot.
     * Anything else in there is passed over: the site may know hats this mod does not.
     */
    public static List<WornAccessory> read(JsonObject document) {
        List<WornAccessory> worn = new ArrayList<>();
        List<String> slots = new ArrayList<>();
        for (JsonElement element : entries(document)) {
            Accessories.Accessory accessory = accessory(element);
            if (accessory == null || slots.contains(accessory.slot())) {
                continue;
            }
            slots.add(accessory.slot());
            JsonObject entry = element.getAsJsonObject();
            Map<String, Integer> colors = new LinkedHashMap<>(accessory.colors());
            if (entry.get("colors") instanceof JsonObject chosen) {
                colors.replaceAll((key, rgb) -> color(chosen.get(key), rgb));
            }
            JsonElement visible = entry.get("visible");
            boolean hidden = visible != null && visible.isJsonPrimitive()
                    && visible.getAsJsonPrimitive().isBoolean() && !visible.getAsBoolean();
            worn.add(new WornAccessory(accessory.id(), !hidden, colors));
        }
        return List.copyOf(worn);
    }

    /** Those of {@code worn} that are to be drawn. */
    public static List<WornAccessory> visible(List<WornAccessory> worn) {
        return worn.stream().filter(WornAccessory::visible).toList();
    }

    /** Whether one of {@code worn} is seen in {@code slot}. */
    public static boolean covers(List<WornAccessory> worn, String slot) {
        return worn.stream().anyMatch(one -> one.visible() && Accessories.byId(one.id()).slot().equals(slot));
    }

    /** Whether one of {@code worn} is seen above the head. */
    public static boolean crowned(List<WornAccessory> worn) {
        return worn.stream().anyMatch(one -> one.visible() && Accessories.byId(one.id()).onHead());
    }

    /**
     * A copy of {@code document} wearing {@code chosen} in {@code slot}, or nothing there
     * when it is null. What the mod does not know stays as it was written.
     */
    public static JsonObject put(JsonObject document, String slot, WornAccessory chosen) {
        JsonArray entries = new JsonArray();
        boolean placed = chosen == null;
        for (JsonElement element : entries(document)) {
            Accessories.Accessory accessory = accessory(element);
            if (accessory == null || !accessory.slot().equals(slot)) {
                entries.add(element.deepCopy());
            } else if (!placed) {
                // In the place of the one it replaces, as on the site.
                entries.add(chosen.json());
                placed = true;
            }
        }
        if (!placed) {
            entries.add(chosen.json());
        }
        JsonObject copy = document.deepCopy();
        copy.remove(FIELD);
        if (entries.size() > 0) {
            copy.add(FIELD, entries);
        }
        return copy;
    }

    private JsonObject json() {
        JsonObject entry = new JsonObject();
        entry.addProperty("id", this.id);
        entry.addProperty("visible", this.visible);
        JsonObject table = new JsonObject();
        this.colors.forEach((key, rgb) -> table.addProperty(key, Rgb.format(rgb)));
        entry.add("colors", table);
        return entry;
    }

    private static JsonArray entries(JsonObject document) {
        return document.get(FIELD) instanceof JsonArray array ? array : new JsonArray();
    }

    private static Accessories.Accessory accessory(JsonElement element) {
        if (!(element instanceof JsonObject entry)) {
            return null;
        }
        JsonElement id = entry.get("id");
        return id != null && id.isJsonPrimitive() ? Accessories.byId(id.getAsString()) : null;
    }

    private static int color(JsonElement value, int fallback) {
        OptionalInt rgb = value != null && value.isJsonPrimitive()
                ? Rgb.parse(value.getAsString()) : OptionalInt.empty();
        return rgb.orElse(fallback);
    }
}
