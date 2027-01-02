/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.face;

import java.util.Set;
import java.util.TreeSet;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/**
 * How a layer's eyes and mouth move, as the project says it in the layer's own {@code anim}
 * field: {@code {"eyes": {"pupil": [778], "look": 2, "pace": "calm", "blink": false}, "mouth": false}}.
 *
 * <p>Everything is optional. A layer of the site's Eyes or Mouth category moves without the
 * field; any other layer moves only with it; {@code false} switches a layer off.
 *
 * @param eyes  null when this layer has no eyes to move
 * @param mouth null when it has no mouth to move
 */
public record FaceAnim(Eyes eyes, Mouth mouth) {
    /** The field of a layer, which the mod otherwise carries along untouched. */
    public static final String FIELD = "anim";
    public static final String EYES = "eyes";
    public static final String MOUTH = "mouth";

    public static final FaceAnim STILL = new FaceAnim(null, null);

    private static final int TEXELS = 64 * 64;
    private static final int MAX_TEXELS = 256;

    public enum Pace {
        CALM, NORMAL, LIVELY
    }

    public enum Move {
        TALK, SMILE, NONE
    }

    /**
     * @param pupil the texels chosen by hand, {@code y * 64 + x}, or null to find them
     * @param white the same for the white the pupil moves in
     * @param look  how many texels the pupil may travel, 0 for a fixed gaze
     */
    public record Eyes(int[] pupil, int[] white, int look, Pace pace, boolean blink) {
        public static final Eyes DEFAULT = new Eyes(null, null, 1, Pace.NORMAL, true);
    }

    /** @param texels the mouth chosen by hand, or null to find it */
    public record Mouth(int[] texels, Move move, Pace pace) {
        public static final Mouth DEFAULT = new Mouth(null, Move.TALK, Pace.NORMAL);
    }

    public boolean isStill() {
        return this.eyes == null && this.mouth == null;
    }

    /**
     * @param categoryId the category of the layer's element, or null for a drawing
     * @param extras     the fields of the layer the mod does not know, where this one stays
     */
    public static FaceAnim of(String categoryId, JsonObject extras) {
        JsonObject anim = extras != null && extras.get(FIELD) instanceof JsonObject object ? object : new JsonObject();
        return new FaceAnim(eyes(anim.get(EYES), EYES.equals(categoryId)),
                mouth(anim.get(MOUTH), MOUTH.equals(categoryId)));
    }

    /** A copy of a layer's {@code extras} with one of the two switched on or off, and nothing else moved. */
    public static JsonObject with(JsonObject extras, String categoryId, String role, boolean on) {
        JsonObject copy = extras.deepCopy();
        JsonObject anim = copy.get(FIELD) instanceof JsonObject object ? object : new JsonObject();
        anim.remove(role);
        if (!on) {
            anim.add(role, new JsonPrimitive(false));
        } else if (!role.equals(categoryId)) {
            anim.add(role, new JsonObject());
        }
        copy.remove(FIELD);
        if (anim.size() > 0) {
            copy.add(FIELD, anim);
        }
        return copy;
    }

    private static Eyes eyes(JsonElement value, boolean automatic) {
        if (!(value instanceof JsonObject json)) {
            return automatic && !isFalse(value) ? Eyes.DEFAULT : null;
        }
        int look = json.get("look") instanceof JsonPrimitive number && number.isNumber() ? number.getAsInt() : 1;
        return new Eyes(texels(json.get("pupil")), texels(json.get("white")),
                look < 0 || look > 2 ? 1 : look, pace(json), !isFalse(json.get("blink")));
    }

    private static Mouth mouth(JsonElement value, boolean automatic) {
        if (!(value instanceof JsonObject json)) {
            return automatic && !isFalse(value) ? Mouth.DEFAULT : null;
        }
        return new Mouth(texels(json.get("texels")), switch (word(json.get("move"))) {
            case "smile" -> Move.SMILE;
            case "none" -> Move.NONE;
            default -> Move.TALK;
        }, pace(json));
    }

    private static Pace pace(JsonObject json) {
        return switch (word(json.get("pace"))) {
            case "calm" -> Pace.CALM;
            case "lively" -> Pace.LIVELY;
            default -> Pace.NORMAL;
        };
    }

    private static boolean isFalse(JsonElement value) {
        return value instanceof JsonPrimitive primitive && primitive.isBoolean() && !primitive.getAsBoolean();
    }

    private static String word(JsonElement value) {
        return value instanceof JsonPrimitive primitive && primitive.isString() ? primitive.getAsString() : "";
    }

    /** In order and without repeats, whatever the document says. */
    private static int[] texels(JsonElement value) {
        if (!(value instanceof JsonArray list)) {
            return null;
        }
        Set<Integer> texels = new TreeSet<>();
        for (JsonElement element : list) {
            if (element instanceof JsonPrimitive number && number.isNumber()) {
                double texel = number.getAsDouble();
                if (texel >= 0 && texel < TEXELS && texel == Math.rint(texel)) {
                    texels.add((int) texel);
                }
            }
        }
        return texels.stream().limit(MAX_TEXELS).mapToInt(Integer::intValue).toArray();
    }
}
