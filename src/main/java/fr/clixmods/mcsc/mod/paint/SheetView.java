/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.paint;

/**
 * How the texture is looked at: how close, and which point of it is in the middle.
 *
 * <p>The site's own model: a zoom of 1 shows the whole texture, the point under the
 * pointer stays there while the wheel turns, and the view never shows more emptiness than
 * it does at rest. A texel is always a whole number of pixels, so the grid falls on the
 * edges of the texels and no texel is wider than its neighbour.
 */
public final class SheetView {
    public static final double ZOOM_MAX = 16;

    /** How much one notch of the wheel zooms by, and one press of a button. */
    private static final double NOTCH = 1.2;
    private static final double BUTTON = 1.5;

    private static final int TEXELS = PixelTools.Sheet.SIZE;

    private final int margin;

    private int left;
    private int top;
    private int width;
    private int height;

    private double zoom = 1;
    /** The point of the texture in the middle of the frame, as a share of its size. */
    private double centreX = 0.5;
    private double centreY = 0.5;

    /** @param margin the air left around the whole texture */
    public SheetView(int margin) {
        this.margin = margin;
    }

    public void frame(int left, int top, int width, int height) {
        this.left = left;
        this.top = top;
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
        clamp();
    }

    public boolean contains(double x, double y) {
        return x >= this.left && x < this.left + this.width && y >= this.top && y < this.top + this.height;
    }

    /** Pixels across one texel. */
    public int texel() {
        return texelAt(this.zoom);
    }

    private double fitted() {
        return Math.max(0, Math.min(this.width, this.height) - this.margin * 2) / (double) TEXELS;
    }

    private int texelAt(double zoom) {
        return Math.max(1, (int) Math.floor(fitted() * zoom + 1e-6));
    }

    /** Where the texture's top left corner is on the screen. */
    public int originX() {
        return this.left + origin(this.width, this.centreX);
    }

    public int originY() {
        return this.top + origin(this.height, this.centreY);
    }

    private int origin(int room, double centre) {
        return (int) Math.round(room / 2.0 - centre * TEXELS * texel());
    }

    /** The texel under a point of the screen, or null outside the texture. */
    public int[] texelAt(double x, double y) {
        if (!contains(x, y)) {
            return null;
        }
        int column = (int) Math.floor((x - originX()) / texel());
        int row = (int) Math.floor((y - originY()) / texel());
        return PixelTools.inside(column, row) ? new int[] {column, row} : null;
    }

    /** The zoom as the player reads it. */
    public int percent() {
        return (int) Math.round(this.zoom * 100);
    }

    public boolean isFitted() {
        return this.zoom <= 1;
    }

    public boolean isClosest() {
        return this.zoom >= ZOOM_MAX;
    }

    /** One notch of the wheel, around the pointer. */
    public void wheel(double amount, double x, double y) {
        if (amount != 0) {
            zoomAround(step(amount > 0, NOTCH), x, y);
        }
    }

    /** One press of the plus or the minus, around the middle. */
    public void step(boolean closer) {
        zoomAround(step(closer, BUTTON), this.left + this.width / 2.0, this.top + this.height / 2.0);
    }

    /**
     * The next zoom that way. A texel being a whole number of pixels, a factor alone could
     * leave the picture as it was, and a wheel that does nothing reads as a broken one:
     * a step is always one pixel to a texel at least.
     */
    private double step(boolean closer, double factor) {
        double next = closer ? this.zoom * factor : this.zoom / factor;
        double fitted = fitted();
        if (fitted > 0 && texelAt(next) == texel()) {
            next = (texel() + (closer ? 1 : -1)) / fitted;
        }
        return Math.max(1, Math.min(ZOOM_MAX, next));
    }

    private void zoomAround(double zoom, double x, double y) {
        double size = TEXELS * texel();
        double pointX = (x - originX()) / size;
        double pointY = (y - originY()) / size;
        this.zoom = zoom;
        double zoomed = TEXELS * texel();
        this.centreX = pointX + (this.left + this.width / 2.0 - x) / zoomed;
        this.centreY = pointY + (this.top + this.height / 2.0 - y) / zoomed;
        clamp();
    }

    /** Slides the texture under the pointer. */
    public void pan(double dragX, double dragY) {
        double size = TEXELS * texel();
        this.centreX -= dragX / size;
        this.centreY -= dragY / size;
        clamp();
    }

    /** The whole texture again. */
    public void fit() {
        this.zoom = 1;
        this.centreX = 0.5;
        this.centreY = 0.5;
    }

    private void clamp() {
        double size = TEXELS * texel();
        this.centreX = clamp(this.centreX, size, this.width);
        this.centreY = clamp(this.centreY, size, this.height);
    }

    /** Smaller than its frame it is centred; larger, its edge comes in by the margin at most. */
    private double clamp(double centre, double size, int room) {
        double lowest = (room / 2.0 - this.margin) / size;
        return lowest >= 0.5 ? 0.5 : Math.max(lowest, Math.min(1 - lowest, centre));
    }
}
