/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import fr.clixmods.mcsc.mod.export.SkinSheet.Face;
import fr.clixmods.mcsc.mod.export.SkinSheet.Part;

/**
 * The player as cuboids: where each one stands, and the corners of its faces.
 *
 * <p>In texels, feet on zero: x is the character's left, y is up, z is forward.
 */
final class FigureShape {
    /** How far the outer layer stands off the part it covers. */
    static final double OUTER = 0.32;

    /** One face of one part: its four corners from the texture's top left, clockwise. */
    record Side(Part part, boolean outer, Face face, double[][] corners) {
    }

    private FigureShape() {
    }

    /** The point a part turns around. */
    static double[] joint(Part part) {
        return switch (part) {
            case HEAD, BODY -> new double[] {0, 24, 0};
            case ARM_R -> new double[] {-4, 23, 0};
            case ARM_L -> new double[] {4, 23, 0};
            case LEG_R -> new double[] {-2, 12, 0};
            case LEG_L -> new double[] {2, 12, 0};
        };
    }

    /** x0, y0, z0, x1, y1, z1 of a part standing still. */
    static double[] box(Part part, boolean slim) {
        return switch (part) {
            case HEAD -> new double[] {-4, 24, -4, 4, 32, 4};
            case BODY -> new double[] {-4, 12, -2, 4, 24, 2};
            case ARM_R -> new double[] {slim ? -7 : -8, 12, -2, -4, 24, 2};
            case ARM_L -> new double[] {4, 12, -2, slim ? 7 : 8, 24, 2};
            case LEG_R -> new double[] {-4, 0, -2, 0, 12, 2};
            case LEG_L -> new double[] {0, 0, -2, 4, 12, 2};
        };
    }

    /** The six faces of a part, placed. */
    static List<Side> sides(Part part, boolean slim, boolean outer, Transform placed) {
        double[] box = box(part, slim);
        double grown = outer ? OUTER : 0;
        double x0 = box[0] - grown;
        double y0 = box[1] - grown;
        double z0 = box[2] - grown;
        double x1 = box[3] + grown;
        double y1 = box[4] + grown;
        double z1 = box[5] + grown;
        List<Side> sides = new ArrayList<>();
        for (Face face : Face.values()) {
            double[][] corners = switch (face) {
                case FRONT -> new double[][] {{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}};
                case BACK -> new double[][] {{x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}, {x1, y0, z0}};
                case RIGHT -> new double[][] {{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {x0, y0, z0}};
                case LEFT -> new double[][] {{x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}, {x1, y0, z1}};
                case TOP -> new double[][] {{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
                case BOTTOM -> new double[][] {{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}};
            };
            for (int index = 0; index < corners.length; index++) {
                corners[index] = placed.apply(corners[index]);
            }
            sides.add(new Side(part, outer, face, corners));
        }
        return sides;
    }

    /** Every corner of a posed character, for a camera to fit. */
    static List<double[]> corners(Map<Part, Transform> pose, boolean slim) {
        List<double[]> corners = new ArrayList<>();
        pose.forEach((part, placed) -> {
            for (Side side : sides(part, slim, true, placed)) {
                if (side.face() == Face.FRONT || side.face() == Face.BACK) {
                    corners.addAll(List.of(side.corners()));
                }
            }
        });
        return corners;
    }
}
