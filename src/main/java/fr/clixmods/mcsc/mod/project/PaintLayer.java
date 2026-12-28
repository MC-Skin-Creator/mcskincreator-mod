/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.project;

import fr.clixmods.mcsc.engine.Composition;
import fr.clixmods.mcsc.mod.catalog.ThumbCrop;
import net.minecraft.network.chat.Component;

/**
 * A layer that carries its own pixels: the site's {@code kind: paint}.
 *
 * <p>It is what an imported skin becomes, and what anything else that brings pixels of
 * its own into the stack is meant to become. It names no element, so it has no colour
 * keys and no credit, and its pixels are the same on both player models.
 *
 * <p><strong>The buffer is never written into.</strong> Changing a pixel means handing
 * {@link #setPixels} another buffer. That is what lets a history snapshot, a duplicate
 * and the picture on the layer's row share one array instead of each copying sixteen
 * kilobytes, and it makes the array's identity say whether the pixels have changed.
 */
public final class PaintLayer extends Layer {
    /** Bytes of the buffer: 64 by 64 pixels, straight-alpha RGBA, red first. */
    public static final int BYTES = Composition.BYTES;

    /** The region the site files a drawing under, when nothing says otherwise. */
    private static final String WHOLE_BODY = "base";

    private final LayerLabel label;
    private final String region;
    private byte[] pixels;

    /** @param pixels {@value #BYTES} bytes, which the caller must not write into again */
    public PaintLayer(LayerLabel label, String region, byte[] pixels) {
        this.label = label;
        this.region = region;
        setPixels(pixels);
    }

    private PaintLayer(PaintLayer source, LayerLabel label) {
        super(source);
        this.label = label;
        this.region = source.region;
        this.pixels = source.pixels;
    }

    /** A skin read from a file, over the whole body. */
    public static PaintLayer imported(byte[] pixels) {
        return new PaintLayer(LayerLabel.translated(LayerLabel.IMPORTED, 0), WHOLE_BODY, pixels);
    }

    /** A player's skin, over the whole body, under their name. */
    public static PaintLayer ofPlayer(String name, byte[] pixels) {
        return new PaintLayer(new LayerLabel(name, "", 0, 0), WHOLE_BODY, pixels);
    }

    /** A layer with nothing on it yet, to draw on. */
    public static PaintLayer empty(LayerLabel label) {
        return new PaintLayer(label, WHOLE_BODY, new byte[BYTES]);
    }

    @Override
    public PaintLayer copy() {
        return new PaintLayer(this, this.label);
    }

    @Override
    public PaintLayer duplicate() {
        return new PaintLayer(this, this.label.copied());
    }

    /** The layer's pixels. Read only: see the class. */
    public byte[] pixels() {
        return this.pixels;
    }

    /**
     * Replaces the pixels.
     *
     * @param pixels {@value #BYTES} bytes, which the caller must not write into again
     */
    public void setPixels(byte[] pixels) {
        if (pixels.length != BYTES) {
            throw new IllegalArgumentException("a drawing layer is " + BYTES + " bytes, not " + pixels.length);
        }
        this.pixels = pixels;
    }

    public LayerLabel label() {
        return this.label;
    }

    @Override
    public Component name() {
        return this.label.component();
    }

    @Override
    public Component categoryName() {
        return Component.translatable("layer.mcskincreator.free");
    }

    @Override
    public String region() {
        return this.region;
    }

    /** The region's own crop, as on the site; the whole body for one that has none. */
    @Override
    public ThumbCrop thumbCrop() {
        return ThumbCrop.of(this.region);
    }
}
