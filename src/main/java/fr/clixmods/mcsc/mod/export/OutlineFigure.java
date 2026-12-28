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
import java.util.Set;

import fr.clixmods.mcsc.engine.Model;
import fr.clixmods.mcsc.mod.export.SkinSheet.Face;
import fr.clixmods.mcsc.mod.export.SkinSheet.Part;

/**
 * The outlined avatar: a figurine seen without perspective, a dark line along each edge.
 *
 * <p>Without perspective a face is a parallelogram, and the parts are painted whole from
 * the farthest to the nearest, each with its lines, so a nearer part covers the lines of
 * one behind it.
 */
final class OutlineFigure {
    private static final double HEAD = 1.6;
    private static final double LEGS = 0.6;
    private static final double LINE = 0.012;
    private static final int INK = 0xFF161616;
    private static final int SAMPLES = 3;
    private static final Map<Face, Double> SHADES = new EnumMap<>(Map.of(
            Face.TOP, 1.0, Face.FRONT, 0.92, Face.BACK, 0.8,
            Face.RIGHT, 0.72, Face.LEFT, 0.72, Face.BOTTOM, 0.6));

    /** A face turned to the eye, its corners across and down the picture. */
    record Shown(Part part, boolean outer, Face face, double[][] corners) {
    }

    private OutlineFigure() {
    }

    /** Every face turned to the eye, in the order they are painted. */
    static List<Shown> faces(double yaw, double pitch, boolean slim, boolean dressed) {
        double[][] axes = FigureCamera.axes(yaw, pitch);
        Map<Part, Transform> placed = new AvatarStyle.Solid(Set.of(Part.values()), null, HEAD, LEGS).placed();
        Map<Part, Double> depths = new EnumMap<>(Part.class);
        placed.forEach((part, place) -> {
            double[] box = FigureShape.box(part, slim);
            depths.put(part, FigureCamera.seen(axes, place.apply((box[0] + box[3]) / 2,
                    (box[1] + box[4]) / 2, (box[2] + box[5]) / 2))[2]);
        });
        List<Part> order = new ArrayList<>(List.of(Part.values()));
        order.sort(Comparator.comparingDouble(depths::get));

        List<Shown> faces = new ArrayList<>();
        for (Part part : order) {
            for (int layer = 0; layer < (dressed ? 2 : 1); layer++) {
                for (FigureShape.Side side : FigureShape.sides(part, slim, layer == 1, placed.get(part))) {
                    double[][] corners = new double[4][];
                    for (int index = 0; index < 4; index++) {
                        double[] seen = FigureCamera.seen(axes, side.corners()[index]);
                        corners[index] = new double[] {seen[0], -seen[1]};
                    }
                    if (cross(corners[0], corners[1], corners[3]) > 1e-6) {
                        faces.add(new Shown(part, layer == 1, side.face(), corners));
                    }
                }
            }
        }
        return faces;
    }

    /** Positive when b then c turn clockwise around a, which is a face seen from outside. */
    private static double cross(double[] a, double[] b, double[] c) {
        return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
    }

    static Picture draw(SkinSheet skin, double yaw, double pitch, int size, double fill) {
        List<Shown> faces = faces(yaw, pitch, skin.slim(), skin.dressed());
        double left = Double.POSITIVE_INFINITY;
        double right = Double.NEGATIVE_INFINITY;
        double top = Double.POSITIVE_INFINITY;
        double bottom = Double.NEGATIVE_INFINITY;
        for (Shown shown : faces) {
            for (double[] corner : shown.corners()) {
                left = Math.min(left, corner[0]);
                right = Math.max(right, corner[0]);
                top = Math.min(top, corner[1]);
                bottom = Math.max(bottom, corner[1]);
            }
        }
        double samples = size * SAMPLES;
        double scale = samples * fill / Math.max(right - left, bottom - top);
        for (Shown shown : faces) {
            for (double[] corner : shown.corners()) {
                corner[0] = samples / 2 + (corner[0] - (left + right) / 2) * scale;
                corner[1] = samples / 2 + (corner[1] - (top + bottom) / 2) * scale;
            }
        }
        double line = Math.max(1, size * LINE) * SAMPLES / 2;
        return Band.draw(size, size, SAMPLES, band -> {
            for (int index = 0; index < faces.size(); index++) {
                Shown shown = faces.get(index);
                fill(band, skin, shown);
                if (index + 1 == faces.size() || faces.get(index + 1).part() != shown.part()) {
                    lines(band, faces, shown.part(), line);
                }
            }
        });
    }

    private static void fill(Band band, SkinSheet skin, Shown shown) {
        Model.Rect rect = skin.rect(shown.part(), shown.face(), shown.outer());
        double[] a = shown.corners()[0];
        double[] b = shown.corners()[1];
        double[] d = shown.corners()[3];
        double area = cross(a, b, d);
        double shade = SHADES.get(shown.face());
        double[] c = shown.corners()[2];
        int top = Math.max(band.top, (int) Math.floor(Math.min(Math.min(a[1], b[1]), Math.min(c[1], d[1]))));
        int bottom = Math.min(band.top + band.height,
                (int) Math.ceil(Math.max(Math.max(a[1], b[1]), Math.max(c[1], d[1]))));
        int left = Math.max(0, (int) Math.floor(Math.min(Math.min(a[0], b[0]), Math.min(c[0], d[0]))));
        int right = Math.min(band.width, (int) Math.ceil(Math.max(Math.max(a[0], b[0]), Math.max(c[0], d[0]))));
        for (int y = top; y < bottom; y++) {
            double fromY = y + 0.5 - a[1];
            for (int x = left; x < right; x++) {
                double fromX = x + 0.5 - a[0];
                double across = (fromX * (d[1] - a[1]) - fromY * (d[0] - a[0])) / area;
                double down = ((b[0] - a[0]) * fromY - (b[1] - a[1]) * fromX) / area;
                if (across < 0 || across >= 1 || down < 0 || down >= 1) {
                    continue;
                }
                int texel = skin.argb(rect.x() + (int) (across * rect.w()), rect.y() + (int) (down * rect.h()));
                int alpha = shown.outer() ? texel >>> 24 : texel >>> 24 >= 128 ? 0xFF : 0;
                int lit = Backdrop.mix(texel & 0xFFFFFF, 0, 1 - shade) & 0xFFFFFF | alpha << 24;
                int at = (y - band.top) * band.width + x;
                band.argb[at] = Picture.blend(band.argb[at], lit);
            }
        }
    }

    /** The lines of a part, round at the corners: every sample close enough to an edge. */
    private static void lines(Band band, List<Shown> faces, Part part, double reach) {
        for (Shown shown : faces) {
            if (shown.part() != part || shown.outer()) {
                continue;
            }
            for (int index = 0; index < 4; index++) {
                stroke(band, shown.corners()[index], shown.corners()[(index + 1) % 4], reach);
            }
        }
    }

    private static void stroke(Band band, double[] from, double[] to, double reach) {
        int top = Math.max(band.top, (int) Math.floor(Math.min(from[1], to[1]) - reach));
        int bottom = Math.min(band.top + band.height, (int) Math.ceil(Math.max(from[1], to[1]) + reach));
        int left = Math.max(0, (int) Math.floor(Math.min(from[0], to[0]) - reach));
        int right = Math.min(band.width, (int) Math.ceil(Math.max(from[0], to[0]) + reach));
        double alongX = to[0] - from[0];
        double alongY = to[1] - from[1];
        double length = alongX * alongX + alongY * alongY;
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                double share = ((x + 0.5 - from[0]) * alongX + (y + 0.5 - from[1]) * alongY) / length;
                double near = Math.max(0, Math.min(1, share));
                if (Math.hypot(x + 0.5 - from[0] - alongX * near, y + 0.5 - from[1] - alongY * near) <= reach) {
                    band.argb[(y - band.top) * band.width + x] = INK;
                }
            }
        }
    }
}
