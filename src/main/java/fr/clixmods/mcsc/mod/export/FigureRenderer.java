/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import fr.clixmods.mcsc.engine.Model;
import fr.clixmods.mcsc.mod.export.SkinSheet.Face;
import fr.clixmods.mcsc.mod.export.SkinSheet.Part;

/**
 * Draws a posed character into a picture, in plain Java.
 *
 * <p>Not by the game, and that is the decision this package rests on. The game has drawn
 * a figure in a menu four different ways between 1.20 and 26.4, each on the render thread
 * and into the window, so taking a picture of it means an off-screen target, a read-back
 * and an alpha channel of its own on every one of them - and nothing a test can check.
 * This is seventy-two textured rectangles: the same pixels on every target and loader, on
 * any thread, at any size, and a test reads them back.
 *
 * <p>The look is the site's: its geometry, its lens and its light, one shade per face.
 */
public final class FigureRenderer {
    /** The site's light, mixed with full brightness by {@link #LIGHT}. */
    private static final Map<Face, Double> SHADES = new EnumMap<>(Map.of(
            Face.TOP, 1.0, Face.BOTTOM, 0.55, Face.FRONT, 0.87,
            Face.BACK, 0.78, Face.RIGHT, 0.7, Face.LEFT, 0.7));
    private static final double LIGHT = 0.65;

    /** Under these a texel is a hole: half for the skin, next to nothing for what covers it. */
    private static final int INNER_CUT = 128;
    private static final int OUTER_CUT = 16;

    /**
     * How much nearer than what is there a sample has to be. A leg swings in the very plane
     * of the torso's side, and without this the two would take every other pixel each.
     */
    private static final double AHEAD = 1 + 1e-6;

    private FigureRenderer() {
    }

    /**
     * @param pose    where each part goes; a part missing from it is not drawn
     * @param samples samples across a pixel: 1 is jagged, 3 is smooth
     */
    static Picture draw(SkinSheet skin, Map<Part, Transform> pose, FigureCamera camera,
                        int width, int height, int samples) {
        double[][] axes = FigureCamera.axes(camera.yaw(), camera.pitch());
        List<Quad> quads = new ArrayList<>();
        // The skin first, then what is worn over it from the farthest part to the
        // nearest, so a see-through texel has what is behind it to show.
        for (Part part : pose.keySet()) {
            add(quads, skin, part, false, pose.get(part), camera, axes, width * samples, height * samples);
        }
        if (skin.dressed()) {
            double[] eye = camera.eye();
            List<Part> order = new ArrayList<>(pose.keySet());
            order.sort(Comparator.comparingDouble(part -> -distance(FigureShape.joint(part), eye)));
            for (Part part : order) {
                add(quads, skin, part, true, pose.get(part), camera, axes, width * samples, height * samples);
            }
        }
        return Band.draw(width, height, samples, band -> {
            for (Quad quad : quads) {
                quad.paint(band);
            }
        });
    }

    private static double distance(double[] from, double[] to) {
        return Math.hypot(Math.hypot(from[0] - to[0], from[1] - to[1]), from[2] - to[2]);
    }

    private static void add(List<Quad> quads, SkinSheet skin, Part part, boolean outer, Transform placed,
                            FigureCamera camera, double[][] axes, int width, int height) {
        for (FigureShape.Side side : FigureShape.sides(part, skin.slim(), outer, placed)) {
            Model.Rect rect = skin.rect(part, side.face(), outer);
            double[][] corners = new double[4][];
            for (int index = 0; index < 4; index++) {
                double[] seen = camera.project(axes, side.corners()[index]);
                corners[index] = new double[] {
                    width / 2.0 + seen[0] * height / 2, height / 2.0 - seen[1] * height / 2, seen[2]};
            }
            double shade = 1 - LIGHT + SHADES.get(side.face()) * LIGHT;
            quads.add(new Quad(corners, rect.w(), rect.h(), texels(skin, rect, outer, shade)));
        }
    }

    /** A face's texels, cut out and lit once rather than at every sample. */
    private static int[] texels(SkinSheet skin, Model.Rect rect, boolean outer, double shade) {
        int[] texels = new int[rect.w() * rect.h()];
        for (int v = 0; v < rect.h(); v++) {
            for (int u = 0; u < rect.w(); u++) {
                int texel = skin.argb(rect.x() + u, rect.y() + v);
                int alpha = texel >>> 24;
                if (alpha < (outer ? OUTER_CUT : INNER_CUT)) {
                    continue;
                }
                int lit = (outer ? alpha : 0xFF) << 24;
                for (int shift = 16; shift >= 0; shift -= 8) {
                    lit |= (int) Math.round((texel >>> shift & 0xFF) * shade) << shift;
                }
                texels[v * rect.w() + u] = lit;
            }
        }
        return texels;
    }

    /** One face on the picture: its corners in samples, with one over their distance. */
    private record Quad(double[][] corners, int across, int down, int[] texels) {
        private void paint(Band band) {
            triangle(band, 0, 1, 2);
            triangle(band, 0, 2, 3);
        }

        /**
         * Half a face. What is linear across the picture is one over the distance, and the
         * texture's coordinates times that, so those three are interpolated and divided
         * back at each sample.
         */
        private void triangle(Band band, int a, int b, int c) {
            double[] p = this.corners[a];
            double[] q = this.corners[b];
            double[] r = this.corners[c];
            double area = (q[0] - p[0]) * (r[1] - p[1]) - (q[1] - p[1]) * (r[0] - p[0]);
            if (Math.abs(area) < 1e-9) {
                return;
            }
            int top = Math.max(band.top, (int) Math.floor(Math.min(p[1], Math.min(q[1], r[1]))));
            int bottom = Math.min(band.top + band.height,
                    (int) Math.ceil(Math.max(p[1], Math.max(q[1], r[1]))));

            // Each corner's share of a sample, at the picture's origin and per step across
            // and down.
            double[][] shares = {share(q, r, area), share(r, p, area), share(p, q, area)};
            double[] u = {0, this.across, this.across, 0};
            double[] v = {0, 0, this.down, this.down};
            double[] near = mix(shares, p[2], q[2], r[2]);
            double[] column = mix(shares, u[a] * p[2], u[b] * q[2], u[c] * r[2]);
            double[] line = mix(shares, v[a] * p[2], v[b] * q[2], v[c] * r[2]);
            for (int y = top; y < bottom; y++) {
                double sampleY = y + 0.5;
                // Where the row enters the triangle and where it leaves it.
                double from = 0;
                double to = band.width;
                for (double[] share : shares) {
                    double start = share[0] + share[2] * sampleY;
                    if (share[1] > 0) {
                        from = Math.max(from, -start / share[1]);
                    } else if (share[1] < 0) {
                        to = Math.min(to, -start / share[1]);
                    } else if (start < 0) {
                        to = from;
                    }
                }
                int row = (y - band.top) * band.width;
                int right = Math.min(band.width - 1, (int) Math.floor(to - 0.5));
                for (int x = Math.max(0, (int) Math.ceil(from - 0.5)); x <= right; x++) {
                    double sampleX = x + 0.5;
                    double depth = near[0] + near[1] * sampleX + near[2] * sampleY;
                    if (depth <= band.near[row + x] * AHEAD) {
                        continue;
                    }
                    int texelX = (int) ((column[0] + column[1] * sampleX + column[2] * sampleY) / depth);
                    int texelY = (int) ((line[0] + line[1] * sampleX + line[2] * sampleY) / depth);
                    int texel = this.texels[Math.max(0, Math.min(texelY, this.down - 1)) * this.across
                            + Math.max(0, Math.min(texelX, this.across - 1))];
                    if (texel != 0) {
                        band.argb[row + x] = Picture.blend(band.argb[row + x], texel);
                        band.near[row + x] = (float) depth;
                    }
                }
            }
        }

        /** How much of the triangle lies between a sample and the edge from one corner to another. */
        private static double[] share(double[] from, double[] to, double area) {
            return new double[] {(from[0] * to[1] - from[1] * to[0]) / area,
                (from[1] - to[1]) / area, (to[0] - from[0]) / area};
        }

        /** What a value known at the three corners is anywhere, in the same three terms. */
        private static double[] mix(double[][] shares, double p, double q, double r) {
            double[] mixed = new double[3];
            for (int term = 0; term < 3; term++) {
                mixed[term] = shares[0][term] * p + shares[1][term] * q + shares[2][term] * r;
            }
            return mixed;
        }
    }
}
