/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import java.util.EnumMap;
import java.util.Map;

import fr.clixmods.mcsc.mod.export.SkinSheet.Part;
import fr.clixmods.mcsc.mod.scene.ArmBend;

/**
 * How the exported character stands, and one cycle of each movement.
 *
 * <p>These are the scene's poses under the same names, computed here instead of asked of
 * the game, because an export is drawn away from the render thread and the same on every
 * game version. The angles are the site's ({@code engine/renderer.ts}), which are the
 * game's own {@code HumanoidModel} put in a space where up is up: x is the character's
 * left, y is up, z is forward.
 *
 * <p>A movement is given as a <strong>fraction of its cycle</strong> rather than as a
 * time, so a loop closes by construction: whatever the number of frames, the one after
 * the last is the first. The game sways the arms at two speeds that never meet again;
 * here, as on the site, they sway once per cycle.
 */
public enum FigurePose {
    IDLE(false, 0),
    WALK(true, 0),
    RUN(true, 0),
    SNEAK(true, 0),
    SWIM(true, 0),
    ATTACK(true, 0.15),
    SIT(false, 0),
    SLEEP(false, 0),
    ELYTRA(false, 0),
    WAVE(false, 0),
    T_POSE(false, 0);

    /** Ground speed times four, capped at one: what the game drives a stride with. */
    private static final double WALK_SPEED = 0.863;
    private static final double RUN_SPEED = 1;
    private static final double SNEAK_SPEED = 0.262;
    private static final double SWIM_CYCLE = 26;
    private static final double TURN = Math.PI * 2;

    /** Whether a still picture is taken mid-movement, and where in the cycle. */
    private final boolean stillMoves;
    private final double stillPhase;

    FigurePose(boolean stillMoves, double stillPhase) {
        this.stillMoves = stillMoves;
        this.stillPhase = stillPhase;
    }

    /** The scene's own name for the pose, already translated. */
    public String labelKey() {
        return "pose.mcskincreator." + name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The pose of this name, or standing for one the exports do not know. */
    public static FigurePose named(String name) {
        for (FigurePose pose : values()) {
            if (pose.name().equals(name)) {
                return pose;
            }
        }
        return IDLE;
    }

    /** Where each part goes in a still picture: at the point that shows what the pose is. */
    Map<Part, Transform> still() {
        return parts(this.stillPhase, this.stillMoves);
    }

    /** Where each part goes, {@code phase} of the way through the cycle, 0 to 1. */
    Map<Part, Transform> at(double phase) {
        return parts(phase, true);
    }

    /** The turn of each part around its joint, and what then happens to all of them. */
    private static final class Bend {
        private final double[] head = new double[3];
        private final double[] body = new double[3];
        private final double[] armR = new double[3];
        private final double[] armL = new double[3];
        private final double[] legR = new double[3];
        private final double[] legL = new double[3];
        /** The whole character tipped forwards, around {@code tiltY}, then rolled over. */
        private double tilt;
        private double tiltY;
        private double roll;
        private boolean crouched;

        private double[] of(Part part) {
            return switch (part) {
                case HEAD -> this.head;
                case BODY -> this.body;
                case ARM_R -> this.armR;
                case ARM_L -> this.armL;
                case LEG_R -> this.legR;
                case LEG_L -> this.legL;
            };
        }

        /** The game lowers a crouched character as well as bending it. */
        private Transform shift(Part part) {
            if (!this.crouched) {
                return Transform.NONE;
            }
            return switch (part) {
                case HEAD -> Transform.move(0, -4.2, 0);
                case BODY, ARM_R, ARM_L -> Transform.move(0, -3.2, 0);
                case LEG_R, LEG_L -> Transform.move(0, -0.2, -4);
            };
        }
    }

    private Map<Part, Transform> parts(double phase, boolean moving) {
        Bend bend = bend(phase * TURN, moving);
        Map<Part, Transform> placed = new EnumMap<>(Part.class);
        for (Part part : Part.values()) {
            double[] angles = bend.of(part);
            Transform turn = Transform.turnZ(angles[2]).after(Transform.turnY(angles[1]))
                    .after(Transform.turnX(angles[0]));
            Transform whole = bend.shift(part).after(turn.around(FigureShape.joint(part)));
            if (part == Part.HEAD || part == Part.ARM_R || part == Part.ARM_L) {
                // The torso carries the head and the arms with it.
                whole = Transform.turnX(bend.body[0]).after(Transform.turnY(bend.body[1]))
                        .around(FigureShape.joint(Part.BODY)).after(whole);
            }
            whole = Transform.turnZ(bend.roll).after(Transform.turnX(bend.tilt))
                    .around(0, bend.tiltY, 0).after(whole);
            placed.put(part, whole);
        }
        return placed;
    }

    private Bend bend(double angle, boolean moving) {
        Bend bend = new Bend();
        switch (this) {
            case WALK -> stride(bend, angle, moving ? WALK_SPEED : 0);
            case RUN -> {
                stride(bend, angle, moving ? RUN_SPEED : 0);
                // The whole character leans, hips included; the head looks ahead.
                bend.tilt = 0.2;
                bend.tiltY = 12;
                bend.head[0] = -0.2;
            }
            case SNEAK -> {
                stride(bend, angle, moving ? SNEAK_SPEED : 0);
                bend.crouched = true;
                bend.body[0] = 0.5;
                // The torso already carries these three, so what it adds is taken back.
                bend.head[0] = -0.5;
                bend.armR[0] -= 0.1;
                bend.armL[0] -= 0.1;
            }
            case SWIM -> {
                bend.tilt = Math.PI / 2;
                bend.tiltY = 16;
                stroke(bend, moving ? angle / TURN * SWIM_CYCLE : 0);
                return bend;
            }
            case ATTACK -> swing(bend, moving ? angle / TURN : 0);
            case SIT -> {
                bend.armR[0] = -Math.PI / 5;
                bend.armL[0] = -Math.PI / 5;
                bend.legR[0] = -Math.PI * 2 / 5;
                bend.legL[0] = -Math.PI * 2 / 5;
                bend.legR[1] = -Math.PI / 10;
                bend.legL[1] = Math.PI / 10;
            }
            case SLEEP -> {
                bend.tilt = Math.PI / 2;
                bend.tiltY = 16;
                // Tipped forwards is face down; a sleeper is on their back.
                bend.roll = Math.PI;
            }
            case ELYTRA -> {
                bend.tilt = Math.PI / 2;
                bend.tiltY = 16;
                bend.head[0] = -Math.PI / 4;
            }
            case WAVE -> {
                hold(bend, ArmBend.wave(angle, moving));
                return bend;
            }
            case T_POSE -> {
                hold(bend, ArmBend.T_POSE);
                return bend;
            }
            default -> {
                // Standing: the sway below is the whole of it.
            }
        }
        if (moving) {
            sway(bend, angle);
        }
        return bend;
    }

    /** The scene's own two gestures, whose z runs the other way: see {@link ArmBend}. */
    private static void hold(Bend bend, ArmBend arms) {
        bend.armR[0] = arms.rightX();
        bend.armR[2] = -arms.rightZ();
        bend.armL[0] = arms.leftX();
        bend.armL[2] = -arms.leftZ();
    }

    private static void stride(Bend bend, double angle, double speed) {
        double reach = Math.cos(angle) * speed;
        bend.armR[0] = -reach;
        bend.armL[0] = reach;
        bend.legR[0] = reach * 1.4;
        bend.legL[0] = -reach * 1.4;
    }

    private static void sway(Bend bend, double angle) {
        double out = Math.cos(angle) * 0.05 + 0.05;
        double along = Math.sin(angle) * 0.05;
        bend.armR[2] -= out;
        bend.armL[2] += out;
        bend.armR[0] += along;
        bend.armL[0] -= along;
    }

    /** Half the cycle strikes and half of it rests, or the arm would never come down. */
    private static void swing(Bend bend, double phase) {
        double time = Math.min(1, phase * 2);
        double twist = Math.sin(Math.sqrt(time) * TURN) * 0.2;
        double eased = 1 - Math.pow(1 - time, 4);
        bend.body[1] = -twist;
        bend.armL[0] += twist;
        bend.armR[0] -= Math.sin(eased * Math.PI) * 1.2 + Math.sin(time * Math.PI) * 0.7 * 0.75;
        bend.armR[1] = -twist * 2;
        bend.armR[2] = Math.sin(time * Math.PI) * 0.4;
    }

    /** The crawl: the arms come back, swing over the shoulder and tuck in again. */
    private static void stroke(Bend bend, double at) {
        double cycle = at % SWIM_CYCLE;
        double lift;
        double open;
        if (cycle < 14) {
            lift = 0;
            open = Math.PI - 1.8707964 * pull(cycle) / pull(14);
        } else if (cycle < 22) {
            double over = (cycle - 14) / 8;
            lift = Math.PI / 2 * over;
            open = Math.PI - 1.8707964 + 1.8707964 * over;
        } else {
            lift = Math.PI / 2 * (1 - (cycle - 22) / 4);
            open = Math.PI;
        }
        bend.armR[0] = lift;
        bend.armR[1] = -Math.PI;
        bend.armR[2] = -open;
        bend.armL[0] = lift;
        bend.armL[1] = -Math.PI;
        bend.armL[2] = open - TURN;
        double kick = Math.cos(at / SWIM_CYCLE * TURN) * 0.3;
        bend.legR[0] = kick;
        bend.legL[0] = -kick;
    }

    private static double pull(double cycle) {
        return -65 * cycle + cycle * cycle;
    }
}
