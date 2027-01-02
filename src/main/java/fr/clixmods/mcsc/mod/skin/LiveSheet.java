/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

import fr.clixmods.mcsc.engine.Composition;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SkinProject;

/**
 * The composed sheet while one of its layers is being drawn on.
 *
 * <p>Composing a project recolours and shifts every layer, which is far more than one more
 * texel is worth. None of it moves during a stroke, so it is done once when the stroke
 * starts: what is under the drawing becomes one buffer, what is over it is kept ready, and
 * a change is only the stacking again - by {@code mcsc-engine}, like everything else that
 * stacks. It is put off until somebody looks: a hundred texels painted between two frames
 * are stacked once.
 */
public final class LiveSheet {
    private final Composition.ComposedLayer under;
    private final List<Composition.ComposedLayer> over = new ArrayList<>();
    private final Composition.Adjustments adjustments;
    private final boolean visible;
    private final double opacity;

    /** The drawing's own pixels, a copy of the layer's: a layer's buffer is never written into. */
    private final int[] drawing;
    private int[] composed;
    /** The texels painted since the sheet was last stacked. */
    private final BitSet stale = new BitSet(Composite.BYTES / 4);

    public LiveSheet(SkinProject project, PaintLayer painted, Composite.Pixels pixels) {
        List<Composition.ComposedLayer> below = new ArrayList<>();
        List<Composition.ComposedLayer> stack = below;
        for (Layer layer : project.layers()) {
            if (layer == painted) {
                stack = this.over;
                continue;
            }
            Composition.ComposedLayer ready = Composite.ready(layer, project.isSlim(), pixels);
            if (ready != null) {
                stack.add(ready);
            }
        }
        this.under = new Composition.ComposedLayer(true, 1, Composition.composite(below));
        this.adjustments = Composite.adjustments(painted);
        this.visible = painted.visible();
        this.opacity = painted.opacity() / 100.0;
        this.drawing = Composite.toInts(painted.pixels());
        stack();
    }

    private void stack() {
        List<Composition.ComposedLayer> stack = new ArrayList<>(this.over.size() + 2);
        stack.add(this.under);
        stack.add(new Composition.ComposedLayer(this.visible, this.opacity,
                Composition.adjustBuffer(this.drawing, this.adjustments)));
        stack.addAll(this.over);
        this.composed = Composition.composite(stack);
        this.stale.clear();
    }

    /** The texel as it shows, {@code 0xAARRGGBB}, the stroke included. */
    public int seen(int x, int y) {
        int index = y * FrontSprite.SKIN_SIZE + x;
        if (this.stale.get(index)) {
            stack();
        }
        int offset = index * 4;
        return this.composed[offset + 3] << 24 | this.composed[offset] << 16
                | this.composed[offset + 1] << 8 | this.composed[offset + 2];
    }

    /** Writes one texel of the drawing; 0 empties it. */
    public void paint(int x, int y, int argb) {
        int index = y * FrontSprite.SKIN_SIZE + x;
        int offset = index * 4;
        this.drawing[offset] = argb >> 16 & 0xFF;
        this.drawing[offset + 1] = argb >> 8 & 0xFF;
        this.drawing[offset + 2] = argb & 0xFF;
        this.drawing[offset + 3] = argb >>> 24;
        this.stale.set(index);
    }

    /** The whole sheet as it shows now, in a fresh buffer. */
    public byte[] composed() {
        if (!this.stale.isEmpty()) {
            stack();
        }
        return Composite.toBytes(this.composed);
    }

    /** The drawing's own pixels, in a fresh buffer: what its layer is handed at the end. */
    public byte[] pixels() {
        return Composite.toBytes(this.drawing);
    }

    /** One texel of a 64x64 RGBA buffer, as {@code 0xAARRGGBB}. */
    public static int argb(byte[] rgba, int x, int y) {
        int offset = (y * FrontSprite.SKIN_SIZE + x) * 4;
        return (rgba[offset + 3] & 0xFF) << 24 | (rgba[offset] & 0xFF) << 16
                | (rgba[offset + 1] & 0xFF) << 8 | rgba[offset + 2] & 0xFF;
    }
}
