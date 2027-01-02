/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.particle;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Where every particle is at a moment, worked out from that moment alone.
 *
 * <p>Nothing is born, stored or ticked: particle number i is always there, and its path is a
 * function of time. It costs a few dozen sums a frame for the one character who has some, and
 * it is the site's own function ({@code particlePoints}), so that the game shows what the
 * site's preview did.
 *
 * <p>In the site's frame: one unit per pixel of the skin, y up from the feet, +z the front.
 */
public final class ParticleMotion {
    private static final double GOLDEN = 0.618034;
    private static final int[][] COUNT = {{9, 18, 32}, {6, 12, 22}, {8, 14, 24}};

    /** In blocks: past the first, half of them are enough; past the second, nobody would see them. */
    private static final double FEWER = 16;
    private static final double NONE = 32;

    /** @param art which of the effect's two drawings */
    public record Point(double x, double y, double z, double size, double angle, int art) {
    }

    private ParticleMotion() {
    }

    public static int count(Particles particles) {
        return COUNT[particles.shape().ordinal()][particles.density() - 1];
    }

    /** The most that are drawn around one character, all effects together. */
    static final int CEILING = 48;

    /** How many each effect draws: what it asks for, or its share of the ceiling. */
    public static int[] shares(List<Particles> all) {
        int[] asked = all.stream().mapToInt(one -> one.visible() ? count(one) : 0).toArray();
        int total = IntStream.of(asked).sum();
        return total <= CEILING ? asked
                : IntStream.of(asked).map(one -> one == 0 ? 0 : Math.max(1, one * CEILING / total)).toArray();
    }

    /**
     * How many of {@code count} are worth drawing in the world.
     *
     * @param setting  the game's own, 0 for all of its particles, 1 for fewer, 2 for the least
     * @param distance from the camera, in blocks
     */
    public static int inWorld(int count, int setting, double distance) {
        if (setting > 1 || distance > NONE) {
            return 0;
        }
        int fewer = setting == 1 ? (count + 1) / 2 : count;
        return distance > FEWER ? (fewer + 1) / 2 : fewer;
    }

    /**
     * @param speed of the walk, 0 to 1: nothing is left behind somebody who stands still
     * @param count how many, {@link #count} of them at most
     */
    public static List<Point> at(Particles particles, double seconds, double speed, int count) {
        ParticleEffects.Effect effect = ParticleEffects.byId(particles.id());
        ParticleEffects.Shape shape = particles.shape();
        boolean trail = shape == ParticleEffects.Shape.TRAIL;
        boolean feet = shape == ParticleEffects.Shape.FEET;
        double pace = trail ? Math.min(1, speed * 1.4) : 1;
        if (effect == null || !particles.visible() || pace <= 0.05) {
            return List.of();
        }
        boolean fall = effect.motion() == ParticleEffects.Motion.FALL;
        boolean rise = effect.motion() == ParticleEffects.Motion.RISE;
        double life = trail ? 1.1 : feet ? effect.life() * 0.6 : effect.life();

        int copy = particles.copy();
        List<Point> points = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double u = seconds / life + (i * GOLDEN + copy * 0.37) % 1;
            int turn = (int) Math.floor(u);
            double k = u - turn;

            // Grows, lives, shrinks: never see-through, which the game would have to sort.
            double size = effect.size() * pace * (rise || fall
                    ? Math.min(1, Math.min(k / 0.12, (1 - k) / 0.22)) : Math.sin(Math.PI * k));
            if (feet) {
                size *= 0.8;
            }
            if (size < 0.15) {
                continue;
            }

            double swing = 2 * Math.PI * (k * 1.5 + noise(copy, i, 5, turn));
            double side = noise(copy, i, 0, turn);
            double x;
            double y;
            double z;
            if (trail) {
                double height = noise(copy, i, 1, turn);
                x = (side - 0.5) * 11;
                y = fall ? (3 + 15 * height) * (1 - 0.8 * k) : 1 + 11 * height + (rise ? 6 * k : 0);
                z = -3 - 2 * noise(copy, i, 2, turn) - 26 * k * pace;
            } else {
                double height = noise(copy, i, 2, turn);
                double radius = feet ? 5 + 6 * noise(copy, i, 1, turn) + 3 * k
                        // Never closer than the arms, which end at 8.
                        : 10.5 + 5.5 * noise(copy, i, 1, turn);
                x = Math.cos(2 * Math.PI * side) * radius;
                z = Math.sin(2 * Math.PI * side) * radius;
                if (feet) {
                    y = fall ? 1 + 6 * (1 - k) : rise ? 0.5 + (4 + 6 * height) * k : 1 + 5 * height;
                } else if (fall) {
                    double top = 26 + 11 * height;
                    y = top - (top - 1) * k;
                } else {
                    y = rise ? 2 + 20 * height + 14 * k : 2 + 32 * height + k;
                }
            }
            x += Math.sin(swing) * effect.sway();
            z += Math.cos(swing) * effect.sway() * 0.5;
            points.add(new Point(x, y, z, size, Math.sin(swing) * effect.tilt(),
                    noise(copy, i, 6, turn) < 0.55 ? 0 : 1));
        }
        return points;
    }

    /** One of the draws of a particle, new ones at each turn. The site's own noise: see AccessoryPaint. */
    private static double noise(int copy, int particle, int draw, int turn) {
        int h = (int) (long) ((double) (particle * 8 + draw) * 374761393 + (double) (turn & 1023) * 668265263
                + (11 + copy) * 1442695041.0);
        h = (int) (long) ((double) (h ^ h >>> 13) * 1274126177);
        h ^= h >>> 16;
        return (h & 0xFFFFFFFFL) / 4294967295.0;
    }
}
