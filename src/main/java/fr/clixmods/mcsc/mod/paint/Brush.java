/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.paint;

/**
 * What is in the hand: the tool, the colour, the size, and what the stroke is allowed to
 * touch. How the player draws, and nothing of the project.
 */
public final class Brush {
    public static final int SIZE_MIN = 1;
    public static final int SIZE_MAX = 6;

    /** The colour the site's editor opens on. */
    public static final int FIRST_COLOR = 0xE05A47;

    private PaintTool tool = PaintTool.PENCIL;
    private PaintTool beforePicker = PaintTool.PENCIL;
    private int color = FIRST_COLOR;
    private int size = SIZE_MIN;
    private boolean mirror;
    private SkinShell only;

    public PaintTool tool() {
        return this.tool;
    }

    public void take(PaintTool tool) {
        if (tool == PaintTool.PICKER && this.tool != PaintTool.PICKER) {
            this.beforePicker = this.tool;
        }
        this.tool = tool;
    }

    /**
     * Takes a colour off the skin and gives the previous tool back: the eyedropper is a
     * detour, not a tool anybody works with.
     */
    public void pick(int rgb) {
        this.color = rgb & 0xFFFFFF;
        take(this.beforePicker);
    }

    /** {@code 0xRRGGBB}. */
    public int color() {
        return this.color;
    }

    public void setColor(int rgb) {
        this.color = rgb & 0xFFFFFF;
    }

    public int size() {
        return this.size;
    }

    public void setSize(int size) {
        this.size = Math.max(SIZE_MIN, Math.min(SIZE_MAX, size));
    }

    /** Whether every texel is painted on the other side of the character too. */
    public boolean mirror() {
        return this.mirror;
    }

    public void setMirror(boolean mirror) {
        this.mirror = mirror;
    }

    /** The only shell that may be painted, or null when both may. */
    public SkinShell only() {
        return this.only;
    }

    /** Keeps the brush to one shell; asked again for the same one, lets it go. */
    public void toggleOnly(SkinShell shell) {
        this.only = this.only == shell ? null : shell;
    }

    public boolean mayPaint(int x, int y, boolean slim) {
        return this.only == null || this.only.holds(x, y, slim);
    }
}
