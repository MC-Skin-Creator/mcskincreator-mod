/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.companion;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.slf4j.LoggerFactory;

/**
 * The companions: small creatures that sit on the character's shoulder.
 *
 * <p>Their shapes are the website's, in a file its {@code site/scripts/export-companions.js}
 * writes and the mod ships as it is, so nothing about them is copied by hand. They are in the
 * site's frame: y up, the front on +z, the character's left on +x, a creature standing at the
 * origin.
 */
public final class CompanionModels {
    private static final String FILE = "/assets/mcskincreator/companion/companions.json";

    /** How a box is painted: the grain of its coat. */
    public enum Coat { FUR, FEATHER, SCALE, METAL, PLAIN }

    /** What moves a bone; each is worth about -1 to 1. */
    public enum Signal { BREATHE, YAW, PITCH, ROLL, WAG, FLICK, FLAP, HOLD, AIR }

    /** The faces of a box, in the order the site lists them. */
    public enum Face { TOP, BOTTOM, RIGHT, FRONT, LEFT, BACK }

    /** Texels painted over a face: a character each, '.' leaves it alone. */
    public record Mark(Face face, int x, int y, List<String> rows) {
    }

    /** @param key the colour key it follows */
    public record Box(double[] at, int[] size, double inflate, int[] uv, String key, Coat coat, List<Mark> marks) {
    }

    /**
     * @param parent  the bone that carries it, always before it in the list; -1 for the root
     * @param moves   what each signal adds: a turn about x, y and z, then a shift, or the turn alone
     * @param tuck    +1 or -1 for a wing or an arm of that side, which keeps still beside the
     *                character's head; 0 for anything else
     * @param tuckRot how it is turned then
     * @param eyes    true: only drawn with the eyes open; false: shut; null: always
     */
    public record Bone(int parent, double[] pivot, double[] rot, Map<Signal, double[]> moves,
                       int tuck, double[] tuckRot, Boolean eyes, List<Box> boxes) {
    }

    /** @param reach half the room it needs across the shoulder, in pixels of the character */
    public record Model(String id, double scale, double reach, List<Bone> bones) {
    }

    public static final List<Model> ALL = load();

    private CompanionModels() {
    }

    /** @return the creature, or null for one this version of the mod does not know */
    public static Model byId(String id) {
        for (Model model : ALL) {
            if (model.id().equals(id)) {
                return model;
            }
        }
        return null;
    }

    private static List<Model> load() {
        try (InputStream stream = CompanionModels.class.getResourceAsStream(FILE)) {
            if (stream == null) {
                throw new IOException("missing " + FILE);
            }
            List<Model> models = new ArrayList<>();
            for (JsonElement element : JsonParser.parseReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray()) {
                models.add(model(element.getAsJsonObject()));
            }
            return List.copyOf(models);
        } catch (IOException | RuntimeException cause) {
            // A broken jar costs the companions, not the game.
            // A logger of its own: this class is not to need a client.
            LoggerFactory.getLogger(CompanionModels.class).error("Could not read the companions", cause);
            return List.of();
        }
    }

    private static Model model(JsonObject json) {
        List<Bone> bones = new ArrayList<>();
        for (JsonElement element : json.getAsJsonArray("bones")) {
            bones.add(bone(element.getAsJsonObject()));
        }
        return new Model(json.get("id").getAsString(), json.get("scale").getAsDouble(),
                json.get("reach").getAsDouble(), List.copyOf(bones));
    }

    private static Bone bone(JsonObject json) {
        Map<Signal, double[]> moves = new EnumMap<>(Signal.class);
        JsonObject given = json.getAsJsonObject("moves");
        for (String key : given.keySet()) {
            moves.put(Signal.valueOf(key.toUpperCase(Locale.ROOT)), numbers(given.getAsJsonArray(key)));
        }
        JsonObject tuck = json.getAsJsonObject("tuck");
        JsonElement eyes = json.get("eyes");
        List<Box> boxes = new ArrayList<>();
        for (JsonElement element : json.getAsJsonArray("boxes")) {
            boxes.add(box(element.getAsJsonObject()));
        }
        return new Bone(json.get("parent").getAsInt(), numbers(json.getAsJsonArray("pivot")),
                numbers(json.getAsJsonArray("rot")), moves,
                tuck == null ? 0 : tuck.get("side").getAsInt(),
                tuck == null ? null : numbers(tuck.getAsJsonArray("rot")),
                eyes == null ? null : "open".equals(eyes.getAsString()), List.copyOf(boxes));
    }

    private static Box box(JsonObject json) {
        List<Mark> marks = new ArrayList<>();
        for (JsonElement element : json.getAsJsonArray("marks")) {
            JsonObject mark = element.getAsJsonObject();
            List<String> rows = new ArrayList<>();
            mark.getAsJsonArray("rows").forEach(row -> rows.add(row.getAsString()));
            marks.add(new Mark(Face.valueOf(mark.get("face").getAsString().toUpperCase(Locale.ROOT)),
                    mark.get("x").getAsInt(), mark.get("y").getAsInt(), List.copyOf(rows)));
        }
        return new Box(numbers(json.getAsJsonArray("at")), integers(json.getAsJsonArray("size")),
                json.get("inflate").getAsDouble(), integers(json.getAsJsonArray("uv")),
                json.get("key").getAsString(),
                Coat.valueOf(json.get("coat").getAsString().toUpperCase(Locale.ROOT)), List.copyOf(marks));
    }

    private static double[] numbers(JsonArray array) {
        double[] out = new double[array.size()];
        for (int index = 0; index < out.length; index++) {
            out[index] = array.get(index).getAsDouble();
        }
        return out;
    }

    private static int[] integers(JsonArray array) {
        int[] out = new int[array.size()];
        for (int index = 0; index < out.length; index++) {
            out[index] = array.get(index).getAsInt();
        }
        return out;
    }
}
