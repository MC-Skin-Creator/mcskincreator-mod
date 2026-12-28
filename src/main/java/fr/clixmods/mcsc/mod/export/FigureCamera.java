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

/**
 * Where an exported character is looked at from: the angle, the point aimed at and the
 * distance, under the site's 42 degree lens.
 *
 * <p>The framing is computed, never tuned by eye. Perspective has no closed form for
 * "fill four fifths of the picture" - what is near grows - so {@link #fit} measures,
 * corrects the distance, corrects the aim and starts again, the way the site does.
 */
record FigureCamera(double yaw, double pitch, double[] target, double distance) {
    static final double LENS = Math.toRadians(42);
    private static final double SPREAD = Math.tan(LENS / 2);
    private static final int ROUNDS = 40;

    /** Towards the right of the picture, towards its top, and towards the eye. */
    static double[][] axes(double yaw, double pitch) {
        double[] back = {Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch)};
        double flat = Math.hypot(back[0], back[2]);
        double[] right = {back[2] / flat, 0, -back[0] / flat};
        double[] up = {
            back[1] * right[2] - back[2] * right[1],
            back[2] * right[0] - back[0] * right[2],
            back[0] * right[1] - back[1] * right[0]
        };
        return new double[][] {right, up, back};
    }

    /** A point as the axes of an angle see it. */
    static double[] seen(double[][] axes, double[] point) {
        double[] out = new double[3];
        for (int axis = 0; axis < 3; axis++) {
            out[axis] = axes[axis][0] * point[0] + axes[axis][1] * point[1] + axes[axis][2] * point[2];
        }
        return out;
    }

    /**
     * What a set of points needs, whatever angle each of them is seen from.
     *
     * <p>A character that turns is seen from as many angles as there are frames, and one
     * framing has to hold for all of them or it would jump about: every frame's points go
     * in, each through its own axes, and what comes out is one aim and one distance.
     */
    static final class Fit {
        private final List<double[]> points = new ArrayList<>();

        Fit add(double yaw, double pitch, List<double[]> corners) {
            double[][] axes = axes(yaw, pitch);
            for (double[] corner : corners) {
                this.points.add(seen(axes, corner));
            }
            return this;
        }

        /**
         * @param aspect the picture's width over its height
         * @param fill   the share of the picture the points may take, 0 to 1
         * @param seated whether they stand on the bottom edge rather than in the middle
         */
        Framing solve(double aspect, double fill, boolean seated) {
            double x = 0;
            double y = 0;
            double nearest = Double.NEGATIVE_INFINITY;
            double farthest = Double.POSITIVE_INFINITY;
            for (double[] point : this.points) {
                x += point[0] / this.points.size();
                y += point[1] / this.points.size();
                nearest = Math.max(nearest, point[2]);
                farthest = Math.min(farthest, point[2]);
            }
            Framing framing = new Framing(x, y, (nearest + farthest) / 2, 40);
            for (int round = 0; round < ROUNDS; round++) {
                double[] extent = extent(framing, aspect);
                double span = Math.max(extent[1] - extent[0], extent[3] - extent[2]);
                framing = framing.at(framing.distance * span / 2 / fill);
                extent = extent(framing, aspect);
                double reach = framing.distance * SPREAD;
                framing = new Framing(framing.x + (extent[0] + extent[1]) / 2 * reach * aspect,
                        framing.y + (seated ? extent[2] + 1 : (extent[2] + extent[3]) / 2) * reach,
                        framing.depth, framing.distance);
            }
            return framing;
        }

        private double[] extent(Framing framing, double aspect) {
            double[] extent = {Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
                Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
            for (double[] point : this.points) {
                double reach = Math.max(1e-3, framing.distance - (point[2] - framing.depth)) * SPREAD;
                double x = (point[0] - framing.x) / (reach * aspect);
                double y = (point[1] - framing.y) / reach;
                extent[0] = Math.min(extent[0], x);
                extent[1] = Math.max(extent[1], x);
                extent[2] = Math.min(extent[2], y);
                extent[3] = Math.max(extent[3], y);
            }
            return extent;
        }
    }

    /** An aim and a distance, in the axes of the angle they are used at. */
    record Framing(double x, double y, double depth, double distance) {
        private Framing at(double distance) {
            return new Framing(this.x, this.y, this.depth, distance);
        }

        FigureCamera from(double yaw, double pitch) {
            double[][] axes = axes(yaw, pitch);
            double[] target = new double[3];
            for (int k = 0; k < 3; k++) {
                target[k] = axes[0][k] * this.x + axes[1][k] * this.y + axes[2][k] * this.depth;
            }
            return new FigureCamera(yaw, pitch, target, this.distance);
        }
    }

    /**
     * A point in the picture: across and up from its middle, in half-heights, and one
     * over its distance to the eye.
     */
    double[] project(double[][] axes, double[] point) {
        double[] from = seen(axes, new double[] {point[0] - this.target[0],
            point[1] - this.target[1], point[2] - this.target[2]});
        double depth = this.distance - from[2];
        return new double[] {from[0] / (depth * SPREAD), from[1] / (depth * SPREAD), 1 / depth};
    }

    double[] eye() {
        double[] back = axes(this.yaw, this.pitch)[2];
        return new double[] {this.target[0] + back[0] * this.distance,
            this.target[1] + back[1] * this.distance, this.target[2] + back[2] * this.distance};
    }
}
