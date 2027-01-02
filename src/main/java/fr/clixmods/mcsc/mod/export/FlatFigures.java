/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import fr.clixmods.mcsc.engine.Colors;
import fr.clixmods.mcsc.engine.Model;
import fr.clixmods.mcsc.mod.export.AvatarStyle.Facing;
import fr.clixmods.mcsc.mod.export.SkinSheet.Face;
import fr.clixmods.mcsc.mod.export.SkinSheet.Part;

/**
 * The flat avatars at one pixel per pixel of the drawing, to be enlarged by a whole
 * number: the figures of the site's {@code engine/avatar.ts}, to the pixel.
 *
 * <p>The numbers below are measurements the site took of the drawings each style comes
 * from, not choices made here. {@code FlatFiguresTest} compares every one of them with
 * what the site draws from the same skin: a change on one side is a change on both.
 *
 * <p>A figure turned the other way is <strong>not a mirror image</strong>. A logo or a
 * lock of hair would come out backwards, so it is drawn again from the other flank: the
 * blocks change sides, the right arm and leg trade places with the left ones, the other
 * side of the head shows, and every face still reads the right way round.
 */
final class FlatFigures {
    private static final double[] INK = {8, 6, 4};

    /** How much a pixel of a block is darkened, by where it is in the block. */
    private interface Shade {
        double at(int column, int row);
    }

    private FlatFigures() {
    }

    /**
     * @param facing null, or one the style does not offer, for the way it was drawn
     * @param frame  which picture of a style that moves
     */
    static Picture draw(SkinSheet skin, AvatarStyle style, int frame, Facing facing, ChestItem item) {
        boolean turned = facing != null && style.facings().contains(facing)
                && facing != style.facings().get(0);
        return switch (style) {
            case DROPS -> drops(skin, turned);
            case PIXEL -> pixel(skin, turned);
            case CHEST -> chest(skin, turned, item);
            case MASCOT -> mascot(skin, turned, frame);
            case WALK -> walk(skin, turned, frame);
            case CARTOON -> cartoon(skin);
            case FACE -> cut(skin.front(), 4, 0, 8, 8, 1, 1);
            case BUST -> cut(skin.front(), 0, 0, 16, 16, 1, 1);
            case BODY -> skin.front();
            case CHIBI -> chibi(skin);
            default -> throw new IllegalArgumentException(style + " is not flat");
        };
    }

    // --------------------------------------------------------------- tools

    /** Puts a colour, darkened, on the figure; outside it, nothing. */
    private static void put(Picture figure, int x, int y, double[] colour, double shade) {
        if (x >= 0 && y >= 0 && x < figure.width() && y < figure.height()) {
            figure.argb()[y * figure.width() + x] = 0xFF000000 | Colors.byteOf(colour[0] * shade) << 16
                    | Colors.byteOf(colour[1] * shade) << 8 | Colors.byteOf(colour[2] * shade);
        }
    }

    /**
     * Which of {@code texels} each of {@code pixels} shows. Shrunk, it is the one under
     * the pixel's middle. Enlarged, the spare pixels go to the texels farthest from the
     * centre, which is what keeps both eyes of a face the same width.
     */
    static int[] spread(int texels, int pixels) {
        int[] shown = new int[pixels];
        if (pixels <= texels) {
            for (int index = 0; index < pixels; index++) {
                shown[index] = Math.min(texels - 1, (int) Math.floor((index + 0.5) * texels / pixels));
            }
            return shown;
        }
        int[] widths = new int[texels];
        Arrays.fill(widths, pixels / texels);
        List<Integer> order = new ArrayList<>();
        for (int index = 0; index < texels; index++) {
            order.add(index);
        }
        double middle = (texels - 1) / 2.0;
        order.sort(Comparator.comparingDouble(index -> -Math.abs(index - middle)));
        for (int index = 0; index < pixels % texels; index++) {
            widths[order.get(index)]++;
        }
        int at = 0;
        for (int texel = 0; texel < texels; texel++) {
            for (int index = 0; index < widths[texel]; index++) {
                shown[at++] = texel;
            }
        }
        return shown;
    }

    /** The colour of a texel of several parts set side by side. */
    private static double[] sideBySide(SkinSheet skin, List<Part> parts, Face face, int u, int v) {
        int column = u;
        int index = 0;
        while (index < parts.size() - 1 && column >= skin.rect(parts.get(index), face, false).w()) {
            column -= skin.rect(parts.get(index), face, false).w();
            index++;
        }
        return skin.colour(parts.get(index), face, column, v);
    }

    private static int width(SkinSheet skin, List<Part> parts, Face face) {
        return parts.stream().mapToInt(part -> skin.rect(part, face, false).w()).sum();
    }

    /** A figure being painted, and the side it is seen from. */
    private record Brush(SkinSheet skin, Picture figure, boolean turned) {
        private int x(int x, int width) {
            return this.turned ? this.figure.width() - x - width : x;
        }

        private void dot(int x, int y) {
            put(this.figure, x(x, 1), y, INK, 1);
        }

        private void frame(int left, int top, int right, int bottom) {
            for (int x = left; x <= right; x++) {
                dot(x, top);
                dot(x, bottom);
            }
            for (int y = top; y <= bottom; y++) {
                dot(left, y);
                dot(right, y);
            }
        }

        /** A face of one part, or of two legs together, resampled into a block. */
        private void face(List<Part> parts, Face face, int x, int y, int width, int height,
                          int[] rows, Shade shade) {
            // Two parts side by side are the legs from the front: they keep their order.
            List<Part> drawn = this.turned && parts.size() == 1
                    ? List.of(parts.get(0).opposite()) : parts;
            Face seen = this.turned ? face.opposite() : face;
            int[] columns = spread(FlatFigures.width(this.skin, drawn, seen), width);
            int[] lines = rows != null ? rows
                    : spread(this.skin.rect(drawn.get(0), seen, false).h(), height);
            int left = x(x, width);
            for (int j = 0; j < height; j++) {
                for (int i = 0; i < width; i++) {
                    double[] colour = sideBySide(this.skin, drawn, seen, columns[i], lines[j]);
                    if (colour != null) {
                        put(this.figure, left + i, y + j, colour,
                                shade.at(this.turned ? width - 1 - i : i, j));
                    }
                }
            }
        }
    }

    // --------------------------------------------------------------- Drops

    /**
     * The figure of the game's update videos, 22 by 23: the head from three quarters,
     * the body squeezed under it, each face edged with a darker pixel.
     */
    private static Picture drops(SkinSheet skin, boolean turned) {
        Brush brush = new Brush(skin, new Picture(22, 23), turned);
        int[] legs = {4, 11};
        drop(brush, List.of(Part.HEAD), Face.FRONT, 0, 0, 14, 16, null, true, true);
        drop(brush, List.of(Part.HEAD), Face.LEFT, 14, 0, 8, 16, null, true, true);
        drop(brush, List.of(Part.ARM_R), Face.FRONT, 1, 16, 3, 5, null, true, false);
        drop(brush, List.of(Part.BODY), Face.FRONT, 4, 16, 11, 5, null, true, false);
        drop(brush, List.of(Part.ARM_L), Face.FRONT, 15, 16, 4, 5, null, true, false);
        drop(brush, List.of(Part.ARM_L), Face.LEFT, 19, 16, 3, 5, null, true, false);
        drop(brush, List.of(Part.LEG_R, Part.LEG_L), Face.FRONT, 4, 21, 11, 2, legs, false, true);
        drop(brush, List.of(Part.LEG_L), Face.LEFT, 15, 21, 2, 2, legs, false, true);
        return brush.figure();
    }

    private static void drop(Brush brush, List<Part> parts, Face face, int x, int y, int width, int height,
                             int[] rows, boolean top, boolean bottom) {
        double side = face == Face.LEFT ? 0.75 : 1;
        brush.face(parts, face, x, y, width, height, rows, (i, j) -> side
                * (i == 0 || i == width - 1 || top && j == 0 || bottom && j == height - 1 ? 0.7 : 1));
    }

    // --------------------------------------------------------------- Mascot

    /** By how much each piece moves, frame by frame. */
    private static final int[] MASCOT_HEAD = {0, 0, 0, 1, 0, 0, 1, 0};
    private static final int[] MASCOT_FIRST = {0, 1, 2, 1, 0, 0, 0, 0};
    private static final int[] MASCOT_SECOND = {0, 0, 0, 0, 0, 1, 2, 1};
    private static final int[] MASCOT_LEG = {3, 4, 5, 6, 7, 8, 10, 11};

    /** A small character walking, 27 by 27, ringed in black, in eight frames. */
    private static Picture mascot(SkinSheet skin, boolean turned, int frame) {
        Brush brush = new Brush(skin, new Picture(27, 27), turned);
        int step = Math.floorMod(frame, MASCOT_HEAD.length);

        // The legs, behind everything: trousers in the body's shadow.
        mascotLeg(brush, Part.LEG_R, 3, 10, MASCOT_SECOND[step]);
        mascotLeg(brush, Part.LEG_L, 14, 9, MASCOT_FIRST[step]);
        brush.face(List.of(Part.BODY), Face.FRONT, 10, 18, 14, 7, null,
                (i, j) -> (i == 0 || i == 13 ? 0.6 : 1) * (j == 0 ? 0.7 : 1));

        // One column of the far arm shows past the torso.
        int far = MASCOT_SECOND[step];
        brush.face(List.of(Part.ARM_L), Face.FRONT, 24, 18 - far, 1, 5, null, (i, j) -> j == 0 ? 0.4 : 1);
        for (int y = 18 - far; y <= 23 - far; y++) {
            brush.dot(25, y);
        }
        brush.dot(24, 23 - far);

        int head = MASCOT_HEAD[step];
        brush.frame(1, head, 26, 17 + head);
        brush.face(List.of(Part.HEAD), Face.RIGHT, 2, 1 + head, 7, 16, null, (i, j) -> i >= 5 ? 0.65 : 0.4);
        for (int y = head; y <= 17 + head; y++) {
            brush.dot(9, y);
        }
        brush.face(List.of(Part.HEAD), Face.FRONT, 10, 1 + head, 16, 16, null, (i, j) -> 1);

        // The near arm, in front of everything.
        int near = MASCOT_FIRST[step];
        brush.frame(0, 18 - near, 9, 25 - near);
        brush.face(List.of(Part.ARM_R), Face.RIGHT, 1, 19 - near, 3, 6, null, (i, j) -> i < 2 ? 0.4 : 0.65);
        brush.face(List.of(Part.ARM_R), Face.FRONT, 4, 19 - near, 5, 6, null, (i, j) -> 1);
        return brush.figure();
    }

    private static void mascotLeg(Brush brush, Part part, int x, int width, int lift) {
        brush.face(List.of(part), Face.FRONT, x, 19 - lift, width, 8, MASCOT_LEG,
                (i, j) -> (i == 0 || i == width - 1 ? 0.35 : 1) * (j < 6 ? 0.5 : 1));
    }

    // --------------------------------------------------------------- Walk

    /** A small character walking on the spot, 17 by 23, cell by cell from {@link WalkTemplate}. */
    private static Picture walk(SkinSheet skin, boolean turned, int frame) {
        Picture figure = new Picture(WalkTemplate.WIDTH, WalkTemplate.HEIGHT);
        for (int y = 0; y < WalkTemplate.HEIGHT; y++) {
            for (int x = 0; x < WalkTemplate.WIDTH; x++) {
                int cell = WalkTemplate.cell(Math.floorMod(frame, WalkTemplate.FRAMES), x, y);
                int at = turned ? WalkTemplate.WIDTH - 1 - x : x;
                if (cell == WalkTemplate.EMPTY) {
                    continue;
                }
                if (cell == WalkTemplate.LINE) {
                    put(figure, at, y, INK, 1);
                    continue;
                }
                Part part = WalkTemplate.part(cell);
                Face face = WalkTemplate.face(cell);
                int u = WalkTemplate.u(cell);
                if (turned) {
                    part = part.opposite();
                    face = face.opposite();
                    int last = skin.rect(part, face, false).w() - 1;
                    u = last - Math.min(u, last);
                }
                double[] colour = skin.colour(part, face, u, WalkTemplate.v(cell));
                if (colour != null) {
                    put(figure, at, y, colour, WalkTemplate.shade(cell));
                }
            }
        }
        return figure;
    }

    // --------------------------------------------------------------- Cartoon, Chibi

    /** A rectangle of the front view, one row out of {@code step}, enlarged. */
    private static Picture cut(Picture front, int x, int y, int width, int height, int scale, int step) {
        int rows = (height + step - 1) / step;
        Picture cut = new Picture(width * scale, rows * scale);
        for (int j = 0; j < cut.height(); j++) {
            for (int i = 0; i < cut.width(); i++) {
                cut.argb()[j * cut.width() + i] = front.at(x + i / scale, y + j / scale * step);
            }
        }
        return cut;
    }

    /** A big flat head on a small body, a thick line round each piece: 44 by 80. */
    private static Picture cartoon(SkinSheet skin) {
        Picture front = skin.front();
        Picture figure = new Picture(44, 80);
        stamp(figure, cut(front, 4, 20, 8, 12, 2, 2), 14, 66);
        stamp(figure, cut(front, 0, 8, 16, 12, 2, 1), 6, 42);
        stamp(figure, cut(front, 4, 0, 8, 8, 5, 1), 2, 2);
        return figure;
    }

    /** Lays a piece on the figure with two pixels of ink round it, rounded at the corners. */
    private static void stamp(Picture figure, Picture piece, int left, int top) {
        for (int y = -2; y < piece.height() + 2; y++) {
            for (int x = -2; x < piece.width() + 2; x++) {
                if (solid(piece, x, y)) {
                    int texel = piece.at(x, y);
                    put(figure, left + x, top + y,
                            new double[] {texel >>> 16 & 0xFF, texel >>> 8 & 0xFF, texel & 0xFF}, 1);
                } else if (beside(piece, x, y)) {
                    put(figure, left + x, top + y, INK, 1);
                }
            }
        }
    }

    private static boolean solid(Picture piece, int x, int y) {
        return x >= 0 && y >= 0 && x < piece.width() && y < piece.height() && piece.at(x, y) >>> 24 >= 128;
    }

    private static boolean beside(Picture piece, int x, int y) {
        for (int j = -2; j <= 2; j++) {
            for (int i = -2; i <= 2; i++) {
                if (i * i + j * j <= 5 && solid(piece, x + i, y + j)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The head at twice the size of the body it stands on: 16 by 40. */
    private static Picture chibi(SkinSheet skin) {
        Picture front = skin.front();
        Picture figure = new Picture(16, 40);
        System.arraycopy(cut(front, 4, 0, 8, 8, 2, 1).argb(), 0, figure.argb(), 0, 16 * 16);
        System.arraycopy(front.argb(), 8 * 16, figure.argb(), 16 * 16, 24 * 16);
        return figure;
    }

    // --------------------------------------------------------------- Pixel, Chest

    /**
     * One block of the pixel figure, on a grid of half pixels: which texel each column
     * and each row shows, and how much each is darkened. The body skips columns, which is
     * how the drawing keeps the collar, a lock of hair and the belt.
     */
    private record Block(List<Part> parts, Face face, int x, int y, int[] columns, int[] rows,
                         double[] columnShade, double[] rowShade) {
        private void paint(Brush brush) {
            SkinSheet skin = brush.skin();
            boolean side = this.face == Face.RIGHT;
            boolean turned = brush.turned();
            List<Part> drawn = turned && this.parts.size() == 1
                    ? List.of(this.parts.get(0).opposite()) : this.parts;
            Face seen = turned ? this.face.opposite() : this.face;
            int texels = width(skin, this.parts, this.face);
            int left = brush.x(this.x, this.columns.length);
            for (int j = 0; j < this.rows.length; j++) {
                for (int i = 0; i < this.columns.length; i++) {
                    int from = turned ? this.columns.length - 1 - i : i;
                    // From the other flank a side is read from its other edge; a front is not.
                    int u = turned && side ? texels - 1 - this.columns[from] : this.columns[i];
                    double[] colour = sideBySide(skin, drawn, seen, u, this.rows[j]);
                    if (colour != null) {
                        put(brush.figure(), left + i, this.y + j, colour,
                                this.columnShade[from] * this.rowShade[j / 2]);
                    }
                }
            }
        }
    }

    private static final int[] SLEEVE = {1, 1, 3, 3, 5, 5, 8, 8, 11, 11};
    private static final double[] SLEEVE_SHADE = {0.62, 1, 1, 1, 1};
    private static final Block PIXEL_LEGS = new Block(List.of(Part.LEG_R, Part.LEG_L), Face.FRONT, 4, 26,
            spread(8, 14), new int[] {2, 2, 6, 6, 9, 9},
            new double[] {0.7, 0.7, 0.7, 0.7, 0.9, 0.9, 0.9, 0.9, 0.9, 0.9, 0.9, 0.9, 0.9, 0.9}, flat(3, 1));
    private static final Block PIXEL_BODY = new Block(List.of(Part.BODY), Face.FRONT, 7, 16,
            new int[] {0, 0, 0, 1, 1, 3, 3, 5, 6, 6, 7}, new int[] {0, 0, 3, 3, 9, 9, 10, 10, 11, 11},
            new double[] {0.63, 0.9, 0.9, 0.9, 0.9, 0.9, 0.9, 0.9, 0.9, 0.9, 0.9},
            new double[] {0.75, 1, 1.05, 1, 0.72});
    private static final Block PIXEL_HEAD = new Block(List.of(Part.HEAD), Face.RIGHT, 0, 0,
            spread(8, 6), spread(8, 16), flat(6, 0.87), flat(8, 1));
    private static final Block PIXEL_FACE = new Block(List.of(Part.HEAD), Face.FRONT, 6, 0,
            spread(8, 16), spread(8, 16), flat(16, 1), flat(8, 1));
    private static final Block PIXEL_NEAR_ARM = new Block(List.of(Part.ARM_R), Face.RIGHT, 1, 16,
            spread(4, 6), SLEEVE, new double[] {0.8, 0.8, 0.8, 1.03, 1.03, 1.03}, SLEEVE_SHADE);
    private static final Block PIXEL_FAR_ARM = new Block(List.of(Part.ARM_L), Face.FRONT, 18, 16,
            spread(3, 4), SLEEVE, flat(4, 0.93), SLEEVE_SHADE);

    private static double[] flat(int count, double value) {
        double[] values = new double[count];
        Arrays.fill(values, value);
        return values;
    }

    /** The character of the game site's small illustration, on its own: 22 by 32. */
    private static Picture pixel(SkinSheet skin, boolean turned) {
        Brush brush = new Brush(skin, new Picture(22, 32), turned);
        pixelBody(brush);
        PIXEL_FAR_ARM.paint(brush);
        return brush.figure();
    }

    private static void pixelBody(Brush brush) {
        for (Block block : List.of(PIXEL_LEGS, PIXEL_BODY, PIXEL_HEAD, PIXEL_FACE, PIXEL_NEAR_ARM)) {
            block.paint(brush);
        }
    }

    /** The same character reaching into an open chest: 48 by 32. */
    private static Picture chest(SkinSheet skin, boolean turned, ChestItem item) {
        Brush brush = new Brush(skin, new Picture(48, 32), turned);
        box(brush);
        pixelBody(brush);

        // The arm held out: its front, a quarter turn round, from shoulder to hand.
        Part arm = turned ? Part.ARM_R : Part.ARM_L;
        int[] along = {3, 3, 6, 9, 11};
        Model.Rect rect = skin.rect(arm, Face.FRONT, false);
        for (int j = 0; j < 4; j++) {
            for (int i = 0; i < along.length; i++) {
                int u = Math.min(rect.w() - 1, (int) Math.floor((j + 0.5) * rect.w() / 4));
                double[] colour = skin.colour(arm, Face.FRONT, turned ? rect.w() - 1 - u : u, along[i]);
                if (colour != null) {
                    put(brush.figure(), brush.x(18 + i, 1), 16 + j, colour, 0.93 * (j < 2 ? 0.62 : 1));
                }
            }
        }
        item(brush, item == null ? ChestItem.COOKIE : item);
        return brush.figure();
    }

    private static void box(Brush brush) {
        // The lid, raised: its back, the frame in it, and its flank.
        fill(brush, 26, 4, 16, 16, 0x3E3830);
        fill(brush, 34, 6, 6, 12, 0xBA781E);
        fill(brush, 35, 7, 4, 10, 0x462805);
        fill(brush, 42, 4, 4, 15, 0x221D17);
        fill(brush, 43, 6, 2, 12, 0x965A0C);
        // The latch.
        fill(brush, 32, 2, 2, 2, 0xACACAC);
        fill(brush, 34, 2, 2, 2, 0x808080);
        // The chest's front and flank.
        fill(brush, 20, 20, 16, 12, 0x3E3830);
        fill(brush, 22, 22, 12, 8, 0xA66C22);
        fill(brush, 36, 20, 6, 12, 0x221D17);
        fill(brush, 37, 22, 4, 8, 0x8C540A);
    }

    private static void item(Brush brush, ChestItem item) {
        List<String> rows = item.rows();
        // The cookie is drawn at the grid's own size, the others at half of it.
        int scale = 16 / rows.get(0).length();
        for (int y = 0; y < rows.size(); y++) {
            for (int x = 0; x < rows.get(y).length(); x++) {
                Integer color = item.color(rows.get(y).charAt(x));
                if (color != null) {
                    fill(brush, 23 + x * scale, 6 + y * scale, scale, scale, color);
                }
            }
        }
    }

    private static void fill(Brush brush, int x, int y, int width, int height, int rgb) {
        double[] colour = {rgb >>> 16 & 0xFF, rgb >>> 8 & 0xFF, rgb & 0xFF};
        for (int j = 0; j < height; j++) {
            for (int i = 0; i < width; i++) {
                put(brush.figure(), brush.x(x + i, 1), y + j, colour, 1);
            }
        }
    }
}
