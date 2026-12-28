/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.export.Backdrop;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.LivePicture;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.Slider;
import fr.clixmods.mcsc.mod.ui.widget.TextInput;
import net.minecraft.network.chat.Component;

/**
 * Setting up an export that is a picture: what it will be on the left, its settings on
 * the right, and one button that goes on to its name.
 *
 * <p>The picture on the left is drawn by the very code that writes the file, so nothing in
 * it can differ from what lands on disk but the size.
 */
abstract class PictureWindow extends ModalWindow {
    private static final int MAX_HEX_CHARS = 7;

    private final LivePicture preview;
    private final Runnable relayout;
    private final TextInput hex;

    private Backdrop.Kind backdrop;
    /** The colour as it is chosen: hue, saturation, lightness. */
    private final int[] hsl;
    private int rgb;
    /** True while the field is being rewritten from the sliders, so it does not answer itself. */
    private boolean syncing;
    private Element swatchBeside;

    /**
     * @param relayout lays the screen out again, for a choice that adds or removes a setting
     */
    PictureWindow(String titleKey, LivePicture preview, Backdrop backdrop, Runnable relayout,
                  ModalWindow returnsTo) {
        super(titleKey, returnsTo);
        this.preview = preview;
        this.relayout = relayout;
        this.backdrop = backdrop.kind();
        this.rgb = backdrop.rgb();
        this.hsl = Rgb.toHsl(this.rgb);
        this.hex = new TextInput(Component.literal(Rgb.format(this.rgb)), MAX_HEX_CHARS, this::typed);
        syncField();
    }

    // ----------------------------------------------------------- the settings

    /** The settings in order, each with its height set; the window gives them the rest. */
    protected abstract List<Element> settings(Canvas canvas);

    /**
     * The height to keep for the settings even when there are fewer of them, for a window
     * whose choices change what can be set: it would move under the pointer otherwise.
     */
    protected int settingsRoom(Canvas canvas) {
        return 0;
    }

    /** The width of the preview for a window this wide. */
    protected abstract int previewWidth(int width);

    protected abstract int previewHeight(int width);

    /** Goes on to the name, with everything as it is set now. */
    protected abstract void accept();

    /** Asks the preview for the picture as it is set now. */
    protected abstract void request(LivePicture preview, long time);

    protected final <T> Dropdown<T> choice(String labelKey, List<T> options,
                                           Function<T, Component> naming, Supplier<T> read,
                                           Consumer<T> write) {
        return new Dropdown<>(options, naming, read, write, option -> true)
                .withLabel(Component.translatable(labelKey)).inScreen(screenHeight());
    }

    protected final Slider slider(Canvas canvas, String labelKey, int minimum, int maximum,
                                  IntSupplier read, IntConsumer write, IntFunction<String> format) {
        Slider slider = new Slider(Component.translatable(labelKey), minimum, maximum, read, write,
                value -> Component.literal(format.apply(value)), () -> { }, () -> { });
        slider.setBounds(0, 0, 0, Slider.heightFor(canvas));
        return slider;
    }

    /** What the picture stands on, and its colour when it has one. */
    protected final List<Element> backdropSettings(Canvas canvas, Backdrop.Kind... kinds) {
        List<Element> settings = new ArrayList<>();
        settings.add(choice("export.mcskincreator.backdrop", Arrays.asList(kinds),
                kind -> Component.translatable("export.mcskincreator.backdrop."
                        + kind.name().toLowerCase(java.util.Locale.ROOT)),
                () -> this.backdrop, kind -> {
                    this.backdrop = kind;
                    relayout();
                }));
        if (this.backdrop != Backdrop.Kind.NONE) {
            settings.addAll(colorSettings(canvas));
        }
        return settings;
    }

    /** The colour alone, for a picture whose backdrop is not a choice. */
    protected final List<Element> colorSettings(Canvas canvas) {
        this.swatchBeside = this.hex;
        this.hex.setBounds(0, 0, 0, Metrics.BUTTON_HEIGHT_COMPACT);
        return List.of(this.hex,
                slider(canvas, "setting.mcskincreator.hue", 0, 359, () -> this.hsl[0],
                        value -> mix(0, value), value -> value + "°"),
                slider(canvas, "setting.mcskincreator.saturation", 0, 100, () -> this.hsl[1],
                        value -> mix(1, value), value -> value + "%"),
                slider(canvas, "setting.mcskincreator.lightness", 0, 100, () -> this.hsl[2],
                        value -> mix(2, value), value -> value + "%"));
    }

    protected final Backdrop backdrop() {
        return new Backdrop(this.backdrop, this.rgb);
    }

    private void mix(int channel, int value) {
        this.hsl[channel] = value;
        this.rgb = Rgb.fromHsl(this.hsl[0], this.hsl[1], this.hsl[2]);
        syncField();
    }

    private void typed(String text) {
        if (this.syncing) {
            return;
        }
        Rgb.parse(text).ifPresent(typed -> {
            this.rgb = typed;
            System.arraycopy(Rgb.toHsl(typed), 0, this.hsl, 0, 3);
        });
    }

    private void syncField() {
        this.syncing = true;
        this.hex.setValue(Rgb.format(this.rgb));
        this.syncing = false;
    }

    /** For a control whose choice changes which settings there are. */
    protected final void relayout() {
        this.relayout.run();
    }

    // ------------------------------------------------------------- the window

    /** What stands above the preview and the settings, across the whole window. */
    protected int headHeight(Canvas canvas, int width) {
        return 0;
    }

    protected void layoutHead(Canvas canvas, int left, int top, int width) {
    }

    /** The settings as they are now, and the colour drawn only if one of them is it. */
    private List<Element> freshSettings(Canvas canvas) {
        this.swatchBeside = null;
        return settings(canvas);
    }

    @Override
    protected int contentHeight(Canvas canvas) {
        int settings = 0;
        for (Element setting : freshSettings(canvas)) {
            settings += setting.height() + Metrics.PAD;
        }
        int width = bodyWidth();
        return headHeight(canvas, width) + Math.max(Math.max(previewHeight(width), settings), settingsRoom(canvas));
    }

    @Override
    protected void layoutBody(Canvas canvas, int left, int top, int width) {
        layoutHead(canvas, left, top, width);
        int settingsLeft = left + previewWidth(width) + Metrics.PAD * 2;
        int settingsWidth = left + width - settingsLeft;
        int cursorY = top + headHeight(canvas, width);
        for (Element setting : freshSettings(canvas)) {
            // The colour itself is drawn to the left of the field that spells it.
            int indent = setting == this.swatchBeside ? setting.height() + Metrics.PAD_TIGHT : 0;
            setting.setBounds(settingsLeft + indent, cursorY, settingsWidth - indent, setting.height());
            addBodyChild(setting);
            cursorY += setting.height() + Metrics.PAD;
        }
    }

    @Override
    protected void drawBody(Paint paint, int left, int top, int width) {
        Canvas canvas = paint.canvas();
        int boxTop = top + headHeight(canvas, width);
        int boxWidth = previewWidth(width);
        int boxHeight = previewHeight(width);
        int inset = Metrics.SLOT_INSET;
        Surface.slot(canvas, left, boxTop, boxWidth, boxHeight);
        Surface.checker(canvas, left + inset, boxTop + inset, boxWidth - inset * 2, boxHeight - inset * 2);
        request(this.preview, paint.time());
        if (this.preview.texture() != null) {
            canvas.blit(this.preview.texture(), left + inset, boxTop + inset,
                    boxWidth - inset * 2, boxHeight - inset * 2, 0, 0,
                    this.preview.width(), this.preview.height(), this.preview.width(), this.preview.height());
        }
        if (this.swatchBeside != null) {
            int size = this.swatchBeside.height();
            int x = this.swatchBeside.x() - size - Metrics.PAD_TIGHT;
            Surface.slot(canvas, x, this.swatchBeside.y(), size, size);
            canvas.fill(x + inset, this.swatchBeside.y() + inset, size - inset * 2, size - inset * 2,
                    Rgb.argb(this.rgb));
        }
    }

    @Override
    protected List<PixelButton> footer(Canvas canvas, Runnable close) {
        return List.of(
                new PixelButton(Component.translatable("gui.mcskincreator.cancel"),
                        PixelButton.Style.NORMAL, close),
                new PixelButton(Component.translatable("gui.mcskincreator.save_as"),
                        PixelButton.Style.PRIMARY, this::accept));
    }

    @Override
    public void dismissed() {
        this.preview.release();
    }
}
