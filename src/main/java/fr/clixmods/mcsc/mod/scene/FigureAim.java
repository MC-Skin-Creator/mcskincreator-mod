/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.scene;

import java.util.List;

import fr.clixmods.mcsc.engine.Model;
import fr.clixmods.mcsc.mod.paint.SkinShell;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Which texel of the skin is under a point of the screen: a line straight into the figure,
 * and the first texel on its way that can be seen.
 *
 * <p>Only arithmetic, so a test can ask it. Where the boxes are is {@link FigureBoxes}'s.
 */
public final class FigureAim {
    /**
     * One box of the player model as it stands on the screen.
     *
     * @param part     what {@code mcsc-engine} calls it: {@code head}, {@code armR}...
     * @param min      its corner towards the character's right, top and front, in model pixels
     * @param max      the opposite one
     * @param toScreen from model pixels to the screen's, the depth growing towards whoever looks
     */
    public record Box(String part, SkinShell shell, Vector3f min, Vector3f max, Matrix4f toScreen) {
    }

    /** Whether a texel stops the line, or lets it through to what is behind. */
    @FunctionalInterface
    public interface Seen {
        boolean test(SkinShell shell, int x, int y);
    }

    /** Far enough either way to start outside any figure. */
    private static final float REACH = 10_000;

    private FigureAim() {
    }

    /** @return the texel, or null when the line meets nothing that can be seen */
    public static int[] at(List<Box> boxes, boolean slim, double x, double y, Seen seen) {
        int[] nearest = null;
        float depth = Float.NEGATIVE_INFINITY;
        for (Box box : boxes) {
            Matrix4f back = new Matrix4f(box.toScreen()).invert();
            Vector3f from = back.transformPosition(new Vector3f((float) x, (float) y, REACH));
            Vector3f along = back.transformPosition(new Vector3f((float) x, (float) y, -REACH)).sub(from);

            // Where the line is inside the box, between the last face it goes in through and
            // the first it comes out of.
            float in = Float.NEGATIVE_INFINITY;
            float out = Float.POSITIVE_INFINITY;
            int inAxis = 0;
            int outAxis = 0;
            for (int axis = 0; axis < 3; axis++) {
                float step = along.get(axis);
                float low = box.min().get(axis) - from.get(axis);
                float high = box.max().get(axis) - from.get(axis);
                if (step == 0) {
                    if (low > 0 || high < 0) {
                        // It runs alongside, and never gets in.
                        in = Float.POSITIVE_INFINITY;
                    }
                    continue;
                }
                float first = (step > 0 ? low : high) / step;
                float second = (step > 0 ? high : low) / step;
                if (first > in) {
                    in = first;
                    inAxis = axis;
                }
                if (second < out) {
                    out = second;
                    outAxis = axis;
                }
            }
            if (in > out) {
                continue;
            }
            // The far side too: a hole in the near one shows the inside of the box.
            for (int side = 0; side < 2; side++) {
                float at = side == 0 ? in : out;
                int axis = side == 0 ? inAxis : outAxis;
                Vector3f point = new Vector3f(along).mul(at).add(from);
                int[] texel = texel(box, slim, axis, along.get(axis) > 0 == (side == 0), point);
                float reached = box.toScreen().transformPosition(point).z;
                if (reached > depth && seen.test(box.shell(), texel[0], texel[1])) {
                    depth = reached;
                    nearest = texel;
                }
            }
        }
        return nearest;
    }

    /**
     * The texel at a point of a face. The model stands on its head - y runs down - and looks
     * towards -z, and each face is unfolded the way the game's own boxes are.
     */
    private static int[] texel(Box box, boolean slim, int axis, boolean low, Vector3f point) {
        float right = share(box, 0, point);
        float down = share(box, 1, point);
        float behind = share(box, 2, point);
        String face;
        float u;
        float v;
        if (axis == 0) {
            face = low ? "right" : "left";
            u = low ? 1 - behind : behind;
            v = down;
        } else if (axis == 1) {
            face = low ? "top" : "bottom";
            u = right;
            v = 1 - behind;
        } else {
            face = low ? "front" : "back";
            u = low ? right : 1 - right;
            v = down;
        }
        Model.Rect rect = Model.faceRect(box.part(), face, box.shell().id(), slim);
        return new int[] {rect.x() + texel(u, rect.w()), rect.y() + texel(v, rect.h())};
    }

    /** How far along an axis of the box a point is, 0 to 1. */
    private static float share(Box box, int axis, Vector3f point) {
        return (point.get(axis) - box.min().get(axis)) / (box.max().get(axis) - box.min().get(axis));
    }

    private static int texel(float share, int texels) {
        return Math.max(0, Math.min(texels - 1, (int) Math.floor(share * texels)));
    }
}
