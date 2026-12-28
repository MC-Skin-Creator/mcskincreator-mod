/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.paint;

/**
 * The drawing tools, the site's seven and in its order.
 *
 * <p>The order is also the order of the pictures in {@code textures/gui/tools.png}, which
 * are the site's own icons: a tool's place in this list is its place in that strip.
 */
public enum PaintTool {
    PENCIL("pencil", true),
    ERASER("eraser", false),
    BUCKET("bucket", true),
    PICKER("picker", false),
    LINE("line", true),
    RECTANGLE("rectangle", true),
    /** Darkens what is there, or lightens it with alt held when the stroke starts. */
    SHADE("shade", false);

    private final String id;
    private final boolean laysColor;

    PaintTool(String id, boolean laysColor) {
        this.id = id;
        this.laysColor = laysColor;
    }

    public String labelKey() {
        return "tool.mcskincreator." + this.id;
    }

    /** Whether a stroke of it lays the current colour, which is what makes a colour recent. */
    public boolean laysColor() {
        return this.laysColor;
    }

    /** Whether it is dragged out from one corner to the other, and laid on release. */
    public boolean isShape() {
        return this == LINE || this == RECTANGLE;
    }
}
