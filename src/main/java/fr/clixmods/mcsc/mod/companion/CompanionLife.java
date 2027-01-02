/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.companion;

/**
 * How a companion lives at one instant: where the character's parts are, and what the
 * character is doing. Everything is in the website's frame and in pixels.
 *
 * @param time     in seconds
 * @param loop     seconds after which everything must be back where it was, or 0
 * @param alive    false for a still picture, everything at rest
 * @param pace     0 standing still, 1 running
 * @param air      0 on the ground, 1 in the middle of a jump
 * @param neck     the top of the torso
 * @param padding  what covers the arms and the torso: the outer layer, or armour
 * @param pack     what the back carries on top of that
 * @param hat      whether something wide is on the head
 * @param leftFree false when something else sits on that shoulder already
 */
public record CompanionLife(boolean left, double time, double loop, boolean alive, Posture posture,
                            double pace, double air, double[] neck, double bodyYaw, double headYaw,
                            Arm rightArm, Arm leftArm, double padding, double pack, boolean hat,
                            boolean leftFree, boolean rightFree) {
    /** How the body lies: standing, face down - swimming, gliding - or on the back, asleep. */
    public enum Posture { UP, PRONE, SUPINE }

    /**
     * @param placement where the arm is
     * @param box       its lower corner in that placement, then its size
     */
    public record Arm(Placement placement, double[] box) {
    }
}
