/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import net.minecraft.network.chat.Component;

/**
 * One line of a list you pick from by name: ink at rest, a slot under the pointer, and
 * the tinted slot with its green band once it is the one that is open.
 *
 * <p>Not a button. A column of fifteen buttons is fifteen frames before it is fifteen
 * names, and the names are what is being read. The chosen one is marked the way a chosen
 * layer is, so "this one" looks the same on both sides of the screen.
 */
public class ListEntry extends Element {
    private final Component label;
    private final Runnable action;
    private final Marquee marquee = new Marquee();

    private List<Component> tooltip = List.of();
    private boolean active;

    public ListEntry(Component label, Runnable action) {
        this.label = label;
        this.action = action;
    }

    public ListEntry setActive(boolean active) {
        this.active = active;
        return this;
    }

    public ListEntry withTooltip(List<Component> lines) {
        this.tooltip = List.copyOf(lines);
        return this;
    }

    /** The narrowest a line can be and show this label whole. */
    public static int widthFor(Canvas canvas, Component label) {
        return canvas.smallTextWidth(label) + textInset() + Metrics.SLOT_INSET;
    }

    /** The label starts past the band whether or not it is drawn, so it never jumps. */
    private static int textInset() {
        return Metrics.OUTLINE + Metrics.LIST_BAND + Metrics.PAD_HAIR;
    }

    @Override
    public void draw(Paint paint) {
        if (!visible()) {
            return;
        }
        Canvas canvas = paint.canvas();
        boolean hot = paint.hot(this);
        if (this.active) {
            Surface.slot(canvas, this.x, this.y, this.width, this.height, Palette.GREEN_FILL);
            canvas.fill(this.x + Metrics.OUTLINE, this.y + Metrics.OUTLINE,
                    Metrics.LIST_BAND, this.height - Metrics.OUTLINE * 2, Palette.GREEN);
        } else if (hot) {
            Surface.slot(canvas, this.x, this.y, this.width, this.height, Palette.SLOT_HOVER);
        }
        this.marquee.drawSmall(paint, this.label, this.x + textInset(),
                this.y + (this.height - canvas.smallLineHeight() + 2) / 2,
                this.width - textInset() - Metrics.SLOT_INSET,
                hot ? Palette.INK_HOVERED : this.active ? Palette.INK : Palette.INK_MUTED, hot);
    }

    @Override
    public boolean clickSound() {
        return true;
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        return button == InputConstants.MOUSE_BUTTON_LEFT && contains(mouseX, mouseY) && activate();
    }

    @Override
    public boolean activate() {
        this.action.run();
        return true;
    }

    @Override
    public List<Component> tooltip() {
        return this.tooltip;
    }
}
