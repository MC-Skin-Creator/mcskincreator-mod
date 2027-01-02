/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

/**
 * How a bone gives to the movement: angles in radians, in the site's frame, per unit of each
 * term of a {@link Drive}. The same sum as {@code give} in the website's
 * {@code engine/motion.ts}, with no memory; a term left out is null.
 *
 * @param lag how late the bone is on the wave, which is what makes a chain supple
 */
public record Sway(double lag, double[] idle, double[] twitch, double[] step, double[] hop, double[] run,
                   double[] rise, double[] fall, double[] turn, double[] whirl, double[] flat) {
    /** @return the angles to add to the bone's own, about x, y and z */
    public double[] give(Drive drive) {
        double[] out = new double[3];
        double wave = Math.sin(drive.beat() - this.lag);
        // The second wave keeps the rest from being a metronome.
        add(out, this.idle, drive.calm() * (wave + 0.3 * Math.sin(2 * (drive.beat() - this.lag) + 1)));
        double start = Math.max(0, wave);
        double four = start * start * start * start;
        add(out, this.twitch, drive.calm() * four * four * four);
        add(out, this.step, drive.pace() * Math.cos(drive.stride() - this.lag));
        add(out, this.hop, drive.pace() * Math.cos(2 * (drive.stride() - this.lag)));
        add(out, this.run, drive.pace());
        add(out, this.rise, drive.rise());
        add(out, this.fall, drive.fall());
        // The wind of moving holds what it carries: less room for a turn.
        double turned = drive.turn() * (1 - 0.6 * Math.max(drive.pace(), drive.flat()));
        add(out, this.turn, turned);
        add(out, this.whirl, Math.abs(turned));
        add(out, this.flat, drive.flat());
        return out;
    }

    private static void add(double[] out, double[] angles, double amount) {
        if (angles != null) {
            for (int axis = 0; axis < 3; axis++) {
                out[axis] += angles[axis] * amount;
            }
        }
    }
}
