/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.face;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.clixmods.mcsc.mod.project.LayerLabel;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.LiveSkin;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AnimatedFaceTest {
    private static final String CHOSEN = "{\"anim\": {\"eyes\": {\"pupil\": [778, 781], \"white\": [777, 782]}}, \"new\": 1}";

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private static void put(byte[] rgba, int texel, int red, int green, int blue) {
        rgba[texel * 4] = (byte) red;
        rgba[texel * 4 + 1] = (byte) green;
        rgba[texel * 4 + 2] = (byte) blue;
        rgba[texel * 4 + 3] = (byte) 255;
    }

    /** A head of skin under a drawing of two eyes, white outside and dark inside. */
    private static SkinProject project(String eyesExtras) {
        byte[] skin = new byte[Composite.BYTES];
        for (int texel = 0; texel < 4096; texel++) {
            put(skin, texel, 200, 150, 120);
        }
        byte[] eyes = new byte[Composite.BYTES];
        put(eyes, 777, 255, 255, 255);
        put(eyes, 778, 30, 30, 60);
        put(eyes, 781, 30, 30, 60);
        put(eyes, 782, 255, 255, 255);
        SkinProject project = new SkinProject();
        project.addOnTop(new PaintLayer(new LayerLabel("skin", "", 0, 0), "base", skin));
        PaintLayer drawn = new PaintLayer(new LayerLabel("eyes", "", 0, 0), "head", eyes);
        drawn.setExtras(json(eyesExtras));
        project.addOnTop(drawn);
        return project;
    }

    private static AnimatedFace face(SkinProject project) {
        return AnimatedFace.of(project, (category, index) -> null, Composite.of(project, (category, index) -> null));
    }

    @Test
    @DisplayName("nothing moves in a skin that has no eyes and no mouth to move")
    void still() {
        assertNull(face(project("{}")));
        assertNull(face(project("{\"anim\": {\"eyes\": false}}")));
    }

    @Test
    @DisplayName("moves the head only, and comes back to the very skin")
    void moves() {
        SkinProject project = project(CHOSEN);
        byte[] skin = Composite.of(project, (category, index) -> null);
        AnimatedFace face = face(project);
        assertNotNull(face);
        assertSame(face.still(), face.sheet());
        int changes = 0;
        for (int ms = 0; ms < 60000; ms += 20) {
            if (!face.advance(ms)) {
                continue;
            }
            changes++;
            byte[] sheet = face.sheet();
            assertArrayEquals(Arrays.copyOfRange(skin, 4096, skin.length),
                    Arrays.copyOfRange(sheet, 4096, sheet.length));
            for (int at = 3; at < 4096; at += 4) {
                assertEquals(-1, sheet[at], "no hole in the face");
            }
        }
        assertTrue(changes > 20, "a minute of glances and blinks");
        face.rest();
        assertArrayEquals(skin, face.sheet());
        assertFalse(face.rest());
    }

    @Test
    @DisplayName("a state asked for is drawn without the clock, and painted over another sheet")
    void asked() {
        AnimatedFace face = face(project(CHOSEN));
        assertTrue(face.hasEyes());
        assertFalse(face.hasMouth());
        assertSame(face.still(), face.at(FaceClock.State.REST));
        byte[] shut = face.at(new FaceClock.State(0, 0, 2, 0));
        assertSame(face.still(), face.sheet());
        byte[] moving = new byte[Composite.BYTES];
        face.paint(shut, moving);
        for (int texel = 0; texel < 4096; texel++) {
            boolean eye = texel == 777 || texel == 778 || texel == 781 || texel == 782;
            assertEquals(eye ? -1 : 0, moving[texel * 4 + 3], "texel " + texel);
        }
    }

    @Test
    @DisplayName("an eye under an effect keeps it while looking aside")
    void underAnEffect() {
        AnimatedFace face = face(project(CHOSEN));
        byte[] fire = face.still().clone();
        put(fire, 778, 250, 120, 10);
        face.paint(face.at(new FaceClock.State(-1, 0, 0, 0)), fire);
        assertArrayEquals(new byte[] {(byte) 250, 120, 10, -1}, Arrays.copyOfRange(fire, 777 * 4, 778 * 4));
    }

    @Test
    @DisplayName("as a painter, it is asked for a picture only when the face has moved")
    void painter() {
        AnimatedFace face = face(project(CHOSEN));
        assertEquals(List.of(), FacePainter.over(List.of(), null));
        LiveSkin.Painter painter = FacePainter.over(List.of(), face).get(0);
        long start = System.currentTimeMillis();
        long frame = painter.frame(start);
        int pictures = 0;
        for (int ms = 0; ms < 60000; ms += 20) {
            byte[] skin = face.still().clone();
            long next = painter.frame(start + ms);
            painter.paint(skin, start + ms);
            assertEquals(next, painter.frame(start + ms));
            pictures += next == frame ? 0 : 1;
            frame = next;
            assertArrayEquals(Arrays.copyOfRange(face.still(), 4096, skin.length), Arrays.copyOfRange(skin, 4096, skin.length));
        }
        assertTrue(pictures > 20 && pictures < 300, pictures + " pictures in a minute");
    }

    @Test
    @DisplayName("what is kept on disk moves the same way")
    void kept() {
        AnimatedFace face = face(project(CHOSEN));
        AnimatedFace read = AnimatedFace.read(json(face.write().toString()));
        assertArrayEquals(face.still(), read.still());
        for (int ms = 0; ms < 60000; ms += 20) {
            assertEquals(face.advance(ms), read.advance(ms));
            assertArrayEquals(face.sheet(), read.sheet());
        }
    }

    @Test
    @DisplayName("reads the settings the site writes, and the defaults of what it leaves out")
    void settings() {
        FaceAnim set = FaceAnim.of("eyes", json("{\"anim\": {\"eyes\": {\"look\": 2, \"pace\": \"calm\","
                + "\"blink\": false, \"pupil\": [9, 3, 3, -1, 5000, \"x\"]}, \"mouth\": {\"move\": \"smile\"}}}"));
        assertEquals(2, set.eyes().look());
        assertEquals(FaceAnim.Pace.CALM, set.eyes().pace());
        assertFalse(set.eyes().blink());
        assertArrayEquals(new int[] {3, 9}, set.eyes().pupil());
        assertNull(set.eyes().white());
        assertEquals(FaceAnim.Move.SMILE, set.mouth().move());
        assertEquals(new FaceAnim(FaceAnim.Eyes.DEFAULT, null), FaceAnim.of("eyes", new JsonObject()));
        assertTrue(FaceAnim.of("hat", json("{\"anim\": 3}")).isStill());
    }

    @Test
    @DisplayName("switching a layer off and on keeps what the mod does not know")
    void switched() {
        JsonObject extras = json("{\"new\": 1}");
        JsonObject off = FaceAnim.with(extras, "eyes", "eyes", false);
        assertEquals(json("{\"new\": 1, \"anim\": {\"eyes\": false}}"), off);
        assertEquals(json("{\"new\": 1}"), extras, "the layer's own copy is never written into");
        assertEquals(extras, FaceAnim.with(off, "eyes", "eyes", true));
        assertEquals(json("{\"new\": 1, \"anim\": {\"mouth\": {}}}"), FaceAnim.with(extras, null, "mouth", true));
    }

    @Test
    @DisplayName("the colour map names the pupil, whatever its colour")
    void named() {
        int[] map = new int[4096];
        map[777] = 1;
        map[778] = 2;
        int[] kinds = FaceReader.kinds("eyes", List.of("iris", "white"), map, new int[16384]);
        assertEquals(FaceReader.PUPIL, kinds[777]);
        assertEquals(FaceReader.WHITE, kinds[778]);
        assertEquals(2, FaceReader.decode("lmA1C")[21 * 36 + 22]);
    }
}
