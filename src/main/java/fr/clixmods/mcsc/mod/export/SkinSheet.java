/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import java.util.EnumMap;
import java.util.Map;

import fr.clixmods.mcsc.engine.Composition;
import fr.clixmods.mcsc.engine.Model;

/**
 * A skin as the exports read it: its 64x64 texels, and the arms it is drawn with.
 *
 * <p>Where a face lives in the sheet is {@code mcsc-engine}'s answer. It takes strings and
 * makes a new rectangle each time, which is nothing for a thumbnail and a lot for a
 * figure drawn texel by texel, so the seventy-two rectangles are asked for once.
 */
public final class SkinSheet {
    /** The six parts of a player, under the engine's names. */
    public enum Part {
        HEAD("head"), BODY("body"), ARM_R("armR"), ARM_L("armL"), LEG_R("legR"), LEG_L("legL");

        private final String id;

        Part(String id) {
            this.id = id;
        }

        /** The part on the other side of the body, or this one when there is none. */
        public Part opposite() {
            return switch (this) {
                case ARM_R -> ARM_L;
                case ARM_L -> ARM_R;
                case LEG_R -> LEG_L;
                case LEG_L -> LEG_R;
                default -> this;
            };
        }
    }

    /** The six faces of a part; right and left are the character's own. */
    public enum Face {
        TOP("top"), BOTTOM("bottom"), RIGHT("right"), FRONT("front"), LEFT("left"), BACK("back");

        private final String id;

        Face(String id) {
            this.id = id;
        }

        public Face opposite() {
            return this == RIGHT ? LEFT : this == LEFT ? RIGHT : this;
        }
    }

    private final int[] texels;
    private final boolean slim;
    private final boolean dressed;
    private final Map<Part, Model.Rect[]> rects = new EnumMap<>(Part.class);

    /** @param rgba 64 by 64 texels, four bytes each, red first */
    public SkinSheet(byte[] rgba, boolean slim) {
        this(unsigned(rgba), slim, true);
    }

    private SkinSheet(int[] texels, boolean slim, boolean dressed) {
        this.texels = texels;
        this.slim = slim;
        this.dressed = dressed;
        for (Part part : Part.values()) {
            Model.Rect[] faces = new Model.Rect[Face.values().length * 2];
            for (Face face : Face.values()) {
                faces[face.ordinal() * 2] = Model.faceRect(part.id, face.id, "base", slim);
                faces[face.ordinal() * 2 + 1] = Model.faceRect(part.id, face.id, "over", slim);
            }
            this.rects.put(part, faces);
        }
    }

    private static int[] unsigned(byte[] rgba) {
        if (rgba.length != Composition.BYTES) {
            throw new IllegalArgumentException("a skin is " + Composition.BYTES
                    + " bytes, not " + rgba.length);
        }
        int[] texels = new int[rgba.length];
        for (int index = 0; index < rgba.length; index++) {
            texels[index] = rgba[index] & 0xFF;
        }
        return texels;
    }

    /** The same skin with or without its outer layer. */
    public SkinSheet dressed(boolean dressed) {
        return dressed == this.dressed ? this : new SkinSheet(this.texels, this.slim, dressed);
    }

    /** Whether the outer layer is drawn. */
    public boolean dressed() {
        return this.dressed;
    }

    public boolean slim() {
        return this.slim;
    }

    public Model.Rect rect(Part part, Face face, boolean outer) {
        return this.rects.get(part)[face.ordinal() * 2 + (outer ? 1 : 0)];
    }

    /** One texel of the sheet, as ARGB. */
    public int argb(int x, int y) {
        int offset = (y * Model.SIZE + x) * 4;
        return this.texels[offset + 3] << 24 | this.texels[offset] << 16
                | this.texels[offset + 1] << 8 | this.texels[offset + 2];
    }

    /**
     * The colour a texel of a face shows, the outer layer over the inner one, as red,
     * green and blue from 0 to 255 — not rounded, because a style darkens it next and
     * the site rounds once, at the end. Null where both layers are empty.
     */
    public double[] colour(Part part, Face face, int u, int v) {
        double red = 0;
        double green = 0;
        double blue = 0;
        double alpha = 0;
        for (int layer = 0; layer < (this.dressed ? 2 : 1); layer++) {
            Model.Rect rect = rect(part, face, layer == 1);
            int offset = ((rect.y() + Math.min(v, rect.h() - 1)) * Model.SIZE
                    + rect.x() + Math.min(u, rect.w() - 1)) * 4;
            double cover = this.texels[offset + 3] / 255.0;
            if (cover == 0) {
                continue;
            }
            double total = cover + alpha * (1 - cover);
            red = (this.texels[offset] * cover + red * alpha * (1 - cover)) / total;
            green = (this.texels[offset + 1] * cover + green * alpha * (1 - cover)) / total;
            blue = (this.texels[offset + 2] * cover + blue * alpha * (1 - cover)) / total;
            alpha = total;
        }
        return alpha == 0 ? null : new double[] {red, green, blue};
    }

    /** The 16 by 32 front view, by the engine, with the outer layer or without it. */
    public Picture front() {
        int[] read = this.texels;
        if (!this.dressed) {
            read = this.texels.clone();
            for (Part part : Part.values()) {
                Model.Rect rect = rect(part, Face.FRONT, true);
                for (int y = rect.y(); y < rect.y() + rect.h(); y++) {
                    for (int x = rect.x(); x < rect.x() + rect.w(); x++) {
                        read[(y * Model.SIZE + x) * 4 + 3] = 0;
                    }
                }
            }
        }
        int[] sprite = Composition.frontSprite(read, this.slim);
        Picture front = new Picture(16, 32);
        for (int index = 0; index < front.argb().length; index++) {
            front.argb()[index] = sprite[index * 4 + 3] << 24 | sprite[index * 4] << 16
                    | sprite[index * 4 + 1] << 8 | sprite[index * 4 + 2];
        }
        return front;
    }
}
