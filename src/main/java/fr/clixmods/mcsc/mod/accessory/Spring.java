/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

/** A value that runs after its target, goes a little past it and comes back. */
public final class Spring {
    /** An explicit spring bursts on a long frame, so time goes by in small steps. */
    private static final double STEP = 0.01;

    private final double stiffness;
    private final double damping;
    private double value;
    private double speed;

    public Spring(double stiffness, double damping) {
        this.stiffness = stiffness;
        this.damping = damping;
    }

    /** @param seconds since the last call */
    public double follow(double target, double seconds) {
        for (double left = Math.min(seconds, 0.25); left > 0; left -= STEP) {
            double h = Math.min(left, STEP);
            this.speed += ((target - this.value) * this.stiffness - this.speed * this.damping) * h;
            this.value += this.speed * h;
        }
        return this.value;
    }

    public double value() {
        return this.value;
    }

    public void reset() {
        this.value = 0;
        this.speed = 0;
    }
}
