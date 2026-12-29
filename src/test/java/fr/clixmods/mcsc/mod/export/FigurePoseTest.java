/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import fr.clixmods.mcsc.mod.export.SkinSheet.Part;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * What a pose does to the character's shape, measured on the placed parts: the site's own
 * suite, "Poses (poseAngles)". Distances are in texels.
 */
class FigurePoseTest {
    /** Under a quarter of a texel nothing shows, since the skin is drawn texel by texel. */
    private static final double UNSEEN = 0.25;

    /**
     * How deep an arm goes into the head. The texel above the shoulder joint is left out, as
     * on the site: it slides under the skull's edge as soon as an arm turns.
     */
    private static double inHead(Map<Part, Transform> pose, Part arm, boolean slim) {
        // The head's own frame, read off where it takes the three axes.
        Transform head = pose.get(Part.HEAD);
        double[] origin = head.apply(0, 0, 0);
        double[][] axes = {head.apply(1, 0, 0), head.apply(0, 1, 0), head.apply(0, 0, 1)};
        double[] skull = FigureShape.box(Part.HEAD, slim);
        double[] box = FigureShape.box(arm, slim);
        double worst = 0;
        for (double x = box[0]; x <= box[3]; x++) {
            for (double y = box[1]; y <= FigureShape.joint(arm)[1] - 1; y++) {
                for (double z = box[2]; z <= box[5]; z++) {
                    double[] point = pose.get(arm).apply(x, y, z);
                    double depth = Double.MAX_VALUE;
                    for (int axis = 0; axis < 3; axis++) {
                        double along = 0;
                        for (int k = 0; k < 3; k++) {
                            along += (point[k] - origin[k]) * (axes[axis][k] - origin[k]);
                        }
                        depth = Math.min(depth, Math.min(along - skull[axis], skull[axis + 3] - along));
                    }
                    worst = Math.max(worst, depth);
                }
            }
        }
        return worst;
    }

    /** The middle of the hand's end of an arm. */
    private static double[] hand(Map<Part, Transform> pose, Part arm) {
        double[] box = FigureShape.box(arm, false);
        return pose.get(arm).apply((box[0] + box[3]) / 2, box[1], 0);
    }

    @ParameterizedTest
    @EnumSource(FigurePose.class)
    void noArmGoesThroughTheHead(FigurePose pose) {
        for (int step = 0; step <= 120; step++) {
            Map<Part, Transform> placed = step == 120 ? pose.still() : pose.at(step / 120.0);
            for (Part arm : new Part[] {Part.ARM_R, Part.ARM_L}) {
                for (boolean slim : new boolean[] {false, true}) {
                    double depth = inHead(placed, arm, slim);
                    assertTrue(depth <= UNSEEN, arm + " is " + depth + " into the head at step " + step);
                }
            }
        }
    }

    @Test
    void theTPoseHoldsBothArmsStraightOut() {
        Map<Part, Transform> pose = FigurePose.T_POSE.still();
        double[] right = hand(pose, Part.ARM_R);
        double[] left = hand(pose, Part.ARM_L);
        assertTrue(right[0] < -14 && left[0] > 14, "hands out to the sides");
        assertEquals(right[1], left[1], 1e-6);
        // The site's joint is at the arm's inner edge, so the arm turns up onto the shoulder.
        assertEquals(25, right[1], 1e-6, "level with the shoulders");
        assertEquals(0, right[2], 1e-6, "neither forward nor back");
    }

    @Test
    void theWaveRaisesTheRightHandBesideTheHeadAndLeavesTheLeft() {
        for (int step = 0; step < 60; step++) {
            Map<Part, Transform> pose = FigurePose.WAVE.at(step / 60.0);
            assertTrue(hand(pose, Part.ARM_R)[1] > 28, "hand up at step " + step);
            assertTrue(hand(pose, Part.ARM_L)[1] < 13, "other arm down at step " + step);
        }
    }

    @Test
    void theWaveGoesFromSideToSideAndNeverOverTheHead() {
        double nearest = -100;
        double farthest = 0;
        for (int step = 0; step < 60; step++) {
            double x = hand(FigurePose.WAVE.at(step / 60.0), Part.ARM_R)[0];
            nearest = Math.max(nearest, x);
            farthest = Math.min(farthest, x);
        }
        assertTrue(nearest - farthest > 5, "too small to see: " + (nearest - farthest));
        assertTrue(nearest < -4, "over the head at " + nearest);
    }
}
