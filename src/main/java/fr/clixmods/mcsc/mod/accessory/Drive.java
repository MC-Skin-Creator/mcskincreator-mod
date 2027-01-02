/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

/**
 * What a character is doing, as far as what hangs from it is concerned. The same terms as
 * the website's {@code engine/motion.ts}; nothing here knows of accessories or of a head.
 *
 * @param beat   the phase of the breathing at rest, in radians
 * @param calm   how much of it is seen, 0 to 1
 * @param stride the phase of the stride, in radians: the legs follow its cosine
 * @param pace   its amount, 0 to 1
 * @param rise   going up, 0 to 1
 * @param fall   coming down, 0 to 1
 * @param turn   -1 to 1, positive when turning to its own left
 * @param flat   lying along the movement - swimming, asleep, gliding - 0 to 1
 */
public record Drive(double beat, double calm, double stride, double pace,
                    double rise, double fall, double turn, double flat) {
    public static final Drive STILL = new Drive(0, 0, 0, 0, 0, 0, 0, 0);

    /**
     * From what the game animates a player with.
     *
     * @param age   in ticks, what the idle arms sway by
     * @param pos   the walk animation's position, and {@code speed} its amount
     * @param lift  the vertical movement, 1 for a jump and -1 for a long fall
     */
    public static Drive of(double age, double pos, double speed, double lift, double turn, double flat) {
        double lying = clamp(flat, 0, 1);
        double pace = clamp(speed, 0, 1) * (1 - lying);
        double free = 1 - lying;
        return new Drive(age * 0.09, 1 - 0.85 * pace, pos * 0.6662, pace,
                Math.max(0, lift) * free, Math.max(0, -lift) * free, turn, lying);
    }

    static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }
}
