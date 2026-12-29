/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.studio.StudioWardrobe.Entry;
import fr.clixmods.mcsc.mod.studio.StudioWardrobe.Shelf;
import fr.clixmods.mcsc.mod.studio.StudioWardrobe.Stock;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Flow;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.Prose;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.PortraitTile;
import fr.clixmods.mcsc.mod.ui.widget.StyleChooser;
import fr.clixmods.mcsc.mod.ui.widget.TextInput;
import net.minecraft.network.chat.Component;

/**
 * Choosing the skin a character of the studio wears: one of the player's, one of the
 * catalogue's models, or another player's by their name.
 *
 * <p>Choosing is the whole of it. A press on a skin closes the window with that skin, and so
 * does finding a player.
 */
public final class StudioSkinWindow extends ModalWindow {
    /** As in the models window: a character is a full-length portrait. */
    private static final int TILE_PICTURE = Metrics.ui(90);
    private static final int MAX_QUERY_CHARS = 300;

    /** The tabs across the top of the window. */
    private enum Tab {
        MINE("mine"), MODELS("models"), PLAYER("player");

        private final String key;

        Tab(String key) {
            this.key = key;
        }
    }

    /**
     * What looking for a player has come to.
     *
     * @param refusal why there is no skin to show, or null
     */
    public record Search(boolean running, Component refusal) {
        public static final Search NONE = new Search(false, null);
    }

    private final Function<Shelf, Stock> stock;
    private final Consumer<Entry> onChoose;
    private final Supplier<Search> search;
    private final Consumer<String> onFind;
    private final Runnable relayout;
    private final TextInput query;

    private Tab tab = Tab.MINE;
    private SkinStyle style = SkinStyle.CLASSIC;

    /**
     * @param stock  what a shelf holds, which starts filling when it is first asked for
     * @param onFind looks a player up; the skin goes where a chosen one goes
     */
    public StudioSkinWindow(Function<Shelf, Stock> stock, Consumer<Entry> onChoose,
                            Supplier<Search> search, Consumer<String> onFind, Runnable relayout) {
        super("window.mcskincreator.studio_skin", null);
        this.stock = stock;
        this.onChoose = onChoose;
        this.search = search;
        this.onFind = onFind;
        this.relayout = relayout;
        this.query = new TextInput(Component.translatable("import.mcskincreator.player_placeholder"),
                MAX_QUERY_CHARS, typed -> { }).onEnter(this::find);
    }

    private void find() {
        if (!this.query.value().isBlank() && !this.search.get().running()) {
            this.onFind.accept(this.query.value());
        }
    }

    // ------------------------------------------------------------------ the tabs

    private void show(Tab chosen) {
        this.tab = chosen;
        reset();
        if (chosen == Tab.PLAYER) {
            this.query.takeFocus();
        } else {
            this.query.blur();
        }
        this.relayout.run();
    }

    /** The styles there are models of, and so a choice between. */
    private List<SkinStyle> styles() {
        return this.tab != Tab.MODELS ? List.of()
                : this.stock.apply(Shelf.MODELS).entries().stream().map(Entry::style).distinct().sorted().toList();
    }

    private List<PixelButton> tabs(Canvas canvas) {
        List<PixelButton> tabs = new ArrayList<>();
        for (Tab each : Tab.values()) {
            tabs.add(new PixelButton(Component.translatable("studio.mcskincreator.skins." + each.key),
                    PixelButton.Style.TAB, () -> show(each)).setActive(each == this.tab).fit(canvas));
        }
        return tabs;
    }

    @Override
    protected int bandHeight(Canvas canvas, int width) {
        int lines = Flow.lines(tabs(canvas), width).size() + (styles().size() > 1 ? 1 : 0);
        return Flow.height(lines, Metrics.TAB_HEIGHT) + Metrics.PAD;
    }

    @Override
    protected void layoutBand(Canvas canvas, int left, int top, int width) {
        int cursorY = top;
        for (List<PixelButton> line : Flow.lines(tabs(canvas), width)) {
            Flow.place(line, Flow.From.LEFT, left, left + width, cursorY, Metrics.TAB_HEIGHT);
            line.forEach(this::addChild);
            cursorY += Metrics.TAB_HEIGHT + Metrics.SEGMENT_GAP;
        }
        List<SkinStyle> styles = styles();
        if (styles.size() > 1) {
            Dropdown<SkinStyle> chooser = StyleChooser.of(styles, () -> this.style, picked -> {
                this.style = picked;
                reset();
                this.relayout.run();
            }, screenHeight());
            chooser.setBounds(left, cursorY, width, Metrics.TAB_HEIGHT);
            addChild(chooser);
        }
    }

    // ------------------------------------------------------------------ the body

    private List<Entry> entries() {
        if (this.tab == Tab.PLAYER) {
            return List.of();
        }
        List<Entry> entries = this.stock.apply(this.tab == Tab.MINE ? Shelf.MINE : Shelf.MODELS).entries();
        return this.tab == Tab.MINE ? entries
                : entries.stream().filter(entry -> entry.style() == this.style).toList();
    }

    /** What the tab has to say besides its skins, or null when they speak for themselves. */
    private Component notice() {
        if (this.tab == Tab.PLAYER) {
            Search state = this.search.get();
            return state.running() ? Component.translatable("import.mcskincreator.searching")
                    : state.refusal() != null ? state.refusal()
                    : Component.translatable("import.mcskincreator.player_body");
        }
        Stock shown = this.stock.apply(this.tab == Tab.MINE ? Shelf.MINE : Shelf.MODELS);
        if (shown.loading()) {
            return Component.translatable("studio.mcskincreator.skins.loading");
        }
        if (shown.missing()) {
            return Component.translatable("studio.mcskincreator.skins.missing");
        }
        return shown.entries().isEmpty() ? Component.translatable("studio.mcskincreator.skins.none") : null;
    }

    private int noticeHeight(Canvas canvas, int width) {
        Component notice = notice();
        return notice == null ? 0
                : Prose.wrap(canvas, notice, width).size() * (canvas.lineHeight() + 1) + Metrics.PAD;
    }

    private static int columns(int width) {
        return Math.max(2, (width + Metrics.PAD_TIGHT) / (TILE_PICTURE + Metrics.PAD_TIGHT));
    }

    private static int tileWidth(int width) {
        int columns = columns(width);
        return (width - Metrics.PAD_TIGHT * (columns - 1)) / columns;
    }

    @Override
    protected int contentHeight(Canvas canvas) {
        int width = bodyWidth();
        if (this.tab == Tab.PLAYER) {
            return noticeHeight(canvas, width) + Metrics.BUTTON_HEIGHT;
        }
        int rows = (entries().size() + columns(width) - 1) / columns(width);
        return noticeHeight(canvas, width)
                + rows * (PortraitTile.height(canvas, tileWidth(width)) + Metrics.PAD_TIGHT);
    }

    @Override
    protected void layoutBody(Canvas canvas, int left, int top, int width) {
        int cursorY = top + noticeHeight(canvas, width);
        if (this.tab == Tab.PLAYER) {
            PixelButton find = new PixelButton(Component.translatable("studio.mcskincreator.skins.find"),
                    PixelButton.Style.PRIMARY, this::find).fit(canvas);
            find.setEnabled(!this.search.get().running());
            this.query.setBounds(left, cursorY, width - find.width() - Metrics.SEGMENT_GAP, Metrics.BUTTON_HEIGHT);
            find.setBounds(left + width - find.width(), cursorY, find.width(), Metrics.BUTTON_HEIGHT);
            addBodyChild(this.query);
            addBodyChild(find);
            return;
        }
        Shelf shelf = this.tab == Tab.MINE ? Shelf.MINE : Shelf.MODELS;
        List<Entry> entries = entries();
        int columns = columns(width);
        int tileWidth = tileWidth(width);
        int tileHeight = PortraitTile.height(canvas, tileWidth);
        for (int index = 0; index < entries.size(); index++) {
            Entry entry = entries.get(index);
            PortraitTile tile = new PortraitTile(Component.literal(entry.name()),
                    () -> this.stock.apply(shelf).pictures(), entry.index(), () -> this.onChoose.accept(entry));
            tile.setBounds(left + index % columns * (tileWidth + Metrics.PAD_TIGHT),
                    cursorY + index / columns * (tileHeight + Metrics.PAD_TIGHT), tileWidth, tileHeight);
            addBodyChild(tile);
        }
    }

    @Override
    protected void drawBody(Paint paint, int left, int top, int width) {
        Component notice = notice();
        if (notice == null) {
            return;
        }
        boolean refused = this.tab == Tab.PLAYER && !this.search.get().running() && this.search.get().refusal() != null;
        int rowY = top;
        for (String row : Prose.wrap(paint.canvas(), notice, width)) {
            paint.canvas().text(Component.literal(row), left, rowY, refused ? Palette.INK_FAILURE : Palette.INK_MUTED);
            rowY += paint.canvas().lineHeight() + 1;
        }
    }

    @Override
    public Element initialFocus() {
        return this.tab == Tab.PLAYER ? this.query : null;
    }
}
