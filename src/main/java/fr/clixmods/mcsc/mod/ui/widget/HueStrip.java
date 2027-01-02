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
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Paint;

/** Every hue in a row, with a slider's handle on the one {@link ColorField} shows. */
public class HueStrip extends Element {
    private final PickedColor color;
    private boolean dragging;

    public HueStrip(PickedColor color) {
        this.color = color;
        this.height = Metrics.SLIDER_BAR;
    }

    @Override
    public void draw(Paint paint) {
        if (!visible()) {
            return;
        }
        Canvas canvas = paint.canvas();
        boolean hot = paint.hot(this) || this.dragging;
        if (hot) {
            Surface.slotHighlight(canvas, this.x, this.y, this.width, this.height);
        } else {
            Surface.slot(canvas, this.x, this.y, this.width, this.height);
        }
        int inset = Metrics.SLOT_INSET;
        canvas.startAbove();
        for (int column = inset; column < this.width - inset; column++) {
            canvas.fill(this.x + column, this.y + inset, 1, this.height - inset * 2,
                    Rgb.argb(Rgb.fromHsv(hueAt(column + 0.5), 1, 1)));
        }
        canvas.startAbove();
        int travel = this.width - Metrics.SLIDER_HANDLE;
        Surface.sliderHandle(canvas, this.x + (int) Math.round(travel * this.color.hue() / 360),
                this.y, this.height, hot);
    }

    /** The hue that puts the middle of the handle there, so what is under it is what is taken. */
    private double hueAt(double along) {
        double travel = Math.max(1, this.width - Metrics.SLIDER_HANDLE);
        return Math.max(0, Math.min(360, (along - Metrics.SLIDER_HANDLE / 2.0) / travel * 360));
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !contains(mouseX, mouseY)) {
            return false;
        }
        this.dragging = true;
        this.color.setHue(hueAt(mouseX - this.x));
        return true;
    }

    @Override
    public void mouseDrag(double mouseX, double mouseY, double dragX, double dragY, int button) {
        if (this.dragging) {
            this.color.setHue(hueAt(mouseX - this.x));
        }
    }

    @Override
    public void mouseUp(double mouseX, double mouseY, int button) {
        this.dragging = false;
    }

    @Override
    public boolean keyDown(int key, int modifiers) {
        int step = switch (key) {
            case InputConstants.KEY_LEFT, InputConstants.KEY_DOWN -> -1;
            case InputConstants.KEY_RIGHT, InputConstants.KEY_UP -> 1;
            default -> 0;
        };
        if (step != 0) {
            this.color.setHue(this.color.hue() + step);
        }
        return step != 0;
    }
}
