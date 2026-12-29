/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.paint;

import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.Deque;

import fr.clixmods.mcsc.engine.Model;

/**
 * What each tool does to the texels, one for one the site's editor
 * ({@code engine/editor.ts}), so a gesture gives the same drawing in both. One thing is
 * left out on purpose: over there a bucket goes on drawing a line if the pointer slips
 * before the button is up.
 *
 * <p>Nothing here knows about layers, history or the screen: it reads and writes a
 * {@link Sheet}. One of these lives as long as one stroke.
 */
public final class PixelTools {
    /** What is drawn on: 64 by 64 texels, {@code 0xAARRGGBB}. */
    public interface Sheet {
        int SIZE = Model.SIZE;

        /** The texel as it is seen, every layer composed. */
        int seen(int x, int y);

        /** Writes a texel of the drawing; 0 empties it. */
        void paint(int x, int y, int argb);
    }

    /** How far apart two colours the bucket takes for the same one may be, by channel. */
    private static final int SAME_COLOR = 12;
    private static final int SAME_ALPHA = 20;

    private static final double SHADE = 0.16;
    private static final int OPAQUE = 0xFF000000;

    private final Sheet sheet;
    private final Brush brush;
    private final boolean slim;
    private final boolean lighten;

    /** @param lighten what the shade tool does: lighten rather than darken */
    public PixelTools(Sheet sheet, Brush brush, boolean slim, boolean lighten) {
        this.sheet = sheet;
        this.brush = brush;
        this.slim = slim;
        this.lighten = lighten;
    }

    /** The press: a dot or a fill. A shape waits for the release. */
    public void press(int x, int y) {
        if (this.brush.tool() == PaintTool.BUCKET) {
            fill(x, y);
        } else if (!this.brush.tool().isShape()) {
            stamp(x, y);
        }
    }

    /** The drag from the texel it was on to the one it has reached. */
    public void drag(int fromX, int fromY, int toX, int toY) {
        if (!this.brush.tool().isShape() && this.brush.tool() != PaintTool.BUCKET) {
            line(fromX, fromY, toX, toY);
        }
    }

    /** The line or the rectangle, once its other end is known. */
    public void shape(int fromX, int fromY, int toX, int toY) {
        if (this.brush.tool() == PaintTool.LINE) {
            line(fromX, fromY, toX, toY);
            return;
        }
        int left = Math.min(fromX, toX);
        int right = Math.max(fromX, toX);
        int top = Math.min(fromY, toY);
        int bottom = Math.max(fromY, toY);
        for (int x = left; x <= right; x++) {
            stamp(x, top);
            stamp(x, bottom);
        }
        for (int y = top; y <= bottom; y++) {
            stamp(left, y);
            stamp(right, y);
        }
    }

    /**
     * The texels a shape would lay between these two, one bit each in reading order: what is
     * shown while it is being dragged out, brush, mirror and protected shell included.
     */
    public static BitSet preview(Brush brush, boolean slim, int fromX, int fromY, int toX, int toY) {
        BitSet laid = new BitSet(Sheet.SIZE * Sheet.SIZE);
        new PixelTools(new Sheet() {
            @Override
            public int seen(int x, int y) {
                return 0;
            }

            @Override
            public void paint(int x, int y, int argb) {
                laid.set(y * SIZE + x);
            }
        }, brush, slim, false).shape(fromX, fromY, toX, toY);
        return laid;
    }

    /** The brush's whole square, around the texel aimed at. */
    public void stamp(int x, int y) {
        int size = this.brush.size();
        int before = before(size);
        for (int row = 0; row < size; row++) {
            for (int column = 0; column < size; column++) {
                put(x - before + column, y - before + row);
            }
        }
    }

    /** How many texels of a brush of this size are left of, and above, the one aimed at. */
    public static int before(int size) {
        return (size - 1) / 2;
    }

    private void line(int fromX, int fromY, int toX, int toY) {
        int width = Math.abs(toX - fromX);
        int height = Math.abs(toY - fromY);
        int stepX = fromX < toX ? 1 : -1;
        int stepY = fromY < toY ? 1 : -1;
        int error = width - height;
        int x = fromX;
        int y = fromY;
        while (true) {
            stamp(x, y);
            if (x == toX && y == toY) {
                return;
            }
            int doubled = 2 * error;
            if (doubled > -height) {
                error -= height;
                x += stepX;
            }
            if (doubled < width) {
                error += width;
                y += stepY;
            }
        }
    }

    /** One texel, and its reflection. A protected one is passed over without a word. */
    private void put(int x, int y) {
        if (!inside(x, y) || !this.brush.mayPaint(x, y, this.slim)) {
            return;
        }
        int argb;
        switch (this.brush.tool()) {
            case ERASER -> argb = 0;
            case SHADE -> {
                int seen = this.sheet.seen(x, y);
                if (seen >>> 24 == 0) {
                    return;
                }
                argb = shade(seen, this.lighten);
            }
            default -> argb = OPAQUE | this.brush.color();
        }
        this.sheet.paint(x, y, argb);
        if (!this.brush.mirror()) {
            return;
        }
        int[] reflection = Model.mirrorTexel(x, y, this.slim);
        if (reflection != null && (reflection[0] != x || reflection[1] != y)
                && this.brush.mayPaint(reflection[0], reflection[1], this.slim)) {
            this.sheet.paint(reflection[0], reflection[1], argb);
        }
    }

    /** Fills what touches the texel and looks like it, inside its face and no further. */
    private void fill(int x, int y) {
        Model.Texel texel = Model.texelInfo(x, y, this.slim);
        Model.Rect face = texel == null ? new Model.Rect(0, 0, Sheet.SIZE, Sheet.SIZE) : texel.rect();
        int wanted = this.sheet.seen(x, y);
        boolean[] seen = new boolean[Sheet.SIZE * Sheet.SIZE];
        Deque<int[]> left = new ArrayDeque<>();
        left.push(new int[] {x, y});
        while (!left.isEmpty()) {
            int[] next = left.pop();
            int column = next[0];
            int row = next[1];
            if (column < face.x() || row < face.y()
                    || column >= face.x() + face.w() || row >= face.y() + face.h()
                    || seen[row * Sheet.SIZE + column]
                    || !alike(this.sheet.seen(column, row), wanted)) {
                continue;
            }
            seen[row * Sheet.SIZE + column] = true;
            put(column, row);
            left.push(new int[] {column + 1, row});
            left.push(new int[] {column - 1, row});
            left.push(new int[] {column, row + 1});
            left.push(new int[] {column, row - 1});
        }
    }

    private static boolean alike(int one, int other) {
        return Math.abs((one >> 16 & 0xFF) - (other >> 16 & 0xFF)) < SAME_COLOR
                && Math.abs((one >> 8 & 0xFF) - (other >> 8 & 0xFF)) < SAME_COLOR
                && Math.abs((one & 0xFF) - (other & 0xFF)) < SAME_COLOR
                && Math.abs((one >>> 24) - (other >>> 24)) < SAME_ALPHA;
    }

    /** One step lighter or darker, and opaque. */
    static int shade(int argb, boolean lighten) {
        int shaded = OPAQUE;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int channel = argb >> shift & 0xFF;
            // Written the way the site writes it, down to the order of the operations:
            // that is what makes a half round to the same side.
            long moved = lighten
                    ? Math.round(channel + (255 - channel) * SHADE)
                    : Math.round(channel * (1 + -SHADE));
            shaded |= (int) Math.max(0, Math.min(255, moved)) << shift;
        }
        return shaded;
    }

    public static boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < Sheet.SIZE && y < Sheet.SIZE;
    }
}
