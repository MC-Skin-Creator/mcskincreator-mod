/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The 3D accessories: objects worn on the character that no skin can hold.
 *
 * <p>The same list as the website's {@code engine/accessories.ts}, number for number, in
 * the site's own frame: y up, the front on +z, the origin at the neck. {@code
 * AccessoriesTest} compares the two through what the site exports, so a hat changed on one
 * side and not on the other fails there.
 */
public final class Accessories {
    /** How a box is painted: the grain of its material. */
    public enum Material { FELT, FUR, METAL, WOOD }

    /**
     * @param at      the lower corner, in the bone's frame, before inflating
     * @param inflate how far it is grown on every side, its texture staying the same
     * @param key     the colour key it follows
     */
    public record Box(int[] uv, double[] at, int[] size, double inflate, String key, Material material) {
    }

    /**
     * @param pivot relative to the parent bone
     * @param rot   radians, applied z, then y, then x, as the game does
     */
    public record Bone(double[] pivot, double[] rot, List<Box> boxes, List<Bone> children) {
    }

    /**
     * @param slot   only one accessory is worn per slot
     * @param colors the colour keys and what they are worth when nothing was chosen
     */
    public record Accessory(String id, String slot, Map<String, Integer> colors, List<Bone> bones) {
    }

    /** The one slot there is so far. */
    public static final String HAT = "hat";

    public static final List<Accessory> ALL = List.of(santaHat(), elfHat(), antlers());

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

    /** The cone falls to the side: each section turns more than the one that carries it. */
    private static Accessory santaHat() {
        Bone pom = bone(0, 3.8, 0, 0, 0, -0.2,
                List.of(box(-2, -0.3, -2, 4, 4, 4, 0, 35, "fur", Material.FUR, 0)));
        Bone tip = bone(0.6, 2.6, 0, 0, 0, -0.75,
                List.of(box(-1.5, 0, -1.5, 3, 4, 3, 48, 25, "main", Material.FELT, 0.1)), pom);
        Bone middle = bone(0.6, 2.6, 0, 0, 0, -0.55,
                List.of(box(-2.5, 0, -2.5, 5, 3, 5, 28, 25, "main", Material.FELT, 0.1)), tip);
        Bone low = bone(0, 10.2, 0, -0.12, 0, -0.3,
                List.of(box(-3.5, 0, -3.5, 7, 3, 7, 0, 25, "main", Material.FELT, 0.1)), middle);
        return new Accessory("santa-hat", HAT, colors("main", 0xc4282c, "fur", 0xf2f2ee),
                List.of(bone(0, 0, 0, 0, 0, 0, List.of(
                        box(-5, 5, -5, 10, 3, 10, 0, 0, "fur", Material.FUR, 0),
                        box(-4.5, 7.5, -4.5, 9, 3, 9, 0, 13, "main", Material.FELT, 0)), low)));
    }

    private static Accessory elfHat() {
        Bone bell = bone(0, 2.9, 0, 0, 0, 0,
                List.of(box(-1, 0, -1, 2, 2, 2, 0, 35, "bell", Material.METAL, 0.25)));
        Bone tip = bone(0, 2.8, 0, -0.5, 0, 0,
                List.of(box(-1.5, 0, -1.5, 3, 3, 3, 48, 25, "main", Material.FELT, 0)), bell);
        Bone middle = bone(0, 2.8, 0, -0.3, 0, 0,
                List.of(box(-2.5, 0, -2.5, 5, 3, 5, 28, 25, "main", Material.FELT, 0)), tip);
        Bone low = bone(0, 9.7, 0, -0.14, 0, 0,
                List.of(box(-3.5, 0, -3.5, 7, 3, 7, 0, 25, "main", Material.FELT, 0)), middle);
        return new Accessory("elf-hat", HAT,
                colors("main", 0x2f8a3c, "trim", 0xc4282c, "bell", 0xf0c419),
                List.of(bone(0, 0, 0, 0, 0, 0, List.of(
                        box(-5, 5.2, -5, 10, 2, 10, 0, 0, "trim", Material.FELT, 0),
                        box(-4.5, 6.9, -4.5, 9, 3, 9, 0, 13, "main", Material.FELT, 0)), low)));
    }

    private static Accessory antlers() {
        return new Accessory("reindeer-antlers", HAT,
                colors("band", 0xc4282c, "antler", 0x8a5a34, "bell", 0xf0c419),
                List.of(bone(0, 0, 0, 0, 0, 0, List.of(
                        box(-4, 8, -1, 8, 1, 2, 0, 0, "band", Material.FELT, 0.02),
                        box(-5, 3, -1, 1, 5, 2, 20, 0, "band", Material.FELT, 0),
                        box(4, 3, -1, 1, 5, 2, 26, 0, "band", Material.FELT, 0),
                        box(-1, 8.6, 0.2, 2, 2, 2, 32, 0, "bell", Material.METAL, 0)),
                        antler(1), antler(-1))));
    }

    /** One side's antler: a beam leaning outward, and three tines. */
    private static Bone antler(int side) {
        return bone(side * 3, 8.6, 0, -0.12, 0, side * -0.42,
                List.of(box(-0.5, 0, -0.5, 1, 6, 1, 0, 16, "antler", Material.WOOD, 0.15)),
                bone(0, 2.2, 0, 0.95, 0, 0,
                        List.of(box(-0.5, 0, -0.5, 1, 3, 1, 4, 16, "antler", Material.WOOD, 0))),
                bone(0, 3.8, 0, 0, 0, side * -0.95,
                        List.of(box(-0.5, 0, -0.5, 1, 4, 1, 8, 16, "antler", Material.WOOD, 0))),
                bone(0, 5.6, 0, 0, 0, side * 0.75,
                        List.of(box(-0.5, 0, -0.5, 1, 4, 1, 12, 16, "antler", Material.WOOD, 0))));
    }

    private static Bone bone(double x, double y, double z, double rx, double ry, double rz,
                             List<Box> boxes, Bone... children) {
        return new Bone(new double[] {x, y, z}, new double[] {rx, ry, rz}, boxes, List.of(children));
    }

    private static Box box(double x, double y, double z, int width, int height, int depth,
                           int u, int v, String key, Material material, double inflate) {
        return new Box(new int[] {u, v}, new double[] {x, y, z}, new int[] {width, height, depth},
                inflate, key, material);
    }

    private static Map<String, Integer> colors(Object... pairs) {
        Map<String, Integer> colors = new LinkedHashMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            colors.put((String) pairs[index], (Integer) pairs[index + 1]);
        }
        return Collections.unmodifiableMap(colors);
    }
}
