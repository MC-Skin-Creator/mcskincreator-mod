/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

/**
 * Where a point of the screen looks to in the world.
 *
 * <p>Worked out from the camera's own angles rather than from the game's matrices, whose
 * shape and signs changed several times across the supported versions.
 */
final class ViewRay {
    private ViewRay() {
    }

    /**
     * @param yaw    the camera's, in the game's degrees: 0 is south, and it turns to the west
     * @param pitch  down being positive
     * @param fov    the field of view from top to bottom, in degrees
     * @param aspect the window's width over its height
     * @param acrossX the point, from 0 at the left edge to 1 at the right
     * @param downY   from 0 at the top edge to 1 at the bottom
     * @return the direction, one block long
     */
    static double[] towards(float yaw, float pitch, double fov, double aspect, double acrossX, double downY) {
        double[] forward = forward(yaw, pitch);
        double[] right = right(yaw);
        double[] up = cross(right, forward);
        double reach = Math.tan(Math.toRadians(fov) / 2);
        double sideways = (acrossX * 2 - 1) * reach * aspect;
        double upwards = (1 - downY * 2) * reach;
        double[] ray = new double[3];
        double length = 0;
        for (int axis = 0; axis < 3; axis++) {
            ray[axis] = forward[axis] + right[axis] * sideways + up[axis] * upwards;
            length += ray[axis] * ray[axis];
        }
        length = Math.sqrt(length);
        for (int axis = 0; axis < 3; axis++) {
            ray[axis] /= length;
        }
        return ray;
    }

    /**
     * The way back: where on the screen something is, as {@link #towards} takes it.
     *
     * @param away what separates it from the camera
     * @return the two shares, which can be past the screen's edges, or null when it is behind
     */
    static double[] across(float yaw, float pitch, double fov, double aspect, double[] away) {
        double[] forward = forward(yaw, pitch);
        double[] right = right(yaw);
        double depth = dot(away, forward);
        if (depth < 0.01) {
            return null;
        }
        double reach = Math.tan(Math.toRadians(fov) / 2) * depth;
        return new double[] {
            (dot(away, right) / (reach * aspect) + 1) / 2,
            (1 - dot(away, cross(right, forward)) / reach) / 2
        };
    }

    private static double[] forward(float yaw, float pitch) {
        double turn = Math.toRadians(yaw);
        double nod = Math.toRadians(pitch);
        return new double[] {-Math.sin(turn) * Math.cos(nod), -Math.sin(nod), Math.cos(turn) * Math.cos(nod)};
    }

    private static double[] right(float yaw) {
        double turn = Math.toRadians(yaw);
        return new double[] {-Math.cos(turn), 0, -Math.sin(turn)};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {
            a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]
        };
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }
}
