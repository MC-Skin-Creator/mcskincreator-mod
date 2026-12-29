/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.catalog.PickedColor;
import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Paint;

/**
 * Every shade of one hue: paler to the left, darker towards the bottom, and a marker on the
 * one chosen. The hue is {@link HueStrip}'s.
 */
public class ColorField extends Element {
    /** The marker: a black ring, a white one, and the colour in the middle. */
    private static final int MARKER = 7;
    /** What an arrow key moves by. */
    private static final double STEP = 0.01;

    private final PickedColor color;
    private boolean dragging;

    public ColorField(PickedColor color) {
        this.color = color;
    }

    @Override
    public void draw(Paint paint) {
        if (!visible()) {
            return;
        }
        Canvas canvas = paint.canvas();
        if (paint.hot(this) || this.dragging) {
            Surface.slotHighlight(canvas, this.x, this.y, this.width, this.height);
        } else {
            Surface.slot(canvas, this.x, this.y, this.width, this.height);
        }
        int inset = Metrics.SLOT_INSET;
        int across = this.width - inset * 2;
        int down = this.height - inset * 2;
        canvas.startAbove();
        // Black is brightness zero whatever the rest, so a column is one straight gradient.
        for (int column = 0; column < across; column++) {
            int top = Rgb.fromHsv(this.color.hue(), column / (double) Math.max(1, across - 1), 1);
            canvas.gradient(this.x + inset + column, this.y + inset, 1, down, Rgb.argb(top), Rgb.argb(0));
        }
        canvas.startAbove();

        // Inside the frame at the edges too, where it would otherwise lie on the bevel.
        int markerX = this.x + inset + (int) Math.round(this.color.saturation() * (across - MARKER));
        int markerY = this.y + inset + (int) Math.round((1 - this.color.brightness()) * (down - MARKER));
        canvas.fill(markerX, markerY, MARKER, MARKER, Palette.OUTLINE);
        canvas.fill(markerX + 1, markerY + 1, MARKER - 2, MARKER - 2, Palette.INK);
        canvas.fill(markerX + 2, markerY + 2, MARKER - 4, MARKER - 4, Rgb.argb(this.color.rgb()));
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !contains(mouseX, mouseY)) {
            return false;
        }
        this.dragging = true;
        aim(mouseX, mouseY);
        return true;
    }

    @Override
    public void mouseDrag(double mouseX, double mouseY, double dragX, double dragY, int button) {
        if (this.dragging) {
            aim(mouseX, mouseY);
        }
    }

    @Override
    public void mouseUp(double mouseX, double mouseY, int button) {
        this.dragging = false;
    }

    /** Past an edge the marker stays on it, so the corners are easy to reach. */
    private void aim(double mouseX, double mouseY) {
        double margin = Metrics.SLOT_INSET + MARKER / 2.0;
        this.color.setShade((mouseX - this.x - margin) / Math.max(1, this.width - margin * 2),
                1 - (mouseY - this.y - margin) / Math.max(1, this.height - margin * 2));
    }

    @Override
    public boolean keyDown(int key, int modifiers) {
        double across = switch (key) {
            case InputConstants.KEY_LEFT -> -STEP;
            case InputConstants.KEY_RIGHT -> STEP;
            default -> 0;
        };
        double up = switch (key) {
            case InputConstants.KEY_DOWN -> -STEP;
            case InputConstants.KEY_UP -> STEP;
            default -> 0;
        };
        if (across == 0 && up == 0) {
            return false;
        }
        this.color.setShade(this.color.saturation() + across, this.color.brightness() + up);
        return true;
    }
}
