/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.expression;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.clixmods.mcsc.mod.face.AnimatedFace;
import fr.clixmods.mcsc.mod.face.FaceClock.State;
import fr.clixmods.mcsc.mod.project.LayerLabel;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.ProjectJson;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReactingFaceTest {
    private static final State ASLEEP = new State(0, 0, 2, 0);

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private static void put(byte[] rgba, int texel, int grey) {
        rgba[texel * 4] = rgba[texel * 4 + 1] = rgba[texel * 4 + 2] = (byte) grey;
        rgba[texel * 4 + 3] = (byte) 255;
    }

    /** Skin under two eyes that neither look around nor blink. */
    private static SkinProject project() {
        byte[] skin = new byte[Composite.BYTES];
        for (int texel = 0; texel < 4096; texel++) {
            put(skin, texel, 160);
        }
        byte[] eyes = new byte[Composite.BYTES];
        put(eyes, 777, 255);
        put(eyes, 778, 30);
        put(eyes, 781, 30);
        put(eyes, 782, 255);
        SkinProject project = new SkinProject();
        project.addOnTop(new PaintLayer(new LayerLabel("skin", "", 0, 0), "base", skin));
        PaintLayer drawn = new PaintLayer(new LayerLabel("eyes", "", 0, 0), "head", eyes);
        drawn.setExtras(json("{\"anim\": {\"eyes\": {\"pupil\": [778, 781], \"white\": [777, 782],"
                + "\"look\": 0, \"blink\": false}}}"));
        project.addOnTop(drawn);
        return project;
    }

    private static AnimatedFace face(SkinProject project) {
        return AnimatedFace.of(project, (category, index) -> null, Composite.of(project, (category, index) -> null));
    }

    @Test
    @DisplayName("eyes that never blink shut all the same to sleep, and the skin comes back")
    void sleeps() {
        AnimatedFace face = face(project());
        assertFalse(face.advance(0));
        assertTrue(face.advance(20, ASLEEP));
        assertFalse(face.advance(40, ASLEEP));
        assertEquals(100, face.sheet()[777 * 4] & 0xFF, "the lid is the skin, darker");
        assertArrayEquals(face.still(), face.at(ASLEEP), "asked for outside the game, the settings hold");
        assertTrue(face.advance(60, new State(1, 0, 0, 0)), "and the gaze moves too");
        assertTrue(face.advance(80));
        assertArrayEquals(face.still(), face.sheet());
    }

    @Test
    @DisplayName("the switch is the site's field, written only when off, and follows the face to the disk")
    void switchedOff() {
        SkinProject project = project();
        assertTrue(project.reactsToGame());
        assertTrue(face(project).reacts());
        assertFalse(json(ProjectJson.project(project)).has(SkinProject.EXPRESSIONS));

        project.setReactsToGame(false);
        assertFalse(json(ProjectJson.project(project)).get(SkinProject.EXPRESSIONS).getAsBoolean());
        AnimatedFace face = face(project);
        assertFalse(face.reacts());
        assertFalse(face.copy().reacts());
        assertFalse(AnimatedFace.read(json(face.write().toString())).reacts());

        project.setReactsToGame(true);
        assertFalse(project.extras().has(SkinProject.EXPRESSIONS));
    }
}
