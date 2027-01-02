/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.motion;

import java.util.List;

import fr.clixmods.mcsc.engine.Composition;
import fr.clixmods.mcsc.engine.Model;

/**
 * Every texel the player model shows, and the point of the body it covers.
 *
 * <p>An effect is drawn on the body and not on the sheet. The sheet cuts a sleeve in four
 * and lays the pieces side by side; on the body the two sides of an edge are neighbours, so
 * a pattern that reads the place in space goes round the edge without a seam.
 *
 * <p>The frame is the site's: {@code x} to the character's left, {@code y} up from the feet,
 * {@code z} to the front. The outer layer stands where the one underneath does.
 */
final class BodyTexels {
    private static final BodyTexels WIDE = new BodyTexels(false);
    private static final BodyTexels SLIM = new BodyTexels(true);

    /** One box of the model: its size, its lower corner, and where its two unfoldings start. */
    private record Box(int width, int height, int depth, int x, int y, int z, int[] base, int[] over) {
    }

    /** Where the red of each texel is in a buffer, and the centre of the texel on the body. */
    final int[] offset;
    final double[] x;
    final double[] y;
    final double[] z;
    private int count;

    static BodyTexels of(boolean slim) {
        return slim ? SLIM : WIDE;
    }

    private BodyTexels(boolean slim) {
        int arm = slim ? 3 : 4;
        List<Box> boxes = List.of(
                new Box(8, 8, 8, -4, 24, -4, new int[] {0, 0}, new int[] {32, 0}),
                new Box(8, 12, 4, -4, 12, -2, new int[] {16, 16}, new int[] {16, 32}),
                new Box(arm, 12, 4, -4 - arm, 12, -2, new int[] {40, 16}, new int[] {40, 32}),
                new Box(arm, 12, 4, 4, 12, -2, new int[] {32, 48}, new int[] {48, 48}),
                new Box(4, 12, 4, -4, 0, -2, new int[] {0, 16}, new int[] {0, 32}),
                new Box(4, 12, 4, 0, 0, -2, new int[] {16, 48}, new int[] {0, 48}));
        int total = 0;
        for (Box box : boxes) {
            total += 4 * (box.width * box.depth + box.width * box.height + box.depth * box.height);
        }
        this.offset = new int[total];
        this.x = new double[total];
        this.y = new double[total];
        this.z = new double[total];
        for (Box box : boxes) {
            unfold(box, box.base);
            unfold(box, box.over);
        }
    }

    int count() {
        return this.count;
    }

    private void unfold(Box box, int[] uv) {
        int w = box.width;
        int h = box.height;
        int d = box.depth;
        int x1 = box.x + w;
        int y1 = box.y + h;
        int z1 = box.z + d;
        for (int v = 0; v < d; v++) {
            for (int u = 0; u < w; u++) {
                add(uv[0] + d + u, uv[1] + v, box.x + u + 0.5, y1, box.z + v + 0.5);
                add(uv[0] + d + w + u, uv[1] + v, box.x + u + 0.5, box.y, z1 - v - 0.5);
            }
        }
        for (int v = 0; v < h; v++) {
            double y = y1 - v - 0.5;
            for (int u = 0; u < d; u++) {
                add(uv[0] + u, uv[1] + d + v, box.x, y, box.z + u + 0.5);
                add(uv[0] + d + w + u, uv[1] + d + v, x1, y, z1 - u - 0.5);
            }
            for (int u = 0; u < w; u++) {
                add(uv[0] + d + u, uv[1] + d + v, box.x + u + 0.5, y, z1);
                add(uv[0] + d + w + d + u, uv[1] + d + v, x1 - u - 0.5, y, box.z);
            }
        }
    }

    private void add(int u, int v, double x, double y, double z) {
        this.offset[this.count] = (v * Model.SIZE + u) * (Composition.BYTES / (Model.SIZE * Model.SIZE));
        this.x[this.count] = x;
        this.y[this.count] = y;
        this.z[this.count] = z;
        this.count++;
    }
}
