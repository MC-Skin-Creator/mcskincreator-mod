/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.face;

import java.util.ArrayList;
import java.util.List;

import fr.clixmods.mcsc.mod.skin.LiveSkin;

/**
 * An animated face as {@link LiveSkin} draws it: the last of the painters, over the effects.
 *
 * <p>It counts a new picture only when the face has moved, a few times a second. Every painter
 * reads the same clock, so a skin composed again while it is edited does not start its glances
 * over, and the figure and the character in the world blink together.
 */
public final class FacePainter implements LiveSkin.Painter {
    /** The faces begin looking ahead. */
    private static final long STARTED = System.currentTimeMillis();

    private final AnimatedFace face;
    private long pictures;

    private FacePainter(AnimatedFace face) {
        this.face = face;
    }

    /**
     * @param under what runs under the face
     * @param face  null for a skin whose face is still
     * @return both, in the order they are painted
     */
    public static List<LiveSkin.Painter> over(List<LiveSkin.Painter> under, AnimatedFace face) {
        if (face == null) {
            return under;
        }
        List<LiveSkin.Painter> all = new ArrayList<>(under);
        // A copy: whoever holds the face may be moving it elsewhere.
        all.add(new FacePainter(face.copy()));
        return List.copyOf(all);
    }

    @Override
    public long frame(long millis) {
        if (this.face.advance(Math.max(0, millis - STARTED))) {
            this.pictures++;
        }
        return this.pictures;
    }

    @Override
    public void paint(byte[] rgba, long millis) {
        frame(millis);
        this.face.paint(this.face.sheet(), rgba);
    }
}
