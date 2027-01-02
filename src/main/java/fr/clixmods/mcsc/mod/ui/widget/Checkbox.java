/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Paint;
import net.minecraft.network.chat.Component;

/**
 * The game's checkbox and its label, clickable as one piece.
 *
 * <p>The box alone is a twenty pixel target; together with its label it is the width
 * of the row. The label is part of the control, not a caption next to it, which is
 * also why the two light up together.
 */
public class Checkbox extends Element {
    private final Component label;
    private final BooleanSupplier read;
    private final Consumer<Boolean> write;
    private List<Component> tooltip = List.of();

    public Checkbox(Component label, BooleanSupplier read, Consumer<Boolean> write) {
        this.label = label;
        this.read = read;
        this.write = write;
        this.height = Metrics.CHECKBOX;
    }

    @Override
    public void draw(Paint paint) {
        if (!visible()) {
            return;
        }
        Canvas canvas = paint.canvas();
        boolean hot = paint.hot(this);
        Surface.checkbox(canvas, this.x, this.y, this.read.getAsBoolean(), hot);
        canvas.text(this.label, this.x + Metrics.CHECKBOX + Metrics.PAD_TIGHT,
                this.y + (Metrics.CHECKBOX - canvas.lineHeight()) / 2,
                hot ? Palette.INK_HOVERED : Palette.INK);
    }

    /** The label is part of the target, so the row is as wide as both together. */
    public Checkbox fit(Canvas canvas) {
        this.width = Metrics.CHECKBOX + Metrics.PAD_TIGHT + canvas.textWidth(this.label);
        return this;
    }

    public Checkbox withTooltip(Component text) {
        this.tooltip = List.of(text);
        return this;
    }

    @Override
    public List<Component> tooltip() {
        return this.tooltip;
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
        this.write.accept(!this.read.getAsBoolean());
        return true;
    }
}
