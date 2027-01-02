/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.catalog.Rgb;

/**
 * An accessory as a character wears it, and how a project's document says so:
 * {@code "accessories": [{"id": "santa-hat", "visible": true, "colors": {"main": "#c4282c"}}]}.
 *
 * <p>The list is the one on screen, topmost first. A project may hold several in one place,
 * and the same one twice: {@link #shown} says which of them are seen.
 *
 * @param key    this copy among the others: the id itself unless the document says otherwise,
 *               which it only does when there are several
 * @param colors every colour key of the accessory, chosen or not
 */
public record WornAccessory(String id, String key, boolean visible, Map<String, Integer> colors) {
    /** The field of a project, beside its layers. */
    public static final String FIELD = "accessories";
    /** What the site takes in one project. */
    public static final int MAX = 32;

    private static final String KEY = "key";
    private static final Pattern KEYS = Pattern.compile("[a-z0-9-]{1,80}");

    /** An entry of a document: as it was written, and what this version makes of it, or null. */
    private record Entry(JsonElement json, WornAccessory worn) {
    }

    public WornAccessory {
        colors = Map.copyOf(colors);
    }

    /** One just picked: seen, and in its own colours. */
    public static WornAccessory of(Accessories.Accessory accessory) {
        return new WornAccessory(accessory.id(), accessory.id(), true, accessory.colors());
    }

    public WornAccessory withVisible(boolean visible) {
        return new WornAccessory(this.id, this.key, visible, this.colors);
    }

    public WornAccessory withColors(Map<String, Integer> colors) {
        return new WornAccessory(this.id, this.key, this.visible, colors);
    }

    /** The same under the first key free among {@code others}: cape, then cape-2. */
    public WornAccessory among(List<WornAccessory> others) {
        List<String> taken = others.stream().map(WornAccessory::key).toList();
        return new WornAccessory(this.id, freeKey(this.id, taken), this.visible, this.colors);
    }

    private static String freeKey(String id, List<String> taken) {
        String key = id;
        for (int count = 2; taken.contains(key); count++) {
            key = id + "-" + count;
        }
        return key;
    }

    public WornAccessory withColor(String key, int rgb) {
        Map<String, Integer> changed = new LinkedHashMap<>(this.colors);
        changed.put(key, rgb & 0xFFFFFF);
        return withColors(changed);
    }

    /**
     * The accessories of a document that this version of the mod can draw, topmost first.
     * Anything else in there is passed over: the site may know hats this mod does not.
     */
    public static List<WornAccessory> read(JsonObject document) {
        return entries(document).stream().map(Entry::worn).filter(Objects::nonNull).toList();
    }

    private static List<Entry> entries(JsonObject document) {
        List<Entry> entries = new ArrayList<>();
        List<String> taken = new ArrayList<>();
        if (document.get(FIELD) instanceof JsonArray array) {
            for (JsonElement element : array) {
                WornAccessory worn = taken.size() < MAX ? one(element, taken) : null;
                if (worn != null) {
                    taken.add(worn.key());
                }
                entries.add(new Entry(element, worn));
            }
        }
        return entries;
    }

    private static WornAccessory one(JsonElement element, List<String> taken) {
        Accessories.Accessory accessory = accessory(element);
        if (accessory == null) {
            return null;
        }
        JsonObject entry = element.getAsJsonObject();
        Map<String, Integer> colors = new LinkedHashMap<>(accessory.colors());
        if (entry.get("colors") instanceof JsonObject chosen) {
            colors.replaceAll((key, rgb) -> color(chosen.get(key), rgb));
        }
        JsonElement visible = entry.get("visible");
        boolean hidden = visible != null && visible.isJsonPrimitive()
                && visible.getAsJsonPrimitive().isBoolean() && !visible.getAsBoolean();
        JsonElement written = entry.get(KEY);
        String key = written != null && written.isJsonPrimitive() ? written.getAsString() : "";
        if (!KEYS.matcher(key).matches() || taken.contains(key)) {
            key = freeKey(accessory.id(), taken);
        }
        return new WornAccessory(accessory.id(), key, !hidden, colors);
    }

    /**
     * Those of {@code worn} that are to be drawn: in each place the topmost that is not
     * hidden, since two hats would mix.
     */
    public static List<WornAccessory> shown(List<WornAccessory> worn) {
        List<WornAccessory> shown = new ArrayList<>();
        Set<String> taken = new HashSet<>();
        for (WornAccessory one : worn) {
            if (one.visible() && taken.add(Accessories.byId(one.id()).slot())) {
                shown.add(one);
            }
        }
        return List.copyOf(shown);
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
     * A copy of {@code document} where {@code chosen} takes the place of the copy that has its
     * key, or goes just above {@code above} when there is none - on top of all when that one is
     * not there either. What the mod does not know stays as it was written.
     */
    public static JsonObject put(JsonObject document, WornAccessory chosen, String above) {
        List<Entry> entries = entries(document);
        int at = indexOf(entries, chosen.key());
        if (at >= 0) {
            entries.set(at, new Entry(chosen.json(), chosen));
        } else {
            entries.add(Math.max(0, indexOf(entries, above)), new Entry(chosen.json(), chosen));
        }
        return with(document, entries);
    }

    /** A copy of {@code document} without the one that has this key. */
    public static JsonObject remove(JsonObject document, String key) {
        List<Entry> entries = entries(document);
        entries.removeIf(entry -> entry.worn() != null && entry.worn().key().equals(key));
        return with(document, entries);
    }

    /** A copy of {@code document} whose accessories follow {@code order}; the others stay put. */
    public static JsonObject sort(JsonObject document, List<String> order) {
        List<Entry> entries = entries(document);
        List<Entry> sorted = new ArrayList<>(entries.stream().filter(entry -> entry.worn() != null).toList());
        sorted.sort(Comparator.comparingInt(entry -> rank(order, entry.worn().key())));
        Iterator<Entry> next = sorted.iterator();
        entries.replaceAll(entry -> entry.worn() == null ? entry : next.next());
        return with(document, entries);
    }

    /** Where {@code key} comes in {@code order}; after all the others when it is not in it. */
    public static int rank(List<String> order, String key) {
        int at = order.indexOf(key);
        return at < 0 ? order.size() : at;
    }

    private static int indexOf(List<Entry> entries, String key) {
        for (int index = 0; index < entries.size(); index++) {
            WornAccessory worn = entries.get(index).worn();
            if (worn != null && worn.key().equals(key)) {
                return index;
            }
        }
        return -1;
    }

    private static JsonObject with(JsonObject document, List<Entry> entries) {
        JsonArray array = new JsonArray();
        for (Entry entry : entries) {
            JsonElement json = entry.json().deepCopy();
            // Two that had no key of their own are told apart from now on.
            if (entry.worn() != null && !entry.worn().key().equals(entry.worn().id())) {
                json.getAsJsonObject().addProperty(KEY, entry.worn().key());
            }
            array.add(json);
        }
        JsonObject copy = document.deepCopy();
        copy.remove(FIELD);
        if (array.size() > 0) {
            copy.add(FIELD, array);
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
