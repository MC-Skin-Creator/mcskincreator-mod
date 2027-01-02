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
 * A settings slider: one bar carrying its own name on the left and its value on the
 * right, filled up to where it stands.
 *
 * <p>The way the game's own sliders are, and for the same reason: four settings are four
 * rows instead of eight, and the whole height of the row can be taken hold of. The value
 * is right aligned, so the values of a column of settings line up and none of them jumps
 * sideways as it changes.
 *
 * <p>The effect is applied continuously as the handle moves, and the whole drag is
 * one entry in the history: the gesture is the edit, not each pixel of it. A right click
 * puts the setting back where it rests, for the ones that say where that is.
 */
public class Slider extends Element {
    /** Past the handle at either end of its travel, so it never covers a letter there. */
    private static final int INSET = Metrics.SLIDER_HANDLE + Metrics.PAD_HAIR;

    private final Component label;
    private final int minimum;
    private final int maximum;
    private final IntSupplier read;
    private final IntConsumer write;
    private final Runnable beginGesture;
    private final Runnable endGesture;
    private final java.util.function.IntFunction<Component> format;

    /** Where a right click puts the setting back, or null when it has no such place. */
    private Integer resting;
    private boolean dragging;

    public Slider(Component label, int minimum, int maximum,
                  IntSupplier read, IntConsumer write,
                  java.util.function.IntFunction<Component> format,
                  Runnable beginGesture, Runnable endGesture) {
        this.label = label;
        this.minimum = minimum;
        this.maximum = maximum;
        this.read = read;
        this.write = write;
        this.format = format;
        this.beginGesture = beginGesture;
        this.endGesture = endGesture;
        this.height = Metrics.SLIDER_BAR;
    }

    /** Says where the setting rests, which is what a right click gives back. */
    public Slider restingAt(int value) {
        this.resting = value;
        return this;
    }

    /**
     * Where the fill starts from: the resting value when it is inside the range, the
     * floor otherwise.
     *
     * <p>Hue and saturation rest in the middle of theirs and fill towards wherever they
     * were moved, so a setting nobody touched is empty. Opacity rests at the top of its
     * own, and an empty bar reading 100% would say the opposite of what it means.
     */
    private int origin() {
        return this.resting != null && this.resting > this.minimum && this.resting < this.maximum
                ? this.resting : this.minimum;
    }

    @Override
    public void draw(Paint paint) {
        if (!visible()) {
            return;
        }
        Canvas canvas = paint.canvas();
        boolean hot = paint.hot(this);
        int value = this.read.getAsInt();

        int travel = this.width - Metrics.SLIDER_HANDLE;
        int handleX = this.x + Math.round(travel * fraction(value));
        // Filled to the middle of the handle, so the fill and the handle read as one
        // thing rather than as a bar stopping short of its own marker.
        int middle = Metrics.SLIDER_HANDLE / 2 - Metrics.SLOT_INSET;
        Surface.sliderRail(canvas, this.x, this.y, this.width, this.height, hot,
                Math.round(travel * fraction(origin())) + middle, handleX - this.x + middle);
        Surface.sliderHandle(canvas, handleX, this.y, this.height, hot);

        Component shown = this.format.apply(value);
        int textY = this.y + (this.height - canvas.smallLineHeight() + 2) / 2;
        int valueWidth = canvas.smallTextWidth(shown);
        int room = Math.max(0, this.width - INSET * 2 - valueWidth - Metrics.PAD_TIGHT);
        canvas.textSmall(Component.literal(Marquee.cutSmall(
                        canvas, this.label.getString(), room)),
                this.x + INSET, textY, hot ? Palette.INK_HOVERED : Palette.INK);
        canvas.textSmall(shown, this.x + this.width - INSET - valueWidth, textY,
                hot ? Palette.INK_HOVERED : Palette.INK);
    }

    /** How wide the bar has to be for the label and its longest value to be read whole. */
    public int fullWidth(Canvas canvas) {
        int value = Math.max(canvas.smallTextWidth(this.format.apply(this.minimum)),
                canvas.smallTextWidth(this.format.apply(this.maximum)));
        return INSET * 2 + canvas.smallTextWidth(this.label) + Metrics.PAD_TIGHT + value;
    }

    private float fraction(int value) {
        // A project file can hold a value past the rail, and the handle stays on it.
        return (clamp(value) - this.minimum) / (float) (this.maximum - this.minimum);
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        if (!contains(mouseX, mouseY)) {
            return false;
        }
        if (button == InputConstants.MOUSE_BUTTON_RIGHT && this.resting != null) {
            if (this.read.getAsInt() != this.resting) {
                set(this.resting);
            }
            return true;
        }
        if (button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        this.dragging = true;
        this.beginGesture.run();
        apply(mouseX);
        return true;
    }

    @Override
    public void mouseDrag(double mouseX, double mouseY, double dragX, double dragY, int button) {
        if (this.dragging) {
            apply(mouseX);
        }
    }

    @Override
    public void mouseUp(double mouseX, double mouseY, int button) {
        if (this.dragging) {
            this.dragging = false;
            this.endGesture.run();
        }
    }

    @Override
    public boolean keyDown(int key, int modifiers) {
        int step = switch (key) {
            case InputConstants.KEY_LEFT, InputConstants.KEY_DOWN -> -1;
            case InputConstants.KEY_RIGHT, InputConstants.KEY_UP -> 1;
            default -> 0;
        };
        if (step == 0) {
            return false;
        }
        set(clamp(this.read.getAsInt() + step));
        return true;
    }

    /** One keystroke, or one right click, is one edit: it opens and closes its own gesture. */
    private void set(int value) {
        this.beginGesture.run();
        this.write.accept(value);
        this.endGesture.run();
    }

    @Override
    public List<Component> tooltip() {
        // Not while the handle is held: it would hang over the value being read.
        return this.resting == null || this.dragging ? List.of()
                : List.of(Component.translatable("gui.mcskincreator.slider.tooltip"));
    }

    private void apply(double mouseX) {
        int travel = Math.max(1, this.width - Metrics.SLIDER_HANDLE);
        double along = (mouseX - this.x - Metrics.SLIDER_HANDLE / 2.0) / travel;
        this.write.accept(clamp(this.minimum + (int) Math.round(along * (this.maximum - this.minimum))));
    }

    private int clamp(int value) {
        return Math.max(this.minimum, Math.min(this.maximum, value));
    }
}
