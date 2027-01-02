/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.catalog.CatalogModel;
import fr.clixmods.mcsc.mod.catalog.CatalogText;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.skin.CategorySprites;
import fr.clixmods.mcsc.mod.skin.LayerPicture;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.Prose;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.StyleChooser;
import net.minecraft.network.chat.Component;

/**
 * The starter models the catalogue offers: whole characters, each opening as a new
 * skin.
 *
 * <p>A window rather than a shelf in the library, because that is what choosing one
 * does — it leaves the skin being edited for another one, which is not a thing to put a
 * click away from the elements. Outfits are the opposite: they stack like any element,
 * so they live in the library, in a region of their own.
 *
 * <p>Pointing at one shows it on the figure, see {@link SideWindow}.
 *
 * <p>A catalogue carrying no model never opens this window at all — the top bar drops
 * the button.
 */
public class ModelsWindow extends SideWindow<CatalogModel> {
    /**
     * The narrowest a tile may be. A ready-made stack is a whole character rather than
     * a hat, so it is shown as a full-length portrait and wants more room than a
     * library thumbnail: packing more, smaller tiles into the row would save scrolling
     * and cost the very thing the window is for. Seven to a row left a name five
     * letters wide, so a knight came out as "ht in bro"; five leave it a word or two.
     */
    static final SkinGrid GRID = new SkinGrid(Metrics.ui(100));

    private final Supplier<List<CatalogModel>> models;
    private final Function<CatalogText, Component> naming;
    private final Supplier<CategorySprites> sprites;
    private final Consumer<CatalogModel> onChoose;
    private final List<SkinStyle> styles;
    private final Supplier<SkinStyle> style;
    private final Consumer<SkinStyle> onStyle;

    /**
     * @param models  the models of the chosen style
     * @param onPoint told the model pointed at, null for none
     * @param styles  the styles there is a choice between; one alone shows no choice
     * @param style   the chosen one, which the library shares
     * @param onStyle chooses another, and lays the screen out again
     */
    public ModelsWindow(Supplier<List<CatalogModel>> models, Function<CatalogText, Component> naming,
                        Supplier<CategorySprites> sprites, Consumer<CatalogModel> onChoose,
                        Consumer<CatalogModel> onPoint, List<SkinStyle> styles, Supplier<SkinStyle> style,
                        Consumer<SkinStyle> onStyle, ModalWindow returnsTo) {
        super("window.mcskincreator.models", returnsTo, onPoint);
        this.styles = styles;
        this.style = style;
        this.onStyle = onStyle;
        this.models = models;
        this.naming = naming;
        this.sprites = sprites;
        this.onChoose = onChoose;
    }

    /** The line above the grid, saying the one thing that is expensive to learn by trying. */
    private int noticeHeight(Canvas canvas, int width) {
        return Prose.wrap(canvas, notice(), width).size() * (canvas.lineHeight() + 1)
                + Metrics.PAD;
    }

    private static Component notice() {
        return Component.translatable("window.mcskincreator.models.notice");
    }

    @Override
    protected int bandHeight(Canvas canvas, int width) {
        return this.styles.size() < 2 ? 0
                : Metrics.TAB_HEIGHT + Metrics.PAD;
    }

    @Override
    protected void layoutBand(Canvas canvas, int left, int top, int width) {
        if (this.styles.size() < 2) {
            return;
        }
        Dropdown<SkinStyle> chooser = StyleChooser.of(this.styles, this.style, picked -> {
            reset();   // another style is another list, read from its top
            this.onStyle.accept(picked);
        }, bodyTop() + bodyHeight());
        chooser.setBounds(left, top, width, Metrics.TAB_HEIGHT);
        addChild(chooser);
    }

    @Override
    protected int contentHeight(Canvas canvas) {
        int width = bodyWidth();
        return noticeHeight(canvas, width) + GRID.height(canvas, width, this.models.get().size());
    }

    @Override
    protected void layoutBody(Canvas canvas, int left, int top, int width) {
        int gridTop = top + noticeHeight(canvas, width);
        List<CatalogModel> entries = this.models.get();
        for (int index = 0; index < entries.size(); index++) {
            CatalogModel model = entries.get(index);
            SkinGrid.Tile tile = tile(model, index, this.naming, this.sprites, this.onChoose);
            GRID.place(canvas, tile, index, left, gridTop, width);
            addEntry(tile, model);
        }
    }

    /** The tile of a model, whose picture is the {@code index}th of {@code sprites}. */
    static SkinGrid.Tile tile(CatalogModel model, int index, Function<CatalogText, Component> naming,
                              Supplier<CategorySprites> sprites, Consumer<CatalogModel> onChoose) {
        Component name = naming.apply(model.name());
        // The name alone for a tooltip: it is cut on the tile, and more would hang over the
        // figure the model is shown on.
        return new SkinGrid.Tile(name, List.of(name),
                // Nothing while its categories are still downloading: a model drawn
                // half-dressed looks like a model that comes half-dressed.
                () -> sprites.get() == null ? null : new LayerPicture(sprites.get(), index),
                () -> onChoose.accept(model));
    }

    @Override
    protected void drawBody(Paint paint, int left, int top, int width) {
        // The tiles are children, so the window draws them with everything else. The
        // notice is set the way every other window sets prose, a pixel between rows.
        Canvas canvas = paint.canvas();
        int rowY = top;
        for (String row : Prose.wrap(canvas, notice(), width)) {
            canvas.text(Component.literal(row), left, rowY, Palette.INK_MUTED);
            rowY += canvas.lineHeight() + 1;
        }
    }
}
