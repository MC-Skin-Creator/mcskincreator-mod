/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.project.ElementLayer;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.LayerLabel;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SkinProject;

/**
 * A project, in the one shape the server accepts.
 *
 * <p>It is the same document everywhere it travels: {@code POST /api/v1/textures} and
 * {@code /api/v1/thumbnails} compose it, {@code PUT /api/v1/skins/{id}} stores it, and
 * a stored one comes back through {@link #read} — so the editor and the site read each
 * other's skins rather than two dialects of the same thing.
 *
 * <p>The server's {@code ProjectValidator} is the authority on the format, and three
 * of its rules are not guessable, each of them silent when broken:
 *
 * <ul>
 *   <li>the model is <strong>{@code slim}</strong>, a boolean at the top level, not a
 *       {@code model} string;</li>
 *   <li>a layer names its element with <strong>{@code cat}</strong> and
 *       <strong>{@code preset}</strong>;</li>
 *   <li>the numbers are <strong>factors</strong>, not percentages: opacity runs 0 to 1,
 *       {@code sat} 0 to 2 and {@code lum} -1 to 1, while the sliders of this mod are
 *       whole percentages. {@link Layer} keeps the percentages, this class converts.</li>
 * </ul>
 *
 * <p>A drawing layer is {@code kind: paint}: its 64 by 64 RGBA pixels in base64 under
 * {@code paint}, and its label in the four fields {@link LayerLabel} keeps. What the site
 * writes that is not read here is {@code id}, {@code sel} and {@code seq}: the handles and
 * the selection of one editing session, which its reader draws again when they are absent.
 * Any other field this class does not know is kept beside the project or the layer it was
 * found on, and written back with it.
 *
 * <p>Hidden layers are written out like any other, carrying {@code visible: false}: the
 * server skips them when it composes, and a project that dropped them would come back
 * from storage with layers missing.
 */
public final class ProjectJson {
    /** The only document version the server knows. */
    public static final int VERSION = 1;

    /**
     * The regions the server accepts. A catalogue region outside this set is left out
     * rather than sent: the validator refuses an unknown one, and the site's own reader
     * falls back to {@code base}.
     */
    private static final Set<String> REGIONS = Set.of("base", "head", "torso", "arms", "legs");

    /** The fields of a document, then of each kind of layer, that are read or left out on purpose. */
    private static final Set<String> KNOWN = Set.of("v", "slim", "sel", "seq", "layers");
    private static final Set<String> KNOWN_ELEMENT = Set.of("id", "kind", "cat", "preset", "name",
            "region", "visible", "opacity", "colors", "adj");
    private static final Set<String> KNOWN_DRAWING = Set.of("id", "kind", "paint", "name", "nameKey",
            "nameNum", "dup", "region", "visible", "opacity", "adj");
    private static final Set<String> KNOWN_ADJUSTMENTS = Set.of("hue", "sat", "lum");
    /** What the site writes on every layer, and says nothing while it is empty. */
    private static final Set<String> OFTEN_EMPTY = Set.of("cat", "preset", "colors", "nameKey",
            "nameNum", "dup");

    /** Nulls are kept: only a field the mod does not know can hold one. */
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private ProjectJson() {
    }

    /** The whole project, bottom to top: what is composed, and what is stored. */
    public static String project(SkinProject project) {
        JsonArray layers = new JsonArray();
        for (Layer layer : project.layers()) {
            layers.add(layer(layer));
        }
        JsonObject document = document(project.isSlim(), layers);
        merge(project.extras(), document);
        return GSON.toJson(document);
    }

    /** A project holding nothing but {@code itemId} of {@code categoryId}. */
    public static String singlePreset(String categoryId, String itemId, boolean slim) {
        JsonArray layers = new JsonArray();
        layers.add(preset(categoryId, itemId));
        return GSON.toJson(document(slim, layers));
    }

    private static JsonObject document(boolean slim, JsonArray layers) {
        JsonObject body = new JsonObject();
        body.addProperty("v", VERSION);
        body.addProperty("slim", slim);
        body.add("layers", layers);
        return body;
    }

    /**
     * One layer.
     *
     * <p>Fields left at their default are left out — the server fills them in, and a
     * body carrying only what was actually changed is the one that stays readable when
     * something is refused by path.
     */
    private static JsonObject layer(Layer layer) {
        JsonObject entry;
        if (layer instanceof PaintLayer paint) {
            entry = paint(paint);
        } else {
            ElementLayer element = (ElementLayer) layer;
            entry = preset(element.categoryId(), element.itemId());
            entry.addProperty("name", element.name().getString());
            Map<String, Integer> colors = element.changedColors();
            if (!colors.isEmpty()) {
                JsonObject table = new JsonObject();
                colors.forEach((key, rgb) -> table.addProperty(key, Rgb.format(rgb)));
                entry.add("colors", table);
            }
        }
        if (REGIONS.contains(layer.region())) {
            entry.addProperty("region", layer.region());
        }
        if (!layer.visible()) {
            entry.addProperty("visible", false);
        }
        if (layer.opacity() != 100) {
            entry.addProperty("opacity", factor(layer.opacity()));
        }
        // Never in part: the site reads the three numbers whenever the table is there.
        if (!layer.isUnadjusted() || layer.extras().has("adj")) {
            JsonObject adjustments = new JsonObject();
            adjustments.addProperty("hue", layer.hue());
            adjustments.addProperty("sat", factor(layer.saturation()));
            adjustments.addProperty("lum", factor(layer.brightness()));
            entry.add("adj", adjustments);
        }
        merge(layer.extras(), entry);
        return entry;
    }

    /** Adds what was kept aside to what is written, table by table, replacing nothing. */
    private static void merge(JsonObject extras, JsonObject into) {
        for (Map.Entry<String, JsonElement> extra : extras.entrySet()) {
            JsonElement written = into.get(extra.getKey());
            if (written == null) {
                into.add(extra.getKey(), extra.getValue());
            } else if (written.isJsonObject() && extra.getValue().isJsonObject()) {
                merge(extra.getValue().getAsJsonObject(), written.getAsJsonObject());
            }
        }
    }

    /** The fields of {@code json} outside {@code known}. */
    private static JsonObject extras(JsonObject json, Set<String> known) {
        JsonObject extras = new JsonObject();
        for (Map.Entry<String, JsonElement> field : json.entrySet()) {
            if (!known.contains(field.getKey())
                    && !(OFTEN_EMPTY.contains(field.getKey()) && saysNothing(field.getValue()))) {
                extras.add(field.getKey(), field.getValue());
            }
        }
        return extras;
    }

    private static boolean saysNothing(JsonElement value) {
        return value.isJsonNull()
                || value.isJsonObject() && value.getAsJsonObject().entrySet().isEmpty()
                || value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber() && value.getAsDouble() == 0;
    }

    private static JsonObject paint(PaintLayer layer) {
        JsonObject entry = new JsonObject();
        entry.addProperty("kind", "paint");
        LayerLabel label = layer.label();
        entry.addProperty("name", label.text());
        if (!label.key().isEmpty()) {
            entry.addProperty("nameKey", label.key());
        }
        if (label.number() != 0) {
            entry.addProperty("nameNum", label.number());
        }
        if (label.copies() != 0) {
            entry.addProperty("dup", label.copies());
        }
        entry.addProperty("paint", Base64.getEncoder().encodeToString(layer.pixels()));
        return entry;
    }

    private static JsonObject preset(String categoryId, String itemId) {
        JsonObject entry = new JsonObject();
        entry.addProperty("kind", "preset");
        entry.addProperty("cat", categoryId);
        entry.addProperty("preset", itemId);
        return entry;
    }

    /** A whole percentage as the factor the server reads. */
    private static double factor(int percent) {
        return percent / 100.0;
    }

    private static int percent(JsonObject json, String key, int fallback) {
        return (int) Math.round(number(json, key, fallback / 100.0) * 100);
    }

    private static double number(JsonObject json, String key, double fallback) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
                ? value.getAsDouble()
                : fallback;
    }

    /**
     * Reads a stored project back into the editor.
     *
     * <p>An element the catalogue no longer carries is skipped rather than refused: the
     * catalogue loses entries — a texture recut, a source unpublished — and a skin saved
     * last month should open with the layers that are still there instead of not
     * opening at all. How many were dropped is the return value, so the screen can say
     * so.
     *
     * <p>A drawing layer whose pixels cannot be read is dropped the same way and counted
     * the same.
     *
     * <p>The layers come back in the order they are written in, whatever they are: the
     * stack is free, so a skin saved over a drawing must not sink back under it.
     *
     * @return how many layers of the document could not be restored
     */
    public static int read(JsonObject document, SkinProject into, Catalog catalog, String languageCode) {
        into.clear();
        into.setModel(bool(document, "slim") ? SkinModel.SLIM : SkinModel.WIDE);
        into.setExtras(extras(document, KNOWN));

        JsonElement layers = document.get("layers");
        if (layers == null || !layers.isJsonArray()) {
            return 0;
        }

        int dropped = 0;
        for (JsonElement element : layers.getAsJsonArray()) {
            if (!element.isJsonObject() || !restore(element.getAsJsonObject(), into, catalog, languageCode)) {
                dropped++;
            }
        }
        into.select(null);
        return dropped;
    }

    /** The categories a stored project draws from: whose pixels it takes to show it. */
    public static Set<String> categories(JsonObject document) {
        Set<String> categories = new LinkedHashSet<>();
        JsonElement layers = document.get("layers");
        if (layers != null && layers.isJsonArray()) {
            for (JsonElement layer : layers.getAsJsonArray()) {
                if (layer.isJsonObject() && !string(layer.getAsJsonObject(), "cat").isEmpty()) {
                    categories.add(string(layer.getAsJsonObject(), "cat"));
                }
            }
        }
        return categories;
    }

    /** How many layers a stored project has, those the catalogue has dropped included. */
    public static int layerCount(JsonObject document) {
        JsonElement layers = document.get("layers");
        return layers != null && layers.isJsonArray() ? layers.getAsJsonArray().size() : 0;
    }

    /** @return false when the layer is not one the mod can put back */
    private static boolean restore(JsonObject entry, SkinProject into, Catalog catalog, String languageCode) {
        Layer layer = switch (string(entry, "kind")) {
            case "preset" -> element(entry, catalog, languageCode);
            case "paint" -> paint(entry);
            default -> null;
        };
        if (layer == null || !into.addOnTop(layer)) {
            return false;
        }
        layer.setVisible(!entry.has("visible") || bool(entry, "visible"));
        layer.setOpacity(percent(entry, "opacity", 100));

        JsonObject extras = extras(entry, layer instanceof PaintLayer ? KNOWN_DRAWING : KNOWN_ELEMENT);
        JsonElement adjustments = entry.get("adj");
        if (adjustments != null && adjustments.isJsonObject()) {
            JsonObject adj = adjustments.getAsJsonObject();
            layer.setHue((int) Math.round(number(adj, "hue", 0)));
            layer.setSaturation(percent(adj, "sat", 100));
            layer.setBrightness(percent(adj, "lum", 0));
            JsonObject unknown = extras(adj, KNOWN_ADJUSTMENTS);
            if (!unknown.entrySet().isEmpty()) {
                extras.add("adj", unknown);
            }
        }
        if (layer instanceof ElementLayer element) {
            JsonObject colors = colors(entry, element);
            if (!colors.entrySet().isEmpty()) {
                extras.add("colors", colors);
            }
        }
        layer.setExtras(extras);
        return true;
    }

    /** @return the layer, or null when the catalogue no longer carries its element */
    private static ElementLayer element(JsonObject entry, Catalog catalog, String languageCode) {
        CatalogCategory category = catalog.category(string(entry, "cat")).orElse(null);
        if (category == null) {
            return null;
        }
        CatalogItem item = item(entry, catalog);
        if (item == null) {
            return null;
        }
        return new ElementLayer(category, item, languageCode);
    }

    /**
     * Gives the element the colours its layer was saved in.
     *
     * @return the ones it has no key for: nothing is recoloured by them, and they are kept
     */
    private static JsonObject colors(JsonObject entry, ElementLayer layer) {
        JsonObject unknown = new JsonObject();
        JsonElement colors = entry.get("colors");
        if (colors == null || !colors.isJsonObject()) {
            return unknown;
        }
        for (Map.Entry<String, JsonElement> color : colors.getAsJsonObject().entrySet()) {
            OptionalInt rgb = Rgb.parse(sixDigits(string(colors.getAsJsonObject(), color.getKey())));
            if (rgb.isEmpty() || !layer.setColor(color.getKey(), rgb.getAsInt())) {
                unknown.add(color.getKey(), color.getValue());
            }
        }
        return unknown;
    }

    /** {@code #rgb} and {@code #rrggbbaa} as the {@code #rrggbb} the site recolours by. */
    private static String sixDigits(String color) {
        if (color.length() == 4) {
            return color.replaceAll("([0-9a-fA-F])", "$1$1");
        }
        return color.length() == 9 ? color.substring(0, 7) : color;
    }

    /**
     * A stored document as the file handed to the player, which the site opens too.
     *
     * <p>Every colour of every element is written, moved or not: the site offers the colours
     * a layer lists and no other, so one left out could no longer be changed over there. The
     * rest is the document as it is stored, down to a layer the catalogue has dropped.
     */
    public static String file(JsonObject document, Catalog catalog) {
        JsonObject file = document.deepCopy();
        JsonElement layers = file.get("layers");
        if (layers != null && layers.isJsonArray()) {
            for (JsonElement entry : layers.getAsJsonArray()) {
                if (entry.isJsonObject()) {
                    listColors(entry.getAsJsonObject(), catalog);
                }
            }
        }
        return new GsonBuilder().serializeNulls().disableHtmlEscaping().setPrettyPrinting().create().toJson(file);
    }

    private static void listColors(JsonObject entry, Catalog catalog) {
        CatalogItem item = "preset".equals(string(entry, "kind")) ? item(entry, catalog) : null;
        if (item == null) {
            return;
        }
        JsonObject colors = new JsonObject();
        item.colors().forEach((key, rgb) -> colors.addProperty(key, Rgb.format(rgb)));
        JsonElement chosen = entry.get("colors");
        if (chosen != null && chosen.isJsonObject()) {
            chosen.getAsJsonObject().entrySet().forEach(color -> colors.add(color.getKey(), color.getValue()));
        }
        entry.add("colors", colors);
    }

    /** @return the element a layer names, or null when the catalogue does not carry it */
    private static CatalogItem item(JsonObject entry, Catalog catalog) {
        String itemId = string(entry, "preset");
        return catalog.category(string(entry, "cat")).stream()
                .flatMap(category -> category.items().stream())
                .filter(candidate -> candidate.id().equals(itemId))
                .findFirst()
                .orElse(null);
    }

    /** @return the layer, or null when its pixels are missing, cut short or not base64 */
    private static PaintLayer paint(JsonObject entry) {
        byte[] pixels;
        try {
            pixels = Base64.getDecoder().decode(string(entry, "paint"));
        } catch (IllegalArgumentException unreadable) {
            return null;
        }
        if (pixels.length != PaintLayer.BYTES) {
            return null;
        }
        String region = string(entry, "region");
        return new PaintLayer(new LayerLabel(string(entry, "name"), string(entry, "nameKey"),
                (int) number(entry, "nameNum", 0), (int) number(entry, "dup", 0)),
                REGIONS.contains(region) ? region : "base", pixels);
    }

    private static String string(JsonObject json, String key) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                ? value.getAsString()
                : "";
    }

    private static boolean bool(JsonObject json, String key) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive()
                && value.getAsJsonPrimitive().isBoolean() && value.getAsBoolean();
    }
}
