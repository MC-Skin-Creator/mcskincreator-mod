/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.panel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.stream.Stream;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.accessory.Accessories;
import fr.clixmods.mcsc.mod.accessory.WornAccessory;
import fr.clixmods.mcsc.mod.face.FaceAnim;
import fr.clixmods.mcsc.mod.motion.Motion;
import fr.clixmods.mcsc.mod.project.ElementLayer;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.LayerPicture;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.ScrollPane;
import fr.clixmods.mcsc.mod.ui.window.ColorWindow;
import fr.clixmods.mcsc.mod.ui.widget.Checkbox;
import fr.clixmods.mcsc.mod.ui.widget.ColorSwatch;
import fr.clixmods.mcsc.mod.ui.widget.LayerRow;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.PanelRail;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.Slider;
import net.minecraft.network.chat.Component;

/**
 * The right column: the stack, with the selected layer's settings under it.
 *
 * <p>The stack is stored bottom to top, the order the sheet composes in, and shown the
 * other way up — the layer on top of the skin is the one at the top of the list. It is
 * one list, not a group per region: the rows are in exactly the order they are
 * composed in, and a row drags past any neighbour, so a hat can go under the hair.
 * Grouping by region showed an order the sheet did not have, and forbade that hat.
 *
 * <p>The list scrolls and the settings do not. They are a fixed panel at the foot of
 * the column: what is being adjusted stays under the hand while the list moves, and a
 * slider that can scroll out from under a drag is a slider nobody can use. Each
 * setting is one bar and not two lines, which leaves the list the room it needs on a small
 * window, and the settings are clipped to their own band regardless, so they can never
 * draw over it.
 *
 * <p>With no selection the settings area says so rather than leaving an empty box,
 * which is what an empty state is for.
 */
public class LayersPanel extends Panel {
    private final SkinProject project;
    private final Function<Layer, LayerPicture> pictures;
    private final History history;
    private final Runnable relayout;
    private final Runnable onAddRequested;
    private final Runnable onRandom;
    private final BooleanSupplier hasRandom;
    private final Runnable onImportRequested;
    private final java.util.function.Consumer<Layer> onPeek;
    private final java.util.function.BiConsumer<ElementLayer, String> onColorRequested;

    private final ScrollPane scroll = new ScrollPane();
    /** The layer that was selected when the list was last laid out. */
    private Layer revealed;
    private final List<PlacedRow> rows = new ArrayList<>();
    /** The header's controls and the settings, none of which scroll. */
    private final List<Element> fixed = new ArrayList<>();
    /** The settings only, so the band they live in can be drawn and clipped on its own. */
    private final List<Element> settings = new ArrayList<>();

    private PixelButton foldButton;
    private int bodyTop;
    private int bodyHeight;
    /** The top of the settings band, which is where the scrolling list stops. */
    private int settingsTop;
    private Layer dragged;
    private java.util.function.Consumer<Layer> onChosen = layer -> { };
    private java.util.function.Consumer<String> onHatColor = key -> { };

    private record PlacedRow(LayerRow row, int contentY) {
    }

    public LayersPanel(SkinProject project,
                       Function<Layer, LayerPicture> pictures, History history,
                       Runnable relayout, Runnable onAddRequested,
                       Runnable onRandom, BooleanSupplier hasRandom, Runnable onImportRequested,
                       java.util.function.Consumer<Layer> onPeek,
                       java.util.function.BiConsumer<ElementLayer, String> onColorRequested) {
        super("panel.mcskincreator.layers", false);
        this.project = project;
        this.pictures = pictures;
        this.history = history;
        this.relayout = relayout;
        this.onAddRequested = onAddRequested;
        this.onRandom = onRandom;
        this.hasRandom = hasRandom;
        this.onImportRequested = onImportRequested;
        this.onPeek = onPeek;
        this.onColorRequested = onColorRequested;
    }

    /** Told of a layer chosen in the list by hand, once it is the selected one. */
    public void onChosen(java.util.function.Consumer<Layer> onChosen) {
        this.onChosen = onChosen;
    }

    /** Told of the colour key of the 3D hat whose swatch was pressed. */
    public void onHatColor(java.util.function.Consumer<String> onHatColor) {
        this.onHatColor = onHatColor;
    }

    @Override
    public void layout(Canvas canvas) {
        clearChildren();
        this.rows.clear();
        this.settings.clear();
        this.fixed.clear();

        int header = headerHeight(canvas);
        this.foldButton = new PixelButton(foldLabel(), PixelButton.Style.NORMAL, () -> {
            toggleFolded();
            this.relayout.run();
        });
        this.foldButton.withGlyph(foldGlyph());
        this.foldButton.withTooltip(Component.translatable(foldTooltipKey()));
        this.foldButton.setBounds(0, 0, Metrics.HEADER_BUTTON, Metrics.HEADER_BUTTON);
        this.foldButton.fit(canvas);

        if (folded()) {
            this.foldButton.setBounds(this.x + (this.width - this.foldButton.width()) / 2,
                    headerButtonY(), this.foldButton.width(), Metrics.HEADER_BUTTON);
            this.fixed.add(addChild(this.foldButton));
            PanelRail rail = rail(() -> {
                toggleFolded();
                this.relayout.run();
            });
            if (rail.height() > 0) {
                this.fixed.add(addChild(rail));
            }
            return;
        }

        int right = contentRight();
        this.foldButton.setBounds(right - this.foldButton.width(), headerButtonY(),
                this.foldButton.width(), Metrics.HEADER_BUTTON);
        this.fixed.add(addChild(this.foldButton));

        // A button, not a bare glyph. The site's header actions are buttons, and two of
        // the interface's most used controls had no edge to aim at.
        PixelButton add = new PixelButton(Component.translatable("gui.mcskincreator.add"),
                PixelButton.Style.NORMAL, this.onAddRequested);
        add.withGlyph(PixelButton.Glyph.PLUS);
        add.setBounds(0, 0, Metrics.HEADER_BUTTON, Metrics.HEADER_BUTTON);
        add.fit(canvas).withTooltip(Component.translatable("gui.mcskincreator.add.tooltip"));
        add.setBounds(this.foldButton.x() - add.width() - Metrics.PAD_HAIR,
                this.foldButton.y(), add.width(), Metrics.HEADER_BUTTON);
        this.fixed.add(addChild(add));

        if (this.hasRandom.getAsBoolean()) {
            PixelButton random = new PixelButton(Component.translatable("gui.mcskincreator.random"),
                    PixelButton.Style.NORMAL, this.onRandom);
            random.withTooltip(Component.translatable("gui.mcskincreator.random.tooltip"));
            int randomRight = add.x() - Metrics.PAD_HAIR;
            random.fitWithin(canvas, randomRight - titleRight(canvas) - Metrics.PAD_TIGHT);
            random.setBounds(randomRight - random.width(), this.foldButton.y(),
                    random.width(), Metrics.HEADER_BUTTON);
            this.fixed.add(addChild(random));
        }

        int left = contentLeft();
        int cursorY = this.y + header + Metrics.PAD_TIGHT;

        // The model is a property of the skin, not a view of this panel — nothing below
        // it changes when it changes — so it is not a tab bar and was never going to
        // read as one. A tab that opens onto nothing is exactly what looked wrong about
        // the pair: one drawn as a black box and the other as an open frame, with no
        // body under either to make sense of them. It is one control that says what the
        // model is.
        Dropdown<SkinModel> model = new Dropdown<>(
                List.of(SkinModel.WIDE, SkinModel.SLIM),
                kind -> Component.translatable(modelLabelKey(kind)),
                this.project::model,
                kind -> {
                    this.history.record();
                    this.project.setModel(kind);
                    this.relayout.run();
                },
                kind -> true);
        model.setBounds(left, cursorY, right - left, Metrics.BUTTON_HEIGHT_COMPACT);
        model.inScreen(this.y + this.height);
        this.fixed.add(addChild(model));
        cursorY += Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD_TIGHT;

        layoutHat(left, cursorY, right);
        cursorY += Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD_TIGHT;

        PixelButton importing = new PixelButton(Component.translatable("gui.mcskincreator.import"),
                PixelButton.Style.NORMAL, this.onImportRequested);
        importing.withTooltip(Component.translatable("gui.mcskincreator.import.tooltip"));
        importing.setBounds(left, cursorY, right - left, Metrics.BUTTON_HEIGHT_COMPACT);
        this.fixed.add(addChild(importing));
        cursorY += Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD;

        int bottom = this.y + this.height - Metrics.PANEL_INSET;
        int available = Math.max(0, bottom - cursorY);
        // The list keeps at least one row whatever the settings want, and the settings
        // take what is left over. At the sizes the editor gives itself this never
        // bites; the clamp is what stops it ever biting the list instead.
        int band = Math.min(settingsHeight(canvas), Math.max(0, available - Metrics.LAYER_ROW));

        this.bodyTop = cursorY;
        this.bodyHeight = Math.max(0, available - band);
        this.settingsTop = bottom - band;

        layoutStack(canvas, left, right);
        layoutSettings(canvas, left, right);
        // The band is clipped when it is drawn, so it is clipped for the pointer too:
        // on a window too short to hold every setting, the ones that fell off the
        // bottom are out of reach rather than merely invisible.
        for (Element control : this.settings) {
            control.clipTo(this.x, this.settingsTop, this.width, band);
        }
    }

    /**
     * The 3D hat, and a swatch for each of its colours on the same line. It is beside the
     * player model and not in the stack: it is no layer, and nothing in the stack can go
     * over or under it.
     */
    private void layoutHat(int left, int top, int right) {
        WornAccessory worn = this.project.hat();
        List<String> keys = worn == null ? List.of()
                : List.copyOf(Accessories.byId(worn.id()).colors().keySet());
        int step = Metrics.BUTTON_HEIGHT_COMPACT + Metrics.SEGMENT_GAP;

        List<Accessories.Accessory> choices = new ArrayList<>();
        choices.add(null);
        choices.addAll(Accessories.ALL);
        Dropdown<Accessories.Accessory> hat = new Dropdown<>(choices,
                choice -> ColorWindow.accessoryName(choice == null ? null : choice.id()),
                () -> this.project.hat() == null ? null : Accessories.byId(this.project.hat().id()),
                choice -> {
                    this.history.record();
                    this.project.setHat(choice == null ? null : WornAccessory.of(choice));
                    this.relayout.run();
                },
                choice -> true);
        hat.withTooltip(Component.translatable("accessory.mcskincreator.tooltip"));
        hat.setBounds(left, top, right - left - keys.size() * step, Metrics.BUTTON_HEIGHT_COMPACT);
        hat.inScreen(this.y + this.height);
        this.fixed.add(addChild(hat));

        for (int index = 0; index < keys.size(); index++) {
            String key = keys.get(index);
            ColorSwatch swatch = new ColorSwatch(ColorWindow.keyName(key), () -> {
                WornAccessory hatNow = this.project.hat();
                Integer rgb = hatNow == null ? null : hatNow.colors().get(key);
                return rgb == null ? 0 : rgb;
            }, () -> this.onHatColor.accept(key));
            swatch.setBounds(right - (keys.size() - index) * step + Metrics.SEGMENT_GAP, top,
                    Metrics.BUTTON_HEIGHT_COMPACT, Metrics.BUTTON_HEIGHT_COMPACT);
            this.fixed.add(addChild(swatch));
        }
    }

    private static String modelLabelKey(SkinModel kind) {
        return kind == SkinModel.SLIM
                ? "model.mcskincreator.slim"
                : "model.mcskincreator.classic";
    }

    private void layoutStack(Canvas canvas, int left, int right) {
        // The rail's gutter is only taken when there is a rail. This list is a handful
        // of rows and they are the width of the column, so reserving a gutter that is
        // never used left a strip of nothing down the right of every one of them — and
        // unlike the element grid, a stack of rows changing width by nine pixels when
        // it overflows is not something anybody notices.
        int gutter = stackHeight() > this.bodyHeight
                ? ScrollPane.BAR_WIDTH + Metrics.PAD_TIGHT : 0;
        int rowWidth = right - left - gutter;
        int cursorY = 0;
        int selectedY = -1;

        // Topmost first, the whole stack in the order it is composed in.
        for (Layer layer : this.project.displayOrder()) {
            LayerRow row = new LayerRow(layer,
                    () -> this.pictures.apply(layer),
                    this.project::selected,
                    this::select, this::toggleVisible, this::duplicate, this::remove,
                    this::grab, this.onPeek);
            row.setBounds(left, cursorY, rowWidth, Metrics.LAYER_ROW);
            this.rows.add(new PlacedRow(addChild(row), cursorY));
            if (layer == this.project.selected()) {
                selectedY = cursorY;
            }
            cursorY += Metrics.LAYER_ROW + Metrics.SEGMENT_GAP;
        }
        this.scroll.setContent(cursorY, this.bodyHeight);
        // A layer lands above the selected one, which can be far down a long stack. Only
        // when the selection changes: the wheel is free to leave it afterwards.
        if (selectedY >= 0 && this.project.selected() != this.revealed) {
            this.scroll.reveal(selectedY, Metrics.LAYER_ROW);
        }
        this.revealed = this.project.selected();
    }

    /** How tall the stack will come out, worked out before anything is placed. */
    private int stackHeight() {
        return this.project.layers().size() * (Metrics.LAYER_ROW + Metrics.SEGMENT_GAP);
    }

    /**
     * How tall the settings band wants to be: its heading, four sliders, the colour
     * swatches when the element has any, the effect, and a button.
     */
    private int settingsHeight(Canvas canvas) {
        if (this.project.isEmpty()) {
            // No layers, so nothing to select and nothing to say about a selection. The
            // list's own empty state already says what to do.
            return 0;
        }
        // The rule that separates the band from the list is part of the band, or the
        // band's own clip cuts it off.
        int heading = 1 + Metrics.PAD_TIGHT + canvas.smallLineHeight() + Metrics.PAD_TIGHT;
        if (this.project.selected() == null) {
            return heading + canvas.lineHeight() + Metrics.PAD;
        }
        return heading + (Metrics.SLIDER_BAR + Metrics.SEGMENT_GAP) * 4 + Metrics.PAD_TIGHT
                + motionHeight(this.project.selected())
                + swatchesHeight(colorKeys(this.project.selected()).size())
                + (faceRoles(this.project.selected()).isEmpty() ? 0 : Metrics.CHECKBOX + Metrics.PAD_TIGHT)
                + Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD_TIGHT;
    }

    /**
     * What a layer's face can do in game: its eyes, its mouth, or either for a drawing, which
     * can be a whole skin. Nothing for the rest, unless the project already says so.
     */
    private static List<String> faceRoles(Layer layer) {
        FaceAnim set = FaceAnim.of(categoryOf(layer), layer.extras());
        return Stream.of(FaceAnim.EYES, FaceAnim.MOUTH).filter(role -> layer instanceof PaintLayer
                || role.equals(categoryOf(layer)) || animated(set, role)).toList();
    }

    private static boolean animated(FaceAnim set, String role) {
        return (role.equals(FaceAnim.EYES) ? set.eyes() : set.mouth()) != null;
    }

    private static String categoryOf(Layer layer) {
        return layer instanceof ElementLayer element ? element.categoryId() : null;
    }

    /** What a layer can be recoloured by: an element's keys, and none for a drawing. */
    private static List<String> colorKeys(Layer layer) {
        return layer instanceof ElementLayer element ? element.colorKeys() : List.of();
    }

    /** How many swatches fit on one line of the band. */
    private int swatchesPerRow() {
        int width = contentRight() - contentLeft();
        return Math.max(1, (width + Metrics.SEGMENT_GAP) / (Metrics.BUTTON_HEIGHT_COMPACT + Metrics.SEGMENT_GAP));
    }

    /** The swatch rows, wrapped to the column, and the gap under them; none when no keys. */
    private int swatchesHeight(int keys) {
        if (keys == 0) {
            return 0;
        }
        int rows = (keys + swatchesPerRow() - 1) / swatchesPerRow();
        return rows * (Metrics.BUTTON_HEIGHT_COMPACT + Metrics.SEGMENT_GAP) - Metrics.SEGMENT_GAP
                + Metrics.PAD_TIGHT;
    }

    /** The settings of the selected layer, pinned at the foot of the column. */
    private void layoutSettings(Canvas canvas, int left, int right) {
        Layer layer = this.project.selected();
        if (layer == null) {
            // Nothing to set, so nothing is laid out: the band says why in its own place.
            return;
        }
        int cursorY = this.settingsTop + 1 + Metrics.PAD_TIGHT
                + canvas.smallLineHeight() + Metrics.PAD_TIGHT;
        int width = right - left;

        cursorY = addSlider(left, cursorY, width, "opacity", 0, 100, 100,
                layer::opacity, layer::setOpacity, value -> Component.literal(value + "%"));
        cursorY = addSlider(left, cursorY, width, "hue", -180, 180, 0,
                layer::hue, layer::setHue, value -> Component.literal(value + "°"));
        cursorY = addSlider(left, cursorY, width, "saturation", 0, 200, 100,
                layer::saturation, layer::setSaturation, value -> Component.literal(value + "%"));
        cursorY = addSlider(left, cursorY, width, "brightness", -50, 50, 0,
                layer::brightness, layer::setBrightness,
                value -> Component.literal(Integer.toString(value)));
        cursorY += Metrics.PAD_TIGHT;

        // One swatch per key the element declares, and only those: the server recolours
        // by these keys and has nothing to apply another to. An element with none shows
        // no row at all rather than an empty one.
        List<String> keys = colorKeys(layer);
        int perRow = swatchesPerRow();
        for (int index = 0; index < keys.size(); index++) {
            String key = keys.get(index);
            // Only an element has keys, so there is one here.
            ElementLayer element = (ElementLayer) layer;
            ColorSwatch swatch = new ColorSwatch(ColorWindow.keyName(key), () -> element.color(key),
                    () -> this.onColorRequested.accept(element, key));
            int step = Metrics.BUTTON_HEIGHT_COMPACT + Metrics.SEGMENT_GAP;
            swatch.setBounds(left + (index % perRow) * step, cursorY + (index / perRow) * step,
                    Metrics.BUTTON_HEIGHT_COMPACT, Metrics.BUTTON_HEIGHT_COMPACT);
            this.settings.add(addChild(swatch));
            this.fixed.add(swatch);
        }
        cursorY += swatchesHeight(keys.size());

        List<String> roles = faceRoles(layer);
        int boxLeft = left;
        for (String role : roles) {
            // Both on one line, or the smallest window has no room left under the effect.
            Checkbox moving = new Checkbox(Component.translatable("face.mcskincreator." + role
                    + (roles.size() > 1 ? ".both" : "")),
                    () -> animated(FaceAnim.of(categoryOf(layer), layer.extras()), role),
                    on -> {
                        this.history.record();
                        layer.setExtras(FaceAnim.with(layer.extras(), categoryOf(layer), role, on));
                        this.project.touch();
                        this.relayout.run();
                    });
            moving.fit(canvas).withTooltip(Component.translatable("face.mcskincreator.tooltip"));
            moving.setBounds(boxLeft, cursorY, Math.min(left + width - boxLeft, moving.width()), Metrics.CHECKBOX);
            this.settings.add(addChild(moving));
            this.fixed.add(moving);
            boxLeft += moving.width() + Metrics.PAD;
        }
        cursorY += roles.isEmpty() ? 0 : Metrics.CHECKBOX + Metrics.PAD_TIGHT;
        cursorY = layoutMotion(layer, left, cursorY, width);

        PixelButton reset = new PixelButton(Component.translatable("gui.mcskincreator.reset_colors"),
                PixelButton.Style.NORMAL, () -> {
                    this.history.record();
                    layer.resetAdjustments();
                    this.project.touch();
                });
        reset.withTooltip(Component.translatable("gui.mcskincreator.reset_colors.tooltip"));
        reset.fitWithin(canvas, width);
        reset.setBounds(left, cursorY, width, Metrics.BUTTON_HEIGHT_COMPACT);
        this.settings.add(addChild(reset));
        this.fixed.add(reset);
    }

    private static int motionHeight(Layer layer) {
        return Metrics.BUTTON_HEIGHT_COMPACT + Metrics.SEGMENT_GAP + Metrics.PAD_TIGHT
                + (layer.motion() == null ? 0 : (Metrics.SLIDER_BAR + Metrics.SEGMENT_GAP) * 2);
    }

    /** The effect that runs over the layer, and its two settings once there is one. */
    private int layoutMotion(Layer layer, int left, int top, int width) {
        List<Motion.Effect> choices = new ArrayList<>();
        choices.add(null);
        choices.addAll(List.of(Motion.Effect.values()));
        Dropdown<Motion.Effect> effect = new Dropdown<>(choices,
                choice -> Component.translatable("motion.mcskincreator." + (choice == null ? "none" : choice.id())),
                () -> layer.motion() == null ? null : layer.motion().effect(),
                choice -> {
                    this.history.record();
                    Motion motion = layer.motion();
                    layer.setMotion(choice == null ? null : motion == null ? Motion.of(choice)
                            : new Motion(choice, motion.speed(), motion.strength()));
                    this.project.touch();
                    this.relayout.run();
                },
                choice -> true);
        effect.withTooltip(Component.translatable("motion.mcskincreator.tooltip"));
        effect.setBounds(left, top, width, Metrics.BUTTON_HEIGHT_COMPACT);
        effect.inScreen(this.y + this.height);
        this.settings.add(addChild(effect));
        this.fixed.add(effect);
        int below = top + Metrics.BUTTON_HEIGHT_COMPACT + Metrics.SEGMENT_GAP;

        if (layer.motion() != null) {
            // The slider counts in whole steps, and a step of speed is a quarter.
            below = addSlider(left, below, width, "motion_speed", (int) (Motion.MIN_SPEED * 4), (int) (Motion.MAX_SPEED * 4), 4,
                    () -> (int) Math.round(motionOf(layer).speed() * 4),
                    value -> layer.setMotion(new Motion(motionOf(layer).effect(), value / 4.0, motionOf(layer).strength())),
                    value -> Component.literal("×" + (value % 4 == 0 ? String.valueOf(value / 4) : String.valueOf(value / 4.0))));
            below = addSlider(left, below, width, "motion_strength", 10, 100, 80,
                    () -> (int) Math.round(motionOf(layer).strength() * 100),
                    value -> layer.setMotion(new Motion(motionOf(layer).effect(), motionOf(layer).speed(), value / 100.0)),
                    value -> Component.literal(value + "%"));
        }
        return below + Metrics.PAD_TIGHT;
    }

    /** The layer's effect, or a plain one for the frame where an undo has just taken it away. */
    private static Motion motionOf(Layer layer) {
        Motion motion = layer.motion();
        return motion == null ? Motion.of(Motion.Effect.FLAMES) : motion;
    }

    private int addSlider(int left, int top, int width, String id,
                          int minimum, int maximum, int resting,
                          java.util.function.IntSupplier read,
                          java.util.function.IntConsumer write,
                          java.util.function.IntFunction<Component> format) {
        Slider slider = new Slider(Component.translatable("setting.mcskincreator." + id),
                minimum, maximum, read,
                value -> {
                    write.accept(value);
                    this.project.touch();
                },
                format,
                // One drag is one entry in the history, however many frames it lasts.
                () -> this.history.beginGesture(id), this.history::endGesture)
                .restingAt(resting);
        slider.setBounds(left, top, width, Metrics.SLIDER_BAR);
        this.settings.add(addChild(slider));
        this.fixed.add(slider);
        return top + Metrics.SLIDER_BAR + Metrics.SEGMENT_GAP;
    }

    private void select(Layer layer) {
        this.project.select(layer);
        this.onChosen.accept(layer);
        this.relayout.run();
    }

    private void toggleVisible(Layer layer) {
        this.history.record();
        layer.setVisible(!layer.visible());
        this.project.touch();
    }

    private void duplicate(Layer layer) {
        this.history.record();
        this.project.duplicate(layer);
        this.relayout.run();
    }

    private void remove(Layer layer) {
        this.history.record();
        this.project.remove(layer);
        this.relayout.run();
    }

    private void grab(Layer layer) {
        this.dragged = layer;
        // One snapshot for the whole drag, taken before the first swap.
        this.history.beginGesture(layer);
    }

    @Override
    public void draw(Paint paint) {
        Canvas canvas = paint.canvas();
        drawFrame(paint);
        for (Element element : this.fixed) {
            if (!this.settings.contains(element)) {
                element.draw(paint);
            }
        }
        if (folded()) {
            return;
        }
        int left = contentLeft();
        int right = contentRight();
        int railRight = right - ScrollPane.BAR_WIDTH - Metrics.PAD_TIGHT;

        place();
        canvas.pushScissor(left, this.bodyTop, right - left, this.bodyHeight);

        if (this.rows.isEmpty()) {
            // One sentence, not two. With no layers there is nothing to select either,
            // so "choose a layer to adjust it" says the same thing a second time — and
            // said it in the same place, one on top of the other.
            drawEmptyState(canvas, Component.translatable("empty.mcskincreator.layers"),
                    left, railRight, this.bodyTop, this.bodyHeight);
        } else {
            for (PlacedRow placed : this.rows) {
                if (onScreen(placed.row())) {
                    placed.row().draw(paint);
                }
            }
        }
        canvas.popScissor();
        this.scroll.drawBar(canvas, right, this.bodyTop, this.bodyHeight);

        // Its own band, and clipped to it: the settings are drawn after the list and
        // must never be able to reach into it, whatever the column's height turned out
        // to be.
        // Clipped vertically only. Sideways it gets the whole panel: a value is right
        // aligned on the content's own edge, and a scissor drawn to that same edge
        // takes the last column of the last glyph with it.
        canvas.pushScissor(this.x, this.settingsTop, this.width,
                this.y + this.height - Metrics.PANEL_INSET - this.settingsTop);
        drawSettings(paint, left, right, this.settingsTop);
        canvas.popScissor();
    }

    /** The settings, drawn where the scroll has put them: a heading, then the controls. */
    private void drawSettings(Paint paint, int left, int right, int top) {
        Canvas canvas = paint.canvas();
        Layer layer = this.project.selected();
        if (layer == null) {
        // The list runs under this band rather than stopping at it, so the band needs a
        // hard edge. A row cut off by a grey hairline alone reads as a broken row; cut
        // off by black, it reads as a row that carries on underneath.
        canvas.fill(this.x + Metrics.OUTLINE, top, this.width - Metrics.OUTLINE * 2, 1,
                Palette.OUTLINE);
            Surface.rule(canvas, left, top + 1, Math.max(0, right - left));
            canvas.textWrapped(Component.translatable("empty.mcskincreator.inspector"),
                    left, top + Metrics.PAD, Math.max(1, right - left), Palette.INK_MUTED);
            return;
        }

        // Ruled off from the list above it: these settings belong to one row of that
        // list, and without a line the heading reads as one more row of it.
        // The list runs under this band rather than stopping at it, so the band needs a
        // hard edge. A row cut off by a grey hairline alone reads as a broken row; cut
        // off by black, it reads as a row that carries on underneath.
        canvas.fill(this.x + Metrics.OUTLINE, top, this.width - Metrics.OUTLINE * 2, 1,
                Palette.OUTLINE);
        Surface.rule(canvas, left, top + 1, Math.max(0, right - left));

        // Small: this labels a band of controls, it does not title the column — and the layer's name is already on the row it came from,
        // so shouting it again here made the two look like different things.
        int titleY = top + 1 + Metrics.PAD_TIGHT;
        String title = Component.translatable("gui.mcskincreator.settings").getString()
                .toUpperCase(Locale.ROOT);
        canvas.textSmall(Component.literal(title), left, titleY, Palette.INK_MUTED);
        int titleWidth = canvas.smallTextWidth(title);
        int nameRoom = Math.max(0, right - left - titleWidth - Metrics.PAD_TIGHT);
        canvas.textSmall(Component.literal(Marquee.cutSmall(
                        canvas, layer.name().getString(), nameRoom)),
                left + titleWidth + Metrics.PAD_TIGHT, titleY, Palette.INK);

        for (Element element : this.settings) {
            element.draw(paint);
        }
    }

    /**
     * An empty state, wrapped to the panel and centred in the band it explains.
     *
     * <p>Wrapped rather than centred on one line: these are sentences, the panel is
     * narrow, and a sentence centred on one line runs off both ends of it.
     */
    private static void drawEmptyState(Canvas canvas, Component message,
                                       int left, int right, int top, int height) {
        int width = Math.max(1, right - left);
        canvas.textWrapped(message, left,
                top + (height - canvas.wrappedHeight(message, width)) / 2,
                width, Palette.INK_MUTED);
    }

    /** Moves the rows to where the offset now puts them. */
    private void place() {
        int offset = this.bodyTop - this.scroll.offset();
        for (PlacedRow placed : this.rows) {
            LayerRow row = placed.row();
            row.setBounds(row.x(), offset + placed.contentY(), row.width(), row.height());
            row.clipTo(this.x, this.bodyTop, this.width, this.bodyHeight);
            row.setDragging(this.dragged == row.layer());
        }
    }

    private boolean onScreen(Element element) {
        return element.y() + element.height() > this.bodyTop
                && element.y() < this.bodyTop + this.bodyHeight;
    }

    /** Everything clickable, rows scrolled out of the band excluded. */
    public List<Element> hitTargets() {
        List<Element> targets = new ArrayList<>(this.fixed);
        if (folded()) {
            return targets;
        }
        place();
        for (PlacedRow placed : this.rows) {
            if (onScreen(placed.row())) {
                targets.add(placed.row());
            }
        }
        return targets;
    }

    @Override
    public boolean scroll(double mouseX, double mouseY, double amount) {
        if (!inBody(mouseX, mouseY, this.bodyTop, this.bodyHeight)) {
            return false;
        }
        return this.scroll.scroll(amount);
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        if (folded() || button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        return this.scroll.barMouseDown(mouseX, mouseY,
                contentRight(), this.bodyTop, this.bodyHeight);
    }

    /**
     * Dragging a row swaps it with its neighbour one step at a time, so the stack is
     * always in a state the composer could render — there is no in-between order.
     */
    @Override
    public void mouseDrag(double mouseX, double mouseY, double dragX, double dragY, int button) {
        this.scroll.barMouseDrag(mouseY, this.bodyTop, this.bodyHeight);
        if (this.dragged == null) {
            return;
        }
        for (PlacedRow placed : this.rows) {
            if (placed.row().layer() != this.dragged) {
                continue;
            }
            int centre = placed.row().y() + placed.row().height() / 2;
            if (mouseY < centre - Metrics.LAYER_ROW / 2 && this.project.move(this.dragged, 1)) {
                this.relayout.run();
            } else if (mouseY > centre + Metrics.LAYER_ROW / 2 && this.project.move(this.dragged, -1)) {
                this.relayout.run();
            }
            return;
        }
    }

    @Override
    public void mouseUp(double mouseX, double mouseY, int button) {
        this.scroll.barMouseUp();
        if (this.dragged != null) {
            this.dragged = null;
            this.history.endGesture();
        }
    }
}
