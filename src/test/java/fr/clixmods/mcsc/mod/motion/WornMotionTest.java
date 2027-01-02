/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.motion;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import com.google.gson.JsonParser;
import fr.clixmods.mcsc.mod.face.AnimatedFace;
import fr.clixmods.mcsc.mod.face.SavedFace;
import fr.clixmods.mcsc.mod.project.LayerLabel;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** What comes back on the player after a restart: the effects and the face are one skin. */
class WornMotionTest {
    private static SkinProject project(int red, boolean effect) {
        byte[] skin = new byte[Composite.BYTES];
        for (int at = 0; at < skin.length; at += 4) {
            skin[at] = (byte) red;
            skin[at + 3] = -1;
        }
        for (int texel : new int[] {777, 782}) {
            skin[texel * 4] = skin[texel * 4 + 1] = skin[texel * 4 + 2] = -1;
        }
        PaintLayer layer = new PaintLayer(new LayerLabel("skin", "", 0, 0), "base", skin);
        layer.setExtras(JsonParser.parseString(
                "{\"anim\": {\"eyes\": {\"pupil\": [778, 781], \"white\": [777, 782]}}}").getAsJsonObject());
        layer.setMotion(effect ? Motion.of(Motion.Effect.FLAMES) : null);
        SkinProject project = new SkinProject();
        project.addOnTop(layer);
        return project;
    }

    private static MovingSheet sheet(SkinProject project) {
        return Composite.moving(project, (category, index) -> null);
    }

    private static SavedFace.Kept face(SkinProject project) {
        byte[] rest = Composite.of(project, (category, index) -> null);
        return new SavedFace.Kept(AnimatedFace.of(project, (category, index) -> null, rest), SkinModel.SLIM);
    }

    @Test
    @DisplayName("the effects and the face of one skin come back together, the face on top")
    void together() {
        SkinProject project = project(200, true);
        WornMotion.Kept kept = WornMotion.Kept.of(sheet(project), face(project));
        assertEquals(2, kept.painters().size());
        assertEquals(MovingSheet.class, kept.painters().get(0).getClass());
        assertArrayEquals(Composite.of(project, (category, index) -> null), kept.rest());
    }

    @Test
    @DisplayName("either comes back alone")
    void alone() {
        assertNull(WornMotion.Kept.of(null, null));
        assertEquals(1, WornMotion.Kept.of(sheet(project(200, true)), null).painters().size());
        WornMotion.Kept kept = WornMotion.Kept.of(null, face(project(200, false)));
        assertEquals(1, kept.painters().size());
        assertEquals(SkinModel.SLIM, kept.model());
    }

    @Test
    @DisplayName("a face left by another skin is not put on this one")
    void another() {
        WornMotion.Kept kept = WornMotion.Kept.of(sheet(project(200, true)), face(project(90, false)));
        assertEquals(List.of(MovingSheet.class), kept.painters().stream().map(Object::getClass).toList());
    }
}
