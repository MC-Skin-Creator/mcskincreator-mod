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

import fr.clixmods.mcsc.mod.catalog.PickedColor;
import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.export.Backdrop;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.LivePicture;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.widget.ColorField;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.HexField;
import fr.clixmods.mcsc.mod.ui.widget.HueStrip;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.Slider;
import net.minecraft.network.chat.Component;

/**
 * Setting up an export that is a picture: what it will be on the left, its settings on
 * the right, and one button that goes on to its name.
 *
 * <p>The picture on the left is drawn by the very code that writes the file, so nothing in
 * it can differ from what lands on disk but the size.
 */
abstract class PictureWindow extends ModalWindow {
    private final LivePicture preview;
    private final Runnable relayout;
    private final PickedColor color;
    private final HexField hex;
    private final ColorField field;
    private final HueStrip hues;

    private Backdrop.Kind backdrop;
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
        this.color = new PickedColor(backdrop.rgb(), rgb -> { });
        this.hex = new HexField(this.color);
        this.field = new ColorField(this.color);
        this.hues = new HueStrip(this.color);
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
        slider.setBounds(0, 0, 0, Metrics.SLIDER_BAR);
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
        // Two rows of the settings, in the place of three sliders with the strip under it.
        this.field.setBounds(0, 0, 0, Metrics.SLIDER_BAR * 2 + Metrics.PAD);
        this.hues.setBounds(0, 0, 0, Metrics.SLIDER_BAR);
        return List.of(this.hex, this.field, this.hues);
    }

    protected final Backdrop backdrop() {
        return new Backdrop(this.backdrop, this.color.rgb());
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
                    Rgb.argb(this.color.rgb()));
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
