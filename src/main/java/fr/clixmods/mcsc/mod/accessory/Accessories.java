/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.slf4j.LoggerFactory;

/**
 * The 3D accessories: objects worn on the character that no skin can hold.
 *
 * <p>The model is the website's own: its {@code site/scripts/export-accessories.js} writes
 * {@code mcskincreator-accessories.json} out of {@code engine/accessories.ts}, in the site's
 * frame - y up, the front on +z, the origin at the pivot of the part it hangs from. Never
 * edit that file by hand. {@code AccessoriesTest} holds what the mod makes of it against what
 * the site does.
 */
public final class Accessories {
    private static final String FILE = "/mcskincreator-accessories.json";

    /** How a box is painted: the grain of its material. */
    public enum Material { FELT, FUR, METAL, WOOD, CLOTH, FEATHER, MEMBRANE }

    /**
     * @param at      the lower corner, in the bone's frame, before inflating
     * @param inflate how far it is grown on every side, its texture staying the same
     * @param key     the colour key it follows
     * @param front   the key its front follows: the lining of a cape
     */
    public record Box(int[] uv, double[] at, int[] size, double inflate, String key, String front,
                      Material material) {
    }

    /**
     * @param pivot relative to the parent bone
     * @param rot   radians, applied z, then y, then x, as the game does
     * @param sway  how it gives to the movement, or null for what is stiff
     */
    public record Bone(double[] pivot, double[] rot, Sway sway, List<Box> boxes, List<Bone> children) {
        /**
         * Its own rotation and what the movement adds to it.
         *
         * @param upright never lying back: an ear stood in front of a hat's cone would go into it
         */
        public double[] rotation(Drive drive, boolean upright) {
            if (this.sway == null) {
                return this.rot;
            }
            double[] out = this.sway.give(drive);
            if (upright) {
                out[0] = Math.max(0, out[0]);
            }
            for (int axis = 0; axis < 3; axis++) {
                out[axis] += this.rot[axis];
            }
            return out;
        }
    }

    /**
     * @param slot   only one accessory is seen per slot
     * @param part   what it hangs from, {@link #HEAD} or the torso
     * @param ears   how far out, up and forward a hat sends the ears worn with it, which stand on
     *               its crown in front of the cone; or null
     * @param colors the colour keys and what they are worth when nothing was chosen
     */
    public record Accessory(String id, String slot, String part, double[] ears,
                            Map<String, Integer> colors, List<Bone> bones) {
        public boolean onHead() {
            return HEAD.equals(this.part);
        }
    }

    public static final String HEAD = "head";

    public static final String HAT = "hat";
    public static final String EARS = "ears";
    public static final String BACK = "back";
    public static final String TAIL = "tail";

    /** The places, in the order the interface shows them. */
    public static final List<String> SLOTS = List.of(HAT, EARS, BACK, TAIL);

    public static final List<Accessory> ALL = load();

    private Accessories() {
    }

    /** @return the accessory, or null for one this version of the mod does not know */
    public static Accessory byId(String id) {
        for (Accessory accessory : ALL) {
            if (accessory.id().equals(id)) {
                return accessory;
            }
        }
        return null;
    }

    public static List<Accessory> in(String slot) {
        return ALL.stream().filter(accessory -> accessory.slot().equals(slot)).toList();
    }

    /** A jar without its model is a player without accessories, not a game that stops. */
    private static List<Accessory> load() {
        try (InputStream stream = Accessories.class.getResourceAsStream(FILE)) {
            List<Accessory> all = new ArrayList<>();
            for (JsonElement element : JsonParser.parseReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray()) {
                all.add(accessory(element.getAsJsonObject()));
            }
            return List.copyOf(all);
        } catch (IOException | RuntimeException cause) {
            // No class of the client's: a server reads what its players wear.
            LoggerFactory.getLogger(Accessories.class).error("Could not read the 3D accessories", cause);
            return List.of();
        }
    }

    private static Accessory accessory(JsonObject json) {
        Map<String, Integer> colors = new LinkedHashMap<>();
        JsonObject table = json.getAsJsonObject("colors");
        for (String key : table.keySet()) {
            colors.put(key, Integer.parseInt(table.get(key).getAsString().substring(1), 16));
        }
        return new Accessory(json.get("id").getAsString(), json.get("slot").getAsString(),
                json.get("part").getAsString(), numbers(json, "ears"),
                Collections.unmodifiableMap(colors), bones(json.getAsJsonArray("bones")));
    }

    private static List<Bone> bones(JsonArray list) {
        List<Bone> bones = new ArrayList<>();
        if (list != null) {
            for (JsonElement element : list) {
                JsonObject json = element.getAsJsonObject();
                double[] rot = numbers(json, "rot");
                List<Box> boxes = new ArrayList<>();
                for (JsonElement box : json.getAsJsonArray("boxes")) {
                    boxes.add(box(box.getAsJsonObject()));
                }
                bones.add(new Bone(numbers(json, "pivot"), rot == null ? new double[3] : rot,
                        json.has("sway") ? sway(json.getAsJsonObject("sway")) : null,
                        List.copyOf(boxes), bones(json.getAsJsonArray("children"))));
            }
        }
        return List.copyOf(bones);
    }

    private static Box box(JsonObject json) {
        double[] uv = numbers(json, "uv");
        double[] size = numbers(json, "size");
        String key = json.get("key").getAsString();
        return new Box(new int[] {(int) uv[0], (int) uv[1]}, numbers(json, "at"),
                new int[] {(int) size[0], (int) size[1], (int) size[2]}, number(json, "inflate"),
                key, json.has("front") ? json.get("front").getAsString() : key,
                Material.valueOf(json.get("material").getAsString().toUpperCase(Locale.ROOT)));
    }

    private static Sway sway(JsonObject json) {
        return new Sway(number(json, "lag"), numbers(json, "idle"), numbers(json, "twitch"),
                numbers(json, "step"), numbers(json, "hop"), numbers(json, "run"), numbers(json, "rise"),
                numbers(json, "fall"), numbers(json, "turn"), numbers(json, "whirl"), numbers(json, "flat"));
    }

    private static double number(JsonObject json, String name) {
        return json.has(name) ? json.get(name).getAsDouble() : 0;
    }

    private static double[] numbers(JsonObject json, String name) {
        if (!json.has(name)) {
            return null;
        }
        JsonArray list = json.getAsJsonArray(name);
        double[] out = new double[list.size()];
        for (int index = 0; index < out.length; index++) {
            out[index] = list.get(index).getAsDouble();
        }
        return out;
    }
}
