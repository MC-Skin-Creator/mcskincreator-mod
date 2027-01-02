/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

import java.util.List;
import java.util.Map;

/**
 * A 3D accessory alone, at rest, from the side it is seen from: the picture on its row.
 * Drawn in plain Java, straight on and without perspective, so that it is a texture like
 * any other thumbnail whatever the version draws its models with.
 */
public final class AccessoryPicture {
    public static final int SIZE = 32;

    /** Each pixel is the mean of this many by as many. */
    private static final int SAMPLES = 3;
    private static final int SIDE = SIZE * SAMPLES;
    private static final double TILT = 0.15;

    private final double[] across;
    private final double[] up;
    private final double[] towards;
    private final int[] color = new int[SIDE * SIDE];
    private final double[] depth = new double[SIDE * SIDE];
    private final byte[] texture;

    private double left = Double.MAX_VALUE;
    private double right = -Double.MAX_VALUE;
    private double low = Double.MAX_VALUE;
    private double high = -Double.MAX_VALUE;

    private AccessoryPicture(byte[] texture, double yaw) {
        this.texture = texture;
        this.across = new double[] {Math.cos(yaw), 0, -Math.sin(yaw)};
        this.up = new double[] {-Math.sin(yaw) * Math.sin(TILT), Math.cos(TILT), -Math.cos(yaw) * Math.sin(TILT)};
        this.towards = new double[] {Math.sin(yaw) * Math.cos(TILT), Math.sin(TILT), Math.cos(yaw) * Math.cos(TILT)};
    }

    /** @return straight-alpha RGBA, {@value #SIZE} by {@value #SIZE} */
    public static byte[] rgba(Accessories.Accessory accessory, Map<String, Integer> colors) {
        // What hangs from the torso is behind it.
        AccessoryPicture picture = new AccessoryPicture(AccessoryPaint.rgba(accessory, colors),
                accessory.onHead() ? 0.5 : Math.PI - 0.6);
        double[] root = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
        picture.walk(accessory.bones(), root, true);
        picture.walk(accessory.bones(), root, false);
        return picture.reduced();
    }

    /** @param measuring true to find how far it goes, false to draw it in that room */
    private void walk(List<Accessories.Bone> bones, double[] parent, boolean measuring) {
        for (Accessories.Bone bone : bones) {
            double[] at = place(parent, bone);
            for (Accessories.Box box : bone.boxes()) {
                faces(box, at, measuring);
            }
            walk(bone.children(), at, measuring);
        }
    }

    private void faces(Accessories.Box box, double[] at, boolean measuring) {
        double grown = box.inflate();
        int w = box.size()[0];
        int h = box.size()[1];
        int d = box.size()[2];
        double x0 = box.at()[0] - grown;
        double y0 = box.at()[1] - grown;
        double z0 = box.at()[2] - grown;
        double x1 = box.at()[0] + w + grown;
        double y1 = box.at()[1] + h + grown;
        double z1 = box.at()[2] + d + grown;
        int u = box.uv()[0];
        int v = box.uv()[1];
        // Each face by its top left corner, the one across from it and the one below.
        face(at, measuring, 0.87, u + d, v + d, w, h, x0, y1, z1, x1, y1, z1, x0, y0, z1);
        face(at, measuring, 0.78, u + d + w + d, v + d, w, h, x1, y1, z0, x0, y1, z0, x1, y0, z0);
        face(at, measuring, 0.7, u, v + d, d, h, x0, y1, z0, x0, y1, z1, x0, y0, z0);
        face(at, measuring, 0.7, u + d + w, v + d, d, h, x1, y1, z1, x1, y1, z0, x1, y0, z1);
        face(at, measuring, 1, u + d, v, w, d, x0, y1, z0, x1, y1, z0, x0, y1, z1);
        face(at, measuring, 0.55, u + d + w, v, w, d, x0, y0, z1, x1, y0, z1, x0, y0, z0);
    }

    private void face(double[] at, boolean measuring, double shade, int u, int v, int width, int height,
                      double... corners) {
        double[] from = seen(at, corners[0], corners[1], corners[2]);
        double[] over = seen(at, corners[3], corners[4], corners[5]);
        double[] down = seen(at, corners[6], corners[7], corners[8]);
        for (int axis = 0; axis < 3; axis++) {
            over[axis] -= from[axis];
            down[axis] -= from[axis];
        }
        if (measuring) {
            for (int corner = 0; corner < 4; corner++) {
                double x = from[0] + (corner & 1) * over[0] + (corner >> 1) * down[0];
                double y = from[1] + (corner & 1) * over[1] + (corner >> 1) * down[1];
                this.left = Math.min(this.left, x);
                this.right = Math.max(this.right, x);
                this.low = Math.min(this.low, y);
                this.high = Math.max(this.high, y);
            }
            return;
        }
        double area = over[0] * down[1] - over[1] * down[0];
        if (Math.abs(area) < 1e-9) {
            return;
        }
        double span = Math.max(this.right - this.left, this.high - this.low) * 1.04;
        double startX = (this.left + this.right - span) / 2;
        double startY = (this.low + this.high + span) / 2;
        for (int row = 0; row < SIDE; row++) {
            double y = startY - (row + 0.5) * span / SIDE - from[1];
            for (int column = 0; column < SIDE; column++) {
                double x = startX + (column + 0.5) * span / SIDE - from[0];
                double a = (x * down[1] - y * down[0]) / area;
                double b = (over[0] * y - over[1] * x) / area;
                if (a < 0 || a >= 1 || b < 0 || b >= 1) {
                    continue;
                }
                int pixel = row * SIDE + column;
                double near = from[2] + a * over[2] + b * down[2];
                if (this.color[pixel] == 0 || near > this.depth[pixel]) {
                    this.depth[pixel] = near;
                    this.color[pixel] = texel(u + (int) (a * width), v + (int) (b * height), shade);
                }
            }
        }
    }

    private int texel(int u, int v, double shade) {
        int at = (v * AccessoryPaint.SIZE + u) * 4;
        int color = 0xFF;
        for (int channel = 0; channel < 3; channel++) {
            color = color << 8 | (int) ((this.texture[at + channel] & 0xFF) * shade);
        }
        return color;
    }

    private byte[] reduced() {
        byte[] out = new byte[SIZE * SIZE * 4];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int[] sum = new int[3];
                int filled = 0;
                for (int sample = 0; sample < SAMPLES * SAMPLES; sample++) {
                    int color = this.color[(y * SAMPLES + sample / SAMPLES) * SIDE + x * SAMPLES + sample % SAMPLES];
                    if (color != 0) {
                        filled++;
                        sum[0] += color >> 16 & 0xFF;
                        sum[1] += color >> 8 & 0xFF;
                        sum[2] += color & 0xFF;
                    }
                }
                int at = (y * SIZE + x) * 4;
                for (int channel = 0; channel < 3 && filled > 0; channel++) {
                    out[at + channel] = (byte) (sum[channel] / filled);
                }
                out[at + 3] = (byte) (255 * filled / (SAMPLES * SAMPLES));
            }
        }
        return out;
    }

    /** Across the picture, up it, and towards whoever looks. */
    private double[] seen(double[] m, double x, double y, double z) {
        double[] p = apply(m, x, y, z);
        return new double[] {dot(this.across, p), dot(this.up, p), dot(this.towards, p)};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] apply(double[] m, double x, double y, double z) {
        return new double[] {m[0] * x + m[1] * y + m[2] * z + m[3],
                m[4] * x + m[5] * y + m[6] * z + m[7], m[8] * x + m[9] * y + m[10] * z + m[11]};
    }

    /** The bone's 3 by 4 matrix: its pivot, then the turns about z, y and x. */
    private static double[] place(double[] parent, Accessories.Bone bone) {
        double cx = Math.cos(bone.rot()[0]);
        double sx = Math.sin(bone.rot()[0]);
        double cy = Math.cos(bone.rot()[1]);
        double sy = Math.sin(bone.rot()[1]);
        double cz = Math.cos(bone.rot()[2]);
        double sz = Math.sin(bone.rot()[2]);
        double[] turn = {cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx,
                sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx, -sy, cy * sx, cy * cx};
        double[] out = new double[12];
        double[] pivot = apply(parent, bone.pivot()[0], bone.pivot()[1], bone.pivot()[2]);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                out[row * 4 + column] = parent[row * 4] * turn[column] + parent[row * 4 + 1] * turn[3 + column]
                        + parent[row * 4 + 2] * turn[6 + column];
            }
            out[row * 4 + 3] = pivot[row];
        }
        return out;
    }
}
