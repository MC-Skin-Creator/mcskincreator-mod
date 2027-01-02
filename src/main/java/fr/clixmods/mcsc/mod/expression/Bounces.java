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
    private boolean grounded = true;

    /** Called on every look at the player, in any rhythm. */
    boolean update(boolean onGround, boolean rising, boolean running, double now) {
        if (now - this.last > APART || running) {
            this.count = 0;
        }
        if (this.grounded && !onGround && rising && !running) {
            this.count++;
            this.last = now;
        }
        this.grounded = onGround;
        return this.count >= ENOUGH;
    }
}
