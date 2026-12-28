/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.text.Normalizer;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SkinProject;

/**
 * A project in a {@code .json} file: the one the site's "Save as .json" writes and opens.
 *
 * <p>A file is whatever somebody dropped on the window, so nothing in it is trusted. Its
 * weight is bounded before it is read and its depth before a tree is built from it, and then
 * every field is held to the rules of the site's own {@code ProjectValidator}. One that
 * breaks them is refused whole, with the layer and the field at fault, rather than opened
 * with a layer quietly bent into shape. An element the catalogue does not carry is not one
 * of those faults: {@link ProjectJson#read} counts it.
 */
public final class ProjectFile {
    public static final String EXTENSION = ".json";

    /** The heaviest file read: a full stack of drawings is 6.6 MB of it. */
    public static final int MAX_BYTES = 8 * 1024 * 1024;

    /** Tables within tables. A project goes four deep. */
    private static final int MAX_DEPTH = 32;

    private static final Set<String> REGIONS = Set.of("base", "head", "torso", "arms", "legs");
    private static final Pattern IDENTIFIER = Pattern.compile("[a-z0-9-]{1,80}");
    private static final Pattern COLOR_KEY = Pattern.compile("[A-Za-z0-9]{1,32}");
    private static final Pattern COLOR = Pattern.compile("#([0-9a-fA-F]{3}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})");
    private static final int MAX_NAME = 120;
    private static final int MAX_HANDLE = 64;

    private ProjectFile() {
    }

    public static JsonObject read(Path file) throws ProjectFileException {
        byte[] bytes;
        try (InputStream in = Files.newInputStream(file)) {
            // One byte past the limit is enough to know, whatever the file weighs.
            bytes = in.readNBytes(MAX_BYTES + 1);
        } catch (IOException cause) {
            throw new ProjectFileException(ProjectFileException.Reason.UNREADABLE, cause);
        }
        return read(bytes);
    }

    /** @return the document, which {@link ProjectJson#read} can then put on a stack */
    public static JsonObject read(byte[] file) throws ProjectFileException {
        if (file.length > MAX_BYTES) {
            throw new ProjectFileException(ProjectFileException.Reason.TOO_HEAVY, null);
        }
        JsonElement document = parse(new String(file, StandardCharsets.UTF_8));
        if (!document.isJsonObject() || !document.getAsJsonObject().has("layers")
                || !document.getAsJsonObject().get("layers").isJsonArray()) {
            throw new ProjectFileException(ProjectFileException.Reason.NOT_A_PROJECT, null);
        }
        check(document.getAsJsonObject());
        return document.getAsJsonObject();
    }

    private static JsonElement parse(String text) throws ProjectFileException {
        String json = text.startsWith("\uFEFF") ? text.substring(1) : text;
        try {
            measure(json);
            return JsonParser.parseString(json);
        } catch (IOException | RuntimeException cause) {
            throw new ProjectFileException(ProjectFileException.Reason.UNREADABLE, cause);
        }
    }

    /**
     * Walks the text once without building anything. The tree would be read, copied and
     * written by calls within calls, which a file nested deep enough turns into a crash.
     */
    private static void measure(String json) throws IOException {
        JsonReader reader = new JsonReader(new StringReader(json));
        int depth = 0;
        for (JsonToken next = reader.peek(); next != JsonToken.END_DOCUMENT; next = reader.peek()) {
            switch (next) {
                case BEGIN_ARRAY -> {
                    reader.beginArray();
                    depth++;
                }
                case BEGIN_OBJECT -> {
                    reader.beginObject();
                    depth++;
                }
                case END_ARRAY -> {
                    reader.endArray();
                    depth--;
                }
                case END_OBJECT -> {
                    reader.endObject();
                    depth--;
                }
                case NAME -> reader.nextName();
                default -> reader.skipValue();
            }
            if (depth > MAX_DEPTH) {
                throw new IOException("nested more than " + MAX_DEPTH + " deep");
            }
        }
    }

    // ------------------------------------------------------------------ the rules

    private static void check(JsonObject project) throws ProjectFileException {
        if (project.has("v") && !within(project.get("v"), ProjectJson.VERSION, ProjectJson.VERSION)) {
            throw new ProjectFileException(ProjectFileException.Reason.VERSION, null);
        }
        if (project.has("slim") && !isBoolean(project.get("slim"))) {
            throw new ProjectFileException(ProjectFileException.Reason.NOT_A_PROJECT, null);
        }
        JsonArray layers = project.getAsJsonArray("layers");
        if (layers.size() == 0) {
            throw new ProjectFileException(ProjectFileException.Reason.EMPTY, null);
        }
        if (layers.size() > SkinProject.MAX_LAYERS) {
            throw ProjectFileException.tooManyLayers(layers.size());
        }
        for (int index = 0; index < layers.size(); index++) {
            String fault = fault(layers.get(index));
            if (fault != null) {
                throw ProjectFileException.layer(index + 1, fault);
            }
        }
    }

    /** @return the field of the layer that breaks the rules, or null when none does */
    private static String fault(JsonElement element) {
        if (!element.isJsonObject()) {
            return "kind";
        }
        JsonObject layer = element.getAsJsonObject();
        String kind = text(layer.get("kind"));
        if (!"preset".equals(kind) && !"paint".equals(kind)) {
            return "kind";
        }
        if (layer.has("id") && !isShortText(layer.get("id"), MAX_HANDLE)) {
            return "id";
        }
        if (isSet(layer, "name") && !isShortText(layer.get("name"), MAX_NAME)) {
            return "name";
        }
        if (isSet(layer, "nameKey") && !isShortText(layer.get("nameKey"), MAX_NAME)) {
            return "nameKey";
        }
        for (String count : new String[] {"nameNum", "dup"}) {
            if (isSet(layer, count) && !within(layer.get(count), 0, Integer.MAX_VALUE)) {
                return count;
            }
        }
        if (isSet(layer, "region") && !REGIONS.contains(text(layer.get("region")))) {
            return "region";
        }
        if (layer.has("visible") && !isBoolean(layer.get("visible"))) {
            return "visible";
        }
        if (layer.has("opacity") && !within(layer.get("opacity"), 0, 1)) {
            return "opacity";
        }
        if (isSet(layer, "adj") && !areAdjustments(layer.get("adj"))) {
            return "adj";
        }
        if (isSet(layer, "colors") && !areColors(layer.get("colors"))) {
            return "colors";
        }
        if ("paint".equals(kind)) {
            return isDrawing(layer.get("paint")) ? null : "paint";
        }
        if (!IDENTIFIER.matcher(text(layer.get("cat"))).matches()) {
            return "cat";
        }
        return IDENTIFIER.matcher(text(layer.get("preset"))).matches() ? null : "preset";
    }

    private static boolean areAdjustments(JsonElement element) {
        if (!element.isJsonObject()) {
            return false;
        }
        JsonObject adjustments = element.getAsJsonObject();
        return (!adjustments.has("hue") || within(adjustments.get("hue"), -180, 180))
                && (!adjustments.has("sat") || within(adjustments.get("sat"), 0, 2))
                && (!adjustments.has("lum") || within(adjustments.get("lum"), -1, 1));
    }

    private static boolean areColors(JsonElement element) {
        if (!element.isJsonObject()) {
            return false;
        }
        for (Map.Entry<String, JsonElement> color : element.getAsJsonObject().entrySet()) {
            if (!COLOR_KEY.matcher(color.getKey()).matches()
                    || !COLOR.matcher(text(color.getValue())).matches()) {
                return false;
            }
        }
        return true;
    }

    private static boolean isDrawing(JsonElement element) {
        try {
            return Base64.getDecoder().decode(text(element)).length == PaintLayer.BYTES;
        } catch (IllegalArgumentException unreadable) {
            return false;
        }
    }

    private static boolean isSet(JsonObject json, String key) {
        return json.has(key) && !json.get(key).isJsonNull();
    }

    private static boolean isBoolean(JsonElement value) {
        return value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean();
    }

    /** False for what is no number at all, and for one too large to be held. */
    private static boolean within(JsonElement value, double minimum, double maximum) {
        return value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
                && value.getAsDouble() >= minimum && value.getAsDouble() <= maximum;
    }

    private static boolean isShortText(JsonElement value, int longest) {
        return value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                && value.getAsString().length() <= longest;
    }

    private static String text(JsonElement value) {
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                ? value.getAsString()
                : "";
    }

    /** Whether a layer names an element, which cannot be found before the catalogue is here. */
    public static boolean needsCatalog(JsonObject document) {
        for (JsonElement layer : document.getAsJsonArray("layers")) {
            if ("preset".equals(text(layer.getAsJsonObject().get("kind")))) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ writing

    /**
     * Writes a project into {@code folder} under the name asked for.
     *
     * <p>A file already there is never replaced: it is a skin somebody chose to keep, and
     * the new one is numbered beside it.
     *
     * @return the file written
     */
    public static Path write(Path folder, String name, String json) throws IOException {
        Files.createDirectories(folder);
        String base = writable(folder, fileName(name));
        for (int number = 1;; number++) {
            Path file = folder.resolve((number == 1 ? base : base + " (" + number + ")") + EXTENSION);
            try {
                return Files.writeString(file, json, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            } catch (FileAlreadyExistsException taken) {
                // The next number.
            }
        }
    }

    /** The name, or its plain letters when the system's own character set lacks the others. */
    private static String writable(Path folder, String name) {
        try {
            folder.resolve(name);
            return name;
        } catch (InvalidPathException unmappable) {
            return plain(name);
        }
    }

    static String plain(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replaceAll("[^\\x20-\\x7E]+", "-");
    }

    /**
     * The name as every file system takes it. Accents and capitals stay, because the file's
     * name is the skin's name when it is opened again.
     */
    static String fileName(String name) {
        String cleaned = name.replaceAll("[\\p{Cntrl}<>:\"/\\\\|?*]+", "-").strip().replaceAll("[. ]+$", "");
        if (cleaned.isEmpty()) {
            return "skin";
        }
        // Names Windows keeps for its devices, whatever follows the first dot.
        return cleaned.matches("(?i)(con|prn|aux|nul|com[0-9]|lpt[0-9])(\\..*)?") ? "_" + cleaned : cleaned;
    }
}
