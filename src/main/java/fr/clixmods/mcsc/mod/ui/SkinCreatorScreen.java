/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.account.AccountSkin;
import fr.clixmods.mcsc.mod.account.WornSkin;
import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogFormatException;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.CatalogModel;
import fr.clixmods.mcsc.mod.catalog.CatalogText;
import fr.clixmods.mcsc.mod.catalog.CatalogWork;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.paint.RecentColors;
import fr.clixmods.mcsc.mod.player.KnownPlayers;
import fr.clixmods.mcsc.mod.project.CurrentProject;
import fr.clixmods.mcsc.mod.project.ElementLayer;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.project.SkinLibrary;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.remote.ApiException;
import fr.clixmods.mcsc.mod.remote.ItemCredit;
import fr.clixmods.mcsc.mod.remote.McscApi;
import fr.clixmods.mcsc.mod.remote.SearchResults;
import fr.clixmods.mcsc.mod.scene.BackdropSettings;
import fr.clixmods.mcsc.mod.scene.GameCamera;
import fr.clixmods.mcsc.mod.scene.ScenePose;
import fr.clixmods.mcsc.mod.skin.AppliedSkin;
import fr.clixmods.mcsc.mod.skin.CategorySprites;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.FrontView;
import fr.clixmods.mcsc.mod.skin.Highlight;
import fr.clixmods.mcsc.mod.skin.LayerPicture;
import fr.clixmods.mcsc.mod.skin.PaintSprites;
import fr.clixmods.mcsc.mod.skin.ReadyMadeSheet;
import fr.clixmods.mcsc.mod.skin.ReadyMadeSkins;
import fr.clixmods.mcsc.mod.skin.PreviewSkin;
import fr.clixmods.mcsc.mod.skin.ProjectFile;
import fr.clixmods.mcsc.mod.skin.ProjectJson;
import fr.clixmods.mcsc.mod.skin.RandomSkin;
import fr.clixmods.mcsc.mod.skin.SkinPixels;
import fr.clixmods.mcsc.mod.skin.SkinThumbnails;
import fr.clixmods.mcsc.mod.style.Tiles;
import fr.clixmods.mcsc.mod.ui.panel.LayersPanel;
import fr.clixmods.mcsc.mod.ui.panel.LibraryPanel;
import fr.clixmods.mcsc.mod.ui.panel.Panel;
import fr.clixmods.mcsc.mod.ui.panel.ScenePanel;
import fr.clixmods.mcsc.mod.ui.panel.TextureEditor;
import fr.clixmods.mcsc.mod.ui.panel.TopBar;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.ItemTile;
import fr.clixmods.mcsc.mod.ui.widget.PanelEdge;
import fr.clixmods.mcsc.mod.ui.window.AboutWindow;
import fr.clixmods.mcsc.mod.ui.window.CardWindow;
import fr.clixmods.mcsc.mod.ui.window.ColorWindow;
import fr.clixmods.mcsc.mod.ui.window.ConfirmWindow;
import fr.clixmods.mcsc.mod.ui.window.CreditsWindow;
import fr.clixmods.mcsc.mod.ui.window.ImportWindow;
import fr.clixmods.mcsc.mod.ui.window.ModalWindow;
import fr.clixmods.mcsc.mod.ui.window.ModelsWindow;
import fr.clixmods.mcsc.mod.ui.window.NameWindow;
import fr.clixmods.mcsc.mod.ui.window.NewWindow;
import fr.clixmods.mcsc.mod.ui.window.SideWindow;
import fr.clixmods.mcsc.mod.ui.window.SkinsWindow;
import fr.clixmods.mcsc.mod.ui.window.TextWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
//? if >=1.21.9 {
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?}
import com.mojang.blaze3d.platform.NativeImage;
import fr.clixmods.mcsc.mod.skin.SkinBlend;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import fr.clixmods.mcsc.mod.skin.StackPreview;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * The editor.
 *
 * <p>What the editor <em>is</em>: the project being edited, its history, the catalogue
 * it draws from, the requests that compose and save it, the windows it opens, and the
 * keyboard and mouse that drive all of it. Where its four zones go is
 * {@link EditorChrome}'s, and nothing here works a pixel out.
 *
 * <p>The widgets are the mod's own rather than the game's, because half of them — a
 * line of the category list, an element thumbnail, a layer row — have no vanilla equivalent to
 * dress. The mechanics the game is right about stay the game's: its font, its GUI
 * scale, the player model, and a focus ring a keyboard can walk, which is also how
 * everything the site reveals on hover stays reachable without a mouse.
 *
 * <p>Nothing on screen waits on the network. The stack is composed here, by
 * {@code mcsc-engine}, out of the atlas buffers already in memory: stacking an
 * element, dragging a slider and reordering the stack all show on the next frame. A
 * category whose pixels have not landed contributes nothing until they do, and then
 * the sheet is composed again. Every texture this screen builds is released in
 * {@link #removed()}, and a reply arriving after it has gone is dropped rather than
 * uploaded.
 */
public class SkinCreatorScreen extends Screen {

    /**
     * How long to wait before asking the server what a search matches.
     *
     * <p>Longer than the composition's: a query is typed letter by letter, and every
     * letter would otherwise be a request whose answer is thrown away by the next one.
     * The panel filters what it already holds in the meantime, so the field never
     * feels stalled.
     */
    private static final long SEARCH_DEBOUNCE_MS = 400;

    /**
     * How long an edit waits before the project in progress is written down.
     *
     * <p>Every edit is kept, but not every click is a write: a burst of them is one
     * file and one request once the stack stops moving. Closing the editor writes
     * whatever is still waiting.
     */
    private static final long PERSIST_DEBOUNCE_MS = 1500;

    /**
     * How long the first opening waits for the models' pixels before comparing the
     * account's skin with what has arrived. An atlas that never comes must not leave
     * the player without a project.
     */
    private static final long MATCH_TIMEOUT_MS = 15_000;

    /** How many matches to ask for: a whole style, and the most the server gives at once. */
    private static final int SEARCH_PAGE_SIZE = 2000;

    /** The magnification of an exported front view: 16 by 32 texels, eight times. */
    private static final int FRONT_VIEW_SCALE = 8;

    /**
     * The parsed catalogue, kept for the session: it is the same library on every
     * opening, and re-reading it would be a request for nothing. Only the JSON is kept
     * here — the atlases are pixels, and pixels belong to the screen that uploaded them.
     */
    private static Catalog catalog = Catalog.EMPTY;

    /**
     * The style the library, its search, the outfits and the starter models show. One
     * choice for all of them, kept for the session like the catalogue.
     */
    private static SkinStyle style = SkinStyle.CLASSIC;

    private final Screen parent;
    private final SkinProject project = new SkinProject();
    private final History history = new History(this.project);
    private final Toasts toasts = new Toasts();
    private final PreviewSkin preview = new PreviewSkin();
    /** One sheet of thumbnails per category, as its atlas arrives. */
    private final Map<String, CategorySprites> sprites = new HashMap<>();
    private final Set<String> requestedAtlases = new HashSet<>();
    /** Those of them that did not come, which only a button pressed asks for again. */
    private final Set<String> failedAtlases = new HashSet<>();
    /** The pictures of the drawing layers, which no atlas carries. */
    private final PaintSprites paintSprites = new PaintSprites();
    /** The same for the skin pointed at in a window, whose arms may be the other width. */
    private final PaintSprites previewPaintSprites = new PaintSprites();
    /** The front views of the saved skins, kept beside them in the library folder. */
    private final SkinThumbnails skinThumbnails = new SkinThumbnails();
    /** Provenance sheets already fetched, by {@code category/element}. */
    private final Map<String, ItemCredit> credits = new HashMap<>();

    /**
     * The pictures of the starter models, and of the outfits, drawn from the atlases
     * already here.
     *
     * <p>Redrawn rather than patched: a ready-made stack spans several categories, so
     * one atlas arriving can complete a dozen of them at once. The redrawing happens
     * off the client thread and reuses every picture whose pixels have not moved, so
     * only the upload is paid here. The outfits' sheet is kept in {@link #sprites}
     * beside the categories' own, which is what lets the library draw an outfit with
     * the same tile as everything else.
     */
    private CategorySprites modelSprites;
    private final ReadyMadeSheet modelSheet = new ReadyMadeSheet("ready-made-models",
            task -> Minecraft.getInstance().execute(task));
    private final ReadyMadeSheet outfitSheet = new ReadyMadeSheet(LibraryPanel.OUTFIT_SHEET,
            task -> Minecraft.getInstance().execute(task));
    /** Rises every time a category's pixels land. */
    private int atlasRevision;

    private TopBar topBar;
    private LibraryPanel library;
    private ScenePanel scene;
    private LayersPanel layers;
    /** Drawing by hand, on the texture and on the character. */
    private Painting painting;
    /** Where the four zones go. The screen owns what is in them, not where they are. */
    private EditorChrome chrome;
    private PictureExports pictures;
    /** The scale this screen draws at, which is its own rather than the player's. */
    private final EditorScale scale = new EditorScale();

    /**
     * The pulse that says where the layer under the pointer sits on the figure.
     *
     * <p>It flashes over the composed sheet, so it needs one: while the server has not
     * answered for the current stack there is nothing to flash over, and pointing at a
     * row names the layer in the corner without lighting it up. That lasts as long as
     * the debounce and no longer.
     */
    private final Highlight highlight = new Highlight();

    /** Whether the sheet on the model is currently a flashed one, and so owes a reset. */
    private boolean highlighting;

    /**
     * Whether a library element is being shown on the model instead.
     *
     * <p>The two hovers are one pointer and cannot both be wanted, but they can overlap
     * in time: leaving a layer row starts a fade, and the pointer may be on a thumbnail
     * before it ends. Without this the dying flash would paint over the element for the
     * length of the fade and then put the stack back, losing the preview that was asked
     * for.
     */
    private boolean showingItem;

    /** The model or saved skin pointed at in its window, shown in the project's place. */
    private final StackPreview stackPreview = new StackPreview(this::atlasBuffer, this.sprites::containsKey);
    private LayersPanel previewLayers;

    /** The sheet the character in the world is wearing, so it is not re-uploaded. */
    private byte[] previewWorn;

    /** Opens the game's text input while a field is typed into, and closes it after. */
    private final TypingSession typing = new TypingSession(ScreenCompat.textInput(this));

    private ModalWindow window;
    private Element focused;
    private Element pressed;

    private Component hoveredLabel;
    private Component failure = Component.empty();
    private boolean loadingCatalog;
    private boolean closed;

    /** Which element the provenance sheet is about, and what is known of it so far. */
    private ItemTile creditTile;
    private boolean loadingCredit;

    /**
     * The project in progress as it is stored: its identifier in the library, its name,
     * its date and the document last written down. Null until the session has started,
     * which waits for the catalogue — a project cannot be read back without it.
     */
    private SavedSkin current;
    private boolean sessionStarted;
    /** The document last written down, so a stack that has not changed is not rewritten. */
    private String persisted = "";
    private int persistRevision;
    private boolean persistPending;
    private long persistSince;

    /**
     * The account's skin, while a new project waits on the models' pixels to be compared
     * with it. Null the rest of the time.
     */
    private Settling settling;
    /** The stack's revision when the account check began, to tell an edit made meanwhile. */
    private int checkRevision;

    /** The library of saved skins, as the window showing it reads it. */
    private SkinsWindow.Library skins = SkinsWindow.Library.LOADING;

    /** The skin asked for before the saved ones were read, opened once they are; or null. */
    private Runnable awaitedSkin;
    /** What random skins are drawn from, once one was asked for; or null. */
    private RandomSkin randomSkin;
    /** Whether a random skin was asked for and waits on {@link #randomSkin}. */
    private boolean randomAwaited;
    private boolean randomMeasuring;
    /** The random skin last drawn, while the next draw may take its place; or null. */
    private SavedSkin lastDraw;
    /** The file being imported, and the folder it may come from. */
    private SkinImporter importer;
    /** The players "New" offers to start from. */
    private PlayerShelf players;
    /** Where they are kept: a folder on this machine, and nowhere else. */
    private final SkinLibrary skinLibrary = new SkinLibrary(
            Platform.configDir().resolve("mcskincreator").resolve("skins"));

    /** The query waiting to go to the server, and since when. */
    private String query = "";
    private boolean searchPending;
    private long searchSince;
    /** Rises with every search, so a slow answer cannot replace a newer one. */
    private int searchGeneration;

    /** The composed sheet on the model, which is also what an export writes out. */
    private byte[] composed;
    /** The composed stack decoded, so a blend does not decode a PNG twenty times a second. */
    private NativeImage baseImage;
    private byte[] baseOf;
    /** The element under the pointer in the library, laid over the stack while it is. */
    private byte[] hovered;
    /** Whether that is the whole skin already, rather than an element to lay over it. */
    private boolean hoveredWhole;
    /** The atlas revision the composed sheet was made from. */
    private int composedAtlases = -1;
    /**
     * The project revision the preview is showing.
     *
     * <p>The display is never written to directly: the project changes, its revision
     * moves, and {@link #tick()} notices. A mutation that forgot to bump it would leave
     * the model a step behind with no error anywhere — this is the one place that can
     * happen, instead of every caller having to remember to say so.
     */
    private int shownRevision;
    public SkinCreatorScreen(Screen parent) {
        super(Component.translatable("screen.mcskincreator.title"));
        this.parent = parent;
        this.preview.model(this.project.model());
        this.history.onMoved(this::historyMoved);
    }

    @Override
    protected void init() {
        // Before anything is measured: taking the scale changes what a pixel is, and
        // every size below is in pixels. A resize makes the game recompute the scale
        // from the options, so this runs on every layout rather than once.
        takeScale();

        Tiles.ensureRegistered();

        if (this.library == null) {
            this.topBar = new TopBar(this.history,
                    this::mark, this::leave,
                    this::openNew, this::openModels, () -> !catalog.models().isEmpty(),
                    this::openExport, this::openSkins, this::openAbout, new InterfaceSize());
            this.library = new LibraryPanel(this::relayout, this::name, () -> style, this::chooseStyle,
                    this.sprites::get, this.project::isSlim, this::isUsed, this::stack, this::wear,
                    this::openProvenance, this::previewItem, this::openFooterLink,
                    this::onCategoriesChanged);
            this.library.createSearch(this::queueSearch);
            this.library.setEmptyMessage(this::libraryMessage);
            BackdropSettings backdropSettings = BackdropSettings.at(Platform.configDir()
                    .resolve("mcskincreator").resolve(BackdropSettings.FILE_NAME));
            this.painting = new Painting(this.project, this.history, this::atlasBuffer,
                    new RecentColors(Platform.configDir().resolve("mcskincreator").resolve("colors.json")),
                    paintingHost());
            this.scene = new ScenePanel(new TextureEditor(this.preview, this.painting), new PlayerFigure(this.preview),
                    new GameCamera(Minecraft.getInstance()),
                    new GameLandscape(), backdropSettings,
                    () -> open(ColorWindow.ofBackdrop(backdropSettings, this.painting.recent())),
                    this::relayout, () -> this.hoveredLabel);
            this.players = new PlayerShelf(new KnownPlayers(Platform.configDir()
                    .resolve("mcskincreator").resolve(KnownPlayers.FILE_NAME)),
                    this::relayout, this::importAsSkin);
            this.importer = new SkinImporter(this.minecraft, this::relayout, this::openProject);
            this.layers = new LayersPanel(this.project, this::picture,
                    this.history, this::relayout, this::newDrawing,
                    this::drawRandom, () -> RandomSkin.available(catalog), this::openImport,
                    this::peekLayer, this::openColor);
            this.layers.onChosen(this::layerChosen);
            this.pictures = new PictureExports(this.minecraft, pictureHost(), this.toasts);
            this.previewLayers = new LayersPanel(this.stackPreview.stack(),
                    layer -> picture(layer, this.stackPreview.stack(), this.previewPaintSprites),
                    new History(this.stackPreview.stack()), () -> { }, () -> { }, () -> { },
                    () -> false, () -> { }, layer -> { }, (layer, key) -> { });
            this.chrome = new EditorChrome(this.topBar, this.library, this.scene, this.layers,
                    PanelWidths.in(Platform.configDir()), this::relayout);
        }
        relayout();

        // init() runs again on every resize, so the catalogue is handed over once:
        // handing it over again would put the player back on the first region.
        if (this.library.hasCatalog()) {
            return;
        }
        if (!catalog.isEmpty()) {
            this.library.setCatalog(catalog);
            beginSession();
        } else {
            loadCatalog();
        }
    }

    /** Takes the scale the editor is drawn at, and the size of the screen that comes with it. */
    private void takeScale() {
        if (this.scale.apply(this.minecraft, InterfaceSettings.get().scale())) {
            this.width = this.minecraft.getWindow().getGuiScaledWidth();
            this.height = this.minecraft.getWindow().getGuiScaledHeight();
        }
    }

    /** The size menu of the top bar, and the keys that do the same. */
    private final class InterfaceSize implements TopBar.Size {
        @Override
        public List<Integer> choices() {
            return EditorScale.choices(SkinCreatorScreen.this.minecraft);
        }

        /** The choice, brought back into what this window holds when it was made in a larger one. */
        @Override
        public int chosen() {
            return Math.min(InterfaceSettings.get().scale(), choices().size() - 1);
        }

        @Override
        public void choose(int scale) {
            InterfaceSettings.get().setScale(scale);
            takeScale();
            relayout();
        }
    }

    /** One size up or down from what is on screen, whether it was chosen or automatic. */
    private void stepSize(int step) {
        InterfaceSize size = new InterfaceSize();
        size.choose(EditorScale.step((int) this.minecraft.getWindow().getGuiScale(), step,
                size.choices().size() - 1));
    }

    /** An entry's label in the player's language, which the catalogue carries itself. */
    private Component name(CatalogText text) {
        return Component.literal(text.forLanguage(this.minecraft.options.languageCode));
    }

    // ------------------------------------------------------------------ layout

    /**
     * Works out where everything goes. Redone on resize, on a fold, and whenever the
     * contents change.
     *
     * <p>The canvas it measures with carries no graphics object: laying out only ever
     * asks the font how wide a label is. Anything that tried to draw through it would
     * fail loudly rather than quietly, which is the right way round.
     */
    private void relayout() {
        Canvas canvas = new GameCanvas(null, this.font);
        this.chrome.host(this.window instanceof SideWindow<?> side ? side : null);
        this.chrome.layout(canvas, this.width, this.height);

        // The window is laid out here too, and re-laid out after a scroll, because its
        // body is positioned in screen coordinates: its children have to move with it.
        if (this.window != null) {
            this.window.layout(canvas, this.width, this.height, this::closeWindow);
        }
    }

    // ------------------------------------------------------------------ the stack

    private boolean isUsed(CatalogItem item) {
        return this.project.layers().stream().anyMatch(layer -> layer instanceof ElementLayer element
                && element.itemId().equals(item.id()));
    }

    private void stack(ItemTile tile) {
        this.history.record();
        if (this.project.add(tile.category(), tile.item(), this.minecraft.options.languageCode) == null) {
            this.toasts.failed("stack", Component.translatable("toast.mcskincreator.full"));
            return;
        }
        this.toasts.succeeded("stack");
        relayout();
    }

    /**
     * Shows an element <em>on</em> the model without stacking it, and takes it straight
     * back off on the way out.
     *
     * <p>It used to replace the previewed skin with the element alone, so pointing at a
     * pair of eyes emptied the scene and showed two eyes floating in it — which answers
     * "what would this look like" by taking away everything it would look like against.
     * The element is laid over the composed skin instead, on top of everything, so it
     * shows whole even when picking it would slip it under another layer. A body is the
     * exception, as on the site: laid on top it would undress the character, so it is
     * shown where it goes, under the clothes and in place of the one that is there.
     *
     * <p>Nothing is written to the project, so cancelling costs nothing and can never
     * leave a stray layer behind.
     */
    private void previewItem(ItemTile tile) {
        if (tile == null) {
            this.hovered = null;
            this.hoveredLabel = null;
            this.showingItem = false;
            showComposed();
            return;
        }
        this.hoveredLabel = tile.label();
        this.showingItem = true;
        // This hover owns the model now, so a layer pulse still fading out is dropped
        // rather than left to paint over the element and then reset the texture.
        this.highlight.drop();
        this.highlighting = false;
        this.hoveredWhole = tile.category().single();
        this.hovered = this.hoveredWhole ? withBody(tile)
                : LibraryPanel.OUTFIT_SHEET.equals(tile.category().id())
                ? outfitClothes(tile)
                : buffer(this.sprites.get(tile.category().id()),
                        tile.item().atlasIndex(this.project.isSlim()));
        showHovered();
    }

    /**
     * The whole skin with another body under it.
     *
     * @return null while that body is still downloading
     */
    private byte[] withBody(ItemTile tile) {
        if (!this.sprites.containsKey(tile.category().id())) {
            return null;
        }
        SkinProject dressed = new SkinProject();
        dressed.restore(this.project.snapshot());
        dressed.add(tile.category(), tile.item(), this.minecraft.options.languageCode);
        return Composite.of(dressed, this::atlasBuffer);
    }

    /**
     * An outfit's clothes alone, to be laid over the worn skin like any element. Its tile
     * picture is those same clothes, drawn on their own.
     *
     * @return null while the categories it is made of are still downloading
     */
    private byte[] outfitClothes(ItemTile tile) {
        return catalog.outfits().stream()
                .filter(candidate -> candidate.id().equals(tile.item().id()))
                .findFirst()
                .map(outfit -> new ReadyMadeSkins().of(List.of(outfit), catalog, this.sprites::get,
                        this.project.isSlim(), null).get(0))
                .orElse(null);
    }

    /**
     * Pointing at a layer makes it pulse on the figure, so you can tell where it is.
     *
     * <p>It used to put that layer on the model <em>on its own</em>, which answers the
     * wrong question — it shows what the layer is and hides where it is, and a layer
     * something else covers showed up as the whole figure disappearing. The site flashes
     * the layer's texels over the stack instead, and so does this: see {@link Highlight}.
     */
    private void peekLayer(Layer layer) {
        this.hovered = null;
        this.showingItem = false;
        if (layer == null) {
            this.hoveredLabel = null;
            this.highlight.hide(System.currentTimeMillis());
            return;
        }
        this.hoveredLabel = layer.name();
        this.highlight.show(layer, System.currentTimeMillis());
    }

    /**
     * Puts this frame's flash on the preview texture, or takes the last one off.
     *
     * <p>Called once a frame while the pulse is up, because the pulse is a pulse: the
     * sheet is rebuilt and rewritten into the texture already there rather than a new
     * one being registered sixty times a second.
     */
    private void applyHighlight(long now) {
        if (this.showingItem || this.stackPreview.showing()) {
            return;
        }
        Layer layer = this.highlight.layer();
        if (layer != null && !this.project.layers().contains(layer)) {
            // A deleted layer's row will never report the pointer leaving it, so
            // nothing else would ever turn this off.
            this.highlight.drop();
            layer = null;
        }

        if (layer != null && this.composed != null && this.highlight.active(now)) {
            byte[] flashed = this.highlight.over(this.composed, layerBuffer(layer), now);
            if (flashed != this.composed) {
                this.preview.refresh(flashed);
                this.highlighting = true;
                return;
            }
        }
        if (this.highlighting) {
            this.highlighting = false;
            showComposed();
        }
    }

    /** The layer's own 64x64: a drawing's pixels, or the atlas its category arrived in. */
    private byte[] layerBuffer(Layer layer) {
        return Composite.buffer(layer, this.project.isSlim(), this::atlasBuffer);
    }

    /** Where the picture on a layer's row is. */
    private LayerPicture picture(Layer layer) {
        return picture(layer, this.project, this.paintSprites);
    }

    private LayerPicture picture(Layer layer, SkinProject of, PaintSprites drawings) {
        if (layer instanceof PaintLayer paint) {
            return drawings.of(paint.pixels(), of.isSlim());
        }
        ElementLayer element = (ElementLayer) layer;
        return new LayerPicture(this.sprites.get(element.categoryId()),
                element.atlasIndex(of.isSlim()));
    }

    /** The buffers of the drawing layers in the stack, bottom to top. */
    private static List<byte[]> drawings(SkinProject of) {
        List<byte[]> drawings = new ArrayList<>();
        for (Layer layer : of.layers()) {
            if (layer instanceof PaintLayer paint) {
                drawings.add(paint.pixels());
            }
        }
        return drawings;
    }

    /** The base every blend is laid on: the composed stack, decoded once and kept. */
    private NativeImage base() {
        if (this.composed == null) {
            this.baseImage = closed(this.baseImage);
            this.baseOf = null;
            return null;
        }
        if (this.baseImage != null && this.baseOf == this.composed) {
            return this.baseImage;
        }
        this.baseImage = closed(this.baseImage);
        try {
            this.baseImage = PreviewSkin.decode(this.composed);
            this.baseOf = this.composed;
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Unreadable composed skin", cause);
            this.baseOf = null;
        }
        return this.baseImage;
    }

    private static NativeImage closed(NativeImage image) {
        if (image != null) {
            image.close();
        }
        return null;
    }

    /** The element under the pointer, laid over the stack. */
    private void showHovered() {
        NativeImage base = base();
        if (base == null || this.hovered == null || this.hoveredWhole) {
            // Nothing composed yet, so there is nothing to lay it over: the element on
            // its own is the best answer available, and it is the old one. A whole skin
            // needs nothing under it either.
            if (this.hovered != null) {
                show(this.hovered);
            }
            return;
        }
        this.preview.show(SkinBlend.over(base, this.hovered));
    }

    private void pointAtModel(CatalogModel model) {
        if (model == null) {
            this.stackPreview.leave();
            return;
        }
        this.stackPreview.point(model, name(model.name()),
                stack -> stack.apply(model, catalog, this.minecraft.options.languageCode));
    }

    private void pointAtSkin(SavedSkin skin) {
        if (skin == null) {
            this.stackPreview.leave();
            return;
        }
        this.stackPreview.point(skin, Component.literal(skin.name()),
                stack -> ProjectJson.read(skin.data(), stack, catalog, this.minecraft.options.languageCode));
    }

    /** Puts the skin pointed at on the figure and its stack in the layers, or the project back. */
    private void showStackPreview() {
        boolean showing = this.stackPreview.showing();
        this.chrome.showStack(new GameCanvas(null, this.font), showing ? this.previewLayers : null);
        this.hoveredLabel = this.stackPreview.title();
        this.preview.model(showing ? this.stackPreview.stack().model() : this.project.model());
        if (showing) {
            show(this.stackPreview.sheet());
        } else if (this.composed == null) {
            this.preview.clear();
        } else {
            showComposed();
        }
    }

    private static byte[] buffer(CategorySprites sprites, int index) {
        return sprites == null ? null : sprites.buffer(index);
    }

    /** An element's pixels, out of the sheet its category was uploaded from. */
    private byte[] atlasBuffer(String categoryId, int atlasIndex) {
        CategorySprites sheet = this.sprites.get(categoryId);
        return sheet == null ? null : sheet.buffer(atlasIndex);
    }

    /** Puts the stack back on the model: what leaving a thumbnail or a layer row returns to. */
    private void showComposed() {
        if (this.composed != null) {
            show(this.composed);
        }
    }

    private void show(CategorySprites sprites, int index) {
        byte[] buffer = sprites == null ? null : sprites.buffer(index);
        if (buffer != null) {
            show(buffer);
        }
    }

    /** Uploads previewed pixels, reporting a failure the player can act on. */
    private void show(byte[] payload) {
        try {
            this.preview.show(payload);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Unreadable skin texture of {} bytes",
                    payload.length, cause);
            this.toasts.failed("preview",
                    Component.translatable("library.mcskincreator.thumbnails_failed"));
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.scene.tick();
        syncWorldPreview();

        // Not under a stroke, which shows its own sheet: what it left is composed when it ends.
        boolean stale = !this.painting.stroke().active() && composeIfMoved();
        if (this.stackPreview.update(stale)) {
            this.previewPaintSprites.retain(drawings(this.stackPreview.stack()));
            showStackPreview();
        }

        // Only while what needs them is on screen: a sheet is a few hundred stacks
        // composed, which is not work to do for something nobody is looking at.
        if (this.window instanceof ModelsWindow || this.window instanceof NewWindow) {
            refreshModelSprites();
        }
        if (this.library.showingOutfits()) {
            refreshOutfitSprites();
        }

        if (this.randomAwaited && !this.randomMeasuring) {
            if (this.randomSkin == null) {
                measureForRandom();
            } else if (this.pressed == null && !this.painting.stroke().active()) {
                // Not under a press or a stroke, whose layer the draw would take away.
                drawRandom();
            }
        }

        long now = System.currentTimeMillis();
        if (this.window instanceof ImportWindow) {
            this.importer.tick(now);
        }
        if (this.settling != null) {
            settle(now);
        }
        if (this.current != null && this.persistRevision != this.project.revision()) {
            this.persistRevision = this.project.revision();
            this.persistPending = true;
            this.persistSince = now;
        }
        if (this.persistPending && now - this.persistSince >= PERSIST_DEBOUNCE_MS) {
            persistNow();
        }
        if (this.searchPending && now - this.searchSince >= SEARCH_DEBOUNCE_MS) {
            this.searchPending = false;
            search();
        }
    }

    /**
     * Composes again when either the stack changed, or pixels it was missing have arrived:
     * a layer can be stacked before its category's atlas is here, and that is the moment
     * it goes into the sheet.
     */
    private boolean composeIfMoved() {
        if (this.shownRevision == this.project.revision() && this.composedAtlases == this.atlasRevision) {
            return false;
        }
        this.shownRevision = this.project.revision();
        this.composedAtlases = this.atlasRevision;
        this.preview.model(this.project.model());
        this.paintSprites.retain(drawings(this.project));
        // What was laid over the old stack no longer fits the new one.
        this.hovered = null;
        compose();
        return true;
    }

    /**
     * Puts the edit on the real character while an in-game camera is looking at them.
     *
     * <p>Only then: the two cameras that show the world are the only reason to dress the
     * character in something that has not been applied. Under the workshop camera there
     * is nothing to see it on, so nothing is overridden and the player in the world —
     * behind the editor, where a passing mob can still see them — stays as they were.
     *
     * <p>Sends only what the server composed, and only when it changes, which is at most
     * once per stack rather than once per frame.
     */
    private void syncWorldPreview() {
        boolean previewing = this.stackPreview.showing();
        byte[] worn = previewing ? this.stackPreview.sheet() : this.composed;
        boolean wanted = this.scene.showsWorld() && worn != null
                && this.minecraft != null && this.minecraft.player != null;
        if (!wanted) {
            AppliedSkin.stopPreviewing();
            this.previewWorn = null;
            return;
        }
        if (this.previewWorn == worn) {
            return;
        }
        try {
            AppliedSkin.preview(this.minecraft.player.getUUID(), worn,
                    previewing ? this.stackPreview.stack().model() : this.project.model());
            this.previewWorn = worn;
        } catch (IOException | RuntimeException cause) {
            // The scene still shows the skin; only the character in the world does not.
            MCSkinCreatorClient.LOGGER.warn("Wearing the edited skin in the world failed",
                    cause);
            this.previewWorn = worn;
        }
    }

    /**
     * Composes the stack and puts it on the model.
     *
     * <p>Straight from {@link #tick()} rather than after a wait: the work is local and
     * takes a fraction of a frame, so there is nothing to collapse into one request
     * and nothing to be an edit behind. It used to be a round trip per change behind a
     * debounce, which a dragged slider would never have survived.
     */
    private void compose() {
        if (this.project.isEmpty()) {
            this.composed = null;
            this.preview.clear();
            return;
        }
        requestStackAtlases();
        this.composed = Composite.of(this.project, this::atlasBuffer);
        show(this.composed);
    }

    /**
     * Asks for the atlas of every category the stack draws from.
     *
     * <p>The library only fetches the region on screen, which covers what is picked from
     * it but not a stack that arrived whole — a project put back on opening, a saved
     * skin, an undo. Without this, such a stack composed as its skin alone: every other
     * layer was waiting on pixels nobody had asked for.
     */
    private void requestStackAtlases() {
        for (Layer layer : this.project.layers()) {
            if (!(layer instanceof ElementLayer element)
                    || this.requestedAtlases.contains(element.categoryId())) {
                continue;
            }
            catalog.category(element.categoryId()).ifPresent(category -> {
                this.requestedAtlases.add(category.id());
                requestAtlas(category);
            });
        }
    }

    // ------------------------------------------------------------------ drawing by hand

    private Painting.Host paintingHost() {
        return new Painting.Host() {
            @Override
            public byte[] composed() {
                // A press can follow a change faster than a tick does.
                composeIfMoved();
                return SkinCreatorScreen.this.composed;
            }

            @Override
            public void show(byte[] sheet) {
                SkinCreatorScreen.this.preview.refresh(sheet);
            }

            @Override
            public void relayout() {
                SkinCreatorScreen.this.relayout();
            }

            @Override
            public void chooseColor() {
                open(ColorWindow.ofBrush(SkinCreatorScreen.this.painting.brush(),
                        SkinCreatorScreen.this.painting.recent()));
            }

            @Override
            public void tell(Component message, boolean ok) {
                if (ok) {
                    SkinCreatorScreen.this.toasts.ok(message);
                } else {
                    SkinCreatorScreen.this.toasts.error(message);
                }
            }
        };
    }

    /** The "+" of the layers: a drawing layer, and the texture to draw on it, as on the site. */
    private void newDrawing() {
        if (this.painting.addLayer()) {
            this.scene.showTexture();
        }
    }

    /** A drawing chosen in the list is one to draw on, so the texture comes with it. */
    private void layerChosen(Layer layer) {
        if (layer instanceof PaintLayer) {
            this.scene.showTexture();
        }
    }

    // ------------------------------------------------------------------ the catalogue

    private void loadCatalog() {
        if (this.loadingCatalog) {
            return;
        }
        this.loadingCatalog = true;

        McscApi.shared().catalog().whenComplete((loaded, failure) ->
                Minecraft.getInstance().execute(() -> {
                    this.loadingCatalog = false;
                    if (this.closed) {
                        return;
                    }
                    if (failure != null) {
                        // A player gets a sentence, the log gets the cause. A stack
                        // trace on screen tells them nothing they can act on.
                        MCSkinCreatorClient.LOGGER.warn("Reading the catalogue from {} failed",
                                McscApi.shared().baseUrl(), failure);
                        this.failure = catalogFailure(failure);
                        // "New" says it in its body, which is measured when it is laid out.
                        relayout();
                        return;
                    }
                    catalog = loaded;
                    this.library.setCatalog(loaded);
                    beginSession();
                    if (this.window instanceof NewWindow) {
                        // Opened before its models were known.
                        requestModelAtlases();
                        relayout();
                    }
                }));
    }

    /**
     * Asks for the atlases of the categories on screen, and only those.
     *
     * <p>The library runs to far more pixels than one region shows, so the whole of it
     * is never fetched: opening a region fetches that region, which is what the site
     * does too.
     */
    private void onCategoriesChanged() {
        for (CatalogCategory category : this.library.visibleCategories()) {
            if (this.requestedAtlases.add(category.id())) {
                requestAtlas(category);
            }
        }
    }

    private void requestAtlas(CatalogCategory category) {
        // Projected and packed on another thread, so only the upload is left to this one.
        // Async, because an atlas kept on disk is already here and would do it all now.
        McscApi.shared().atlas(category).thenApplyAsync(CategorySprites::prepare)
                .whenComplete((prepared, failure) -> Minecraft.getInstance().execute(() -> {
                    if (this.closed) {
                        return;
                    }
                    if (failure != null) {
                        // A stale content hash answers 404, and the answer to that is a
                        // fresh catalogue rather than a message.
                        MCSkinCreatorClient.LOGGER.warn("Reading the atlas of {} failed",
                                category.id(), failure);
                        this.toasts.failed("atlas:" + category.id(), Component.translatable(
                                notFound(failure)
                                        ? "library.mcskincreator.thumbnails_stale"
                                        : "library.mcskincreator.thumbnails_failed"));
                        this.failedAtlases.add(category.id());
                        if (this.randomAwaited && RandomSkin.categories(catalog).contains(category.id())) {
                            randomFailed();
                        }
                        return;
                    }
                    this.toasts.succeeded("atlas:" + category.id());
                    CategorySprites previous = this.sprites.put(category.id(), prepared.upload(category.id()));
                    if (previous != null) {
                        previous.close();
                    }
                    this.atlasRevision++;
                }));
    }

    /**
     * Shows another style everywhere at once. Nothing on the stack moves: a style is
     * what the library offers, not what the skin is made of.
     */
    private void chooseStyle(SkinStyle chosen) {
        if (chosen == style) {
            return;
        }
        style = chosen;
        // Their pictures are filed by place in the list, and the lists have changed: no
        // picture for a moment rather than another outfit's.
        this.modelSprites = closed(this.modelSprites);
        closed(this.sprites.remove(LibraryPanel.OUTFIT_SHEET));
        this.library.showStyle();

        this.searchGeneration++;   // an answer on its way is about the other style
        this.searchPending = false;
        search();
    }

    private static CategorySprites closed(CategorySprites sheet) {
        if (sheet != null) {
            sheet.close();
        }
        return null;
    }

    // ------------------------------------------------------------------ searching

    /** Puts a query in the queue, restarting the wait. */
    private void queueSearch(String query) {
        this.query = query.trim();
        this.searchPending = !this.query.isEmpty();
        this.searchSince = System.currentTimeMillis();
    }

    /**
     * Asks the server what the query matches.
     *
     * <p>The panel can filter the catalogue it holds, and does while this is in flight,
     * but only on the labels the player's language shows. The server looks in the three
     * the catalogue carries at once, which is the whole reason this is a request: a
     * French name is unreachable from an English game otherwise.
     */
    private void search() {
        String asked = this.query;
        if (asked.isEmpty()) {
            return;
        }
        int generation = ++this.searchGeneration;

        McscApi.shared().search(asked, style, 0, SEARCH_PAGE_SIZE).whenComplete((results, failure) ->
                Minecraft.getInstance().execute(() -> {
                    if (this.closed || generation != this.searchGeneration) {
                        return;
                    }
                    if (failure != null) {
                        // No message: the panel is already showing what it could match on
                        // its own, and a red banner over a list that is not empty says
                        // the wrong thing.
                        MCSkinCreatorClient.LOGGER.warn("Searching for \"{}\" failed", asked, failure);
                        return;
                    }
                    this.library.setSearchResults(asked, results.hits());
                    relayout();
                }));
    }

    // ------------------------------------------------------------------ provenance

    /** The provenance sheet of an element, opened on what is known and filled in after. */
    private void openProvenance(ItemTile tile) {
        this.creditTile = tile;
        this.loadingCredit = !this.credits.containsKey(creditKey(tile));
        if (this.loadingCredit) {
            requestCredit(tile);
        }
        open(new TextWindow("window.mcskincreator.provenance", this::provenanceLines, this.window));
    }

    private static String creditKey(ItemTile tile) {
        return tile.category().id() + "/" + tile.item().id();
    }

    /**
     * Fetches what the catalogue cannot say: which starter models this element is a
     * piece of.
     *
     * <p>The work itself is already in the catalogue, which is why the sheet is readable
     * before this lands and why a failure here costs a line rather than the window.
     */
    private void requestCredit(ItemTile tile) {
        String key = creditKey(tile);
        McscApi.shared().credit(tile.category().id(), tile.item().id()).whenComplete((credit, failure) ->
                Minecraft.getInstance().execute(() -> {
                    if (this.closed) {
                        return;
                    }
                    if (failure != null) {
                        MCSkinCreatorClient.LOGGER.warn("Reading the provenance of {} failed", key, failure);
                    } else {
                        this.credits.put(key, credit);
                    }
                    if (this.creditTile != null && creditKey(this.creditTile).equals(key)) {
                        this.loadingCredit = false;
                        relayout();
                    }
                }));
    }

    /**
     * The provenance sheet.
     *
     * <p>Read again on every frame, so the models arrive in a window that is already
     * open. An element that names no work is not a fault and does not read as one: the
     * sheet says the provenance is not documented, which is an open question rather
     * than a silence.
     */
    private List<TextWindow.Line> provenanceLines() {
        ItemTile tile = this.creditTile;
        if (tile == null) {
            return List.of();
        }

        List<TextWindow.Line> lines = new ArrayList<>();
        lines.add(new TextWindow.Line(Component.translatable("provenance.mcskincreator.body",
                tile.label(), name(tile.category().name())), false));

        ItemCredit credit = this.credits.get(creditKey(tile));
        CatalogWork work = credit != null && credit.hasWork()
                ? credit.work()
                : catalog.workOf(tile.item());
        if (work.isEmpty()) {
            lines.add(TextWindow.Line.warning("provenance.mcskincreator.undocumented"));
        } else {
            lines.add(new TextWindow.Line(Component.translatable("provenance.mcskincreator.work",
                    work.title().isBlank() ? tile.label().getString() : work.title(),
                    work.author(), licenceName(work)), false));
            if (work.hasUrl()) {
                lines.add(new TextWindow.Line(Component.literal(work.url()), false));
            }
        }

        if (this.loadingCredit) {
            lines.add(TextWindow.Line.of("provenance.mcskincreator.loading"));
        } else if (credit != null) {
            lines.add(modelsLine(credit));
        }
        return lines;
    }

    /** Which starter models this element is a piece of, which says what to expect of it. */
    private TextWindow.Line modelsLine(ItemCredit credit) {
        if (credit.total() == 0) {
            return TextWindow.Line.of("provenance.mcskincreator.no_models");
        }
        String named = credit.models().stream()
                .map(model -> model.name().forLanguage(this.minecraft.options.languageCode))
                .collect(Collectors.joining(", "));
        int unnamed = credit.unnamedModels();
        Component text = unnamed == 0
                ? Component.translatable("provenance.mcskincreator.models", credit.total(), named)
                : Component.translatable("provenance.mcskincreator.models_more", credit.total(), named, unnamed);
        return new TextWindow.Line(text, false);
    }

    /**
     * A licence, named rather than spelled out.
     *
     * <p>The catalogue publishes a key ({@code cc-by}, {@code maison}…), which the site
     * translates. The mod translates the ones it knows and shows the key itself for one
     * it has never heard of, the same way an unknown region reads as its own name — a
     * licence added to the catalogue appears as something rather than as nothing.
     */
    private static Component licenceName(CatalogWork work) {
        if (work.licence().isBlank()) {
            return Component.translatable("licence.mcskincreator.unknown");
        }
        String key = "licence.mcskincreator." + work.licence();
        Component translated = Component.translatable(key);
        return translated.getString().equals(key) ? Component.literal(work.licence()) : translated;
    }

    /** What the library says when it has nothing to show, which is not always the same. */
    private Component libraryMessage() {
        if (!this.failure.getString().isEmpty()) {
            return this.failure;
        }
        return Component.translatable(this.loadingCatalog
                ? "library.mcskincreator.loading"
                : "library.mcskincreator.empty");
    }

    private static boolean notFound(Throwable failure) {
        ApiException refusal = refusal(failure);
        return refusal != null && refusal.isNotFound();
    }

    /** The server's own refusal inside a failure, or null if it never answered. */
    private static ApiException refusal(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ApiException api) {
                return api;
            }
        }
        return null;
    }

    /**
     * What to tell the player when the catalogue does not arrive.
     *
     * <p>The three cases call for different things from whoever reads them: a host that
     * never answered is a network or an address problem, a status is the server
     * declining, and a body that is not a catalogue means the address reached something
     * else entirely. Reporting all three as "unreachable" sends the reader looking at
     * their connection when the address is what is wrong.
     */
    private static Component catalogFailure(Throwable failure) {
        String address = McscApi.shared().baseUrl();
        ApiException refusal = refusal(failure);
        if (refusal != null) {
            return Component.translatable("library.mcskincreator.http_error", refusal.status(), address);
        }
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof CatalogFormatException) {
                return Component.translatable("library.mcskincreator.not_a_catalog", address);
            }
        }
        return Component.translatable("library.mcskincreator.unreachable", address);
    }

    // ------------------------------------------------------------------ windows

    private void open(ModalWindow opened) {
        this.painting.finish();
        if (this.window != null && this.window != opened) {
            this.window.dismissed();
        }
        if (this.window instanceof NewWindow) {
            // A player still being looked up is no longer wanted.
            this.players.leave();
        }
        this.window = opened;
        this.painting.setSuspended(opened != null);
        this.focused = null;
        this.stackPreview.leave();
        if (opened != null) {
            // A window reopened starts at the top of its scroll, never where it was left.
            opened.reset();
        }
        relayout();
        if (opened != null) {
            // After the layout, because the control it wants is one of the children the
            // layout just made.
            this.focused = opened.initialFocus();
        }
    }

    private void closeWindow() {
        ModalWindow previous = this.window;
        open(previous == null ? null : previous.returnsTo());
    }

    /**
     * "New": where to start from, over "My skins" when that is where it was asked for.
     *
     * <p>Nothing starts until something is chosen, and the skin being left is not lost: it
     * stays in "My skins" as it was.
     */
    private void openNew() {
        persistNow();
        if (this.skins == SkinsWindow.Library.LOADING) {
            // A new skin is filed under a name nobody else has, so the names are read now.
            loadSkins();
        }
        requestModelAtlases();
        refreshModelSprites();
        SkinProject blank = new SkinProject();
        blank.startFresh(catalog, this.minecraft.options.languageCode);
        for (Layer layer : blank.layers()) {
            catalog.category(((ElementLayer) layer).categoryId())
                    .filter(category -> this.requestedAtlases.add(category.id()))
                    .ifPresent(this::requestAtlas);
        }
        open(new NewWindow(this.players::state, this.players::picture,
                () -> blank.isEmpty() ? null : picture(blank.layers().get(0), blank, this.paintSprites),
                new NewWindow.Models(() -> this.library.browsed().models(), this::name,
                        () -> this.modelSprites, catalog::styles, () -> style, this::chooseStyle,
                        () -> catalog.isEmpty() ? libraryMessage() : null),
                new NewWindow.Actions(this::startBlank, this.players::find, this.players::start,
                        this.players::remove, this::chooseModel),
                this::pointAtStart, this.window instanceof SkinsWindow ? this.window : null));
        this.players.open();
        relayout();
    }

    private void pointAtStart(NewWindow.Start start) {
        String language = this.minecraft.options.languageCode;
        if (start instanceof NewWindow.Model model) {
            pointAtModel(model.model());
        } else if (start instanceof NewWindow.Player player && player.choice() != null) {
            this.stackPreview.point(player.key(), Component.literal(player.name()),
                    stack -> stack.startFrom(player.choice().layer(), player.choice().model()));
        } else if (start instanceof NewWindow.Blank) {
            this.stackPreview.point(start, Component.translatable("new.mcskincreator.blank"),
                    stack -> stack.startFresh(catalog, language));
        } else {
            this.stackPreview.leave();
        }
    }

    /**
     * Starts from a plain body. A project nobody has touched is that already, so it is kept
     * rather than filed away as an empty copy.
     *
     * <p>Without a catalogue there is no body to put on, and the stack starts empty: it can
     * still be drawn on, and an image imported.
     */
    private void startBlank() {
        open(null);
        onceNamesAreKnown(() -> {
            makeWay();
            String language = this.minecraft.options.languageCode;
            if (this.current == null || !untouched(language)) {
                openAsNewSkin(untitled(), () -> this.project.startFresh(catalog, language));
            }
            this.toasts.ok(Component.translatable("toast.mcskincreator.import_skin", this.current.name()));
            relayout();
        });
    }

    /**
     * Opens the catalogue's starter models.
     *
     * <p>Their pieces come from all over the library, so this is one of the two
     * gestures that fetch every category rather than the region on screen — there is no
     * way to show a model without the pixels it is made of. Atlas addresses carry the
     * hash of their own pixels and are kept, so it is paid once.
     */
    private void openModels() {
        // Choosing one files it under its own name, so the names already taken have to
        // be known by then: read once, the first time this screen needs them.
        if (this.skins == SkinsWindow.Library.LOADING) {
            loadSkins();
        }
        requestModelAtlases();
        refreshModelSprites();
        open(new ModelsWindow(() -> this.library.browsed().models(), this::name,
                () -> this.modelSprites, this::chooseModel, this::pointAtModel,
                catalog.styles(), () -> style, this::chooseStyle, null));
    }

    private void requestModelAtlases() {
        for (CatalogModel model : catalog.models()) {
            for (CatalogCategory category : catalog.categoriesOf(model)) {
                if (this.requestedAtlases.add(category.id())) {
                    requestAtlas(category);
                }
            }
        }
    }

    /** Whether every piece of every model has its pixels here. */
    private boolean modelAtlasesHere() {
        for (CatalogModel model : catalog.models()) {
            for (CatalogCategory category : catalog.categoriesOf(model)) {
                if (!this.sprites.containsKey(category.id())) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Starts a new skin from a starter model: the stack is replaced, the player model
     * with it, and the result goes into "My skins" at once under the model's name —
     * "Lumberjack (2)" when that name is taken. It then saves itself like any project
     * in progress.
     *
     * <p>The skin being edited is not touched. It is written down first and stays in
     * the library, which is why this is not an undoable step of it, any more than "New"
     * is: choosing a model used to replace the stack of the skin in progress, so its
     * entry in "My skins" was overwritten and only an undo, before closing the editor,
     * could bring it back. A project nobody has touched since "New" is reused rather
     * than left behind as an empty copy: it takes the model's name.
     */
    private void chooseModel(CatalogModel model) {
        open(null);
        if (this.skins.loading()) {
            // The names already taken are not known yet: loadSkins opens it.
            this.awaitedSkin = () -> chooseModel(model);
            return;
        }
        if (this.current == null) {
            applyReadyMade(model);
            return;
        }
        String language = this.minecraft.options.languageCode;
        if (new SkinProject().apply(model, catalog, language) == 0) {
            // Every piece named an element the catalogue has since dropped: nothing is
            // started, and the skin in progress stays what it was.
            this.toasts.failed("readymade", Component.translatable("toast.mcskincreator.model_empty"));
            return;
        }
        String name = openAsNewSkin(name(model.name()).getString(),
                () -> this.project.apply(model, catalog, language));
        this.toasts.succeeded("readymade");
        this.toasts.ok(Component.translatable("toast.mcskincreator.model_opened", name,
                this.project.layers().size()));
        relayout();
    }

    /**
     * Files what {@code fill} puts on the stack as a skin of its own, and makes it the
     * project in progress. The one being left is written down first.
     *
     * @return the name it got: {@code base}, numbered when it is taken
     */
    private String openAsNewSkin(String base, Runnable fill) {
        persistNow();
        boolean untouched = this.current != null && untouched(this.minecraft.options.languageCode);
        fill.run();
        this.history.clear();
        String name = SavedSkin.uniqueName(base, takenNames(untouched ? this.current.id() : null));
        if (untouched) {
            this.current = new SavedSkin(this.current.id(), name, this.current.at(), this.current.data());
            this.persisted = "";
            persistNow();
        } else {
            startProject(name);
        }
        return name;
    }

    /**
     * Dresses a character at random, in the style the library shows.
     *
     * <p>The skin being edited stays in "My skins" and the draw opens a new entry, as a
     * starter model does. Drawing again replaces a draw nobody has done anything with,
     * so looking for a good one leaves a single entry behind; an undo brings the
     * previous draw back.
     *
     * <p>The first one waits for the pixels of every model and outfit, see
     * {@link #awaitRandom}; the next ones are immediate.
     */
    private void drawRandom() {
        if (this.skins == SkinsWindow.Library.LOADING) {
            loadSkins();
        }
        if (this.randomSkin == null) {
            awaitRandom();
            return;
        }
        this.randomAwaited = false;
        if (this.skins.loading()) {
            // The names already taken are not known yet: loadSkins draws it.
            this.awaitedSkin = this::drawRandom;
            return;
        }
        String language = this.minecraft.options.languageCode;
        List<ElementLayer> drawn = this.randomSkin.draw(style, language, new Random());
        if (drawn.isEmpty()) {
            randomFailed();
            return;
        }
        if (this.current == null) {
            this.history.record();
            this.project.replaceLayers(drawn);
            relayout();
            return;
        }
        if (this.lastDraw != null && this.lastDraw.sameSkin(inProgress())) {
            this.history.record();
            this.project.replaceLayers(drawn);
        } else {
            String name = openAsNewSkin(
                    Component.translatable("project.mcskincreator.random").getString(),
                    () -> this.project.replaceLayers(drawn));
            this.toasts.ok(Component.translatable("toast.mcskincreator.model_opened", name, drawn.size()));
        }
        this.lastDraw = inProgress();
        relayout();
    }

    /**
     * Asks for the pixels a random skin is drawn from: every category the models and the
     * outfits are made of, as the models window does. Pressing the button again while they
     * are on their way changes nothing.
     */
    private void awaitRandom() {
        if (this.randomAwaited) {
            return;
        }
        this.randomAwaited = true;
        this.requestedAtlases.removeAll(this.failedAtlases);
        this.failedAtlases.clear();
        Set<String> needed = RandomSkin.categories(catalog);
        for (String id : needed) {
            catalog.category(id).filter(category -> this.requestedAtlases.add(category.id()))
                    .ifPresent(this::requestAtlas);
        }
        if (!this.sprites.keySet().containsAll(needed)) {
            this.toasts.ok(Component.translatable("toast.mcskincreator.random_preparing"));
        }
    }

    /**
     * Measures the models and the outfits once their pixels are all here, on another
     * thread. Looked at on every tick while a random skin is awaited, as an atlas lands
     * whenever it likes; the skin is drawn by the tick after.
     */
    private void measureForRandom() {
        if (!this.sprites.keySet().containsAll(RandomSkin.categories(catalog))) {
            return;
        }
        this.randomMeasuring = true;
        Catalog measured = catalog;
        // Copied, as for the ready-made pictures: the map is this screen's to change.
        Map<String, CategorySprites> atlases = Map.copyOf(this.sprites);
        CompletableFuture.supplyAsync(() -> new RandomSkin(measured,
                        (categoryId, atlasIndex) -> buffer(atlases.get(categoryId), atlasIndex)))
                .whenComplete((ready, failure) -> Minecraft.getInstance().execute(() -> {
                    this.randomMeasuring = false;
                    if (this.closed) {
                        return;
                    }
                    if (failure != null) {
                        MCSkinCreatorClient.LOGGER.warn("Measuring the models and outfits failed", failure);
                        randomFailed();
                        return;
                    }
                    this.randomSkin = ready;
                }));
    }

    /** Says that no random skin is coming, so that the button can be pressed again. */
    private void randomFailed() {
        this.randomAwaited = false;
        this.toasts.error(Component.translatable("toast.mcskincreator.random_failed"));
    }

    /** The project in progress with the stack as it is now, written down or not. */
    private SavedSkin inProgress() {
        return new SavedSkin(this.current.id(), this.current.name(), this.current.at(),
                JsonParser.parseString(ProjectJson.project(this.project)).getAsJsonObject());
    }

    /** Whether the stack is still the plain skin "New" starts from, with nothing done to it. */
    private boolean untouched(String language) {
        SkinProject fresh = new SkinProject();
        fresh.startFresh(catalog, language);
        // A layer the catalogue has dropped is not on the stack, and still in what is stored.
        return ProjectJson.project(fresh).equals(ProjectJson.project(this.project))
                && (this.current == null
                        || ProjectJson.layerCount(this.current.data()) == this.project.layers().size());
    }

    /** The names "My skins" already shows, but for the entry {@code exceptId}. */
    private List<String> takenNames(String exceptId) {
        List<String> names = new ArrayList<>();
        for (SavedSkin skin : library().skins()) {
            if (!skin.id().equals(exceptId)) {
                names.add(skin.name());
            }
        }
        return names;
    }

    /** Puts an outfit on over whatever is already worn. Also one history entry. */
    private void wear(CatalogModel outfit) {
        applyReadyMade(outfit);
    }

    private void applyReadyMade(CatalogModel entry) {
        this.history.record();
        int stacked = this.project.apply(entry, catalog, this.minecraft.options.languageCode);
        if (stacked == 0) {
            // Every piece named an element the catalogue has since dropped. A model has
            // emptied the stack all the same, so the column still has to follow.
            relayout();
            this.toasts.failed("readymade", Component.translatable("toast.mcskincreator.model_empty"));
            return;
        }
        this.toasts.succeeded("readymade");
        this.toasts.ok(Component.translatable(
                entry.kind() == CatalogModel.Kind.MODEL
                        ? "toast.mcskincreator.model_applied"
                        : "toast.mcskincreator.outfit_applied",
                name(entry.name()), stacked));
        relayout();
    }

    /**
     * Has a sheet of ready-made pictures redrawn when what it was drawn from has moved:
     * a new atlas, or the other player model. The drawing is done elsewhere and only
     * the upload comes back here — on a tick, never in a frame.
     *
     * <p>What the drawing reads is copied first: it runs on another thread, and the
     * map of atlases is this screen's to change under it.
     */
    private void refreshModelSprites() {
        List<CatalogModel> models = this.library.browsed().models();
        if (models.isEmpty() || !this.modelSheet.stale(stamp())) {
            return;
        }
        Catalog drawn = catalog;
        SkinStyle drawnStyle = style;
        Map<String, CategorySprites> atlases = Map.copyOf(this.sprites);
        boolean slim = this.project.isSlim();
        // A model carries its own skin, so nothing is stood under it.
        this.modelSheet.redraw(stamp(),
                blends -> blends.of(models, drawn, atlases::get, slim, null),
                sheet -> {
                    if (drawnStyle != style) {
                        sheet.close();
                        return;
                    }
                    closed(this.modelSprites);
                    this.modelSprites = sheet;
                });
    }

    private void refreshOutfitSprites() {
        List<CatalogModel> outfits = this.library.browsed().outfits();
        if (outfits.isEmpty() || !this.outfitSheet.stale(stamp())) {
            return;
        }
        Catalog drawn = catalog;
        SkinStyle drawnStyle = style;
        Map<String, CategorySprites> atlases = Map.copyOf(this.sprites);
        boolean slim = this.project.isSlim();
        // An outfit is clothes and nothing else: no body is stood under it, because the
        // first skin of the catalogue is a candy-pink one and showed through every picture.
        this.outfitSheet.redraw(stamp(),
                blends -> blends.of(outfits, drawn, atlases::get, slim, null),
                sheet -> {
                    if (drawnStyle != style) {
                        sheet.close();
                        return;
                    }
                    closed(this.sprites.put(LibraryPanel.OUTFIT_SHEET, sheet));
                });
    }

    /** What a sheet of ready-made pictures depends on: the atlases here, the model, the style. */
    private int stamp() {
        return (this.atlasRevision * 2 + (this.project.isSlim() ? 1 : 0)) * SkinStyle.values().length
                + style.ordinal();
    }

    /** The mod's mark, for the top bar and the export window's lead card. */
    private TopBar.Mark mark() {
        return new TopBar.Mark(Logo.texture(this.minecraft), Logo.size());
    }

    private void openAbout() {
        open(new AboutWindow(MCSkinCreatorClient.version(), "clixmods",
                ScreenCompat::openUri));
    }

    /**
     * The one door the library's foot still has.
     *
     * <p>About and the beta notice both hung here as well, and both were a second way
     * into a room the top bar already opens — the mark opens About, and the badge beside
     * it says beta. The legal notice went with them: it said what the mod is not, which
     * is About's job and is in About.
     */
    private void openFooterLink(String link) {
        if ("credits".equals(link)) {
            open(new CreditsWindow("window.mcskincreator.credits",
                    this::creditsNotice, this::creditsEntries, null));
            return;
        }
        openAbout();
    }

    /**
     * The credits of the skin on the model: one entry per work, in the order the works
     * first appear, each naming the elements that come from it.
     *
     * <p>Built from the catalogue rather than asked for, because the catalogue already
     * carries the table of works and which one every element points at — and because
     * the route that would group them for a whole stack is not part of the {@code v1}
     * contract, so a mod must not lean on it.
     *
     * <p>Elements the repository drew itself credit nobody outside it and are left out,
     * which is what the site does with them too.
     */
    private Component creditsNotice() {
        if (this.project.isEmpty()) {
            return Component.translatable("credits.mcskincreator.nothing_stacked");
        }
        return Component.translatable("credits.mcskincreator.body");
    }

    private List<CreditsWindow.Entry> creditsEntries() {
        Map<CatalogWork, List<String>> used = new LinkedHashMap<>();
        for (Layer layer : this.project.layers()) {
            CatalogItem item = layer instanceof ElementLayer element ? itemOf(element).orElse(null) : null;
            if (item == null || CatalogWork.IN_HOUSE.equals(item.credit())) {
                continue;
            }
            CatalogWork work = catalog.workOf(item);
            if (work.isEmpty()) {
                continue;
            }
            List<String> elements = used.computeIfAbsent(work, key -> new ArrayList<>());
            String element = layer.name().getString();
            if (!elements.contains(element)) {
                elements.add(element);
            }
        }

        List<CreditsWindow.Entry> entries = new ArrayList<>();
        for (Map.Entry<CatalogWork, List<String>> entry : used.entrySet()) {
            CatalogWork work = entry.getKey();
            entries.add(new CreditsWindow.Entry(work.author(), work.title(),
                    licenceName(work).getString(), work.url(), entry.getValue()));
        }
        return entries;
    }

    /** The catalogue entry a layer was stacked from, which it may have outlived. */
    private static Optional<CatalogItem> itemOf(ElementLayer layer) {
        return catalog.category(layer.categoryId()).flatMap(category -> category.items().stream()
                .filter(item -> item.id().equals(layer.itemId()))
                .findFirst());
    }

    // ------------------------------------------------------------------ the project in progress

    /**
     * The account's skin, read and waiting to be compared with the models.
     *
     * @param start       what the comparison is for: a first project, or a new one
     *                    because the account moved
     * @param fingerprint the account's skin, or null when it could not be read
     * @param address     where Mojang serves it, or empty
     * @param pixels      its pixels, or null when there is nothing to compare
     * @param previous    the project the account moved away from, on a change
     * @param since       when the wait began, so a missing atlas cannot hold it forever
     * @param revision    the stack's revision when the wait began: an edit made in the
     *                    meantime is the player's, and a model does not replace it
     */
    private record Settling(CurrentProject.Start start, String fingerprint, String address,
                            byte[] pixels, SavedSkin previous, long since, int revision) {
    }

    /**
     * Puts the project in progress back, then checks it still belongs with the account.
     *
     * <p>Once per opening, as soon as the catalogue is here: the project is read back
     * against it. The check runs behind the restored stack, so the editor opens on the
     * project straight away and only changes it when the account says it must.
     */
    private void beginSession() {
        if (this.sessionStarted) {
            return;
        }
        this.sessionStarted = true;

        CurrentProject.State state = CurrentProject.get();
        // A skin imported before the catalogue arrived is already the project in progress.
        if (this.current == null && state != null && state.project() != null) {
            resume(state.project());
        }
        this.checkRevision = this.project.revision();
        checkAccount(state);
    }

    /** Makes {@code skin} the project in progress and puts its stack on the model. */
    private void resume(SavedSkin skin) {
        int dropped = ProjectJson.read(skin.data(), this.project, catalog,
                this.minecraft.options.languageCode);
        this.history.clear();
        this.lastDraw = null;   // a draw opened again from the library was kept on purpose
        this.current = skin;
        // What was read, not what was stored: a layer the catalogue dropped is missing
        // from the stack, and writing the stack back unasked would drop it from the
        // stored copy too. Only an edit writes.
        this.persisted = ProjectJson.project(this.project);
        this.persistRevision = this.project.revision();
        this.persistPending = false;
        CurrentProject.setProject(skin);
        if (dropped > 0) {
            this.toasts.failed("skin_open",
                    Component.translatable("toast.mcskincreator.layers_dropped", dropped));
        }
        relayout();
    }

    /**
     * Reads what the account is wearing, and decides what that means for the project.
     *
     * <p>A skin this session put on the account is known without asking — and asking
     * would be wrong for a while, since Mojang goes on serving the old profile after an
     * upload. A skin whose address was already seen is known without downloading it.
     */
    private void checkAccount(CurrentProject.State state) {
        CurrentProject.Account known = state == null ? null : state.account();
        User user = this.minecraft.getUser();
        if (CurrentProject.appliedThisSession() || user == null) {
            decide(known == null ? null : known.fingerprint(), known == null ? "" : known.address(), null);
            return;
        }
        boolean needPixels = state == null || state.project() == null;
        UUID profileId = user.getProfileId();

        WornSkin.address(profileId).thenCompose(address -> {
            if (address.isEmpty()) {
                return CompletableFuture.completedFuture((Seen) null);
            }
            if (!needPixels && known != null && known.address().equals(address.get())) {
                return CompletableFuture.completedFuture(
                        new Seen(address.get(), null, known.fingerprint()));
            }
            return WornSkin.download(address.get()).thenApply(png -> new Seen(address.get(), png, null));
        }).whenComplete((seen, failure) -> Minecraft.getInstance().execute(() -> {
            if (this.closed) {
                return;
            }
            if (failure != null) {
                // Not knowing is never taken as a change: the project carries on, and the
                // next opening asks again.
                MCSkinCreatorClient.LOGGER.warn("Reading the account's skin failed", failure);
            }
            if (failure != null || seen == null) {
                decide(null, "", null);
                return;
            }
            if (seen.png() == null) {
                decide(seen.fingerprint(), seen.address(), null);
                return;
            }
            try {
                byte[] pixels = SkinPixels.rgba(seen.png());
                decide(pixels == null ? null : SkinPixels.fingerprint(pixels), seen.address(), pixels);
            } catch (IOException | RuntimeException cause) {
                MCSkinCreatorClient.LOGGER.warn("Unreadable skin on the account", cause);
                decide(null, "", null);
            }
        }));
    }

    /** What the profile said: the address, and either the pixels or who they are. */
    private record Seen(String address, byte[] png, String fingerprint) {
    }

    private void decide(String fingerprint, String address, byte[] pixels) {
        CurrentProject.State state = CurrentProject.get();
        CurrentProject.Start start = CurrentProject.decide(state, fingerprint);
        if (start == CurrentProject.Start.RESUME) {
            if (fingerprint != null) {
                CurrentProject.setAccount(new CurrentProject.Account(fingerprint, address));
            }
            return;
        }
        SavedSkin previous = start == CurrentProject.Start.CHANGED ? this.current : null;
        this.settling = new Settling(start, fingerprint, address, pixels, previous,
                System.currentTimeMillis(), this.checkRevision);
        if (pixels != null && !catalog.models().isEmpty()) {
            // The comparison is against the models' own pictures, which are made of
            // every category they borrow from.
            requestModelAtlases();
        }
        settle(System.currentTimeMillis());
    }

    /**
     * Starts the new project, once the models' pixels are here to compare with.
     *
     * <p>A skin that is exactly one of the catalogue's models opens as that model. Anything
     * else starts from a plain skin: it cannot be taken apart into layers, and editing it as
     * the one layer it is stays the player's choice, through the import window.
     */
    private void settle(long now) {
        Settling waiting = this.settling;
        boolean comparable = waiting.pixels() != null && !catalog.models().isEmpty();
        if (comparable && !modelAtlasesHere() && now - waiting.since() < MATCH_TIMEOUT_MS) {
            return;
        }
        this.settling = null;

        CatalogModel matched = null;
        if (comparable) {
            // Each model on the body it was drawn for, whatever the stack is on now.
            List<byte[]> pictures = new ReadyMadeSkins().of(catalog.models(), catalog,
                    this.sprites::get, false, null);
            matched = SkinPixels.match(catalog.models(), pictures, waiting.pixels()).orElse(null);
        }

        if (waiting.start() == CurrentProject.Start.CHANGED) {
            persistNow();
        }
        boolean edited = waiting.start() == CurrentProject.Start.FIRST
                && this.project.revision() != waiting.revision() && !this.project.isEmpty();
        if (!edited) {
            if (matched != null) {
                this.project.apply(matched, catalog, this.minecraft.options.languageCode);
            } else {
                this.project.startFresh(catalog, this.minecraft.options.languageCode);
            }
        }
        this.history.clear();
        startProject(matched != null ? name(matched.name()).getString() : untitled());
        if (waiting.fingerprint() != null) {
            CurrentProject.setAccount(new CurrentProject.Account(waiting.fingerprint(), waiting.address()));
        }
        relayout();

        if (waiting.start() == CurrentProject.Start.CHANGED) {
            open(skinChangedWindow(waiting.previous(), matched));
        } else if (matched != null) {
            this.toasts.ok(Component.translatable("toast.mcskincreator.model_recognised",
                    name(matched.name())));
        } else if (waiting.pixels() != null) {
            this.toasts.ok(Component.translatable("toast.mcskincreator.not_a_model"));
        }
    }

    /** Says what happened to the project the account moved away from, and why. */
    private TextWindow skinChangedWindow(SavedSkin previous, CatalogModel matched) {
        List<TextWindow.Line> lines = new ArrayList<>();
        lines.add(TextWindow.Line.warning("skin_changed.mcskincreator.what"));
        if (previous != null) {
            lines.add(new TextWindow.Line(Component.translatable("skin_changed.mcskincreator.kept",
                    previous.name()), false));
        }
        lines.add(matched != null
                ? new TextWindow.Line(Component.translatable("skin_changed.mcskincreator.model",
                        name(matched.name())), false)
                : TextWindow.Line.of("skin_changed.mcskincreator.fresh"));
        return new TextWindow("window.mcskincreator.skin_changed", lines, null);
    }

    /** The name a project gets before anyone gives it one. */
    private static String untitled() {
        return Component.translatable("project.mcskincreator.untitled").getString();
    }

    /**
     * Makes what is on the stack a new project in progress, under a new identifier, and
     * writes it down. The one it replaces stays where it was, in the library.
     */
    private void startProject(String name) {
        this.current = new SavedSkin(SavedSkin.newId(), name, System.currentTimeMillis(),
                JsonParser.parseString(ProjectJson.project(this.project)).getAsJsonObject());
        this.persisted = "";
        persistNow();
    }

    /**
     * Writes the project in progress down, here and in the library, if it changed.
     *
     * <p>Its date moves with it: in a library where every project is one entry and
     * saves itself, the date worth showing is when it last changed. An empty stack is
     * kept here but not sent, since there is no skin in it to store.
     */
    private void persistNow() {
        this.persistPending = false;
        if (this.current == null) {
            return;
        }
        this.persistRevision = this.project.revision();
        String document = ProjectJson.project(this.project);
        if (document.equals(this.persisted)) {
            return;
        }
        this.persisted = document;
        this.current = new SavedSkin(this.current.id(), this.current.name(), System.currentTimeMillis(),
                JsonParser.parseString(document).getAsJsonObject());
        CurrentProject.setProject(this.current);
        if (!this.project.isEmpty()) {
            upload(this.current);
        }
    }

    /**
     * Writes an entry into the library folder, off the render thread.
     *
     * <p>The list already read takes it at once: "My skins" reads the folder again, but
     * the other windows do not, and would hand out a name this entry has.
     */
    private void upload(SavedSkin skin) {
        if (this.skins != SkinsWindow.Library.LOADING) {
            this.skins = new SkinsWindow.Library(skin.filedIn(this.skins.skins()),
                    this.skins.loading(), this.skins.failure());
        }
        CompletableFuture.runAsync(() -> unchecked(() -> {
            this.skinLibrary.save(skin);
            return null;
        })).whenComplete((written, failure) -> {
            if (failure != null) {
                // The config file has it, and the next write tries again.
                MCSkinCreatorClient.LOGGER.warn("Keeping the project in progress in the library failed",
                        failure);
                return;
            }
            // Its picture is of the version before: drawn again for this one.
            Minecraft.getInstance().execute(() -> {
                if (!this.closed) {
                    requestSkinThumbnail(skin);
                }
            });
        });
    }

    /** The id of the project in progress, for the window that marks it. */
    private String currentId() {
        return this.current == null ? null : this.current.id();
    }

    // ------------------------------------------------------------------ the library

    /** Opens the saved skins, reading the library folder each time it is opened. */
    private void openSkins() {
        // An edit still waiting on its debounce is written first, so the row of the
        // project in progress shows it rather than the version before; its picture
        // follows once it has been drawn again.
        persistNow();
        open(new SkinsWindow(this::library, this::currentId, this.skinThumbnails,
                new SkinsWindow.Actions(this::openSavedSkin, this::openRename, this::duplicateSkin,
                        this::askDeleteSavedSkin, this::openNew, this::openImport,
                        this::openProjectName), this::pointAtSkin));
        loadSkins();
    }

    /**
     * The library as the window shows it: the project in progress first, as the editor
     * holds it — even with a write still on its way — then the others, most recently changed first.
     */
    private SkinsWindow.Library library() {
        SkinsWindow.Library state = this.skins;
        List<SavedSkin> shown = new ArrayList<>(state.skins().size() + 1);
        if (this.current != null) {
            shown.add(this.current);
        }
        state.skins().stream()
                .filter(skin -> this.current == null || !skin.id().equals(this.current.id()))
                .sorted(Comparator.comparingLong(SavedSkin::at).reversed())
                .forEach(shown::add);
        return new SkinsWindow.Library(shown, state.loading(), state.failure());
    }

    private void loadSkins() {
        this.skins = new SkinsWindow.Library(this.skins.skins(), true, Component.empty());
        CompletableFuture.supplyAsync(() -> unchecked(this.skinLibrary::list))
                .whenComplete((loaded, failure) -> Minecraft.getInstance().execute(() -> {
                    if (this.closed) {
                        return;
                    }
                    if (failure != null) {
                        MCSkinCreatorClient.LOGGER.warn("Reading the saved skins failed", failure);
                        this.skins = new SkinsWindow.Library(List.of(), false,
                                Component.translatable("skins.mcskincreator.read_failed"));
                        openAwaitedSkin();
                        relayout();
                        return;
                    }
                    this.skins = new SkinsWindow.Library(loaded, false, Component.empty());
                    loaded.forEach(this::requestSkinThumbnail);
                    if (this.window instanceof SkinsWindow) {
                        requestSkinAtlases(loaded);
                    }
                    if (this.current != null && !this.project.isEmpty()
                            && loaded.stream().noneMatch(skin -> skin.id().equals(this.current.id()))) {
                        // Only in the config file so far: it goes into the library now.
                        upload(this.current);
                    }
                    openAwaitedSkin();
                    relayout();
                }));
    }

    /**
     * Asks for the pixels the listed skins are made of, once and as the list opens, so
     * that pointing at one never waits on the network.
     */
    private void requestSkinAtlases(List<SavedSkin> listed) {
        for (SavedSkin skin : listed) {
            for (String id : ProjectJson.categories(skin.data())) {
                catalog.category(id).filter(category -> this.requestedAtlases.add(category.id()))
                        .ifPresent(this::requestAtlas);
            }
        }
    }

    private void openAwaitedSkin() {
        Runnable awaited = this.awaitedSkin;
        this.awaitedSkin = null;
        if (awaited != null) {
            awaited.run();
        }
    }

    /**
     * The front view of one saved skin.
     *
     * <p>Asked for once per version of an entry. The picture is kept beside the skin on
     * disk, so it is drawn once per version: here when every layer's pixels are here, and
     * through the API otherwise, which keeps nothing of it. An imported skin is a single
     * drawing layer, so its pixels never leave the machine for this.
     */
    private void requestSkinThumbnail(SavedSkin skin) {
        if (this.skinThumbnails.asked(skin.id(), skin.at())) {
            return;
        }
        Map<String, CategorySprites> atlases = Map.copyOf(this.sprites);
        CompletableFuture.supplyAsync(() -> unchecked(() -> this.skinLibrary.picture(skin.id())))
                .thenCompose(kept -> kept.isPresent()
                        ? CompletableFuture.completedFuture(kept.get())
                        : drawFrontView(skin, atlases)
                                .thenApply(png -> {
                                    try {
                                        this.skinLibrary.savePicture(skin.id(), png);
                                    } catch (IOException cause) {
                                        // Drawn again next time; not worth failing the row.
                                        MCSkinCreatorClient.LOGGER.warn("Could not keep the picture of {}",
                                                skin.id(), cause);
                                    }
                                    return png;
                                }))
                .whenComplete((png, failure) -> Minecraft.getInstance().execute(() -> {
                    if (this.closed || failure != null) {
                        if (failure != null) {
                            // A row without its picture is still a row one can open, and
                            // the next opening of the list asks again.
                            this.skinThumbnails.unask(skin.id(), skin.at());
                            MCSkinCreatorClient.LOGGER.warn("Reading the picture of {} failed",
                                    skin.id(), failure);
                        }
                        return;
                    }
                    if (!this.skinThumbnails.wanted(skin.id(), skin.at())) {
                        return;   // a newer version was asked for meanwhile
                    }
                    try {
                        this.skinThumbnails.put(skin.id(), png);
                    } catch (IOException | RuntimeException cause) {
                        MCSkinCreatorClient.LOGGER.warn("Unreadable picture for {}", skin.id(), cause);
                    }
                }));
    }

    private static CompletableFuture<byte[]> drawFrontView(SavedSkin skin,
                                                          Map<String, CategorySprites> atlases) {
        SkinProject stack = new SkinProject();
        int dropped = ProjectJson.read(skin.data(), stack, catalog, "");
        byte[] drawn = dropped > 0 ? null : FrontView.png(stack,
                (categoryId, atlasIndex) -> buffer(atlases.get(categoryId), atlasIndex), SkinThumbnails.SCALE);
        return drawn != null
                ? CompletableFuture.completedFuture(drawn)
                : McscApi.shared().frontView(skin.data().toString(), SkinThumbnails.SCALE);
    }

    /**
     * Opens a saved skin: it becomes the project in progress and its layers the stack,
     * and the sheet is composed as it is after any other change.
     *
     * <p>The project being left is written down first and stays in the library, so
     * opening another skin never costs the one being edited.
     */
    private void openSavedSkin(SavedSkin skin) {
        if (this.current != null && skin.id().equals(this.current.id())) {
            // Already the one on the stack.
            closeWindow();
            return;
        }
        persistNow();
        // Said rather than hidden when a layer is missing: the stack is short of
        // something the catalogue no longer carries, and a skin that opens with a layer
        // missing and no word about it reads as the mod losing it.
        this.toasts.succeeded("skin_open");
        resume(skin);
        closeWindow();

    }

    /**
     * Asks before removing a saved skin, unless shift is held: a deliberate press that
     * says it does not want the question. Read when the button is released, which is
     * when it fires, since a modifier is not part of a mouse event.
     */
    private void askDeleteSavedSkin(SavedSkin skin) {
        if (ScreenCompat.hasShiftDown()) {
            deleteSavedSkin(skin);
            return;
        }
        open(new ConfirmWindow("window.mcskincreator.delete_skin", List.of(
                new TextWindow.Line(Component.translatable("delete_skin.mcskincreator.what", skin.name()), false),
                TextWindow.Line.warning("delete_skin.mcskincreator.irreversible"),
                TextWindow.Line.of("delete_skin.mcskincreator.shortcut")),
                () -> Component.translatable("delete_skin.mcskincreator.confirm"),
                () -> true, () -> deleteSavedSkin(skin), this.window));
    }

    private void deleteSavedSkin(SavedSkin skin) {
        if (this.current != null && skin.id().equals(this.current.id())) {
            // There is always a project in progress; the window offers no cross for it.
            return;
        }
        CompletableFuture.runAsync(() -> unchecked(() -> {
            this.skinLibrary.delete(skin.id());
            return null;
        })).whenComplete((ignored, failure) -> Minecraft.getInstance().execute(() -> {
            if (this.closed) {
                return;
            }
            if (failure != null) {
                MCSkinCreatorClient.LOGGER.warn("Deleting {} failed", skin.id(), failure);
                this.toasts.failed("skins", Component.translatable("toast.mcskincreator.skin_delete_failed"));
                return;
            }
            this.toasts.succeeded("skins");
            this.skinThumbnails.forget(skin.id());
            loadSkins();
        }));
    }

    /**
     * After an undo or a redo, from the bar or the keyboard. The stack is now copies of
     * the layers it held, so a colour window still open would go on recolouring one that
     * is no longer in it — every change after the undo silently lost. It closes instead.
     */
    private void historyMoved() {
        if (this.window instanceof ColorWindow color && color.ofLayer()) {
            closeWindow();
        } else {
            relayout();
        }
    }

    private void openColor(ElementLayer layer, String key) {
        open(new ColorWindow(this.project, this.history, layer, key, this.painting.recent()));
    }

    /** Asks for a new name, then gives the library back. */
    private void openRename(SavedSkin skin) {
        // Nothing to undo on cancel: the window's own close already gives the library
        // back, and closing twice would take it away with it.
        open(new NameWindow("window.mcskincreator.rename", skin.name(),
                name -> renameSkin(skin, name), () -> { }, this.window));
    }

    /**
     * Renames an entry. The project in progress is renamed where the editor holds it,
     * and written down from there; any other entry is written back as it was, under its
     * new name.
     */
    private void renameSkin(SavedSkin skin, String name) {
        if (this.current != null && skin.id().equals(this.current.id())) {
            // An edit still waiting on its debounce goes with the new name, not after it.
            persistNow();
            this.current = new SavedSkin(this.current.id(), name, System.currentTimeMillis(),
                    this.current.data());
            CurrentProject.setProject(this.current);
            if (!this.project.isEmpty()) {
                upload(this.current);
            }
            relayout();
            return;
        }
        store(skin.renamedTo(name), null);
    }

    /**
     * Files a copy of an entry beside it, under "(copy)": the way to put a version
     * aside before editing it further. The copy is not opened — the one being worked on
     * stays the one on the editor.
     */
    private void duplicateSkin(SavedSkin skin) {
        SavedSkin source = skin;
        if (this.current != null && skin.id().equals(this.current.id())) {
            // What the editor holds, not what the last write carried.
            persistNow();
            source = this.current;
        }
        String name = Component.translatable("skins.mcskincreator.copy_name", source.name()).getString();
        store(new SavedSkin(SavedSkin.newId(), name, System.currentTimeMillis(), source.data().deepCopy()),
                Component.translatable("toast.mcskincreator.skin_duplicated", name));
    }

    /** Writes an entry to the library, then reads the library again. */
    private void store(SavedSkin skin, Component done) {
        CompletableFuture.runAsync(() -> unchecked(() -> {
            this.skinLibrary.save(skin);
            return null;
        })).whenComplete((ignored, failure) -> Minecraft.getInstance().execute(() -> {
            if (this.closed) {
                return;
            }
            if (failure != null) {
                MCSkinCreatorClient.LOGGER.warn("Saving \"{}\" failed", skin.name(), failure);
                this.toasts.failed("skins", Component.translatable("toast.mcskincreator.skin_save_failed"));
                return;
            }
            this.toasts.succeeded("skins");
            if (done != null) {
                this.toasts.ok(done);
            }
            loadSkins();
        }));
    }

    private interface IoSupplier<T> {
        T get() throws IOException;
    }

    /** Carries a checked failure through a {@link CompletableFuture} stage. */
    private static <T> T unchecked(IoSupplier<T> supplier) {
        try {
            return supplier.get();
        } catch (IOException cause) {
            throw new UncheckedIOException(cause);
        }
    }

    // ------------------------------------------------------------------ importing a skin

    /** Opens the import window, over "My skins" when that is where it was asked for. */
    private void openImport() {
        if (this.skins == SkinsWindow.Library.LOADING) {
            // A new skin is filed under a name nobody else has, so the names are read now.
            loadSkins();
        }
        open(this.importer.window(this::importAsLayer, this::importAsSkin,
                this.window instanceof SkinsWindow ? this.window : null));
    }

    /**
     * A file dropped on the game's window. Wherever the editor is, it goes to the import
     * window: one gesture, and what to do with the skin is asked there.
     */
    @Override
    public void onFilesDrop(List<Path> files) {
        if (this.importer == null || files.isEmpty()) {
            return;
        }
        if (files.size() > 1) {
            this.toasts.error(Component.translatable("toast.mcskincreator.import_one"));
            return;
        }
        if (!(this.window instanceof ImportWindow)) {
            openImport();
        }
        this.importer.choose(files.get(0));
    }

    /** Lays the skin on top of the stack, which is one undoable step like any other layer. */
    private void importAsLayer(ImportWindow.Choice choice) {
        if (this.project.isFull()) {
            this.toasts.error(Component.translatable("toast.mcskincreator.full"));
            return;
        }
        this.history.record();
        this.project.addAboveSelected(choice.layer());
        open(null);
        this.toasts.ok(Component.translatable("toast.mcskincreator.import_layer"));
    }

    /**
     * Files the skin in "My skins" under its file's or its player's name and opens it. The skin being
     * edited stays there as it was left, so this is no undoable step of it.
     */
    private void importAsSkin(ImportWindow.Choice choice) {
        open(null);
        onceNamesAreKnown(() -> openImported(choice));
    }

    private void onceNamesAreKnown(Runnable opening) {
        if (this.skins.loading()) {
            this.awaitedSkin = opening;
        } else {
            opening.run();
        }
    }

    /** Before a file replaces the stack: what was on it, or about to be, is put away. */
    private void makeWay() {
        // The player has said what to edit: a comparison still running with the account's
        // skin must not start something else over it.
        if (this.settling != null && this.settling.fingerprint() != null) {
            CurrentProject.setAccount(new CurrentProject.Account(
                    this.settling.fingerprint(), this.settling.address()));
        }
        this.settling = null;
        // With no catalogue yet, the project in progress was never put back on the stack. It
        // is about to be replaced, so it goes into the library if it is not there already.
        CurrentProject.State left = CurrentProject.get();
        if (this.current == null && left != null && left.project() != null
                && this.skins.skins().stream().noneMatch(skin -> skin.id().equals(left.project().id()))) {
            upload(left.project());
        }
    }

    private void openImported(ImportWindow.Choice choice) {
        makeWay();
        String name = openAsNewSkin(choice.name().isEmpty() ? untitled() : choice.name(),
                () -> this.project.startFrom(choice.layer(), choice.model()));
        this.toasts.ok(Component.translatable("toast.mcskincreator.import_skin", name));
        relayout();
    }

    /**
     * Opens a project file as a new skin of "My skins", like an imported picture.
     *
     * @return why it cannot be opened, or null when it is
     */
    private Component openProject(SkinImporter.Project file) {
        if (catalog.isEmpty() && ProjectFile.needsCatalog(file.document())) {
            return Component.translatable("project.mcskincreator.refused_early");
        }
        open(null);
        onceNamesAreKnown(() -> fileProject(file));
        return null;
    }

    /**
     * Files the document as it was read, not as the stack can hold it: a layer whose element
     * the catalogue has dropped stays in the entry until the skin is edited, as it does in
     * any saved skin.
     */
    private void fileProject(SkinImporter.Project file) {
        makeWay();
        persistNow();
        boolean untouched = this.current != null && untouched(this.minecraft.options.languageCode);
        String id = untouched ? this.current.id() : SavedSkin.newId();
        String name = SavedSkin.uniqueName(file.name().isEmpty() ? untitled() : file.name(), takenNames(id));
        SavedSkin opened = new SavedSkin(id, name, System.currentTimeMillis(), file.document());
        this.toasts.succeeded("skin_open");
        resume(opened);
        upload(opened);
        this.toasts.ok(Component.translatable("toast.mcskincreator.import_skin", name));
    }

    /** Asks what to call the file of the skin being edited, then gives the library back. */
    private void openProjectName() {
        persistNow();
        if (this.current == null || ProjectJson.layerCount(this.current.data()) == 0) {
            this.toasts.error(Component.translatable("toast.mcskincreator.nothing_to_export"));
            return;
        }
        open(new NameWindow("window.mcskincreator.save_project", this.current.name(),
                Component.translatable("skins.mcskincreator.save_file.hint"),
                this::saveProject, () -> { }, this.window));
    }

    private void saveProject(String name) {
        Path folder = Export.folder(this.minecraft);
        String json = ProjectJson.file(this.current.data(), catalog);
        CompletableFuture.supplyAsync(() -> unchecked(() -> ProjectFile.write(folder, name, json)))
                .whenComplete((written, failure) -> Minecraft.getInstance().execute(() -> {
                    if (this.closed) {
                        return;
                    }
                    if (failure != null) {
                        MCSkinCreatorClient.LOGGER.warn("Could not save the project file", failure);
                        this.toasts.error(Component.translatable("toast.mcskincreator.export_failed"));
                        return;
                    }
                    this.lastDraw = null;
                    this.toasts.ok(Component.translatable("toast.mcskincreator.project_saved",
                            written.getFileName().toString()));
                }));
    }

    private void openExport() {
        List<CardWindow.Card> cards = new ArrayList<>();
        cards.add(new CardWindow.Card("export.mcskincreator.file",
                "export.mcskincreator.file_detail", this::openExportName));
        cards.add(new CardWindow.Card("export.mcskincreator.front",
                "export.mcskincreator.front_detail", this::openFrontViewName));
        cards.addAll(this.pictures.cards());

        // Applying is what the window is for, so it leads, green and with the mark; the
        // files are the way round it, under a divider. Without a signed-in session there
        // is no token, so the lead is left out rather than shown refusing — and a note
        // takes its place saying why, because a choice that silently disappears is one
        // nobody can ask about.
        boolean canApply = AccountSkin.available(this.minecraft);
        cards.add(new CardWindow.Card("export.mcskincreator.folder",
                "export.mcskincreator.folder_detail", this::openExportFolder));
        CardWindow.Lead lead = canApply
                ? new CardWindow.Lead(new CardWindow.Card("export.mcskincreator.account",
                        "export.mcskincreator.account_detail", this::openApply), this::mark)
                : null;
        open(new CardWindow("window.mcskincreator.export", lead, cards,
                canApply ? null : Component.translatable("export.mcskincreator.no_session"),
                Component.translatable("export.mcskincreator.or_file"), null));
    }

    /** What the exported pictures are made from: the skin, and how the scene shows it. */
    private PictureExports.Host pictureHost() {
        return new PictureExports.Host() {
            @Override
            public byte[] composed() {
                return SkinCreatorScreen.this.composed;
            }

            @Override
            public boolean slim() {
                return SkinCreatorScreen.this.project.isSlim();
            }

            @Override
            public ScenePose pose() {
                return SkinCreatorScreen.this.scene.pose();
            }

            @Override
            public float turn() {
                return SkinCreatorScreen.this.scene.turn();
            }

            @Override
            public ModalWindow window() {
                return SkinCreatorScreen.this.window;
            }

            @Override
            public void open(ModalWindow opened) {
                SkinCreatorScreen.this.open(opened);
            }

            @Override
            public void relayout() {
                SkinCreatorScreen.this.relayout();
            }
        };
    }

    /**
     * What applying to the account does, said before it is done rather than after.
     *
     * <p>The propagation notice is the one that earns its place: the profile CDN takes
     * its time, so other players see the new skin a minute or more after the player does.
     */
    private void openApply() {
        open(new ConfirmWindow("window.mcskincreator.apply", List.of(
                TextWindow.Line.of("apply.mcskincreator.what"),
                TextWindow.Line.of("apply.mcskincreator.model"),
                TextWindow.Line.warning("apply.mcskincreator.propagation")),
                () -> Component.translatable("apply.mcskincreator.confirm"),
                () -> true, this::applyToAccount, null));
    }

    /**
     * Puts the composed sheet on the player and queues it for the account.
     *
     * <p>What goes up is the sheet the server composed — the same bytes an export writes
     * out — so what lands on the account is what was on the model, and never the single
     * layer the preview stands in with while a composition is on its way.
     *
     * <p>The player wears it at once; the upload is {@link AccountSkin}'s to send in the
     * background, once Mojang's rate limit allows, and nothing here waits for it.
     */
    private void applyToAccount() {
        if (this.composed == null) {
            this.toasts.error(Component.translatable("toast.mcskincreator.nothing_to_apply"));
            return;
        }
        byte[] sheet = this.composed;
        SkinModel model = this.project.model();
        try {
            AccountSkin.apply(this.minecraft, sheet, model);
        } catch (RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Queueing the skin for the account failed", cause);
            this.toasts.error(Component.translatable("toast.mcskincreator.apply_failed"));
            return;
        }
        wearLocally(sheet, model);
        this.toasts.ok(Component.translatable("toast.mcskincreator.applied"));
        this.lastDraw = null;
        // The project is what was applied: it is written down now rather than after
        // the debounce, so the library shows it as it went up.
        persistNow();
    }

    /**
     * Wears the applied skin, so the player sees it now rather than once Mojang has
     * handed it out.
     *
     * <p>A failure here costs the immediacy and nothing else: the account still gets the
     * skin, and the game will draw it on its own when it next starts.
     */
    private void wearLocally(byte[] sheet, SkinModel model) {
        User user = Minecraft.getInstance().getUser();
        if (user == null) {
            return;
        }
        try {
            AppliedSkin.wear(user.getProfileId(), sheet, model);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Wearing the applied skin locally failed", cause);
        }
        // The account now wears what the mod sent, so the next opening must not take
        // it for a change made somewhere else.
        try {
            byte[] pixels = SkinPixels.rgba(sheet);
            if (pixels != null) {
                CurrentProject.markApplied(SkinPixels.fingerprint(pixels));
            }
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Reading back the applied skin failed", cause);
        }
    }

    private void openExportFolder() {
        if (!Export.openFolder(this.minecraft)) {
            this.toasts.failed(Export.KIND,
                    Component.translatable("toast.mcskincreator.folder_failed"));
        }
    }

    private void openExportName() {
        open(new NameWindow("window.mcskincreator.name", "skin",
                Component.translatable("export.mcskincreator.name_hint"),
                this::exportTo, this::closeWindow, null));
    }

    private void openFrontViewName() {
        open(new NameWindow("window.mcskincreator.name", "skin-front",
                Component.translatable("export.mcskincreator.name_hint"),
                this::exportFrontView, this::closeWindow, null));
    }

    private void exportTo(String name) {
        if (this.composed == null) {
            this.toasts.failed(Export.KIND,
                    Component.translatable("toast.mcskincreator.nothing_to_export"));
            return;
        }
        write(this.composed, name);
    }

    /**
     * Writes out the character seen from the front rather than the sheet.
     *
     * <p>A skin file is for installing and this is for looking at, which is why it is
     * worth its own round trip: {@code POST /thumbnails} draws the whole figure
     * standing, at whole texels, and the mod has nothing that renders one.
     */
    private void exportFrontView(String name) {
        if (this.project.isEmpty()) {
            this.toasts.failed(Export.KIND,
                    Component.translatable("toast.mcskincreator.nothing_to_export"));
            return;
        }

        McscApi.shared().frontView(ProjectJson.project(this.project), FRONT_VIEW_SCALE)
                .whenComplete((png, failure) -> Minecraft.getInstance().execute(() -> {
                    if (this.closed) {
                        return;
                    }
                    if (failure != null) {
                        MCSkinCreatorClient.LOGGER.warn("Drawing the front view failed", failure);
                        this.toasts.failed(Export.KIND,
                                Component.translatable("toast.mcskincreator.export_failed"));
                        return;
                    }
                    write(png, name);
                }));
    }

    private void write(byte[] png, String name) {
        Path written = Export.write(this.minecraft, png, name);
        if (written == null) {
            this.toasts.failed(Export.KIND, Component.translatable("toast.mcskincreator.export_failed"));
            return;
        }
        this.toasts.succeeded(Export.KIND);
        this.toasts.ok(Component.translatable("toast.mcskincreator.exported",
                written.getFileName().toString()));
        this.lastDraw = null;
        persistNow();
    }

    // ------------------------------------------------------------------ drawing

    /**
     * Vanilla's backdrop, except when the point is to see through it.
     *
     * <p>Vanilla draws a blurred copy of what is behind a screen and then the tiled menu
     * background over it. That is the ground the editor stands on and it stays — a
     * resource pack chose it. It is fatal, though, to a camera that is looking <em>at</em>
     * what is behind: the in-game view came out blurred and then hidden altogether. So
     * the one case where it is skipped is the one where the world is the picture.
     *
     * <p>The name is the one 26.x gave it, so the override is versioned rather than
     * shared. From 26.4 the graphics object carries the mouse and the partial tick.
     */
    //? if >=26.4 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        if (this.chrome == null || !this.chrome.scene().showsWorld()) {
            super.extractBackground(graphics);
        }
    }
    *///?} elif >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (this.chrome == null || !this.chrome.scene().showsWorld()) {
            super.extractBackground(graphics, mouseX, mouseY, delta);
        }
    }
    *///?} elif >=1.20.2 {
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (this.chrome == null || !this.chrome.scene().showsWorld()) {
            super.renderBackground(graphics, mouseX, mouseY, delta);
        }
    }
    //?} else {
    /*@Override
    public void renderBackground(GuiGraphics graphics) {
        if (this.chrome == null || !this.chrome.scene().showsWorld()) {
            super.renderBackground(graphics);
        }
    }
    *///?}

    //? if >=26.4 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        paint(new GameCanvas(graphics, this.font), graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
    }
    *///?} elif >=26.1 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        paint(new GameCanvas(graphics, this.font), mouseX, mouseY, delta);
    }
    *///?} elif >=1.20.2 {
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        paint(new GameCanvas(graphics, this.font), mouseX, mouseY, delta);
    }
    //?} else {
    /*// 1.20.1 leaves the backdrop to the screen: render draws the widgets and nothing
    // under them.
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
        paint(new GameCanvas(graphics, this.font), mouseX, mouseY, delta);
    }
    *///?}

    private void paint(GameCanvas canvas, int mouseX, int mouseY, float delta) {
        List<Element> targets = targets();
        // An open menu owns the pointer. Everything under it is drawn as though the
        // pointer were not there at all, or the layer row behind the menu lights up,
        // offers its tooltip and takes the model's gaze with it.
        boolean blocked = false;
        for (Element element : targets) {
            blocked |= element.overlayActive();
        }
        Paint paint = new Paint(canvas, mouseX, mouseY, System.currentTimeMillis(),
                this.focused, blocked);
        if (this.painting.frame()) {
            // The stroke has the model: a pulse still fading would put the old sheet back.
            this.highlight.drop();
            this.highlighting = false;
        } else {
            applyHighlight(paint.time());
        }

        this.chrome.draw(paint, delta);

        if (this.window != null) {
            canvas.startAbove();
            this.window.draw(paint, this.width, this.height);
        }

        // Overlays go over their own panel or window and take clicks before it, which is what
        // keeps an open menu from being painted over by the strip it belongs to.
        for (Element element : targets) {
            if (element.overlayActive()) {
                canvas.startAbove();
                element.drawOverlay(paint.unblocked());
            }
        }

        // Never while another window has the keyboard: the cursor is the system's, not ours.
        canvas.resizeCursor(this.minecraft.isWindowActive() && PanelEdge.pointedAt(targets, paint));

        this.toasts.draw(canvas, this.width, this.height, paint.time());
        drawTooltip(paint);
        this.typing.follow(typingTarget());
    }

    private void drawTooltip(Paint paint) {
        if (paint.blocked()) {
            // The pointer is on an open menu; whatever it happens to be over has
            // nothing to say about it.
            return;
        }
        for (Element element : targets()) {
            if (element.contains(paint.mouseX(), paint.mouseY()) && !element.tooltip().isEmpty()) {
                paint.canvas().tooltip(element.tooltip(), paint.mouseX(), paint.mouseY());
                return;
            }
        }
    }

    // ------------------------------------------------------------------ input

    /**
     * Everything that can be clicked or focused right now, front to back.
     *
     * <p>A window takes the whole screen while it is open, so nothing under it is in
     * the list at all — not merely covered, but genuinely out of reach.
     */
    private List<Element> targets() {
        List<Element> targets = new ArrayList<>();
        if (this.window != null) {
            targets.addAll(this.window.children());
            if (this.window instanceof SideWindow) {
                targets.addAll(this.scene.controls());
                targets.add(this.scene);
            }
            return targets;
        }
        targets.addAll(this.chrome.targets());
        return targets;
    }

    // The game's input events, under the two signatures they have had: one event object
    // from 1.21.9, the coordinates and the button as separate arguments before it. Each
    // pair answers the same handler below, which is where the editor's input lives.

    //? if >=1.21.9 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        return press(event.x(), event.y(), event.button());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return drag(event.x(), event.y(), event.button(), dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return release(event.x(), event.y(), event.button());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return keyDown(event.key(), event.modifiers(), () -> super.keyPressed(event));
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        keyUp(event.key());
        return super.keyReleased(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return typed(event.codepoint(), () -> super.charTyped(event));
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return press(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return drag(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return release(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        return keyDown(key, modifiers, () -> super.keyPressed(key, scancode, modifiers));
    }

    @Override
    public boolean keyReleased(int key, int scancode, int modifiers) {
        keyUp(key);
        return super.keyReleased(key, scancode, modifiers);
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        return typed(character, () -> super.charTyped(character, modifiers));
    }
    *///?}

    //? if >=1.20.2 {
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return scroll(mouseX, mouseY, scrollY);
    }
    //?} else {
    /*@Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        return scroll(mouseX, mouseY, scrollY);
    }
    *///?}

    private boolean press(double mouseX, double mouseY, int button) {
        List<Element> targets = targets();

        for (Element element : targets) {
            if (!element.overlayActive()) {
                continue;
            }
            if (element instanceof Dropdown<?> dropdown
                    && dropdown.overlayMouseDown(mouseX, mouseY, new GameCanvas(null, this.font))) {
                relayout();
                return true;
            }
            if (element.overlayContains(mouseX, mouseY)) {
                return true;
            }
        }

        if (this.window != null && this.window.pressOutside(mouseX, mouseY)) {
            return true;
        }

        for (Element element : targets) {
            if (element.mouseDown(mouseX, mouseY, button)) {
                if (element.clickSound()) {
                    playClick();
                }
                this.pressed = element;
                this.focused = element.focusable() ? element : null;
                blurEverythingBut(targets, element);
                return true;
            }
        }

        // The rail of an open window is not one of its children: the window draws it
        // itself, so the press has to be offered to the window before it counts as
        // having landed on nothing.
        if (this.window != null && this.window.barMouseDown(mouseX, mouseY)) {
            this.focused = null;
            blurEverythingBut(targets, null);
            relayout();
            return true;
        }

        // A press that landed on nothing still takes the focus off whatever had it.
        this.focused = null;
        blurEverythingBut(targets, null);
        return true;
    }

    /** The game's own button click, so the editor answers a press the way every menu does. */
    private void playClick() {
        // A pitch of 1, which 26.4 made the default and no longer takes on its own.
        //? if >=26.4 {
        /*this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
        *///?} else {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        //?}
    }

    private static void blurEverythingBut(List<Element> targets, Element keep) {
        for (Element element : targets) {
            if (element != keep) {
                element.blur();
            }
        }
    }

    private boolean drag(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.window != null && this.window.draggingBar()) {
            if (this.window.barMouseDrag(mouseY)) {
                // The body's controls are placed at the offset they were laid out at,
                // so moving the rail is what moves them.
                relayout();
            }
            return true;
        }
        if (this.pressed != null) {
            this.pressed.mouseDrag(mouseX, mouseY, dragX, dragY, button);
            for (Panel band : bands()) {
                if (band != this.pressed) {
                    band.mouseDrag(mouseX, mouseY, dragX, dragY, button);
                }
            }
            return true;
        }
        for (Element element : targets()) {
            element.mouseDrag(mouseX, mouseY, dragX, dragY, button);
        }
        return true;
    }

    /**
     * The bands that own gestures of their own.
     *
     * <p>A gesture can belong to a band rather than to what was pressed: a layer row is
     * taken hold of by its grip, and it is the band that reorders the stack around it.
     * So a band hears the drag and the release whatever they started on, and ignores
     * the ones that are not its own.
     */
    private List<Panel> bands() {
        List<Panel> bands = new ArrayList<>();
        if (this.library.visible()) {
            bands.add(this.library);
        }
        if (this.layers.visible()) {
            bands.add(this.layers);
        }
        return bands;
    }

    private boolean release(double mouseX, double mouseY, int button) {
        if (this.window != null && this.window.releaseClosesWindow(mouseX, mouseY)) {
            // Only when the gesture started on the backdrop: otherwise selecting text
            // in a field and letting go outside would close the window and lose it.
            closeWindow();
            return true;
        }
        if (this.window != null) {
            this.window.barMouseUp();
        }
        if (this.pressed != null) {
            this.pressed.mouseUp(mouseX, mouseY, button);
            for (Panel band : bands()) {
                if (band != this.pressed) {
                    band.mouseUp(mouseX, mouseY, button);
                }
            }
            this.pressed = null;
            return true;
        }
        for (Element element : targets()) {
            element.mouseUp(mouseX, mouseY, button);
        }
        return true;
    }

    private boolean scroll(double mouseX, double mouseY, double scrollY) {
        if (this.window instanceof SideWindow<?> side && side.overScene(mouseX, mouseY)) {
            return this.scene.scroll(mouseX, mouseY, scrollY);
        }
        if (this.window != null) {
            if (!this.window.scroll(scrollY)) {
                return false;
            }
            relayout();
            return true;
        }
        for (Element element : targets()) {
            if (element.overlayActive()) {
                // The wheel belongs to whatever is open over the screen, not to the
                // column it happens to be floating above.
                element.overlayScroll(scrollY);
                return true;
            }
        }
        if (this.library.visible() && this.library.scroll(mouseX, mouseY, scrollY)) {
            return true;
        }
        if (this.layers.visible() && this.layers.scroll(mouseX, mouseY, scrollY)) {
            return true;
        }
        // Last, so a list under the pointer keeps its own wheel: the scene is the
        // whole middle column, and it would otherwise swallow every scroll over it.
        return this.scene.scroll(mouseX, mouseY, scrollY);
    }

    /** {@code unhandled} is the game's own answer, for a key the editor has no use for. */
    private boolean keyDown(int key, int modifiers, BooleanSupplier unhandled) {
        boolean control = (modifiers & InputConstants.MOD_CONTROL) != 0;
        //? if >=1.21.9 {
        boolean shift = (modifiers & InputConstants.MOD_SHIFT) != 0;
        //?} else {
        /*// InputConstants names the shift bit from 1.21.9 on; before it, the bit is GLFW's
        // own, and GLFW is what those versions run on.
        boolean shift = (modifiers & org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT) != 0;
        *///?}

        if (typingTarget() != null && typingTarget().keyDown(key, modifiers)) {
            return true;
        }
        if (control || key == InputConstants.KEY_ESCAPE) {
            // What these do is done to the project, and a stroke is not in it until it ends.
            this.painting.finish();
        }
        TextureEditor texture = this.window == null ? this.scene.texture() : null;
        if (key == InputConstants.KEY_SPACE && !typing() && texture != null && texture.spaceDown()) {
            // Over the sheet, space is the hand, whichever button was pressed last.
            return true;
        }
        if (this.focused != null && this.focused.keyDown(key, modifiers)) {
            return true;
        }

        if (key == InputConstants.KEY_ESCAPE) {
            // Escape unwinds one layer at a time: an open menu, then the window, then
            // the screen. Closing the window under an open menu loses whatever was in it.
            for (Element element : targets()) {
                if (element.overlayActive()) {
                    element.closeOverlay();
                    return true;
                }
            }
            if (this.window != null) {
                closeWindow();
                return true;
            }
            leave();
            return true;
        }

        if (key == InputConstants.KEY_TAB) {
            moveFocus(shift ? -1 : 1);
            return true;
        }

        if (this.window instanceof NameWindow named
                && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER)) {
            if (named.accept()) {
                closeWindow();
            }
            return true;
        }

        if (this.focused != null && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_SPACE)
                && !this.focused.capturesTyping()) {
            boolean done = this.focused.activate();
            if (done && this.focused.clickSound()) {
                playClick();
            }
            return done;
        }

        // No shortcut fires while someone is typing: searching for "band" is not a
        // request for the bucket tool.
        if (typing()) {
            return false;
        }

        if (control && key == InputConstants.KEY_Z) {
            if (shift) {
                this.history.redo();
            } else {
                this.history.undo();
            }
            return true;
        }
        if (control && key == InputConstants.KEY_Y) {
            this.history.redo();
            return true;
        }
        if (control && key == InputConstants.KEY_S) {
            openExport();
            return true;
        }
        if (control && (key == InputConstants.KEY_EQUALS || key == InputConstants.KEY_ADD)) {
            stepSize(1);
            return true;
        }
        if (control && key == InputConstants.KEY_MINUS) {
            stepSize(-1);
            return true;
        }
        if (control && (key == InputConstants.KEY_0 || key == InputConstants.KEY_NUMPAD0)) {
            new InterfaceSize().choose(EditorScale.AUTOMATIC);
            return true;
        }
        if (this.window == null && !control && !ScreenCompat.hasAltDown()
                && (this.painting.keyDown(key) || drawingSign(ScreenCompat.character(key)))) {
            return true;
        }
        return unhandled.getAsBoolean();
    }

    private void keyUp(int key) {
        if (key == InputConstants.KEY_SPACE && this.scene.texture() != null) {
            this.scene.texture().spaceUp();
        }
    }

    private boolean typed(int codepoint, BooleanSupplier unhandled) {
        Element typing = typingTarget();
        if (typing != null && typing.charTyped(codepoint)) {
            relayout();
            return true;
        }
        if (this.window == null && typing == null && drawingSign(codepoint)) {
            return true;
        }
        return unhandled.getAsBoolean();
    }

    /** The shortcuts that are signs rather than letters, wherever a keyboard has them. */
    private boolean drawingSign(int codepoint) {
        return this.painting.typed(codepoint)
                || this.scene.texture() != null && this.scene.texture().typed(codepoint);
    }

    /**
     * Whatever is being typed into, focused or not.
     *
     * <p>A field can hold the cursor without holding the focus ring — a window opens
     * with one ready to type into — so the keystrokes follow the field rather than the
     * ring.
     */
    private Element typingTarget() {
        for (Element element : targets()) {
            if (element.capturesTyping()) {
                return element;
            }
        }
        return null;
    }

    private boolean typing() {
        return typingTarget() != null;
    }

    /**
     * Moves the focus ring.
     *
     * <p>Hovering exists with a mouse and not with a controller, so everything the site
     * reveals on hover has to be reachable this way: what has the focus draws as what
     * is hovered.
     */
    private void moveFocus(int direction) {
        List<Element> ring = targets().stream().filter(Element::focusable).toList();
        if (ring.isEmpty()) {
            this.focused = null;
            return;
        }
        int index = ring.indexOf(this.focused);
        this.focused = ring.get(Math.floorMod(index + direction, ring.size()));
    }

    /**
     * True, so a single-player game stops while a skin is being edited.
     *
     * <p>It used to be false, which nobody noticed while the scene was a figure on a
     * flat panel — and which became obvious the moment a camera looked at the real
     * world: mobs closing in behind the editor. Somebody choosing a hat is not playing,
     * and the pause is not theirs to lose.
     *
     * <p>Screens tick either way, so nothing in here stops with it: the composition
     * debounce, the search and the camera all keep running. What does stop is the
     * character's own animation, which is why the first-person swing plays out on a
     * server and stands still at home.
     */
    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public void removed() {
        if (this.painting != null) {
            this.painting.finish();
            this.painting.close();
        }
        // First: an edit still waiting on its debounce is part of the project, and the
        // next opening must find it.
        persistNow();
        super.removed();
        this.typing.end();
        ScreenCompat.resizeCursor(null, false);
        this.scale.restore(this.minecraft);
        this.closed = true;
        // Before anything else: a mod that leaves a player in third person after its
        // window closes has broken their game, not their preview.
        if (this.scene != null) {
            this.scene.release();
        }
        AppliedSkin.stopPreviewing();
        this.preview.close();
        this.modelSheet.close();
        this.outfitSheet.close();
        this.baseImage = closed(this.baseImage);
        this.baseOf = null;
        if (this.modelSprites != null) {
            this.modelSprites.close();
            this.modelSprites = null;
        }
        for (CategorySprites loaded : this.sprites.values()) {
            loaded.close();
        }
        this.sprites.clear();
        this.paintSprites.close();
        this.previewPaintSprites.close();
        if (this.importer != null) {
            this.importer.close();
            this.players.close();
        }
        this.skinThumbnails.close();
        if (this.window != null) {
            this.window.dismissed();
        }
    }

    /** The way out of the top bar, and Escape once there is nothing left to close before it. */
    private void leave() {
        this.painting.finish();
        onClose();
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            ScreenCompat.setScreen(this.minecraft, this.parent);
        }
    }
}
