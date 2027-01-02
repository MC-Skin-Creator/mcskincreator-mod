/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.companion;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import fr.clixmods.mcsc.mod.companion.CompanionLife.Posture;
import fr.clixmods.mcsc.mod.companion.CompanionModels.Signal;

/**
 * Where every piece of a companion is at one instant. The website's {@code companionPose},
 * number for number: a function of the instant alone, which {@code CompanionTest} compares
 * with what the site exports. What the game adds to it - a hop from one shoulder to the
 * other - is {@link CompanionMotion}'s.
 */
public final class CompanionPose {
    /** The face of the head's outer layer, and the widest hat brim. */
    private static final double SKULL = 4.32;
    private static final double BRIM = 5;
    private static final double FOOT = 1.2;
    private static final double TURN = 2 * Math.PI;

    private static final double GAZE_PERIOD = 13;
    /** Where it looks along that time: the instant, outward, down, tilted away from the head. */
    private static final double[][] GAZE = {
        {0, 0, 0, 0}, {1.6, 0, 0, 0}, {2.1, 0.5, 0.04, 0}, {4, 0.5, 0.04, 0}, {4.5, -0.42, -0.3, 0.06},
        {6.6, -0.42, -0.3, 0.06}, {7.1, 0, 0, 0.26}, {8.6, 0, 0, 0.26}, {9.1, 0.28, 0.28, 0},
        {10.6, 0.28, 0.28, 0}, {11.2, 0, 0, 0}, {GAZE_PERIOD, 0, 0, 0}
    };

    /** What it stands on. */
    public enum Spot { LEFT, RIGHT, BACK, CHEST, BEHIND }

    /**
     * @param tilt how far it is laid forward, for a character who is not standing
     * @param head which side of it the character's head is on, 0 for neither
     */
    public record Perch(Spot spot, double x, double y, double z, double tilt, double yaw, int head) {
    }

    private record Mood(Map<Signal, Double> signals, boolean shut) {
    }

    private CompanionPose() {
    }

    /**
     * @return a placement for each bone, in the character's frame; null for one that is not drawn
     */
    public static List<Placement> of(CompanionModels.Model model, CompanionLife life, Perch perch) {
        Mood mood = mood(life, perch.x() >= 0 ? 1 : -1);
        Placement root = Placement.at(perch.x(), perch.y(), perch.z());
        root = perch.tilt() == 0 ? root.turned(0, perch.yaw(), 0)
                : root.turned(perch.tilt(), 0, 0).turned(0, perch.yaw(), 0);
        root = root.scaled(model.scale());

        List<Placement> placed = new ArrayList<>();
        List<Placement> drawn = new ArrayList<>();
        for (CompanionModels.Bone bone : model.bones()) {
            boolean still = bone.tuck() != 0 && bone.tuck() == perch.head();
            double[] rot = (still ? bone.tuckRot() : bone.rot()).clone();
            double[] pivot = bone.pivot().clone();
            if (!still) {
                bone.moves().forEach((signal, move) -> {
                    double value = mood.signals().get(signal);
                    for (int axis = 0; axis < 3; axis++) {
                        rot[axis] += move[axis] * value;
                        pivot[axis] += move.length > 3 ? move[axis + 3] * value : 0;
                    }
                });
            }
            Placement at = (bone.parent() < 0 ? root : placed.get(bone.parent()))
                    .moved(pivot[0], pivot[1], pivot[2]).turned(rot[0], rot[1], rot[2]);
            placed.add(at);
            drawn.add(bone.eyes() != null && bone.eyes() == mood.shut() ? null : at);
        }
        return drawn;
    }

    /** Where it stands: its shoulder, the other one when an arm is in the way, or a lying body. */
    public static Perch perch(CompanionModels.Model model, CompanionLife life) {
        double[] neck = life.neck();
        double back = neck[2] - 2 - life.padding() - life.pack();
        if (life.posture() == Posture.PRONE) {
            return new Perch(Spot.BACK, neck[0], neck[1] - 6, back, -Math.PI / 2, 0, 0);
        }
        if (life.posture() == Posture.SUPINE) {
            return new Perch(Spot.CHEST, neck[0], neck[1] - 7, neck[2] + 2 + life.padding(), Math.PI / 2,
                    life.left() ? 2.2 : -2.2, 0);
        }
        Perch own = shoulder(model, life, life.left());
        Perch found = own != null ? own : shoulder(model, life, !life.left());
        return found != null ? found
                : new Perch(Spot.BEHIND, neck[0], neck[1] - 6, back, -0.5, life.bodyYaw() + Math.PI, 0);
    }

    /** The shoulder of a side, or null when it is taken or the arm is raised through it. */
    private static Perch shoulder(CompanionModels.Model model, CompanionLife life, boolean left) {
        if (!(left ? life.leftFree() : life.rightFree())) {
            return null;
        }
        int side = left ? 1 : -1;
        CompanionLife.Arm arm = left ? life.leftArm() : life.rightArm();
        double turned = life.headYaw() - life.bodyYaw();
        double skull = SKULL * (Math.abs(Math.cos(turned)) + Math.abs(Math.sin(turned)));
        double inner = Math.max(skull, life.hat() ? BRIM : 0) + 0.2;
        double x = side * Math.min(inner + model.reach(), 8.9);
        // The feet, toward the middle of the arm when the creature leans out.
        double feet = side * Math.min(Math.abs(x), 6.8);
        double top = Double.NEGATIVE_INFINITY;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                top = Math.max(top, top(life, arm, feet + i * FOOT, j * FOOT));
            }
        }
        double[] neck = life.neck();
        // Held straight out to the side, the arm is a branch to stand on; raised in front, it
        // comes up under the creature's nose.
        if (Math.max(top, top(life, arm, feet, 3)) > neck[1] + 3.1 + life.padding()) {
            return null;
        }
        return new Perch(left ? Spot.LEFT : Spot.RIGHT, neck[0] + Math.cos(life.bodyYaw()) * x,
                Math.max(top, neck[1] + life.padding() - 1), neck[2] - Math.sin(life.bodyYaw()) * x,
                0, life.bodyYaw(), -side);
    }

    /** The height at which a vertical line meets the top of an arm, minus infinity beside it. */
    private static double top(CompanionLife life, CompanionLife.Arm arm, double besideX, double besideZ) {
        double cos = Math.cos(life.bodyYaw());
        double sin = Math.sin(life.bodyYaw());
        double x = life.neck()[0] + cos * besideX + sin * besideZ;
        double z = life.neck()[2] - sin * besideX + cos * besideZ;
        double[] m = arm.placement().m;
        double[] from = {x - m[12], 100 - m[13], z - m[14]};
        double near = 0;
        double far = Double.POSITIVE_INFINITY;
        for (int axis = 0; axis < 3; axis++) {
            double low = arm.box()[axis] - life.padding();
            double high = arm.box()[axis] + arm.box()[axis + 3] + life.padding();
            double at = m[axis * 4] * from[0] + m[axis * 4 + 1] * from[1] + m[axis * 4 + 2] * from[2];
            double down = -m[axis * 4 + 1];
            if (Math.abs(down) < 1e-6) {
                if (at < low || at > high) {
                    return Double.NEGATIVE_INFINITY;
                }
                continue;
            }
            near = Math.max(near, Math.min((low - at) / down, (high - at) / down));
            far = Math.min(far, Math.max((low - at) / down, (high - at) / down));
        }
        return near <= far ? 100 - near : Double.NEGATIVE_INFINITY;
    }

    /** What it does with its time. {@code side} is 1 on the left shoulder, -1 on the right. */
    private static Mood mood(CompanionLife life, int side) {
        Map<Signal, Double> signals = new EnumMap<>(Signal.class);
        for (Signal signal : Signal.values()) {
            signals.put(signal, 0.0);
        }
        boolean asleep = life.posture() == Posture.SUPINE;
        double time = life.time();
        double pace = Math.min(1, life.pace());
        double calm = 1 - pace;
        signals.put(Signal.HOLD, asleep ? 0
                : Math.max(life.posture() == Posture.PRONE ? 0.8 : 0, Math.max(pace, 0.6 * life.air())));
        signals.put(Signal.AIR, life.air());
        boolean shut = asleep;
        if (!life.alive()) {
            return new Mood(signals, shut);
        }
        double flap = 0;
        double wag;
        if (life.loop() > 0) {
            // Only what comes back to its start; shorter than two seconds, it is a stride.
            double u = time / life.loop() % 1;
            wag = Math.sin(TURN * u);
            if (life.loop() >= 2) {
                signals.put(Signal.BREATHE, Math.sin(TURN * u));
                signals.put(Signal.YAW, Math.sin(TURN * u) * 0.35 * side * calm);
                signals.put(Signal.FLICK, bump(u, 0.2, 0.1));
                shut = shut || u >= 0.6 && u < 0.6 + 0.15 / life.loop();
            }
        } else {
            signals.put(Signal.BREATHE, Math.sin(TURN * time / (asleep ? 4.4 : 3.2)));
            wag = Math.sin(TURN * time / 2.6);
            signals.put(Signal.FLICK, bump(time % 5.3, 1, 0.3));
            double shake = time % 11;
            flap = bump(shake, 8, 0.28) + bump(shake, 8.28, 0.28) + bump(shake, 8.56, 0.28);
            double often = time % 4.7;
            double gaze = time % GAZE_PERIOD;
            shut = shut || often >= 2 && often < 2.14 || gaze >= 6.7 && gaze < 6.82 || gaze >= 6.96 && gaze < 7.08;
            int next = 1;
            while (GAZE[next][0] <= gaze) {
                next++;
            }
            double[] from = GAZE[next - 1];
            double[] to = GAZE[next];
            double u = (gaze - from[0]) / (to[0] - from[0]);
            double eased = u * u * (3 - 2 * u);
            signals.put(Signal.YAW, (from[1] + (to[1] - from[1]) * eased) * side * calm);
            signals.put(Signal.PITCH, (from[2] + (to[2] - from[2]) * eased) * calm);
            signals.put(Signal.ROLL, (from[3] + (to[3] - from[3]) * eased) * -side * calm);
        }
        if (asleep) {
            signals.put(Signal.YAW, 0.0);
            signals.put(Signal.PITCH, 0.3);
            signals.put(Signal.ROLL, 0.0);
            flap = 0;
            wag *= 0.25;
        }
        // In the air the wings beat, whatever the moment.
        if (life.air() > 0 && !(life.loop() > 0)) {
            flap += Math.sin(TURN * time * 4) * life.air();
        }
        signals.put(Signal.FLAP, flap);
        signals.put(Signal.WAG, wag);
        return new Mood(signals, shut);
    }

    /** Nothing outside {@code [from, from + length]}, and a smooth bump inside. */
    private static double bump(double time, double from, double length) {
        double u = (time - from) / length;
        return u <= 0 || u >= 1 ? 0 : Math.sin(u * Math.PI);
    }
}
