/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.scene;

/**
 * Where the two arms are held in a pose the game's player model does not have: the wave
 * and the T-pose.
 *
 * <p>Every other pose is a situation the model animates by itself ({@link ScenePose}).
 * These two are angles, in radians and in the model's own terms: x swings an arm forward
 * and up, z spreads it, and on the right arm a positive z goes away from the body while
 * it hangs, a negative one once it is raised. They replace what the model worked out,
 * the idle sway included.
 *
 * <p>The gestures are the site's ({@code poseAngles} in {@code engine/renderer.ts}). There
 * y and z point the other way, so its z angles change sign here. Nothing of the game is
 * used, so the exports read the same two gestures and the tests need no client.
 */
public record ArmBend(float rightX, float rightZ, float leftX, float leftZ) {
    /** Arms straight out. Nothing moves, as on the site. */
    public static final ArmBend T_POSE =
            new ArmBend(0, (float) (Math.PI / 2), 0, (float) (-Math.PI / 2));

    /** How fast the hand goes, in radians a second: a wave every second and a quarter. */
    static final double WAVE_SPEED = 5;

    /**
     * The arm goes up around x, never z: past a quarter turn around z the shoulder's corner
     * crosses into the head, which the shoulder is flush with.
     */
    private static final double RAISED = -2.95;
    private static final double OPEN = 0.4;
    private static final double SWING = 0.35;
    private static final double SWAY = 0.05;

    /**
     * The right arm up and waving, the left one hanging.
     *
     * @param angle  how far into the wave, a whole turn being one wave; everything here
     *               beats once a turn, so the end of one is the start of the next
     * @param moving false holds the arm up without waving it
     */
    public static ArmBend wave(double angle, boolean moving) {
        if (!moving) {
            return new ArmBend((float) RAISED, (float) -OPEN, 0, 0);
        }
        double along = Math.sin(angle) * SWAY;
        double out = Math.cos(angle) * SWAY + SWAY;
        return new ArmBend((float) (RAISED + along), (float) (out - OPEN - Math.sin(angle) * SWING),
                (float) -along, (float) -out);
    }
}
