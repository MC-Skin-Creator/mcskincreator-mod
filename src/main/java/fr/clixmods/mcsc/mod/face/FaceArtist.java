/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.face;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Draws one instant of a layer's eyes or mouth: the pupil slides, the lid comes down in the
 * colour of what is under the eye, the lip drops.
 *
 * <p>At rest the layer's own buffer is returned, not a copy, so a still face costs nothing and
 * changes nothing. Ported with {@link FaceReader} from the site's {@code engine/face.ts}.
 */
final class FaceArtist {
    private FaceArtist() {
    }

    /**
     * @param below what the layers under this one compose to
     * @param look  how far the pupil goes
     */
    static int[] eyes(int[] source, int[] below, FaceReader.Eyes plan, int look, boolean blink, FaceClock.State state) {
        int dx = state.dx() * look;
        int dy = state.dy() * look;
        int lid = blink ? state.lid() : 0;
        int[] out = source;
        if (lid < 2 && dx != 0 && plan.whole().length > 0) {
            out = source.clone();
            for (int texel : plan.whole()) {
                cover(out, source, below, plan, texel);
            }
            for (int texel : plan.whole()) {
                copy(out, texel + Integer.signum(dx), source, texel);
            }
        } else if (lid < 2 && (dx != 0 || dy != 0)) {
            List<FaceReader.Slide> slides = dx != 0 ? plan.rows() : plan.columns();
            if (!slides.isEmpty()) {
                out = source.clone();
                for (FaceReader.Slide slide : slides) {
                    move(out, source, slide, dx != 0 ? dx : dy);
                }
            }
        }
        if (lid == 0) {
            return out;
        }
        int[] shut = out.clone();
        for (FaceReader.Lid one : plan.lids()) {
            close(shut, source, below, plan, one, lid == 2 ? one.rows().size() : one.rows().size() / 2);
        }
        return shut;
    }

    private static void move(int[] out, int[] source, FaceReader.Slide slide, int by) {
        int[] cells = slide.cells();
        int start = Math.max(0, Math.min(cells.length - slide.length(), slide.start() + by));
        if (start == slide.start()) {
            return;
        }
        int white = 0;
        for (int index = 0; index < cells.length; index++) {
            if (index >= start && index < start + slide.length()) {
                copy(out, cells[index], source, cells[slide.start() + index - start]);
                continue;
            }
            if (white == slide.start()) {
                white += slide.length();
            }
            copy(out, cells[index], source, cells[white++]);
        }
    }

    private static void close(int[] out, int[] source, int[] below, FaceReader.Eyes plan, FaceReader.Lid lid, int rows) {
        if (rows == 0) {
            return;
        }
        int top = FaceReader.y(lid.rows().get(0)[0]);
        for (int texel : lid.lash()) {
            if (FaceReader.y(texel) < top) {
                cover(out, source, below, plan, texel);
            }
        }
        int[] gone = lid.rows().subList(0, rows).stream().flatMapToInt(Arrays::stream).toArray();
        for (int texel : gone) {
            // The edge of the lid is at the foot of each column.
            if (!lid.edge() || Arrays.stream(gone).anyMatch(other -> FaceReader.x(other) == FaceReader.x(texel)
                    && FaceReader.y(other) > FaceReader.y(texel))) {
                cover(out, source, below, plan, texel);
                continue;
            }
            int lash = Arrays.stream(lid.lash()).filter(other -> FaceReader.x(other) == FaceReader.x(texel)
                    && FaceReader.y(other) < FaceReader.y(texel)).findFirst().orElse(-1);
            if (lash >= 0) {
                // The lashes come down with it.
                copy(out, texel, source, lash);
            } else {
                int[] skin = skin(source, below, plan.all(), plan.full(), texel);
                put(out, texel, skin[0] * 5 >> 3, skin[1] * 5 >> 3, skin[2] * 5 >> 3, 255);
            }
        }
    }

    static int[] mouth(int[] source, FaceReader.Mouth plan, FaceClock.State state) {
        if (state.mouth() == 0 || state.mouth() == 2 && plan.smile().isEmpty()) {
            return source;
        }
        int[] out = source.clone();
        if (state.mouth() == 2) {
            for (int[] corner : plan.smile()) {
                copy(out, corner[1], source, corner[0]);
            }
            return out;
        }
        int[] inside = plan.inside();
        for (List<int[]> rows : plan.parts()) {
            int[] last = rows.get(rows.size() - 1);
            if (FaceReader.y(last[0]) < 15) {
                // The lower lip drops, and the inside shows.
                for (int texel : last) {
                    copy(out, texel + 64, source, texel);
                    put(out, texel, inside[0], inside[1], inside[2], 255);
                }
            } else if (rows.size() == 1) {
                for (int texel : last) {
                    copy(out, texel - 64, source, texel);
                    put(out, texel, inside[0], inside[1], inside[2], 255);
                }
            } else if (Arrays.stream(last).anyMatch(texel -> FaceReader.inMiddle(texel)
                    && !plan.all().contains(texel - 64))) {
                // A smile already drawn, hollow in the middle: it opens wide.
                for (int texel : last) {
                    if (!plan.all().contains(texel - 64)) {
                        put(out, texel - 64, inside[0], inside[1], inside[2], 255);
                    }
                }
            } else {
                dropLip(out, source, plan, 15 * 64 + (FaceReader.x(last[0]) & 32));
            }
        }
        return out;
    }

    /** A mouth that already touches the chin: the lip drops in the middle only, a beard stays whole. */
    private static void dropLip(int[] out, int[] source, FaceReader.Mouth plan, int chin) {
        for (int texel : new int[] {chin + 11, chin + 12}) {
            int above = texel - 64;
            if (!plan.all().contains(above)) {
                continue;
            }
            copy(out, texel, source, above);
            int[] inside = plan.inside();
            int at = above * 4;
            boolean same = Math.abs(source[at] - inside[0]) + Math.abs(source[at + 1] - inside[1])
                    + Math.abs(source[at + 2] - inside[2]) < 24;
            if (same) {
                // Lips as dark as the inside: it has to be darker still, or nothing shows.
                put(out, above, 20, 6, 8, 255);
            } else {
                put(out, above, inside[0], inside[1], inside[2], 255);
            }
        }
    }

    // ------------------------------------------------------------------ texels

    /** Takes a texel away: the layers under it show through, or the skin is painted again. */
    private static void cover(int[] out, int[] source, int[] below, FaceReader.Eyes plan, int texel) {
        if (!plan.full() && (FaceReader.solid(below, texel) || FaceReader.x(texel) >= 32)) {
            put(out, texel, 0, 0, 0, 0);
            return;
        }
        int[] skin = skin(source, below, plan.all(), plan.full(), texel);
        put(out, texel, skin[0], skin[1], skin[2], 255);
    }

    /** What is under a texel of the face: the layers below, or the skin beside it. */
    private static int[] skin(int[] source, int[] below, Set<Integer> all, boolean full, int texel) {
        if (!full) {
            if (FaceReader.solid(below, texel)) {
                return rgb(below, texel);
            }
            if (FaceReader.x(texel) >= 32 && FaceReader.solid(below, texel - 32)) {
                return rgb(below, texel - 32);
            }
        }
        int outward = FaceReader.outward(texel);
        for (int step : new int[] {64, outward, -64, -outward}) {
            int at = texel + step;
            for (int distance = 1; distance < 5 && FaceReader.inFront(at)
                    && FaceReader.x(at) >> 5 == FaceReader.x(texel) >> 5; distance++, at += step) {
                if (!all.contains(at) && FaceReader.solid(source, at)) {
                    return rgb(source, at);
                }
            }
        }
        return new int[] {198, 142, 106};
    }

    private static int[] rgb(int[] rgba, int texel) {
        return Arrays.copyOfRange(rgba, texel * 4, texel * 4 + 3);
    }

    private static void copy(int[] out, int to, int[] source, int from) {
        System.arraycopy(source, from * 4, out, to * 4, 4);
    }

    private static void put(int[] out, int texel, int red, int green, int blue, int alpha) {
        int at = texel * 4;
        out[at] = red;
        out[at + 1] = green;
        out[at + 2] = blue;
        out[at + 3] = alpha;
    }
}
