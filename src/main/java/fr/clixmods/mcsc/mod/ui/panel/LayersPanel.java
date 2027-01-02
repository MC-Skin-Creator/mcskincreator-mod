/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.panel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.accessory.Accessories;
import fr.clixmods.mcsc.mod.accessory.AccessoryModels;
import fr.clixmods.mcsc.mod.accessory.WornAccessory;
import fr.clixmods.mcsc.mod.project.ElementLayer;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.Layer;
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
import fr.clixmods.mcsc.mod.ui.widget.ColorSwatch;
import fr.clixmods.mcsc.mod.ui.widget.LayerRow;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.PanelRail;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.Slider;
import fr.clixmods.mcsc.mod.ui.widget.Thumbnail;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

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

    private final RowList stack = new RowList((layer, direction) -> moveLayer((Layer) layer, direction));
    /** The compartment above the stack: what is worn outside the skin. */
    private final RowList worn = new RowList((id, direction) -> moveWorn((String) id, direction));
    private final List<Supplier<List<WornRow>>> wornSources = new ArrayList<>();
    private final List<Supplier<List<WornOffer>>> wornOffers = new ArrayList<>();
    /** What the sources gave at this revision of the project: asked for by every row, every frame. */
    private List<WornRow> wornNow = List.of();
    private int wornRevision = -1;
    /** The header's controls and the settings, none of which scroll. */
    private final List<Element> fixed = new ArrayList<>();
    /** The settings only, so the band they live in can be drawn and clipped on its own. */
    private final List<Element> settings = new ArrayList<>();

    private PixelButton foldButton;
    /** Where the two lists' headings stand, when there are two lists. */
    private int wornTitleY;
    private int stackTitleY;
    /** The top of the settings band, which is where the scrolling list stops. */
    private int settingsTop;
    /** A layer, or the identifier of a thing worn. */
    private Object dragged;
    private java.util.function.Consumer<Layer> onChosen = layer -> { };
    private java.util.function.BiConsumer<String, String> onAccessoryColor = (slot, key) -> { };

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
        addWorn(this::accessoryRows);
        offerWorn(this::accessoryOffers);
    }

    /**
     * Adds rows to the compartment above the layers, after the ones already there until the
     * player orders them otherwise.
     */
    public void addWorn(Supplier<List<WornRow>> rows) {
        this.wornSources.add(rows);
        this.wornRevision = -1;
    }

    /** Adds a family to what the dropdown above the layers offers, after the ones already there. */
    public void offerWorn(Supplier<List<WornOffer>> offers) {
        this.wornOffers.add(offers);
    }

    /** Told of a layer chosen in the list by hand, once it is the selected one. */
    public void onChosen(java.util.function.Consumer<Layer> onChosen) {
        this.onChosen = onChosen;
    }

    /** Told of the key and the colour key of the 3D accessory whose swatch was pressed. */
    public void onAccessoryColor(java.util.function.BiConsumer<String, String> onAccessoryColor) {
        this.onAccessoryColor = onAccessoryColor;
    }

    @Override
    public void layout(Canvas canvas) {
        clearChildren();
        this.stack.clear();
        this.worn.clear();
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

        cursorY += layoutOffers(left, cursorY, right);

        PixelButton importing = new PixelButton(Component.translatable("gui.mcskincreator.import"),
                PixelButton.Style.NORMAL, this.onImportRequested);
        importing.withTooltip(Component.translatable("gui.mcskincreator.import.tooltip"));
        importing.setBounds(left, cursorY, right - left, Metrics.BUTTON_HEIGHT_COMPACT);
        this.fixed.add(addChild(importing));
        cursorY += Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD;

        int bottom = this.y + this.height - Metrics.PANEL_INSET;
        List<WornRow> worn = wornRows();
        int heading = worn.isEmpty() ? 0 : canvas.smallLineHeight() + Metrics.PAD_TIGHT;
        int available = Math.max(0, bottom - cursorY - heading * 2);
        // Each list keeps at least one row whatever the settings want, and the settings
        // take what is left over. At the sizes the editor gives itself this never
        // bites; the clamp is what stops it ever biting the lists instead.
        int floor = worn.isEmpty() ? Metrics.LAYER_ROW : Metrics.LAYER_ROW * 2;
        int band = Math.min(settingsHeight(canvas), Math.max(0, available - floor));
        this.settingsTop = bottom - band;

        // What is worn takes what it needs and no more than its share: past that it
        // scrolls, and the layers keep their place.
        int room = Math.max(0, available - band);
        int wornHeight = Math.min(worn.size() * RowList.STEP, Math.max(Metrics.LAYER_ROW, room * 2 / 5));
        if (!worn.isEmpty()) {
            this.wornTitleY = cursorY;
            this.worn.lay(worn.stream().map(this::wornRow).toList(), left, right, cursorY + heading,
                    Math.min(wornHeight, room), this.project.selectedWorn());
            cursorY += heading + Math.min(wornHeight, room);
            this.stackTitleY = cursorY;
            cursorY += heading;
            room -= Math.min(wornHeight, room);
        }
        // Topmost first, the whole stack in the order it is composed in.
        this.stack.lay(this.project.displayOrder().stream().map(this::layerRow).toList(),
                left, right, cursorY, room, this.project.selected());
        layoutSettings(canvas, left, right);
        // The band is clipped when it is drawn, so it is clipped for the pointer too:
        // on a window too short to hold every setting, the ones that fell off the
        // bottom are out of reach rather than merely invisible.
        for (Element control : this.settings) {
            control.clipTo(this.x, this.settingsTop, this.width, band);
        }
    }

    /**
     * Adds something on top of the skin, whatever its family, above the others as a layer goes
     * above the selected one. Only that: it then has a row of its own, and its colours are in
     * the settings.
     */
    private int layoutOffers(int left, int top, int right) {
        Dropdown<WornOffer> add = new Dropdown<>(
                this.wornOffers.stream().flatMap(source -> source.get().stream()).toList(),
                one -> one == null ? Component.translatable("accessory.mcskincreator.add")
                        : Component.translatable("accessory.mcskincreator.place", one.family(), one.name()),
                () -> null,
                one -> {
                    this.history.record();
                    one.add().run();
                    this.relayout.run();
                },
                one -> one.room().getAsBoolean());
        add.withTooltip(Component.translatable("accessory.mcskincreator.tooltip"));
        add.setBounds(left, top, right - left, Metrics.BUTTON_HEIGHT_COMPACT);
        add.inScreen(this.y + this.height);
        this.fixed.add(addChild(add));
        return Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD_TIGHT;
    }

    /** The first of the offers: the 3D accessories, place after place. */
    private List<WornOffer> accessoryOffers() {
        return Accessories.SLOTS.stream().flatMap(slot -> Accessories.in(slot).stream())
                .map(one -> new WornOffer(placeName(one.slot()), ColorWindow.accessoryName(one.id()),
                        () -> addAccessory(WornAccessory.of(one), this.project.selectedWorn()),
                        () -> !full()))
                .toList();
    }

    private static Component placeName(String slot) {
        return Component.translatable("accessory.mcskincreator.slot." + slot);
    }

    /** The first of the sources: the project's 3D accessories. */
    private List<WornRow> accessoryRows() {
        return this.project.accessories().stream().map(this::accessoryRow).toList();
    }

    private boolean full() {
        return this.project.accessories().size() >= WornAccessory.MAX;
    }

    private void addAccessory(WornAccessory worn, String above) {
        WornAccessory added = worn.among(this.project.accessories());
        this.project.putAccessory(added, above);
        placeWorn(added.key(), above);
    }

    private WornRow accessoryRow(WornAccessory worn) {
        Accessories.Accessory accessory = Accessories.byId(worn.id());
        Component place = placeName(accessory.slot());
        boolean covered = worn.visible() && !WornAccessory.shown(this.project.accessories()).contains(worn);
        return new WornRow(worn.key(), ColorWindow.accessoryName(worn.id()),
                covered ? Component.translatable("accessory.mcskincreator.covered", place) : place,
                worn.visible(),
                () -> AccessoryModels.picture(worn),
                () -> this.project.putAccessory(worn.withVisible(!worn.visible()), null),
                () -> this.project.removeAccessory(worn.key()),
                full() ? null : () -> addAccessory(worn, worn.key()),
                worn.colors(), key -> this.onAccessoryColor.accept(worn.key(), key),
                () -> this.project.putAccessory(worn.withColors(accessory.colors()), null));
    }

    /**
     * Puts a new row, which its source already gives, just above another, or on top of all when
     * that one is not in the compartment; and selects it.
     */
    public void placeWorn(String id, String above) {
        List<String> order = new ArrayList<>(wornRows().stream().map(WornRow::id).toList());
        order.remove(id);
        order.add(Math.max(0, order.indexOf(above)), id);
        orderWorn(order);
        this.project.selectWorn(id);
    }

    /** The accessories follow the screen; the order is written down only when that is not enough. */
    private void orderWorn(List<String> order) {
        this.project.setWornOrder(null);
        this.project.sortAccessories(order);
        if (!order.equals(plainRows().stream().map(WornRow::id).toList())) {
            this.project.setWornOrder(order);
        }
    }

    /** What is worn outside the skin, in the order that was chosen. */
    private List<WornRow> wornRows() {
        List<String> order = this.project.wornOrder();
        List<WornRow> rows = new ArrayList<>(plainRows());
        rows.sort(Comparator.comparingInt(row -> WornAccessory.rank(order, row.id())));
        return rows;
    }

    /** The same, as they come. */
    private List<WornRow> plainRows() {
        if (this.wornRevision != this.project.revision()) {
            this.wornRevision = this.project.revision();
            this.wornNow = this.wornSources.stream().flatMap(source -> source.get().stream()).toList();
        }
        return this.wornNow;
    }

    /** The selected row of the compartment as it is now, or null. */
    private WornRow selectedWorn() {
        String id = this.project.selectedWorn();
        return id == null ? null : wornRow(id, null);
    }

    private WornRow wornRow(String id, WornRow gone) {
        return plainRows().stream().filter(row -> row.id().equals(id)).findFirst().orElse(gone);
    }

    private boolean moveWorn(String id, int direction) {
        List<String> order = new ArrayList<>(wornRows().stream().map(WornRow::id).toList());
        int from = order.indexOf(id);
        int to = from - direction;
        if (from < 0 || to < 0 || to >= order.size()) {
            return false;
        }
        Collections.swap(order, from, to);
        orderWorn(order);
        return true;
    }

    private boolean moveLayer(Layer layer, int direction) {
        return this.project.move(layer, direction);
    }

    private static String modelLabelKey(SkinModel kind) {
        return kind == SkinModel.SLIM
                ? "model.mcskincreator.slim"
                : "model.mcskincreator.classic";
    }

    private LayerRow layerRow(Layer layer) {
        return addChild(new LayerRow(layer, new LayerRow.Subject() {
            @Override
            public Component name() {
                return layer.name();
            }

            /** Category, and the opacity when it is not full — nothing else fits, or needs to. */
            @Override
            public Component subtitle() {
                return layer.opacity() >= 100 ? layer.categoryName()
                        : Component.translatable("layer.mcskincreator.subtitle", layer.categoryName(), layer.opacity());
            }

            @Override
            public boolean visible() {
                return layer.visible();
            }

            @Override
            public boolean selected() {
                return LayersPanel.this.project.selected() == layer;
            }

            // The layer's own crop, the same one the library tile used. Asking for the
            // whole body here drew the middle fifteen rows of it — the torso — so every
            // hat, every pair of eyes and every hairstyle came out blank.
            @Override
            public void picture(Canvas canvas, int x, int y, int side) {
                LayerPicture picture = LayersPanel.this.pictures.apply(layer);
                if (picture != null) {
                    Thumbnail.draw(canvas, picture.sprites(), picture.index(), layer.thumbCrop(), x, y, side, side);
                }
            }

            @Override
            public void select() {
                LayersPanel.this.select(layer);
            }

            @Override
            public void toggleVisible() {
                LayersPanel.this.toggleVisible(layer);
            }

            @Override
            public void remove() {
                LayersPanel.this.remove(layer);
            }

            @Override
            public void grab() {
                LayersPanel.this.grab(layer);
            }

            @Override
            public void peek(boolean over) {
                LayersPanel.this.onPeek.accept(over ? layer : null);
            }

            @Override
            public Runnable duplicate() {
                return () -> LayersPanel.this.duplicate(layer);
            }
        }));
    }

    private LayerRow wornRow(WornRow worn) {
        return addChild(new LayerRow(worn.id(), new LayerRow.Subject() {
            /** As it is now: a colour being dragged changes it without laying the panel out again. */
            private WornRow now() {
                return LayersPanel.this.wornRow(worn.id(), worn);
            }

            @Override
            public Component name() {
                return now().name();
            }

            @Override
            public Component subtitle() {
                return now().subtitle();
            }

            @Override
            public boolean visible() {
                return now().visible();
            }

            @Override
            public boolean selected() {
                return worn.id().equals(LayersPanel.this.project.selectedWorn());
            }

            @Override
            public void picture(Canvas canvas, int x, int y, int side) {
                Identifier picture = now().picture().get();
                if (picture != null) {
                    canvas.blit(picture, x, y, side, side, 0, 0, side, side, side, side);
                }
            }

            @Override
            public void select() {
                LayersPanel.this.project.selectWorn(worn.id());
                LayersPanel.this.relayout.run();
            }

            @Override
            public void toggleVisible() {
                change(now().toggle());
            }

            @Override
            public void remove() {
                change(now().remove());
                if (selected()) {
                    LayersPanel.this.project.select(null);
                    LayersPanel.this.relayout.run();
                }
            }

            @Override
            public void grab() {
                LayersPanel.this.grab(worn.id());
            }

            @Override
            public Runnable duplicate() {
                Runnable duplicate = now().duplicate();
                return duplicate == null ? null : () -> change(duplicate);
            }
        }));
    }

    /** One undoable change to what is worn. Its rows are remade: they hold what they show. */
    private void change(Runnable change) {
        this.history.record();
        change.run();
        this.relayout.run();
    }

    /**
     * How tall the settings band wants to be: its heading, four sliders, the colour
     * swatches when the element has any, and a button.
     */
    private int settingsHeight(Canvas canvas) {
        WornRow worn = selectedWorn();
        if (worn != null) {
            return 1 + Metrics.PAD_TIGHT + canvas.smallLineHeight() + Metrics.PAD_TIGHT
                    + swatchesHeight(worn.colors().size()) + Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD_TIGHT;
        }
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
                + swatchesHeight(colorKeys(this.project.selected()).size())
                + Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD_TIGHT;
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
        WornRow worn = selectedWorn();
        if (worn != null) {
            int top = this.settingsTop + 1 + Metrics.PAD_TIGHT + canvas.smallLineHeight() + Metrics.PAD_TIGHT;
            top += layoutSwatches(List.copyOf(worn.colors().keySet()), left, top,
                    key -> wornRow(worn.id(), worn).colors().get(key), worn.onColor());
            layoutReset(canvas, left, top, right - left, () -> change(worn.reset()));
            return;
        }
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
        cursorY += layoutSwatches(colorKeys(layer), left, cursorY,
                // Only an element has keys, so there is one here.
                key -> ((ElementLayer) layer).color(key),
                key -> this.onColorRequested.accept((ElementLayer) layer, key));
        layoutReset(canvas, left, cursorY, width, () -> {
            this.history.record();
            layer.resetAdjustments();
            this.project.touch();
        });
    }

    /** @return the room they took */
    private int layoutSwatches(List<String> keys, int left, int top, ToIntFunction<String> color,
                               Consumer<String> onPressed) {
        int perRow = swatchesPerRow();
        int step = Metrics.BUTTON_HEIGHT_COMPACT + Metrics.SEGMENT_GAP;
        for (int index = 0; index < keys.size(); index++) {
            String key = keys.get(index);
            ColorSwatch swatch = new ColorSwatch(ColorWindow.keyName(key), () -> color.applyAsInt(key),
                    () -> onPressed.accept(key));
            swatch.setBounds(left + (index % perRow) * step, top + (index / perRow) * step,
                    Metrics.BUTTON_HEIGHT_COMPACT, Metrics.BUTTON_HEIGHT_COMPACT);
            this.settings.add(addChild(swatch));
            this.fixed.add(swatch);
        }
        return swatchesHeight(keys.size());
    }

    private void layoutReset(Canvas canvas, int left, int top, int width, Runnable onPressed) {
        PixelButton reset = new PixelButton(Component.translatable("gui.mcskincreator.reset_colors"),
                PixelButton.Style.NORMAL, onPressed);
        reset.withTooltip(Component.translatable("gui.mcskincreator.reset_colors.tooltip"));
        reset.fitWithin(canvas, width);
        reset.setBounds(left, top, width, Metrics.BUTTON_HEIGHT_COMPACT);
        this.settings.add(addChild(reset));
        this.fixed.add(reset);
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

    private void grab(Object item) {
        this.dragged = item;
        // One snapshot for the whole drag, taken before the first swap.
        this.history.beginGesture(item);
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
        if (!this.worn.isEmpty()) {
            canvas.textSmall(heading("accessory.mcskincreator.title"), left, this.wornTitleY, Palette.INK_MUTED);
            this.worn.draw(paint, left, right);
            canvas.textSmall(heading("panel.mcskincreator.layers"), left, this.stackTitleY, Palette.INK_MUTED);
        }
        if (this.stack.isEmpty()) {
            // One sentence, not two. With no layers there is nothing to select either,
            // so "choose a layer to adjust it" says the same thing a second time — and
            // said it in the same place, one on top of the other.
            drawEmptyState(canvas, Component.translatable("empty.mcskincreator.layers"),
                    left, railRight, this.stack.top(), this.stack.height());
        } else {
            this.stack.draw(paint, left, right);
        }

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
        WornRow worn = selectedWorn();
        if (layer == null && worn == null) {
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
                        canvas, (worn == null ? layer.name() : worn.name()).getString(), nameRoom)),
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

    private static Component heading(String key) {
        return Component.literal(Component.translatable(key).getString().toUpperCase(Locale.ROOT));
    }

    /** Moves the rows to where the offsets now put them. */
    private void place() {
        this.worn.place(this.x, this.width, this.dragged);
        this.stack.place(this.x, this.width, this.dragged);
    }

    /** Everything clickable, rows scrolled out of the band excluded. */
    public List<Element> hitTargets() {
        List<Element> targets = new ArrayList<>(this.fixed);
        if (folded()) {
            return targets;
        }
        place();
        targets.addAll(this.worn.shown());
        targets.addAll(this.stack.shown());
        return targets;
    }

    @Override
    public boolean scroll(double mouseX, double mouseY, double amount) {
        for (RowList list : List.of(this.worn, this.stack)) {
            if (inBody(mouseX, mouseY, list.top(), list.height())) {
                return list.wheel(mouseY, amount);
            }
        }
        return false;
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        if (folded() || button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        return this.worn.barDown(mouseX, mouseY, contentRight())
                || this.stack.barDown(mouseX, mouseY, contentRight());
    }

    /**
     * Dragging a row swaps it with its neighbour one step at a time, so the stack is
     * always in a state the composer could render — there is no in-between order.
     */
    @Override
    public void mouseDrag(double mouseX, double mouseY, double dragX, double dragY, int button) {
        this.worn.barDrag(mouseY);
        this.stack.barDrag(mouseY);
        if (this.dragged != null
                && (this.dragged instanceof Layer ? this.stack : this.worn).drag(this.dragged, mouseY)) {
            this.relayout.run();
        }
    }

    @Override
    public void mouseUp(double mouseX, double mouseY, int button) {
        this.worn.barUp();
        this.stack.barUp();
        if (this.dragged != null) {
            this.dragged = null;
            this.history.endGesture();
        }
    }
}
