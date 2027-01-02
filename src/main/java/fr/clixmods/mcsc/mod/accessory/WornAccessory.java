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
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.sharing.SharedJson;

/**
 * An accessory as a character wears it, and how a project's document says so:
 * {@code "accessories": [{"id": "santa-hat", "visible": true, "colors": {"main": "#c4282c"}}]}.
 *
 * @param colors every colour key of the accessory, chosen or not
 */
public record WornAccessory(String id, boolean visible, Map<String, Integer> colors) {
    /** The field of a project, beside its layers. */
    public static final String FIELD = "accessories";

    // What another player may send: more than is worn today, and far less than would weigh.
    private static final int MAX_SHARED = 8;
    private static final int MAX_SHARED_COLORS = 8;
    private static final Pattern SHARED_ID = Pattern.compile("[a-z0-9-]{1,48}");
    private static final Pattern SHARED_KEY = Pattern.compile("[a-zA-Z0-9_-]{1,32}");
    private static final Pattern SHARED_COLOR = Pattern.compile("#[0-9a-fA-F]{6}");

    public WornAccessory {
        colors = Map.copyOf(colors);
    }

    /** One just picked: seen, and in its own colours. */
    public static WornAccessory of(Accessories.Accessory accessory) {
        return new WornAccessory(accessory.id(), true, accessory.colors());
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

    /**
     * A copy of {@code document} wearing {@code chosen} in {@code slot}, or nothing there
     * when it is null. What the mod does not know stays as it was written.
     */
    public static JsonObject put(JsonObject document, String slot, WornAccessory chosen) {
        JsonArray entries = new JsonArray();
        for (JsonElement element : entries(document)) {
            Accessories.Accessory accessory = accessory(element);
            if (accessory == null || !accessory.slot().equals(slot)) {
                entries.add(element.deepCopy());
            }
        }
        if (chosen != null) {
            entries.add(chosen.json());
        }
        JsonObject copy = document.deepCopy();
        copy.remove(FIELD);
        if (entries.size() > 0) {
            copy.add(FIELD, entries);
        }
        return copy;
    }

    /** What to tell the other players of a server, or null when there is nothing to. */
    static JsonArray share(List<WornAccessory> worn) {
        JsonArray entries = new JsonArray();
        visible(worn).forEach(one -> entries.add(one.json()));
        return entries.size() == 0 ? null : entries;
    }

    /**
     * What another player sent, rebuilt from its identifiers and its colours. A hat this
     * version does not know stays, for the players who have a later one.
     */
    public static JsonElement checkShared(JsonElement sent) {
        if (!(sent instanceof JsonArray array)) {
            return null;
        }
        JsonArray entries = new JsonArray();
        for (JsonElement element : array) {
            String id = element instanceof JsonObject entry ? SharedJson.text(entry.get("id"), SHARED_ID) : null;
            if (id == null || entries.size() == MAX_SHARED) {
                continue;
            }
            JsonObject clean = new JsonObject();
            clean.addProperty("id", id);
            JsonObject colors = new JsonObject();
            if (element.getAsJsonObject().get("colors") instanceof JsonObject chosen) {
                for (Map.Entry<String, JsonElement> color : chosen.entrySet()) {
                    String rgb = SharedJson.text(color.getValue(), SHARED_COLOR);
                    if (rgb != null && SHARED_KEY.matcher(color.getKey()).matches()
                            && colors.size() < MAX_SHARED_COLORS) {
                        colors.addProperty(color.getKey(), rgb);
                    }
                }
            }
            clean.add("colors", colors);
            entries.add(clean);
        }
        return entries.size() == 0 ? null : entries;
    }

    /** Those of a checked field that this version can draw. */
    public static List<WornAccessory> readShared(JsonElement checked) {
        JsonObject document = new JsonObject();
        document.add(FIELD, checked);
        return read(document);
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
