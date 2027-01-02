/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The mod's accessories against the website's own: {@code site-accessories.json} was written
 * by the site's {@code site/scripts/export-accessories.js} - the middle of every box once its
 * bones are applied, at rest and in a few movements, and a digest of each texture, in the
 * default colours and in others.
 */
class AccessoriesTest {
    @Test
    @DisplayName("the same accessories as the site, in the same colours")
    void sameList() throws IOException {
        JsonArray site = site();
        assertEquals(site.size(), Accessories.ALL.size());
        for (int index = 0; index < site.size(); index++) {
            JsonObject theirs = site.get(index).getAsJsonObject();
            Accessories.Accessory ours = Accessories.ALL.get(index);
            assertEquals(theirs.get("id").getAsString(), ours.id());
            assertEquals(theirs.get("slot").getAsString(), ours.slot());
            assertEquals(colors(theirs.getAsJsonObject("colors")), ours.colors());
        }
    }

    @Test
    @DisplayName("every box is where the site puts it, at rest and moving")
    void sameShape() throws IOException {
        for (var element : site()) {
            JsonObject theirs = element.getAsJsonObject();
            Accessories.Accessory ours = Accessories.byId(theirs.get("id").getAsString());
            for (var pose : theirs.getAsJsonArray("poses")) {
                JsonObject moving = pose.getAsJsonObject();
                sameCenters(ours, drive(moving.getAsJsonObject("drive")), new double[3],
                        moving.getAsJsonArray("centers"));
            }
            // Ears with a hat: stood on it, and not lying back even in a run.
            sameCenters(ours, new Drive(0, 0, 0.5, 1, 0, 0, 0, 0), new double[] {1, 2, 3}, theirs.getAsJsonArray("pushed"));
        }
    }

    private static void sameCenters(Accessories.Accessory accessory, Drive drive, double[] push, JsonArray site) {
        List<double[]> ours = new ArrayList<>();
        for (Accessories.Bone bone : accessory.bones()) {
            double[] root = {1, 0, 0, Math.signum(bone.pivot()[0]) * push[0], 0, 1, 0, push[1], 0, 0, 1, push[2]};
            centers(List.of(bone), drive, push[2] > 0, root, ours);
        }
        assertEquals(site.size(), ours.size());
        for (int index = 0; index < ours.size(); index++) {
            JsonArray at = site.get(index).getAsJsonArray();
            assertArrayEquals(new double[] {at.get(0).getAsDouble(), at.get(1).getAsDouble(),
                    at.get(2).getAsDouble()}, ours.get(index), 1e-3,
                    accessory.id() + ", box " + index + ", " + drive);
        }
    }

    private static Drive drive(JsonObject json) {
        double[] terms = new double[8];
        List<String> names = List.of("beat", "calm", "stride", "pace", "rise", "fall", "turn", "flat");
        for (int index = 0; index < terms.length; index++) {
            JsonElement term = json.get(names.get(index));
            terms[index] = term == null ? 0 : term.getAsDouble();
        }
        return new Drive(terms[0], terms[1], terms[2], terms[3], terms[4], terms[5], terms[6], terms[7]);
    }

    @Test
    @DisplayName("the texture is the site's, byte for byte, whatever the colours")
    void sameTexture() throws Exception {
        for (var element : site()) {
            JsonObject theirs = element.getAsJsonObject();
            Accessories.Accessory ours = Accessories.byId(theirs.get("id").getAsString());
            assertEquals(theirs.get("texture").getAsString(), digest(ours, ours.colors()), ours.id());
            JsonObject recolored = theirs.getAsJsonObject("recolored");
            assertEquals(recolored.get("texture").getAsString(),
                    digest(ours, colors(recolored.getAsJsonObject("colors"))), ours.id() + " recoloured");
        }
    }

    @Test
    @DisplayName("nothing is drawn outside its texture")
    void insideTheTexture() {
        for (Accessories.Accessory accessory : Accessories.ALL) {
            inside(accessory, accessory.bones());
        }
    }

    private static void inside(Accessories.Accessory accessory, List<Accessories.Bone> bones) {
        for (Accessories.Bone bone : bones) {
            for (Accessories.Box box : bone.boxes()) {
                assertTrue(box.uv()[0] + 2 * (box.size()[0] + box.size()[2]) <= AccessoryPaint.SIZE
                        && box.uv()[1] + box.size()[1] + box.size()[2] <= AccessoryPaint.SIZE, accessory.id());
                assertTrue(accessory.colors().containsKey(box.key()), accessory.id() + " " + box.key());
                assertTrue(accessory.colors().containsKey(box.front()), accessory.id() + " " + box.front());
            }
            inside(accessory, bone.children());
        }
    }

    private static void centers(List<Accessories.Bone> bones, Drive drive, boolean upright, double[] parent,
                                List<double[]> out) {
        for (Accessories.Bone bone : bones) {
            double[] at = place(parent, bone, drive, upright);
            for (Accessories.Box box : bone.boxes()) {
                out.add(apply(at, box.at()[0] + box.size()[0] / 2.0, box.at()[1] + box.size()[1] / 2.0,
                        box.at()[2] + box.size()[2] / 2.0));
            }
            centers(bone.children(), drive, upright, at, out);
        }
    }

    /** The bone's 3 by 4 matrix: its pivot, then the turns about z, y and x. */
    private static double[] place(double[] parent, Accessories.Bone bone, Drive drive, boolean upright) {
        double[] rot = bone.rotation(drive, upright);
        double[] out = new double[12];
        for (int column = 0; column < 3; column++) {
            double[] axis = {column == 0 ? 1 : 0, column == 1 ? 1 : 0, column == 2 ? 1 : 0};
            double[] turned = turn(axis, rot);
            for (int row = 0; row < 3; row++) {
                out[row * 4 + column] = parent[row * 4] * turned[0] + parent[row * 4 + 1] * turned[1]
                        + parent[row * 4 + 2] * turned[2];
            }
        }
        double[] pivot = apply(parent, bone.pivot()[0], bone.pivot()[1], bone.pivot()[2]);
        for (int row = 0; row < 3; row++) {
            out[row * 4 + 3] = pivot[row];
        }
        return out;
    }

    private static double[] turn(double[] p, double[] rot) {
        double cx = Math.cos(rot[0]);
        double sx = Math.sin(rot[0]);
        double[] a = {p[0], cx * p[1] - sx * p[2], sx * p[1] + cx * p[2]};
        double cy = Math.cos(rot[1]);
        double sy = Math.sin(rot[1]);
        double[] b = {cy * a[0] + sy * a[2], a[1], -sy * a[0] + cy * a[2]};
        double cz = Math.cos(rot[2]);
        double sz = Math.sin(rot[2]);
        return new double[] {cz * b[0] - sz * b[1], sz * b[0] + cz * b[1], b[2]};
    }

    private static double[] apply(double[] m, double x, double y, double z) {
        return new double[] {m[0] * x + m[1] * y + m[2] * z + m[3],
                m[4] * x + m[5] * y + m[6] * z + m[7], m[8] * x + m[9] * y + m[10] * z + m[11]};
    }

    private static String digest(Accessories.Accessory accessory, Map<String, Integer> colors) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(AccessoryPaint.rgba(accessory, colors)));
    }

    private static Map<String, Integer> colors(JsonObject table) {
        Map<String, Integer> colors = new HashMap<>();
        for (String key : table.keySet()) {
            colors.put(key, Integer.parseInt(table.get(key).getAsString().substring(1), 16));
        }
        return colors;
    }

    private static JsonArray site() throws IOException {
        try (InputStream stream = AccessoriesTest.class.getResourceAsStream("/site-accessories.json")) {
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray();
        }
    }

    @Test
    @DisplayName("a spring runs after its target, goes past it and settles")
    void spring() {
        Spring spring = new Spring(60, 8);
        double top = 0;
        for (int frame = 0; frame < 180; frame++) {
            top = Math.max(top, spring.follow(1, 1 / 60.0));
        }
        assertTrue(top > 1.05);
        assertEquals(1, spring.value(), 0.01);
    }

    @Test
    @DisplayName("lying along the movement stills the stride and the fall")
    void flat() {
        Drive swimming = Drive.of(10, 3, 1, -1, 0.5, 1);
        assertEquals(0, swimming.pace());
        assertEquals(0, swimming.fall());
        assertEquals(1, swimming.flat());
        assertEquals(1, Drive.of(10, 3, 1, -1, 0.5, 0).fall());
    }
}
