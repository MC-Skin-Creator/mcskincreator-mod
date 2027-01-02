/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.companion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The mod's companions against the website's own: {@code site-companions.json} was written by
 * the site's {@code site/scripts/export-companions.js}, from its real code.
 */
class CompanionTest {
    @Test
    @DisplayName("every bone is where the site puts it, whatever the character does")
    void samePoses() throws IOException {
        JsonArray poses = site().getAsJsonArray("poses");
        assertFalse(poses.isEmpty());
        for (int index = 0; index < poses.size(); index++) {
            JsonObject pose = poses.get(index).getAsJsonObject();
            CompanionLife life = life(pose.getAsJsonObject("life"));
            for (CompanionModels.Model model : CompanionModels.ALL) {
                JsonArray theirs = pose.getAsJsonObject("bones").getAsJsonArray(model.id());
                List<Placement> ours = CompanionPose.of(model, life, CompanionPose.perch(model, life));
                assertEquals(theirs.size(), ours.size());
                for (int bone = 0; bone < ours.size(); bone++) {
                    String where = model.id() + ", pose " + index + ", bone " + bone;
                    if (theirs.get(bone).isJsonNull()) {
                        assertNull(ours.get(bone), where);
                        continue;
                    }
                    assertNotNull(ours.get(bone), where);
                    for (int at = 0; at < 16; at++) {
                        assertEquals(theirs.get(bone).getAsJsonArray().get(at).getAsDouble(),
                                ours.get(bone).get(at), 1e-3, where + ", " + at);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("the texture is the site's, byte for byte")
    void sameTextures() throws Exception {
        JsonObject site = site();
        Map<String, Integer> colors = colors(site.getAsJsonObject("colors"));
        assertEquals(site.getAsJsonObject("textures").size(), CompanionModels.ALL.size());
        for (CompanionModels.Model model : CompanionModels.ALL) {
            assertEquals(site.getAsJsonObject("textures").get(model.id()).getAsString(),
                    HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                            .digest(CompanionPaint.rgba(model, colors))), model.id());
        }
    }

    @Test
    @DisplayName("the colours read from a skin are the site's")
    void sameColors() throws IOException {
        for (JsonElement element : site().getAsJsonArray("skins")) {
            JsonObject skin = element.getAsJsonObject();
            assertEquals(colors(skin.getAsJsonObject("colors")),
                    SkinColors.of(skin(skin.getAsJsonArray("palette"), skin.get("seed").getAsInt()),
                            skin.get("slim").getAsBoolean()),
                    skin.get("palette") + " " + skin.get("seed") + " " + skin.get("slim"));
        }
    }

    @Test
    @DisplayName("an empty sheet still gives every colour")
    void emptySheet() {
        assertTrue(SkinColors.of(new byte[64 * 64 * 4], false).keySet().containsAll(Companion.KEYS));
    }

    @Test
    @DisplayName("the game's frame and the site's are the same place")
    void frames() {
        // An arm bent every way at once: where the game puts a point of it, and where the site does.
        ModelPart part = new ModelPart(List.of(), Map.of());
        part.x = 5;
        part.y = 5.2F;
        part.z = 1;
        part.xRot = -0.9F;
        part.yRot = 0.4F;
        part.zRot = -0.3F;
        PoseStack bent = new PoseStack();
        part.translateAndRotate(bent);
        Placement arm = CompanionRender.arm(part, -1, 4).placement();
        assertSamePlace(arm, 1, bent);

        // And a bone of a creature, put on the stack.
        Placement bone = arm.moved(1, 2, 3).turned(0.5, -1.2, 0.8).scaled(0.7);
        PoseStack moved = new PoseStack();
        CompanionRender.move(moved, bone, 0.7F);
        assertSamePlace(bone, 1, moved);
    }

    private static void assertSamePlace(Placement site, double size, PoseStack game) {
        for (double[] p : new double[][] {{0, 0, 0}, {size, 0, 0}, {0, size, 0}, {0, 0, size}}) {
            Vector3f there = game.last().pose().transformPosition(
                    new Vector3f((float) p[0] / 16, (float) -p[1] / 16, (float) -p[2] / 16));
            double[] here = new double[3];
            for (int row = 0; row < 3; row++) {
                here[row] = site.get(row) * p[0] + site.get(4 + row) * p[1] + site.get(8 + row) * p[2]
                        + site.get(12 + row);
            }
            assertEquals(here[0], there.x * 16, 1e-3);
            assertEquals(here[1], 24 - there.y * 16, 1e-3);
            assertEquals(here[2], -there.z * 16, 1e-3);
        }
    }

    @Test
    @DisplayName("a parrot keeps its shoulder")
    void parrots() {
        CompanionModels.Model owl = CompanionModels.byId("owl");
        assertEquals(CompanionPose.Spot.LEFT, spot(owl, true, true));
        assertEquals(CompanionPose.Spot.RIGHT, spot(owl, false, true));
        assertEquals(CompanionPose.Spot.BEHIND, spot(owl, false, false));
    }

    private static CompanionPose.Spot spot(CompanionModels.Model model, boolean leftFree, boolean rightFree) {
        return CompanionPose.perch(model, new CompanionLife(true, 0, 0, true, CompanionLife.Posture.UP, 0, 0,
                new double[] {0, 24, 0}, 0, 0, arm(-5, false), arm(5, true), 0.32, 0, false,
                leftFree, rightFree)).spot();
    }

    private static CompanionLife.Arm arm(double x, boolean left) {
        return new CompanionLife.Arm(Placement.at(x, 22, 0), new double[] {left ? -1 : -3, -10, -2, 4, 12, 4});
    }

    @Test
    @DisplayName("it hops to its next perch, and is there in the end")
    void hops() {
        CompanionMotion motion = CompanionMotion.of(4242);
        CompanionPose.Perch left = new CompanionPose.Perch(CompanionPose.Spot.LEFT, 7, 24, 0, 0, 0, -1);
        CompanionPose.Perch right = new CompanionPose.Perch(CompanionPose.Spot.RIGHT, -7, 24, 0, 0, 0, 1);
        motion.frame(10, false);
        assertEquals(left, motion.towards(left));
        motion.frame(10.05, false);
        motion.towards(right);
        motion.frame(10.2, false);
        CompanionPose.Perch between = motion.towards(right);
        assertTrue(between.x() > -7 && between.x() < 7, between.toString());
        assertTrue(between.y() > 32, "over the head");
        motion.frame(10.5, false);
        assertEquals(right, motion.towards(right));
        // Out of sight for a while: no hop from a place nobody remembers.
        motion.frame(20, false);
        assertEquals(left, motion.towards(left));
    }

    @Test
    @DisplayName("a project's document is read and written, and never trusted")
    void document() {
        JsonObject document = JsonParser.parseString("{\"companion\":{\"id\":\"owl\",\"side\":\"right\","
                + "\"visible\":false,\"colors\":{\"main\":\"#0000ff\",\"belly\":\"red\"}},\"kept\":1}").getAsJsonObject();
        Companion read = Companion.read(document);
        assertEquals(new Companion("owl", false, false, Map.of("main", 0x0000FF)), read);
        JsonObject written = Companion.put(document, read);
        assertEquals(read, Companion.read(written));
        assertEquals(1, written.get("kept").getAsInt());
        assertEquals("{\"id\":\"owl\",\"side\":\"right\",\"visible\":false,\"colors\":{\"main\":\"#0000ff\"}}",
                written.get("companion").toString());
        assertFalse(Companion.put(document, null).has("companion"));
        for (String other : List.of("{}", "{\"companion\":3}", "{\"companion\":{}}", "{\"companion\":{\"id\":\"gone\"}}",
                "{\"companion\":{\"id\":[]}}")) {
            assertNull(Companion.read(JsonParser.parseString(other).getAsJsonObject()), other);
        }
        assertTrue(read.dressed(SkinColors.of(new byte[64 * 64 * 4], false)).colors().keySet()
                .containsAll(Companion.KEYS));
    }

    private static CompanionLife life(JsonObject json) {
        boolean slim = json.get("slim").getAsBoolean();
        return new CompanionLife("left".equals(json.get("side").getAsString()), json.get("time").getAsDouble(),
                json.get("loop").getAsDouble(), json.get("alive").getAsBoolean(),
                CompanionLife.Posture.valueOf(json.get("posture").getAsString().toUpperCase(Locale.ROOT)),
                json.get("pace").getAsDouble(), json.get("air").getAsDouble(),
                numbers(json.getAsJsonArray("neck")), json.get("bodyYaw").getAsDouble(),
                json.get("headYaw").getAsDouble(),
                // The site's pivots are a pixel away from the game's: the boxes are given from them.
                arm(numbers(json.getAsJsonArray("armR")), slim ? -3 : -4, slim),
                arm(numbers(json.getAsJsonArray("armL")), 0, slim),
                json.get("padding").getAsDouble(), json.get("pack").getAsDouble(),
                json.get("hat").getAsBoolean(), true, true);
    }

    private static CompanionLife.Arm arm(double[] at, double from, boolean slim) {
        return new CompanionLife.Arm(Placement.at(at[3], at[4], at[5]).turned(at[0], at[1], at[2]),
                new double[] {from, -11, -2, slim ? 3 : 4, 12, 4});
    }

    /** The script's made-up skin: squares of a palette, the outer layer painted in places. */
    private static byte[] skin(JsonArray palette, int seed) {
        byte[] out = new byte[64 * 64 * 4];
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int pick = (int) Math.floor(CompanionPaint.noise(x >> 2, y >> 2, seed) * palette.size());
                JsonArray color = palette.get(Math.min(palette.size() - 1, pick)).getAsJsonArray();
                int at = (y * 64 + x) * 4;
                for (int channel = 0; channel < 3; channel++) {
                    out[at + channel] = (byte) color.get(channel).getAsInt();
                }
                boolean base = y < 16 ? x < 32 : y < 32 || y >= 48 && x >= 16 && x < 48;
                out[at + 3] = (byte) (base || CompanionPaint.noise(x >> 1, y >> 1, seed + 50) < 0.5 ? 255 : 0);
            }
        }
        return out;
    }

    private static Map<String, Integer> colors(JsonObject table) {
        Map<String, Integer> colors = new HashMap<>();
        for (String key : table.keySet()) {
            colors.put(key, Integer.parseInt(table.get(key).getAsString().substring(1), 16));
        }
        return colors;
    }

    private static double[] numbers(JsonArray array) {
        double[] out = new double[array.size()];
        for (int index = 0; index < out.length; index++) {
            out[index] = array.get(index).getAsDouble();
        }
        return out;
    }

    private static JsonObject site() throws IOException {
        try (InputStream stream = CompanionTest.class.getResourceAsStream("/site-companions.json")) {
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
