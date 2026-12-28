/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.clixmods.mcsc.mod.export.FigurePose;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The two poses the game's model does not have, on the game's own proportions: its arms turn
 * around a point the exports' do not share, so the head has to be cleared here as well.
 */
class ScenePoseTest {
    private static final float PERIOD = (float) (Math.PI * 2 / ArmBend.WAVE_SPEED);

    /** The right arm of the game's model: y runs down, and the shoulder is at -5, 2. */
    private static double inHead(ArmBend arms, boolean slim) {
        // As ModelPart turns a part: z, then y, then x, on the joint.
        Matrix4f turn = new Matrix4f().translation(-5, 2, 0).rotateZ(arms.rightZ()).rotateX(arms.rightX());
        double worst = 0;
        for (int x = slim ? -2 : -3; x <= 1; x++) {
            // From a texel below the joint, as on the site: what is above slides under the skull.
            for (int y = 1; y <= 10; y++) {
                for (int z = -2; z <= 2; z++) {
                    Vector3f point = turn.transformPosition(new Vector3f(x, y, z));
                    double depth = Math.min(Math.min(point.x + 4, 4 - point.x),
                            Math.min(Math.min(point.y + 8, -point.y), Math.min(point.z + 4, 4 - point.z)));
                    worst = Math.max(worst, depth);
                }
            }
        }
        return worst;
    }

    @Test
    void theArmsStayOutOfTheHead() {
        for (int step = 0; step <= 120; step++) {
            ArmBend arms = ScenePose.WAVE.arms(PERIOD * step / 120, true);
            assertTrue(inHead(arms, false) <= 0.25 && inHead(arms, true) <= 0.25, "wave, step " + step);
        }
        assertTrue(inHead(ScenePose.WAVE.arms(3, false), false) <= 0.25, "wave, stopped");
        assertTrue(inHead(ArmBend.T_POSE, false) <= 0.25, "T-pose");
    }

    @Test
    void theWaveLoopsWithoutAJump() {
        ArmBend start = ScenePose.WAVE.arms(0, true);
        ArmBend end = ScenePose.WAVE.arms(PERIOD, true);
        assertEquals(start.rightX(), end.rightX(), 1e-5);
        assertEquals(start.rightZ(), end.rightZ(), 1e-5);
        assertEquals(start.leftX(), end.leftX(), 1e-5);
        assertEquals(start.leftZ(), end.leftZ(), 1e-5);
    }

    @Test
    void stoppingHoldsTheGestureStill() {
        for (ScenePose pose : new ScenePose[] {ScenePose.WAVE, ScenePose.T_POSE}) {
            assertNotNull(pose.arms(0, false));
            assertEquals(pose.arms(0, false), pose.arms(7.3F, false), pose.name());
        }
    }

    @ParameterizedTest
    @EnumSource(ScenePose.class)
    void onlyTheTwoGesturesTakeTheArmsFromTheGame(ScenePose pose) {
        boolean gesture = pose == ScenePose.WAVE || pose == ScenePose.T_POSE;
        assertEquals(gesture, pose.arms(1, true) != null);
        assertEquals(gesture, pose.arms(1, false) != null);
    }

    /** The exports take the scene's pose by name, and fall back to standing in silence. */
    @ParameterizedTest
    @EnumSource(ScenePose.class)
    void theExportsKnowEveryPose(ScenePose pose) {
        assertEquals(pose.name(), FigurePose.named(pose.name()).name());
        assertEquals(pose.labelKey(), FigurePose.named(pose.name()).labelKey());
    }
}
