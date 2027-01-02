/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Paint;
import net.minecraft.network.chat.Component;

/**
 * The edge of a side column that faces the scene, dragged to resize the column.
 *
 * <p>At rest it is a small handle, halfway down. Under the pointer the handle grows, the
 * whole edge takes the site's gold line, and the cursor becomes a double arrow
 * ({@link #pointedAt}). The strip it answers in straddles the edge and stops at the panel's
 * own frame, so the scroll rail and the layer rows, which start inside that frame, keep
 * every one of their pixels; and the handle is never drawn out of that strip.
 *
 * <p>It outlives the layouts it causes. Every move of the pointer lays the editor out
 * again, and an edge built anew each time would be dropped by the hand holding it.
 */
public class PanelEdge extends Element {
    /** Two presses closer than this are a double-click. */
    private static final long DOUBLE_CLICK_MILLIS = 400L;
    private static final int KEY_STEP = Metrics.ui(16);

    private final Element panel;
    /** 1 when the column grows to the right, -1 when it grows to the left. */
    private final int direction;
    private final IntSupplier widest;
    private final IntConsumer resize;
    private final Runnable reset;
    private final Runnable done;
    private final LongSupplier clock;

    /** True from the press to the release, whether or not the press moves anything. */
    private boolean held;
    private boolean dragging;
    private double grabbedAt;
    private int grabbedWidth;
    private int limit;
    private int asked;
    private long pressedAt = Long.MIN_VALUE / 2;

    /**
     * @param panel  the column this edge belongs to
     * @param growsRight whether dragging to the right widens it
     * @param widest the width the scene can give this column, the other one staying put
     * @param resize told the width asked for
     * @param reset  gives the original width back
     * @param done   told when a gesture is over, which is when the choice is worth keeping
     */
    public PanelEdge(Element panel, boolean growsRight, IntSupplier widest, IntConsumer resize,
                     Runnable reset, Runnable done, LongSupplier clock) {
        this.panel = panel;
        this.direction = growsRight ? 1 : -1;
        this.widest = widest;
        this.resize = resize;
        this.reset = reset;
        this.done = done;
        this.clock = clock;
    }

    /** Puts the strip back on its column's edge, wherever the layout has moved it. */
    public void follow() {
        int edge = this.direction > 0 ? this.panel.x() + this.panel.width() : this.panel.x();
        setBounds(edge - Metrics.PANEL_INSET, this.panel.y(),
                Metrics.PANEL_INSET * 2, this.panel.height());
    }

    @Override
    public void draw(Paint paint) {
        if (!visible()) {
            return;
        }
        boolean hot = this.held || paint.hot(this);
        if (hot) {
            int line = this.direction > 0
                    ? this.panel.x() + this.panel.width() - Metrics.EDGE_LINE : this.panel.x();
            paint.canvas().fill(line, this.panel.y(), Metrics.EDGE_LINE, this.panel.height(), Palette.GOLD);
        }
        Surface.handle(paint.canvas(), this.x + this.width / 2, this.y + this.height / 2,
                hot ? Metrics.EDGE_HANDLE_WIDTH_HOT : Metrics.EDGE_HANDLE_WIDTH,
                hot ? Metrics.EDGE_HANDLE_HEIGHT_HOT : Metrics.EDGE_HANDLE_HEIGHT,
                hot, this.held, hot ? Palette.GOLD : Palette.INK_MUTED);
    }

    /**
     * Whether the pointer is on an edge or holding one, which is when the cursor says so.
     *
     * @param targets everything that can be pressed right now, front to back: an edge under
     *                something else is not the one pointed at
     */
    public static boolean pointedAt(List<Element> targets, Paint paint) {
        for (Element target : targets) {
            if (target instanceof PanelEdge edge && edge.held) {
                // A hand that outruns the edge still has hold of it.
                return true;
            }
        }
        if (paint.blocked()) {
            return false;
        }
        for (Element target : targets) {
            if (target.contains(paint.mouseX(), paint.mouseY())) {
                return target instanceof PanelEdge;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !contains(mouseX, mouseY)) {
            return false;
        }
        long now = this.clock.getAsLong();
        this.held = true;
        if (now - this.pressedAt <= DOUBLE_CLICK_MILLIS) {
            this.pressedAt = Long.MIN_VALUE / 2;
            this.reset.run();
            return true;
        }
        this.pressedAt = now;
        this.dragging = true;
        this.grabbedAt = mouseX;
        this.grabbedWidth = this.panel.width();
        this.asked = this.grabbedWidth;
        this.limit = this.widest.getAsInt();
        return true;
    }

    @Override
    public void mouseDrag(double mouseX, double mouseY, double dragX, double dragY, int button) {
        if (!this.dragging) {
            return;
        }
        int width = this.grabbedWidth + this.direction * (int) Math.round(mouseX - this.grabbedAt);
        width = Math.min(this.limit, width);
        // Only a real move is a choice: a click that goes nowhere must not replace a
        // width this window is too small to show.
        if (width != this.asked) {
            this.asked = width;
            this.pressedAt = Long.MIN_VALUE / 2;
            this.resize.accept(width);
        }
    }

    @Override
    public void mouseUp(double mouseX, double mouseY, int button) {
        letGo();
    }

    private void letGo() {
        if (this.held) {
            this.held = false;
            this.dragging = false;
            this.done.run();
        }
    }

    /** The arrows move the edge the way they point, a step at a time. */
    @Override
    public boolean keyDown(int key, int modifiers) {
        int way = switch (key) {
            case InputConstants.KEY_LEFT -> -1;
            case InputConstants.KEY_RIGHT -> 1;
            default -> 0;
        };
        if (way == 0 || !enabled()) {
            return false;
        }
        int width = Math.min(this.widest.getAsInt(), this.panel.width() + this.direction * way * KEY_STEP);
        if (width != this.panel.width()) {
            this.resize.accept(width);
            this.done.run();
        }
        return true;
    }

    /** A stop on the focus ring, but a press does not leave the focus, and its line, behind. */
    @Override
    public boolean focusable() {
        return !this.held && super.focusable();
    }

    @Override
    public List<Component> tooltip() {
        return List.of(Component.translatable("gui.mcskincreator.resize.tooltip"));
    }

    /**
     * While it is held the edge owns the pointer, as an open menu does: whatever the
     * pointer passes over must not light up, nor try its element on the model.
     */
    @Override
    public boolean overlayActive() {
        return this.held;
    }

    @Override
    public void closeOverlay() {
        letGo();
    }
}
