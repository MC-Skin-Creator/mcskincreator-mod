/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.expression;

/**
 * Tells a jump for joy from a jump: several in a row, on the spot. Running jumps are how
 * everybody travels, and one jump is a step.
 */
final class Bounces {
    private static final int ENOUGH = 3;
    /** Longest time between two jumps of a row, and how long the joy outlives the last one, in seconds. */
    private static final double APART = 0.9;

    private int count;
    private double last = Double.NEGATIVE_INFINITY;
    private boolean grounded;
    private double ground;

    /**
     * Called on every look at the player, in any rhythm.
     *
     * @param y how high they are: leaving the ground upwards is a jump, downwards a step off a ledge
     */
    boolean update(boolean onGround, double y, boolean running, double now) {
        if (now - this.last > APART || running) {
            this.count = 0;
        }
        if (this.grounded && !onGround && y > this.ground && !running) {
            this.count++;
            this.last = now;
        }
        this.grounded = onGround;
        if (onGround) {
            this.ground = y;
        }
        return this.count >= ENOUGH;
    }
}
