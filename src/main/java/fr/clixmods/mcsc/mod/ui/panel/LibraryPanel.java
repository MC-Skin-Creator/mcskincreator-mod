/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.panel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.CatalogModel;
import fr.clixmods.mcsc.mod.catalog.CatalogText;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.catalog.ThumbCrop;
import fr.clixmods.mcsc.mod.remote.SearchResults;
import fr.clixmods.mcsc.mod.skin.CategorySprites;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.ScrollPane;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.ItemTile;
import fr.clixmods.mcsc.mod.ui.widget.PanelRail;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.StyleChooser;
import fr.clixmods.mcsc.mod.ui.widget.TextInput;
import fr.clixmods.mcsc.mod.ui.widget.Thumbnail;
import net.minecraft.network.chat.Component;

/**
 * The left column: the search field, every category in a list, and beside it the elements
 * of the one that is open.
 *
 * <p>The style comes first because everything under it depends on it: the counts, the
 * outfits and the search are all of the chosen style.
 *
 * <p>The categories are all on screen at once and each is one press away. They were two
 * menus, a part of the body and then a category within it, and finding the trousers from
 * the hair meant opening both. The list stands beside the grid rather than over it, so it
 * takes width, which this column has, and not height, which the grid needs.
 *
 * <p>Only the elements scroll with the grid, and it shows one category at a time — the
 * earlier version of the site stacked every open category inside the scroll, and going
 * from hair to hats meant travelling past forty thumbnails.
 *
 * <p>Search is the one case where several batches show at once, because it crosses
 * categories: one searches for a beanie, not for a beanie among the hats. While a search
 * is showing, no line of the list is lit — it would otherwise be announcing a category the
 * panel is not displaying — and picking any clears the search, because a line always
 * opens its own category whatever came before.
 *
 * <p>The matching itself is the server's, which is the only way a name the player's
 * language does not show can be matched: the catalogue carries three, and only one of
 * them is on screen. Until the answer arrives — and if it never does — the panel
 * filters the labels it holds, so the field always does something.
 *
 * <p>A Minecraft screen has no layout: there is no flexbox and no grid, so
 * {@link #layout} works every position out in pixels and the scrolling is counted by
 * hand. The arithmetic is gathered there rather than spread through the drawing,
 * because the panel has to hold together at every window size and every scale, and that
 * is easier to see when the sizes are in one place.
 */
public class LibraryPanel extends Panel {
    private final Runnable relayout;
    private final Function<CatalogText, Component> naming;
    private final Supplier<SkinStyle> style;
    private final Consumer<SkinStyle> onStyle;
    private final Function<String, CategorySprites> sprites;
    private final Supplier<Boolean> slim;
    private final Predicate<CatalogItem> used;
    private final Consumer<ItemTile> onPick;
    private final Consumer<CatalogModel> onOutfit;
    private final Consumer<ItemTile> onInfo;
    private final Consumer<ItemTile> onHover;
    /** The tile last reported to {@link #onHover}, null for none. */
    private ItemTile pointed;
    /** Whether the panel has just come back under a pointer that has not moved since. */
    private boolean returning;
    /** Where that pointer rests, null until the first frame says. */
    private int[] resting;
    private final Consumer<String> onFooterLink;
    private final Runnable onCategoriesChanged;

    private final ScrollPane scroll = new ScrollPane();
    private Dropdown<SkinStyle> styleChooser;
    private final CategoryList categoryList = new CategoryList();
    /** What stands in for the list where the column is too narrow to hold it, or null. */
    private Dropdown<CategoryList.Entry> categoryMenu;
    private final List<PlacedTile> tiles = new ArrayList<>();
    private final List<GroupHeader> headers = new ArrayList<>();
    private final List<PixelButton> footerLinks = new ArrayList<>();

    /** Every style of the library, which is what a worn element is looked up in. */
    private Catalog whole = Catalog.EMPTY;
    /** What the chosen style shows of it, which is all the panel browses. */
    private Catalog catalog = Catalog.EMPTY;
    private TextInput search;
    private PixelButton foldButton;
    /** The folded column's name and unfold target, or null while the panel is open. */
    private PanelRail rail;
    /** The query the results below answer, which is not always the one being typed. */
    private String answeredQuery = "";
    private List<SearchResults.Hit> hits = List.of();

    private String region;
    private CatalogCategory category;
    /** The left edge of the grid, which is past the list when there is one. */
    private int bodyLeft;
    private int bodyTop;
    private int bodyHeight;
    /** What to say while the body has nothing in it, which is not always the same thing. */
    private Supplier<Component> emptyMessage = Component::empty;

    /** A batch title inside the body: the icon, the name, and how many there are. */
    private record GroupHeader(CatalogCategory category, Component label, int count, int y) {
    }

    /**
     * A tile and where it sits in the body, measured from the top of the content
     * rather than the top of the screen.
     */
    private record PlacedTile(ItemTile tile, int contentY) {
    }

    /**
     * @param style   the chosen style, which the models window shares
     * @param onStyle chooses another; {@link #showStyle} is then the caller's to call
     */
    public LibraryPanel(Runnable relayout, Function<CatalogText, Component> naming,
                        Supplier<SkinStyle> style, Consumer<SkinStyle> onStyle,
                        Function<String, CategorySprites> sprites, Supplier<Boolean> slim,
                        Predicate<CatalogItem> used, Consumer<ItemTile> onPick,
                        Consumer<CatalogModel> onOutfit, Consumer<ItemTile> onInfo,
                        Consumer<ItemTile> onHover, Consumer<String> onFooterLink,
                        Runnable onCategoriesChanged) {
        super("panel.mcskincreator.library", true);
        this.relayout = relayout;
        this.naming = naming;
        this.style = style;
        this.onStyle = onStyle;
        this.sprites = sprites;
        this.slim = slim;
        this.used = used;
        this.onPick = onPick;
        this.onOutfit = onOutfit;
        this.onInfo = onInfo;
        this.onHover = onHover;
        this.onFooterLink = onFooterLink;
        this.onCategoriesChanged = onCategoriesChanged;
    }

    /**
     * The region the outfits browse in.
     *
     * <p>The site gives them a shelf of their own between the body and the head, and
     * they are picked exactly the way an element is — so they are one more region here
     * too, rather than a button somewhere else. The catalogue does not carry the region
     * itself: outfits are a list beside the categories, not a category, so the line is
     * added to the ones it does carry.
     */
    public static final String OUTFIT_REGION = "outfit";

    /**
     * The key the outfits' sheet of thumbnails is kept under, beside the categories'.
     *
     * <p>Not {@code "outfit"}: that is a region, and a catalogue is free to name a real
     * category anything: two sheets under one key would draw each other's pixels.
     */
    public static final String OUTFIT_SHEET = "ready-made-outfits";

    /**
     * The shelf the outfit tiles stand on.
     *
     * <p>A category in shape only, and it never leaves this panel: it lets an outfit be
     * drawn and picked by the same tile as everything else in the library instead of a
     * second widget that would have to be kept looking the same. What a pick means is
     * decided here, and the project only ever sees a real {@link CatalogModel}.
     */
    private CatalogCategory outfitShelf() {
        List<CatalogItem> items = new ArrayList<>(this.catalog.outfits().size());
        List<CatalogModel> outfits = this.catalog.outfits();
        for (int index = 0; index < outfits.size(); index++) {
            // The rank is the outfit's place in the sheet built from the same list.
            // No credit: the catalogue credits the elements an outfit is made of, one
            // work each, and has nothing to say about the set.
            items.add(new CatalogItem(outfits.get(index).id(), outfits.get(index).name(),
                    index, CatalogItem.NONE, ThumbCrop.ALL, ""));
        }
        return new CatalogCategory(OUTFIT_SHEET, OUTFIT_REGION,
                new CatalogText("", "", ""), false, ThumbCrop.ALL, "", items);
    }

    /** Whether the outfits' shelf is the one on screen, so its sheet is worth drawing. */
    public boolean showingOutfits() {
        return OUTFIT_REGION.equals(this.region) && !searching();
    }

    /** The regions to offer: the catalogue's, with the outfits' shelf after the body. */
    private List<String> regions() {
        return regionsWith(this.catalog.regions(), !this.catalog.outfits().isEmpty());
    }

    /**
     * Where the outfits' line goes: straight after {@code base}, which is the site's
     * order, and first when the catalogue has no body region to put it after.
     *
     * <p>A catalogue with no outfit gets no line at all, by the rule the rest of the
     * interface follows: a control whose target is empty is absent, not dead.
     */
    static List<String> regionsWith(List<String> catalogRegions, boolean hasOutfits) {
        List<String> regions = new ArrayList<>(catalogRegions);
        if (!hasOutfits) {
            return List.copyOf(regions);
        }
        int at = regions.indexOf("base");
        regions.add(at < 0 ? 0 : at + 1, OUTFIT_REGION);
        return List.copyOf(regions);
    }

    public boolean hasCatalog() {
        return !this.catalog.isEmpty();
    }

    /** Hands the panel the catalogue. Done once: doing it again resets the browsing. */
    public void setCatalog(Catalog catalog) {
        this.whole = catalog;
        this.catalog = catalog.in(this.style.get());
        this.region = regions().isEmpty() ? null : regions().get(0);
        this.category = firstCategory(this.region);
        this.scroll.reset();
        this.relayout.run();
        this.onCategoriesChanged.run();
    }

    /**
     * Shows the style that has just been chosen, staying where the player was browsing:
     * the same region and the same category, at their top.
     */
    public void showStyle() {
        this.catalog = this.whole.in(this.style.get());
        if (!regions().contains(this.region)) {
            this.region = regions().isEmpty() ? null : regions().get(0);
        }
        if (this.category != null) {
            // The shelf and the categories hold the elements of the style they were made
            // for, so the one on screen is replaced by its namesake.
            this.category = this.catalog.category(this.category.id())
                    .orElseGet(() -> firstCategory(this.region));
        }
        // Another style's matches: the panel filters on its own until the new ones come.
        setSearchResults("", List.of());
        this.scroll.reset();
        this.relayout.run();
        this.onCategoriesChanged.run();
    }

    /** What the chosen style shows of the library: the list the sheets are drawn from. */
    public Catalog browsed() {
        return this.catalog;
    }

    /** What to say when there is nothing to show — loading, empty, or a failure. */
    public void setEmptyMessage(Supplier<Component> message) {
        this.emptyMessage = message;
    }

    /**
     * The categories on screen, which are the ones whose pixels are worth fetching.
     *
     * <p>The outfits' shelf is the one that reaches outside itself: an outfit is made
     * of elements from all over the library, and none of them can be drawn without its
     * category. The body it is stood on adds the skin category to that.
     */
    public List<CatalogCategory> visibleCategories() {
        if (this.region == null) {
            return List.of();
        }
        if (!OUTFIT_REGION.equals(this.region)) {
            return this.catalog.categoriesIn(this.region);
        }
        LinkedHashSet<CatalogCategory> needed = new LinkedHashSet<>();
        for (CatalogCategory category : this.catalog.categories()) {
            if (category.single()) {
                needed.add(category);   // the body under the clothes
                break;
            }
        }
        for (CatalogModel outfit : this.catalog.outfits()) {
            needed.addAll(this.catalog.categoriesOf(outfit));
        }
        return List.copyOf(needed);
    }

    /** @param onQuery told what is being searched for, so the server can be asked */
    public void createSearch(Consumer<String> onQuery) {
        this.search = new TextInput(Component.translatable("gui.mcskincreator.search"),
                Metrics.MAX_NAME_CHARS, value -> {
                    this.scroll.reset();
                    onQuery.accept(value);
                    this.relayout.run();
                });
    }

    /**
     * Hands the panel what the server matched.
     *
     * <p>Kept with the query it answers: a result set is shown only while it is the
     * answer to what is in the field, so a slow reply cannot leave the panel showing
     * the matches of a word that has since been rewritten.
     */
    public void setSearchResults(String query, List<SearchResults.Hit> hits) {
        this.answeredQuery = query;
        this.hits = List.copyOf(hits);
    }

    private CatalogCategory firstCategory(String region) {
        if (OUTFIT_REGION.equals(region)) {
            return outfitShelf();
        }
        List<CatalogCategory> list = region == null ? List.of() : this.catalog.categoriesIn(region);
        return list.isEmpty() ? null : list.get(0);
    }

    private boolean searching() {
        return this.search != null && !this.search.isEmpty();
    }

    /**
     * The name of a region.
     *
     * <p>Regions are identifiers the catalogue chose, so the mod translates the ones it
     * knows and shows the identifier itself for one it has never heard of — a new
     * region appearing on the site reads as its own name rather than as a blank line.
     */
    static Component regionLabel(String region) {
        String key = "library.mcskincreator.region." + (region.isEmpty() ? "all" : region);
        Component translated = Component.translatable(key);
        return translated.getString().equals(key) ? Component.literal(region) : translated;
    }

    @Override
    public void layout(Canvas canvas) {
        clearChildren();
        this.styleChooser = null;
        this.categoryList.clear();
        this.categoryMenu = null;
        this.tiles.clear();
        this.headers.clear();
        this.footerLinks.clear();

        int header = headerHeight(canvas);
        this.foldButton = new PixelButton(foldLabel(), PixelButton.Style.NORMAL, () -> {
            toggleFolded();
            this.relayout.run();
        });
        this.foldButton.withGlyph(foldGlyph());
        this.foldButton.withTooltip(Component.translatable(foldTooltipKey()));
        this.foldButton.setBounds(0, 0, Metrics.HEADER_BUTTON, Metrics.HEADER_BUTTON);
        this.foldButton.fit(canvas);

        this.rail = null;
        if (folded()) {
            // Folded, the header carries the unfold button and nothing else, and the
            // column under it carries the panel's name.
            this.foldButton.setBounds(this.x + (this.width - this.foldButton.width()) / 2,
                    headerButtonY(), this.foldButton.width(), Metrics.HEADER_BUTTON);
            addChild(this.foldButton);
            PanelRail built = rail(() -> {
                toggleFolded();
                this.relayout.run();
            });
            if (built.height() > 0) {
                this.rail = addChild(built);
            }
            return;
        }

        this.foldButton.setBounds(
                contentRight() - this.foldButton.width(),
                this.y + (header - Metrics.HEADER_BUTTON) / 2,
                this.foldButton.width(), Metrics.HEADER_BUTTON);
        addChild(this.foldButton);

        int left = contentLeft();
        int right = contentRight();
        int cursorY = this.y + header + Metrics.PAD_TIGHT;

        cursorY = layoutStyles(left, right, cursorY);
        this.search.setBounds(left, cursorY, right - left, Metrics.BUTTON_HEIGHT_COMPACT);
        addChild(this.search);
        cursorY += Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD_TIGHT;

        int footerHeight = canvas.lineHeight() + Metrics.PAD_TIGHT * 2;
        int footerTop = this.y + this.height - Metrics.PANEL_INSET - footerHeight;

        List<CategoryList.Entry> entries = entries();
        this.bodyLeft = left;
        if (entries.size() > 1) {
            if (right - left >= Metrics.MIN_WIDTH_WITH_LIST) {
                int width = Math.min(CategoryList.widthFor(canvas, entries),
                        (int) ((right - left) * Metrics.CATEGORY_LIST_SHARE));
                this.categoryList.layout(canvas, entries, openCategory(), left, cursorY, width,
                        Math.max(0, footerTop - cursorY - Metrics.PAD_TIGHT));
                this.bodyLeft = left + width + Metrics.PAD_TIGHT;
            } else {
                cursorY = layoutMenu(entries, left, right, cursorY);
            }
        }

        this.bodyTop = cursorY;
        this.bodyHeight = Math.max(0, footerTop - cursorY - Metrics.PAD_TIGHT);

        layoutBody(canvas, this.bodyLeft, right);
        layoutFooter(canvas, left, right, footerTop);
    }

    /** The style, over everything it decides. */
    private int layoutStyles(int left, int right, int top) {
        List<SkinStyle> styles = this.whole.styles();
        if (styles.size() < 2) {
            return top;
        }
        this.styleChooser = StyleChooser.of(styles, this.style, this.onStyle, this.y + this.height);
        this.styleChooser.setBounds(left, top, right - left, Metrics.TAB_HEIGHT);
        addChild(this.styleChooser);
        return top + Metrics.TAB_HEIGHT + Metrics.PAD_TIGHT;
    }

    /**
     * One entry for every category there is, in the catalogue's order, with the outfits'
     * shelf among them. A category with nothing in it is left out, by the rule the rest of
     * the interface follows: a control whose target is empty is absent, not dead.
     */
    private List<CategoryList.Entry> entries() {
        List<CategoryList.Entry> entries = new ArrayList<>();
        for (String candidate : regions()) {
            if (OUTFIT_REGION.equals(candidate)) {
                entries.add(entry(outfitShelf(), regionLabel(candidate), regionLabel(candidate)));
                continue;
            }
            for (CatalogCategory shelf : this.catalog.categoriesIn(candidate)) {
                if (!shelf.items().isEmpty()) {
                    entries.add(entry(shelf, this.naming.apply(shelf.name()), regionLabel(candidate)));
                }
            }
        }
        return entries;
    }

    private CategoryList.Entry entry(CatalogCategory shelf, Component name, Component region) {
        return new CategoryList.Entry(shelf.region(), shelf, name,
                List.of(name, Component.translatable("library.mcskincreator.category.tooltip",
                        region, shelf.items().size())),
                () -> pickCategory(shelf));
    }

    /** The identifier of the category the grid is showing, or null while it shows a search. */
    private String openCategory() {
        return searching() || this.category == null ? null : this.category.id();
    }

    /** The same list as one menu, for a column too narrow to give it a side of its own. */
    private int layoutMenu(List<CategoryList.Entry> entries, int left, int right, int top) {
        this.categoryMenu = new Dropdown<>(entries, CategoryList.Entry::label,
                () -> entries.stream()
                        .filter(entry -> this.category != null
                                && entry.category().id().equals(this.category.id()))
                        .findFirst().orElse(entries.get(0)),
                entry -> entry.pick().run(), entry -> true);
        this.categoryMenu.setBounds(left, top, right - left, Metrics.BUTTON_HEIGHT_COMPACT);
        this.categoryMenu.inScreen(this.y + this.height);
        addChild(this.categoryMenu);
        return top + Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD_TIGHT;
    }

    /**
     * Lays the body out in content coordinates — the scroll offset is applied when the
     * tiles are placed, so a wheel notch moves an integer and nothing is measured
     * again.
     */
    private void layoutBody(Canvas canvas, int left, int right) {
        Map<CatalogCategory, List<CatalogItem>> batches = batches();

        int gutter = ScrollPane.BAR_WIDTH + Metrics.PAD_TIGHT;
        int usable = right - left - gutter;
        // As many tiles as fit at the narrowest one that still carries a name, and they
        // share whatever that leaves: a wide library shows more elements, not bigger ones.
        int columns = Math.max(Metrics.MIN_GRID_COLUMNS, Math.min(Metrics.MAX_GRID_COLUMNS,
                (usable + Metrics.GRID_GAP) / (Metrics.MIN_TILE_WIDTH + Metrics.GRID_GAP)));
        int tileWidth = Math.max(Metrics.SMALLEST_TILE,
                (usable - Metrics.GRID_GAP * (columns - 1)) / columns);
        int headerHeight = canvas.smallLineHeight() + Metrics.PAD_TIGHT * 2;

        // Browsing shows one category, already named by the lit line of the list, so a
        // title over it is only a band of lost height. A search mixes
        // categories, and there the titles are what tell the batches apart.
        boolean titled = searching();

        int cursorY = 0;
        for (Map.Entry<CatalogCategory, List<CatalogItem>> batch : batches.entrySet()) {
            CatalogCategory batchCategory = batch.getKey();
            if (titled) {
                Component label = this.naming.apply(batchCategory.name());
                this.headers.add(new GroupHeader(batchCategory, label, batch.getValue().size(), cursorY));
                cursorY += headerHeight;
            }

            // A square, and the same square for every tile, because that is what makes
            // a grid a grid: the site letterboxes each thumbnail into a fixed box, and
            // sizing each tile to its own crop instead gave a column of ragged rows with
            // full-body tiles twice as tall as head ones.
            int tileHeight = ItemTile.heightFor(tileWidth);

            boolean outfits = OUTFIT_SHEET.equals(batchCategory.id());
            int column = 0;
            for (CatalogItem item : batch.getValue()) {
                ItemTile tile = new ItemTile(batchCategory, item, this.naming.apply(item.name()),
                        () -> this.sprites.apply(batchCategory.id()), this.slim,
                        outfits ? this::outfitIsOn : this.used,
                        outfits ? this::pickOutfit : this.onPick,
                        // No provenance mark on an outfit: the catalogue credits the
                        // elements it is made of, one work each, not the set.
                        outfits ? null : this.onInfo);
                tile.setBounds(left + column * (tileWidth + Metrics.GRID_GAP), cursorY,
                        tileWidth, tileHeight);
                this.tiles.add(new PlacedTile(addChild(tile), cursorY));
                if (++column == columns) {
                    column = 0;
                    cursorY += tileHeight + Metrics.GRID_GAP;
                }
            }
            if (column != 0) {
                cursorY += tileHeight + Metrics.GRID_GAP;
            }
        }

        this.scroll.setContent(cursorY, this.bodyHeight);
    }

    /** What the body shows: the chosen category, or every match of the search. */
    private Map<CatalogCategory, List<CatalogItem>> batches() {
        Map<CatalogCategory, List<CatalogItem>> batches = new LinkedHashMap<>();
        if (!searching()) {
            if (this.category != null) {
                batches.put(this.category, this.category.items());
            }
            return batches;
        }

        String needle = this.search.value().trim();
        return needle.equals(this.answeredQuery) && !this.hits.isEmpty()
                ? matched(batches)
                : filtered(batches, CatalogText.fold(needle));
    }

    /**
     * What the server matched, grouped by category in the catalogue's order.
     *
     * <p>Outfits come back in the same answer and are left out: they are a list the mod
     * does not have, and a match one cannot pick is a row that does nothing.
     */
    private Map<CatalogCategory, List<CatalogItem>> matched(Map<CatalogCategory, List<CatalogItem>> batches) {
        for (SearchResults.Hit hit : this.hits) {
            if (!hit.isPreset()) {
                continue;
            }
            this.catalog.category(hit.category()).ifPresent(category -> category.items().stream()
                    .filter(item -> item.id().equals(hit.id()))
                    .findFirst()
                    .ifPresent(item -> batches.computeIfAbsent(category, key -> new ArrayList<>()).add(item)));
        }
        return batches;
    }

    /**
     * What the panel can match on its own: the labels of the player's language, case
     * and accents folded on both sides as the server folds them, so the answer does
     * not change its mind about "chatains" once the server's arrives.
     */
    private Map<CatalogCategory, List<CatalogItem>> filtered(
            Map<CatalogCategory, List<CatalogItem>> batches, String needle) {
        for (CatalogCategory candidate : this.catalog.categories()) {
            List<CatalogItem> matches = candidate.items().stream()
                    .filter(item -> CatalogText.fold(this.naming.apply(item.name()).getString())
                            .contains(needle))
                    .toList();
            if (!matches.isEmpty()) {
                batches.put(candidate, new ArrayList<>(matches));
            }
        }
        return batches;
    }

    private void layoutFooter(Canvas canvas, int left, int right, int top) {
        int cursorX = left;
        // Not "about": the mark at the top of the screen opens it, and a second door to
        // the same room is a door nobody needs. Not "beta" either — the badge beside that
        // mark already says so, and said it twice.
        for (String link : List.of("credits")) {
            PixelButton button = new PixelButton(
                    Component.translatable("footer.mcskincreator." + link),
                    PixelButton.Style.GHOST, () -> this.onFooterLink.accept(link));
            button.fit(canvas);
            if (cursorX + button.width() > right) {
                break;
            }
            button.setBounds(cursorX, top, button.width(), canvas.lineHeight() + Metrics.PAD_TIGHT * 2);
            this.footerLinks.add(addChild(button));
            cursorX += button.width();
        }
    }

    /** The outfit a shelf tile stands for, by the id the two share. */
    private CatalogModel outfitFor(CatalogItem item) {
        for (CatalogModel outfit : this.catalog.outfits()) {
            if (outfit.id().equals(item.id())) {
                return outfit;
            }
        }
        return null;
    }

    private void pickOutfit(ItemTile tile) {
        CatalogModel outfit = outfitFor(tile.item());
        if (outfit != null) {
            this.onOutfit.accept(outfit);
        }
    }

    /** An outfit reads as worn once every piece of it is in the stack. */
    private boolean outfitIsOn(CatalogItem item) {
        CatalogModel outfit = outfitFor(item);
        if (outfit == null) {
            return false;
        }
        for (CatalogModel.Piece piece : outfit.pieces()) {
            CatalogCategory category = this.whole.category(piece.categoryId()).orElse(null);
            CatalogItem piecedItem = category == null ? null : category.items().stream()
                    .filter(candidate -> candidate.id().equals(piece.itemId()))
                    .findFirst().orElse(null);
            if (piecedItem == null || !this.used.test(piecedItem)) {
                return false;
            }
        }
        return true;
    }

    private void pickCategory(CatalogCategory picked) {
        // A line always opens its own category, whatever the panel was showing before.
        this.search.clearQuietly();
        boolean moved = !picked.region().equals(this.region);
        this.region = picked.region();
        this.category = picked;
        this.scroll.reset();
        this.relayout.run();
        if (moved) {
            // Pixels are fetched a part of the body at a time.
            this.onCategoriesChanged.run();
        }
    }

    /**
     * Says the panel is coming back where a window stood. The tile that lands under the
     * pointer was not pointed at: shown on the model, it would cover the very skin that
     * was just chosen. The first movement of the pointer is what counts again.
     */
    public void comeBack() {
        this.returning = true;
        this.resting = null;
    }

    /**
     * Pointing at a tile shows it on the model and leaving takes it straight back off.
     *
     * <p>Asked of the panel once a frame rather than of each tile: going back to the tile
     * before, the one reached reported itself first and the one left then took it off
     * again; and a tile made again by a layout never reported being left.
     */
    private void reportPointed(Paint paint) {
        if (this.returning) {
            if (this.resting == null) {
                this.resting = new int[] {paint.mouseX(), paint.mouseY()};
            }
            if (this.resting[0] == paint.mouseX() && this.resting[1] == paint.mouseY()) {
                return;
            }
            this.returning = false;
        }
        ItemTile now = null;
        for (PlacedTile placed : this.tiles) {
            ItemTile tile = placed.tile();
            if (onScreen(tile) && paint.hot(tile)) {
                now = tile;
                if (tile.contains(paint.mouseX(), paint.mouseY())) {
                    break;   // the pointer before the keyboard
                }
            }
        }
        if (now != this.pointed) {
            this.pointed = now;
            this.onHover.accept(now);
        }
    }

    @Override
    public void draw(Paint paint) {
        Canvas canvas = paint.canvas();
        drawFrame(paint);
        this.foldButton.draw(paint);
        if (folded()) {
            if (this.rail != null) {
                this.rail.draw(paint);
            }
            return;
        }

        if (this.styleChooser != null) {
            this.styleChooser.draw(paint);
        }
        this.categoryList.draw(paint);
        if (this.categoryMenu != null) {
            this.categoryMenu.draw(paint);
        }
        this.search.draw(paint);

        int left = this.bodyLeft;
        int right = contentRight();

        if (this.tiles.isEmpty()) {
            // Never a blank area: an empty state always says what to do about it, and
            // what it says depends on why there is nothing there.
            Component message = searching()
                    ? Component.translatable("empty.mcskincreator.search")
                    : this.emptyMessage.get();
            int room = Math.max(1, right - left);
            canvas.textWrapped(message, left,
                    this.bodyTop + (this.bodyHeight - canvas.wrappedHeight(message, room)) / 2,
                    room, Palette.INK_MUTED);
        } else {
            placeTiles();
            canvas.pushScissor(left, this.bodyTop, right - left, this.bodyHeight);
            int offset = this.bodyTop - this.scroll.offset();
            for (GroupHeader header : this.headers) {
                drawGroupHeader(canvas, header, left, offset + header.y());
            }
            for (PlacedTile placed : this.tiles) {
                if (onScreen(placed.tile())) {
                    placed.tile().draw(paint);
                }
            }
            canvas.popScissor();
            this.scroll.drawBar(canvas, right, this.bodyTop, this.bodyHeight);
        }
        reportPointed(paint);

        for (PixelButton link : this.footerLinks) {
            link.draw(paint);
        }
    }

    /** Moves every tile to where this frame puts it. Called once, before drawing. */
    private void placeTiles() {
        int offset = this.bodyTop - this.scroll.offset();
        for (PlacedTile placed : this.tiles) {
            ItemTile tile = placed.tile();
            tile.setBounds(tile.x(), offset + placed.contentY(), tile.width(), tile.height());
            tile.clipTo(this.x, this.bodyTop, this.width, this.bodyHeight);
        }
    }

    /** A tile scrolled out of the band is not drawn, and is not clickable either. */
    private boolean onScreen(ItemTile tile) {
        return tile.y() + tile.height() > this.bodyTop && tile.y() < this.bodyTop + this.bodyHeight;
    }

    /**
     * A batch title: the category's name, how many it holds, and a rule across the
     * rest of the row — the shape the game gives its own section headings.
     */
    private void drawGroupHeader(Canvas canvas, GroupHeader header, int left, int y) {
        // Small, like everything inside a list: a heading over a grid of tiles is a
        // label on the grid, not a title over the column.
        canvas.textSmall(header.label(), left, y, Palette.INK);

        int nameWidth = canvas.smallTextWidth(header.label());
        int ruleX = left + nameWidth + Metrics.PAD_TIGHT;
        int right = contentRight() - ScrollPane.BAR_WIDTH;
        if (right - ruleX > 0) {
            Surface.rule(canvas, ruleX, y + canvas.smallLineHeight() / 2, right - ruleX);
        }
    }

    /**
     * Everything that can be clicked or focused, in reading order.
     *
     * <p>A tile scrolled out of the band is left out entirely rather than merely not
     * drawn: invisible but still clickable is how people press buttons they never saw.
     */
    public List<Element> hitTargets() {
        List<Element> targets = new ArrayList<>();
        targets.add(this.foldButton);
        if (folded()) {
            if (this.rail != null) {
                targets.add(this.rail);
            }
            return targets;
        }
        if (this.styleChooser != null) {
            targets.add(this.styleChooser);
        }
        targets.add(this.search);
        targets.addAll(this.categoryList.visible());
        if (this.categoryMenu != null) {
            targets.add(this.categoryMenu);
        }
        targets.addAll(this.footerLinks);
        placeTiles();
        for (PlacedTile placed : this.tiles) {
            if (onScreen(placed.tile())) {
                targets.add(placed.tile());
            }
        }
        return targets;
    }

    @Override
    public boolean scroll(double mouseX, double mouseY, double amount) {
        if (!inBody(mouseX, mouseY, this.bodyTop, this.bodyHeight)) {
            return false;
        }
        return this.categoryList.contains(mouseX, mouseY)
                ? this.categoryList.scroll(amount) : this.scroll.scroll(amount);
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        if (folded() || button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        return this.categoryList.barMouseDown(mouseX, mouseY)
                || this.scroll.barMouseDown(mouseX, mouseY,
                        contentRight(), this.bodyTop, this.bodyHeight);
    }

    @Override
    public void mouseDrag(double mouseX, double mouseY, double dragX, double dragY, int button) {
        this.categoryList.barMouseDrag(mouseY);
        this.scroll.barMouseDrag(mouseY, this.bodyTop, this.bodyHeight);
    }

    @Override
    public void mouseUp(double mouseX, double mouseY, int button) {
        this.categoryList.barMouseUp();
        this.scroll.barMouseUp();
    }
}
