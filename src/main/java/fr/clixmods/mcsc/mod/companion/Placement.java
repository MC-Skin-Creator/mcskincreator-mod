/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.companion;

/**
 * A turn, a size and a place: a 4 by 4 matrix by columns, in the website's frame.
 */
public final class Placement {
    final double[] m;

    private Placement(double[] m) {
        this.m = m;
    }

    public static Placement at(double x, double y, double z) {
        return new Placement(new double[] {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, x, y, z, 1});
    }

    public Placement moved(double x, double y, double z) {
        return times(at(x, y, z));
    }

    /** Turned about z, then y, then x, as the game does. */
    public Placement turned(double rx, double ry, double rz) {
        Placement out = this;
        if (rz != 0) {
            double c = Math.cos(rz);
            double s = Math.sin(rz);
            out = out.times(new Placement(new double[] {c, s, 0, 0, -s, c, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1}));
        }
        if (ry != 0) {
            double c = Math.cos(ry);
            double s = Math.sin(ry);
            out = out.times(new Placement(new double[] {c, 0, -s, 0, 0, 1, 0, 0, s, 0, c, 0, 0, 0, 0, 1}));
        }
        if (rx != 0) {
            double c = Math.cos(rx);
            double s = Math.sin(rx);
            out = out.times(new Placement(new double[] {1, 0, 0, 0, 0, c, s, 0, 0, -s, c, 0, 0, 0, 0, 1}));
        }
        return out;
    }

    public Placement scaled(double s) {
        return times(new Placement(new double[] {s, 0, 0, 0, 0, s, 0, 0, 0, 0, s, 0, 0, 0, 0, 1}));
    }

    private Placement times(Placement other) {
        double[] out = new double[16];
        for (int column = 0; column < 4; column++) {
            for (int row = 0; row < 4; row++) {
                for (int step = 0; step < 4; step++) {
                    out[column * 4 + row] += this.m[step * 4 + row] * other.m[column * 4 + step];
                }
            }
        }
        return new Placement(out);
    }

    /** By columns, as the website writes them. */
    public double get(int index) {
        return this.m[index];
    }
}
