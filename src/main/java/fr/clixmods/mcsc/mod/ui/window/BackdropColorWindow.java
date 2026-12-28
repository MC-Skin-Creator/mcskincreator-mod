/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.util.List;
import java.util.function.IntFunction;

import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.scene.BackdropSettings;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.Slider;
import fr.clixmods.mcsc.mod.ui.widget.TextInput;
import net.minecraft.network.chat.Component;

/**
 * Choosing the colour of the flat backdrop, with the controls {@link ColorWindow} has
 * for a layer's.
 *
 * <p>Not the same window, because that one edits the project: every change there is a
 * step in the history and a skin composed again. This is a preference, and touches
 * neither.
 */
public class BackdropColorWindow extends ModalWindow {
    private static final int MAX_HEX_CHARS = 7;

    private final BackdropSettings settings;
    private final int opening;
    /** Kept rather than read back from the colour: a grey has no hue to read. */
    private final int[] hsl;
    private final TextInput hex;
    /** True while the field is being rewritten from the sliders, so it does not answer itself. */
    private boolean syncing;

    public BackdropColorWindow(BackdropSettings settings) {
        super("window.mcskincreator.backdrop_color", null);
        this.settings = settings;
        this.opening = settings.color();
        this.hsl = Rgb.toHsl(this.opening);
        this.hex = new TextInput(Component.literal(Rgb.format(this.opening)), MAX_HEX_CHARS, this::typed);
        syncField();
    }

    private void typed(String text) {
        if (!this.syncing) {
            Rgb.parse(text).ifPresent(this::take);
        }
    }

    /** Takes a whole colour, and moves the sliders to it. */
    private void take(int rgb) {
        System.arraycopy(Rgb.toHsl(rgb), 0, this.hsl, 0, this.hsl.length);
        this.settings.setColor(rgb);
    }

    private void syncField() {
        this.syncing = true;
        this.hex.setValue(Rgb.format(this.settings.color()));
        this.syncing = false;
    }

    @Override
    protected int contentHeight(Canvas canvas) {
        return Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD
                + (Slider.heightFor(canvas) + Metrics.PAD_TIGHT) * 3;
    }

    @Override
    protected void layoutBody(Canvas canvas, int left, int top, int width) {
        int fieldLeft = left + Metrics.BUTTON_HEIGHT_COMPACT * 2 + Metrics.PAD;
        this.hex.setBounds(fieldLeft, top, Math.max(0, left + width - fieldLeft),
                Metrics.BUTTON_HEIGHT_COMPACT);
        addBodyChild(this.hex);

        int cursorY = top + Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD;
        cursorY = slider(canvas, left, cursorY, width, "hue", 0, 359, value -> Component.literal(value + "°"));
        cursorY = slider(canvas, left, cursorY, width, "saturation", 1, 100, value -> Component.literal(value + "%"));
        slider(canvas, left, cursorY, width, "lightness", 2, 100, value -> Component.literal(value + "%"));
    }

    private int slider(Canvas canvas, int left, int top, int width, String id,
                       int channel, int maximum, IntFunction<Component> format) {
        Slider slider = new Slider(Component.translatable("setting.mcskincreator." + id),
                0, maximum, () -> this.hsl[channel],
                value -> {
                    this.hsl[channel] = value;
                    this.settings.setColor(Rgb.fromHsl(this.hsl[0], this.hsl[1], this.hsl[2]));
                    syncField();
                },
                format, () -> { }, () -> { });
        slider.setBounds(left, top, width, Slider.heightFor(canvas));
        addBodyChild(slider);
        return top + Slider.heightFor(canvas) + Metrics.PAD_TIGHT;
    }

    @Override
    protected void drawBody(Paint paint, int left, int top, int width) {
        // Before and after, side by side.
        int size = Metrics.BUTTON_HEIGHT_COMPACT;
        swatch(paint.canvas(), left, top, size, this.opening);
        swatch(paint.canvas(), left + size, top, size, this.settings.color());
    }

    private static void swatch(Canvas canvas, int x, int y, int size, int rgb) {
        Surface.slot(canvas, x, y, size, size);
        int inset = Metrics.SLOT_INSET + 1;
        canvas.fill(x + inset, y + inset, size - inset * 2, size - inset * 2, Rgb.argb(rgb));
    }

    @Override
    public Element initialFocus() {
        return null;
    }

    @Override
    protected List<PixelButton> footer(Canvas canvas, Runnable close) {
        return List.of(
                new PixelButton(Component.translatable("gui.mcskincreator.backdrop_color_default"),
                        PixelButton.Style.NORMAL, () -> {
                            take(BackdropSettings.DEFAULT_COLOR);
                            syncField();
                        }),
                new PixelButton(Component.translatable("gui.mcskincreator.cancel"),
                        PixelButton.Style.NORMAL, () -> {
                            this.settings.setColor(this.opening);
                            close.run();
                        }),
                new PixelButton(Component.translatable("gui.mcskincreator.confirm"),
                        PixelButton.Style.PRIMARY, close));
    }
}
