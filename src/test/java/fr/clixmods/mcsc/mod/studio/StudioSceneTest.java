/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import fr.clixmods.mcsc.mod.scene.ScenePose;
import org.junit.jupiter.api.Test;

/** The list of characters and its history, with no game under it. */
class StudioSceneTest {
    static StudioActor actor(String id, String dimension) {
        return new StudioActor(id, "Skin of " + id, new StudioActor.Spot(dimension, 1.5, 64, -3.25, 90),
                StudioActor.Stance.STANDING, new StudioActor.Look("a".repeat(64), false));
    }

    private static StudioActor actor(String id) {
        return actor(id, "minecraft:overworld");
    }

    @Test
    void addingSelectsAndUndoingLetsGo() {
        StudioScene scene = new StudioScene();
        assertTrue(scene.add(actor("one")));
        assertEquals("one", scene.selected().id());
        scene.undo();
        assertTrue(scene.actors().isEmpty());
        assertNull(scene.selected());
        scene.redo();
        assertEquals(List.of(actor("one")), scene.actors());
    }

    @Test
    void aGestureIsOneStepHoweverOftenItMoves() {
        StudioScene scene = new StudioScene(List.of(actor("one")));
        scene.beginGesture();
        for (int step = 1; step <= 20; step++) {
            float yaw = step;
            scene.change("one", actor -> actor.with(actor.spot().turned(yaw)));
        }
        scene.endGesture();
        assertEquals(20, scene.find("one").spot().yaw());
        scene.undo();
        assertEquals(90, scene.find("one").spot().yaw());
        assertFalse(scene.canUndo());
    }

    @Test
    void aGestureThatChangesNothingIsNoStep() {
        StudioScene scene = new StudioScene(List.of(actor("one")));
        scene.beginGesture();
        scene.endGesture();
        scene.change("one", actor -> actor.with(actor.stance().posed(ScenePose.IDLE)));
        assertFalse(scene.canUndo());
        assertEquals(0, scene.revision());
    }

    @Test
    void aNewChangeForgetsWhatWasUndone() {
        StudioScene scene = new StudioScene(List.of(actor("one"), actor("two")));
        scene.remove("one");
        scene.undo();
        assertTrue(scene.canRedo());
        scene.remove("two");
        assertFalse(scene.canRedo());
    }

    @Test
    void eachDimensionHasItsOwnCharacters() {
        StudioScene scene = new StudioScene(List.of(actor("one"), actor("two", "minecraft:the_nether")));
        assertEquals(List.of(actor("two", "minecraft:the_nether")), scene.in("minecraft:the_nether"));
        assertTrue(scene.in("minecraft:the_end").isEmpty());
    }

    @Test
    void aFullSceneTakesNobodyElse() {
        StudioScene scene = new StudioScene();
        for (int index = 0; index < StudioScene.MAX_ACTORS; index++) {
            assertTrue(scene.add(actor("actor" + index)));
        }
        assertTrue(scene.isFull());
        assertFalse(scene.add(actor("one more")));
        assertEquals(StudioScene.MAX_ACTORS, scene.actors().size());
    }

    @Test
    void anAngleStaysWithinATurn() {
        assertEquals(-170, StudioActor.wrap(190));
        assertEquals(170, StudioActor.wrap(-190));
        assertEquals(-180, StudioActor.wrap(180));
        assertEquals(0, StudioActor.wrap(720));
    }
}
