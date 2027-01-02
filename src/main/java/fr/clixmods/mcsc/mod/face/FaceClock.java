/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.face;

import java.util.List;

/**
 * When the face does what: a pure function of the time, in 32-bit integers, so that the site's
 * preview and the game draw the same glances at the same instants.
 *
 * <p>Ported from the site's {@code engine/face.ts}; {@code FaceVectorsTest} holds the two
 * together.
 */
public final class FaceClock {
    /** In the order of {@link FaceAnim.Pace}. */
    private static final int[] GAZE_MS = {3600, 2400, 1300};
    private static final int[] BLINK_MS = {6500, 4200, 2600};
    private static final int[] MOUTH_MS = {12000, 8000, 4500};

    /** Out of a hundred, up to where, then the direction: ahead, left, right, up, down. */
    private static final int[][] GAZES = {{40, 0, 0}, {63, -1, 0}, {86, 1, 0}, {93, 0, -1}, {100, 0, 1}};

    private FaceClock() {
    }

    /**
     * What a face does at an instant.
     *
     * @param dx    -1 to the left of the picture, 1 to the right
     * @param dy    -1 up, 1 down
     * @param lid   0 open, 1 half closed, 2 closed
     * @param mouth 0 at rest, 1 open, 2 smiling
     */
    public record State(int dx, int dy, int lid, int mouth) {
        public static final State REST = new State(0, 0, 0, 0);
    }

    /** What the layer set up as {@code anim} does {@code ms} milliseconds in. */
    public static State at(FaceAnim anim, long ms) {
        State eyes = anim.eyes() == null ? State.REST : eyes(ms, anim.eyes().pace());
        int mouth = anim.mouth() == null ? 0 : mouth(ms, anim.mouth().pace(), anim.mouth().move());
        return new State(eyes.dx(), eyes.dy(), eyes.lid(), mouth);
    }

    static State eyes(long ms, FaceAnim.Pace pace) {
        int turn = (int) (ms / GAZE_MS[pace.ordinal()]);
        long drawn = draw(turn, 1) % 100;
        int[] gaze = GAZES[0];
        for (int[] candidate : List.of(GAZES)) {
            if (drawn < candidate[0]) {
                gaze = candidate;
                break;
            }
        }
        int length = BLINK_MS[pace.ordinal()];
        int blink = (int) (ms / length);
        long since = ms - (long) blink * length - 400 - draw(blink, 2) % (length - 1100);
        if (since >= 300 && draw(blink, 3) % 5 == 0) {
            since -= 300; // now and then, twice in a row
        }
        int lid = since < 0 || since >= 230 ? 0 : since < 60 || since >= 170 ? 1 : 2;
        return new State(turn == 0 ? 0 : gaze[1], turn == 0 ? 0 : gaze[2], lid, 0);
    }

    static int mouth(long ms, FaceAnim.Pace pace, FaceAnim.Move move) {
        if (move == FaceAnim.Move.NONE) {
            return 0;
        }
        int length = MOUTH_MS[pace.ordinal()];
        int turn = (int) (ms / length);
        long since = ms - (long) turn * length - 900 - draw(turn, 4) % (length - 3400);
        long during = 1300 + draw(turn, 5) % 1100;
        if (since < 0 || since >= during) {
            return 0;
        }
        if (move == FaceAnim.Move.SMILE) {
            return 2;
        }
        return draw(turn * 64 + (int) (since / 140), 6) % 100 < 58 ? 1 : 0;
    }

    /** The site's draw: no randomness, the same number for the same turn. */
    static long draw(int n, int salt) {
        int h = (n + 1) * 0x9e3779b1 ^ salt * 0x85ebca6b;
        h = (h ^ h >>> 15) * 0x2c1b3c6d;
        h = (h ^ h >>> 12) * 0x297a2d39;
        return (h ^ h >>> 15) & 0xFFFFFFFFL;
    }
}
