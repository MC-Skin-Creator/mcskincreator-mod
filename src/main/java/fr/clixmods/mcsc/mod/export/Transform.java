/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

/** A rotation, scale and move of the model's space: three rows of four numbers. */
final class Transform {
    static final Transform NONE = new Transform(new double[] {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0});

    private final double[] rows;

    private Transform(double[] rows) {
        this.rows = rows;
    }

    /** This one done after {@code first}. */
    Transform after(Transform first) {
        double[] out = new double[12];
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 4; column++) {
                double sum = column == 3 ? this.rows[row * 4 + 3] : 0;
                for (int k = 0; k < 3; k++) {
                    sum += this.rows[row * 4 + k] * first.rows[k * 4 + column];
                }
                out[row * 4 + column] = sum;
            }
        }
        return new Transform(out);
    }

    /** This one, done around {@code pivot} rather than around the origin. */
    Transform around(double... pivot) {
        return move(pivot[0], pivot[1], pivot[2]).after(this)
                .after(move(-pivot[0], -pivot[1], -pivot[2]));
    }

    static Transform move(double x, double y, double z) {
        return new Transform(new double[] {1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z});
    }

    static Transform scale(double x, double y, double z) {
        return new Transform(new double[] {x, 0, 0, 0, 0, y, 0, 0, 0, 0, z, 0});
    }

    static Transform turnX(double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Transform(new double[] {1, 0, 0, 0, 0, cos, -sin, 0, 0, sin, cos, 0});
    }

    static Transform turnY(double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Transform(new double[] {cos, 0, sin, 0, 0, 1, 0, 0, -sin, 0, cos, 0});
    }

    static Transform turnZ(double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Transform(new double[] {cos, -sin, 0, 0, sin, cos, 0, 0, 0, 0, 1, 0});
    }

    double[] apply(double... point) {
        double[] out = new double[3];
        for (int row = 0; row < 3; row++) {
            out[row] = this.rows[row * 4] * point[0] + this.rows[row * 4 + 1] * point[1]
                    + this.rows[row * 4 + 2] * point[2] + this.rows[row * 4 + 3];
        }
        return out;
    }
}
