/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.preview;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.CatalogModel;
import fr.clixmods.mcsc.mod.catalog.CatalogText;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.catalog.ThumbCrop;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.paint.RecentColors;
import fr.clixmods.mcsc.mod.project.RandomSkin;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.scene.BackdropSettings;
import fr.clixmods.mcsc.mod.scene.CameraMode;
import fr.clixmods.mcsc.mod.scene.GameCamera;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.PreviewSkin;
import fr.clixmods.mcsc.mod.style.Tiles;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.EditorChrome;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.Painting;
import fr.clixmods.mcsc.mod.ui.PanelWidths;
import fr.clixmods.mcsc.mod.ui.panel.LayersPanel;
import fr.clixmods.mcsc.mod.ui.panel.LibraryPanel;
import fr.clixmods.mcsc.mod.ui.panel.ScenePanel;
import fr.clixmods.mcsc.mod.ui.panel.TextureEditor;
import fr.clixmods.mcsc.mod.ui.panel.TopBar;
import fr.clixmods.mcsc.mod.ui.widget.ItemTile;
import fr.clixmods.mcsc.mod.ui.widget.ToggleButton;
import fr.clixmods.mcsc.mod.ui.window.ModalWindow;
import fr.clixmods.mcsc.mod.ui.window.SideWindow;
import net.minecraft.network.chat.Component;

/**
 * The editor, built out of stand-ins and painted into an image.
 *
 * <p>Everything real about a layout is here: the same panels, the same widgets, the
 * same arithmetic, the same font and the same sprites. What is stood in for is
 * everything that needs a running game — the player figure, the thumbnail sheets the
 * server composes, the mark — and none of those decide where anything goes.
 *
 * <p>The catalogue is a slice of the real one, in the three languages it carries, because
 * a column that holds "Capuche azur à gemme" is not the column that holds "Ash".
 */
public final class EditorPreview {
    private final SkinProject project = new SkinProject();
    private final History history = new History(this.project);
    private final PreviewSkin preview = new PreviewSkin();

    private final Painting painting;
    private final String language;
    private final TopBar topBar;
    private final LibraryPanel library;
    private final ScenePanel scene;
    private final LayersPanel layers;
    private final PanelWidths widths = PanelWidths.unsaved();
    private final EditorChrome chrome;

    /** What the layers are made of: a body, then clothes, with the longest names last. */
    private static final List<String> STACKED =
            List.of("skin", "eyes", "hair", "pant", "top", "shoe", "jacket", "back");

    private Catalog catalog = Catalog.EMPTY;
    private SkinStyle style = SkinStyle.CLASSIC;
    private boolean laidOut;
    private ModalWindow window;
    private final List<DrawnNow> pictures = new ArrayList<>();
    private LayersPanel stack;
    private ItemTile pointed;
    private java.util.function.Predicate<Element> pressed;
    private List<ImageCanvas.Written> written = List.of();
    private boolean measuring;
    private int pointerX = -1;
    private int pointerY = -1;

    /**
     * The language the pictures are in: French, which is longer than English, or another one
     * asked for with {@code PREVIEW_LANGUAGE=de_de ./gradlew :1.21.11:test --rerun}.
     */
    public static final String LANGUAGE = System.getenv().getOrDefault("PREVIEW_LANGUAGE", "fr_fr");

    /** Where the pictures go: a folder of its own for a language asked for. */
    static Path output(String... folder) {
        return Paths.get("build", "ui-preview" + ("fr_fr".equals(LANGUAGE) ? "" : "-" + LANGUAGE)).resolve(
                String.join("/", folder));
    }

    public EditorPreview() {
        this(LANGUAGE);
    }

    public EditorPreview(String language) {
        this(language, false);
    }

    /** @param inWorld whether a game is behind the editor, which offers two more settings */
    public EditorPreview(String language, boolean inWorld) {
        this(language, inWorld, BackdropSettings.unsaved());
    }

    /** The editor over a backdrop of the caller's choosing. */
    public EditorPreview(String language, BackdropSettings backdrop) {
        this(language, false, backdrop);
    }

    private EditorPreview(String language, boolean inWorld, BackdropSettings backdrop) {
        Translations.install(language);
        this.language = language;
        this.history.onMoved(this::invalidate);

        this.painting = painting(this.project, this.history);
        this.topBar = new TopBar(this.history, EditorPreview::mark, () -> { }, () -> { }, () -> { },
                () -> !this.catalog.models().isEmpty(), () -> { }, () -> { }, () -> { },
                new FixedSize());
        this.library = new LibraryPanel(this::invalidate, text -> Component.literal(text.forLanguage(language)),
                () -> this.style, this::chooseStyle, id -> null, this.project::isSlim, item -> false, tile -> { }, outfit -> { },
                tile -> { }, tile -> this.pointed = tile, link -> { }, () -> { });
        this.library.createSearch(query -> { });
        this.library.setEmptyMessage(
                () -> Component.translatable("library.mcskincreator.empty"));
        this.scene = new ScenePanel(new TextureEditor(this.preview, this.painting), new PreviewFigure(),
                new PreviewCamera(inWorld), new PreviewLandscape(), backdrop, () -> { }, this::invalidate, () -> null);
        this.layers = new LayersPanel(this.project, id -> null, this.history,
                this::invalidate, this::newDrawing, () -> { }, () -> RandomSkin.available(this.catalog), () -> { },
                layer -> { }, (layer, key) -> { });
        this.chrome = new EditorChrome(this.topBar, this.library, this.scene, this.layers,
                this.widths, this::invalidate);
    }

    /** Drawing, with nowhere to show it but the project itself. */
    private Painting painting(SkinProject project, History history) {
        return new Painting(project, history, (category, index) -> null, new RecentColors(null),
                new Painting.Host() {
                    @Override
                    public byte[] composed() {
                        return project.isEmpty() ? null : Composite.of(project, (category, index) -> null);
                    }

                    @Override
                    public void show(byte[] sheet) {
                    }

                    @Override
                    public void relayout() {
                        invalidate();
                    }

                    @Override
                    public void chooseColor() {
                    }

                    @Override
                    public void tell(Component message, boolean ok) {
                    }
                });
    }

    /** The "+" of the layers, as the screen answers it. */
    private void newDrawing() {
        if (this.painting.addLayer()) {
            this.scene.showTexture();
        }
    }

    public Painting painting() {
        return this.painting;
    }

    /** Says there is a world, or that there is none, without having one either way. */
    private static final class PreviewCamera extends GameCamera {
        private final boolean inWorld;

        private PreviewCamera(boolean inWorld) {
            super(null);
            this.inWorld = inWorld;
        }

        @Override
        public boolean available() {
            return this.inWorld;
        }

        @Override
        public void take(CameraMode mode, boolean worldBackdrop) {
        }
    }

    /** The size menu, on a window that holds four scales and a player who chose none. */
    private static final class FixedSize implements TopBar.Size {
        @Override
        public List<Integer> choices() {
            return List.of(0, 1, 2, 3, 4);
        }

        @Override
        public int chosen() {
            return 0;
        }

        @Override
        public void choose(int scale) {
        }
    }

    public EditorChrome chrome() {
        return this.chrome;
    }

    /** The widths the columns are laid out with, for a test to choose others. */
    public PanelWidths widths() {
        return this.widths;
    }

    public SkinProject project() {
        return this.project;
    }

    public History history() {
        return this.history;
    }

    /** Lays the editor out again if something asked for it, and only then. */
    public void settle(int width, int height) {
        if (!this.laidOut) {
            render(width, height);
        }
    }

    /** Hands the panels a catalogue, the way the screen does once it has loaded one. */
    public EditorPreview withCatalog(Catalog catalog) {
        this.catalog = catalog;
        this.library.setCatalog(catalog);
        return this;
    }

    /** Chooses a style, the way the screen does when one is picked. */
    public void chooseStyle(SkinStyle chosen) {
        this.style = chosen;
        this.library.showStyle();
    }

    public SkinStyle style() {
        return this.style;
    }

    /** Stacks a few elements, so the layers column has something to draw. */
    public EditorPreview withLayers(int count) {
        for (int index = 0; index < count; index++) {
            this.catalog.category(STACKED.get(index % STACKED.size())).ifPresent(category ->
                    this.project.add(category,
                            category.items().get(this.project.layers().size() % category.items().size()),
                            this.language));
        }
        return this;
    }

    /** Presses the first control that answers, once laid out, to see a menu open. */
    public EditorPreview pressing(java.util.function.Predicate<Element> wanted) {
        this.pressed = wanted;
        return this;
    }

    /** Opens a window over the editor, the way the screen does. */
    public EditorPreview withWindow(ModalWindow window) {
        this.window = window;
        return this;
    }

    /** The pictures the window asks for as it is drawn. */
    EditorPreview withPictures(DrawnNow... pictures) {
        this.pictures.addAll(List.of(pictures));
        return this;
    }

    /** Shows another stack in the layers column, the way the screen does for a skin pointed at. */
    public EditorPreview showing(SkinProject other) {
        this.stack = new LayersPanel(other, id -> null, new History(other), () -> { }, () -> { }, () -> { },
                () -> false, () -> { }, layer -> { }, (layer, key) -> { });
        return this;
    }

    /** The library tile last reported as pointed at, or null for none. */
    public ItemTile pointed() {
        return this.pointed;
    }

    /** Paints one more frame of what is laid out, with the pointer moved and nothing else. */
    public void redraw(int x, int y) {
        ImageCanvas canvas = new ImageCanvas(this.chrome.width(), this.chrome.height(), 1);
        canvas.supply(Tiles.texture(), grain());
        if (MARK_IMAGE != null) {
            canvas.supply(MARK_TEXTURE, MARK_IMAGE);
        }
        this.chrome.draw(new Paint(canvas, x, y, 0L, null), 0.0F);
    }

    /** Puts the pointer somewhere, so a hovered state can be looked at too. */
    public EditorPreview pointingAt(int x, int y) {
        this.pointerX = x;
        this.pointerY = y;
        return this;
    }

    /**
     * The mod's own icon, read straight out of the resources.
     *
     * <p>In the game it is a texture {@code Logo} uploads; here it is the same file
     * handed to the canvas under the same kind of name.
     */
    public static TopBar.Mark mark() {
        return MARK_IMAGE == null ? null : new TopBar.Mark(MARK_TEXTURE, MARK_IMAGE.getWidth());
    }

    private static final net.minecraft.resources.Identifier MARK_TEXTURE =
            fr.clixmods.mcsc.mod.MCSkinCreatorClient.id("preview/icon");
    private static final BufferedImage MARK_IMAGE = read("icon.png");
    private static final BufferedImage TOOLS_IMAGE = read("textures/gui/tools.png");

    private static BufferedImage read(String asset) {
        try (java.io.InputStream stream =
                     EditorPreview.class.getResourceAsStream("/assets/mcskincreator/" + asset)) {
            return stream == null ? null : javax.imageio.ImageIO.read(stream);
        } catch (java.io.IOException failure) {
            return null;
        }
    }

    private void invalidate() {
        this.laidOut = false;
    }

    /**
     * Lays the editor out at this size and paints it, at the screen's own resolution.
     *
     * <p>The scale is not decoration and it is no longer a magnification either. The
     * game draws this interface into a 960x540 buffer and blows it up to a 1920x1080
     * window — that is what a GUI scale of two is — but the small text lives in the
     * window's pixels and not in the buffer's, so blowing the buffer up afterwards
     * could not show it. The buffer is the window's from the start.
     */
    public BufferedImage render(int width, int height, int scale) {
        return paint(width, height, scale);
    }

    /** A rectangle of a picture, for looking at one control rather than a whole screen. */
    public BufferedImage crop(BufferedImage source, int x, int y, int width, int height) {
        int left = Math.max(0, Math.min(x, source.getWidth() - 1));
        int top = Math.max(0, Math.min(y, source.getHeight() - 1));
        return source.getSubimage(left, top,
                Math.min(width, source.getWidth() - left),
                Math.min(height, source.getHeight() - top));
    }

    /** Blows a picture up by a whole factor, sampled the way the game samples it. */
    public BufferedImage magnify(BufferedImage small, int scale) {
        if (scale <= 1) {
            return small;
        }
        BufferedImage large = new BufferedImage(small.getWidth() * scale,
                small.getHeight() * scale, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < large.getHeight(); y++) {
            for (int x = 0; x < large.getWidth(); x++) {
                large.setRGB(x, y, small.getRGB(x / scale, y / scale));
            }
        }
        return large;
    }

    /** Lays the editor out at this size and paints it, one screen pixel to one. */
    public BufferedImage render(int width, int height) {
        return paint(width, height, 1);
    }

    /** One more frame of the editor as it is laid out, with no layout first. */
    public void paintAgain(int width, int height) {
        this.chrome.draw(new Paint(canvas(width, height, 1), -1, -1, 0L, null), 0.0F);
    }

    private static ImageCanvas canvas(int width, int height, int scale) {
        ImageCanvas canvas = new ImageCanvas(width, height, scale);
        canvas.supply(Tiles.texture(), grain());
        if (MARK_IMAGE != null) {
            canvas.supply(MARK_TEXTURE, MARK_IMAGE);
        }
        if (TOOLS_IMAGE != null) {
            canvas.supply(ToggleButton.TOOLS, TOOLS_IMAGE);
        }
        return canvas;
    }

    /** Everything written at this size, for a test to check where it lands: nothing is painted. */
    List<ImageCanvas.Written> writtenAt(int width, int height, int scale) {
        this.measuring = true;
        paint(width, height, scale);
        return this.written;
    }

    private BufferedImage paint(int width, int height, int scale) {
        ImageCanvas canvas = canvas(width, height, scale);
        this.written = canvas.written();
        if (this.measuring) {
            canvas.blind();
        }
        // The game's own ground is behind this screen; the preview needs something
        // there to tell a panel's edge from the end of the picture.
        canvas.fill(0, 0, width, height, 0xFF202225);

        this.chrome.host(this.window instanceof SideWindow<?> side ? side : null);
        this.chrome.showStack(canvas, this.stack);
        this.chrome.layout(canvas, width, height);
        this.laidOut = true;
        // A panel may ask for another pass while it is being laid out — a fold, a
        // dropdown that had to close. Settling that here is what the screen does too.
        for (int pass = 0; pass < 3 && !this.laidOut; pass++) {
            this.laidOut = true;
            this.chrome.layout(canvas, width, height);
        }

        if (this.pressed != null) {
            this.chrome.targets().stream().filter(this.pressed).findFirst()
                    .ifPresent(Element::activate);
        }

        Paint paint = new Paint(canvas, this.window == null ? this.pointerX : -1,
                this.window == null ? this.pointerY : -1, 0L, null);
        this.chrome.draw(paint, 0.0F);
        // Open menus go over everything, last, the way the screen draws them.
        this.chrome.targets().stream().filter(Element::overlayActive)
                .forEach(element -> element.drawOverlay(paint));
        if (this.window != null) {
            // What the window covers is no longer there to be read.
            this.written.clear();
            this.window.layout(canvas, width, height, () -> { });
            if (!this.pictures.isEmpty()) {
                // Drawn once for nothing: that is when a window asks for its pictures.
                this.window.draw(new Paint(new ImageCanvas(width, height, 1), -1, -1, 0L, null), width, height);
                this.pictures.forEach(picture -> canvas.supply(picture.texture(), picture.image()));
            }
            this.window.draw(new Paint(canvas, this.pointerX, this.pointerY, 0L, null), width, height);
        }
        return canvas.image();
    }

    /**
     * The grain the materials are speckled with.
     *
     * <p>In the game it is a texture the client uploads on first use; here it is the
     * same function evaluated into an image, so the preview shows the same speckle
     * rather than four flat rectangles.
     */
    private static BufferedImage grain() {
        BufferedImage image = new BufferedImage(Tiles.SIZE, Tiles.SIZE,
                BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < Tiles.SIZE; y++) {
            for (int x = 0; x < Tiles.SIZE; x++) {
                image.setRGB(x, y, Tiles.grey(Tiles.shade(x, y)));
            }
        }
        return image;
    }

    /** Everything the chrome laid out, so a test can check where it all landed. */
    public List<Element> elements() {
        return new ArrayList<>(this.chrome.targets());
    }

    /**
     * A catalogue of the shape the real one has: its categories, all of them and in its
     * order, with a few of the names it gives. The list of categories is only worth
     * looking at with as many lines as a player gets.
     */
    public static Catalog sampleCatalog() {
        List<CatalogCategory> categories = new ArrayList<>();
        categories.add(category("skin", "base", "Peau", "Skin", "Piel", ThumbCrop.ALL, new String[][] {
            {"Calcite sculptée", "Carved calcite", "Calcita esculpida"},
            {"Aiguilles de sapin", "Pine needles", "Agujas de abeto"},
            {"Plumage de manchot (Dégradé +)", "Penguin plumage (Gradient +)", "Plumaje de pingüino (Degradado +)"},
            {"Ambre cuivré (Bare Bones)", "Coppery amber (Bare Bones)", "Ámbar cobrizo (Bare Bones)"},
            {"Créature rapiécée", "Stitched creature", "Criatura remendada"},
            {"Loup-garou (Dégradé)", "Werewolf (Gradient)", "Hombre lobo (Degradado)"},
            {"Rose bonbon (Dégradé +)", "Candy pink (Gradient +)", "Rosa caramelo (Degradado +)"},
            {"Gabarit fumée (Bare Bones)", "Smoke mannequin (Bare Bones)", "Maniquí humo (Bare Bones)"},
            {"Dragée (Dégradé +)", "Sugared (Gradient +)", "Peladilla (Degradado +)"},
            {"Gabarit ivoire (Bare Bones)", "Ivory mannequin (Bare Bones)", "Maniquí marfil (Bare Bones)"},
            {"Ébène (Dégradé)", "Ebony (Gradient)", "Ébano (Degradado)"},
            {"Ivoire - c (Dégradé +)", "Ivory - c (Gradient +)", "Marfil - c (Degradado +)"},
            {"Acajou", "Mahogany", "Caoba"},
            {"Hâlé - i (Bare Bones)", "Tanned - i (Bare Bones)", "Bronceada - i (Bare Bones)"},
            {"Lavande", "Lavender", "Lavanda"},
            {"Doré - c (Bare Bones)", "Golden - c (Bare Bones)", "Dorada - c (Bare Bones)"},
            {"Rosé pâle (Dégradé +)", "Light rosy (Gradient +)", "Rosada clara (Degradado +)"},
            {"Rosé ombré (Dégradé +)", "Shaded rosy (Gradient +)", "Rosada sombreada (Degradado +)"},
            {"Brume pale (Dégradé)", "Pale Mist (Gradient)", "Bruma pálida (Degradado)"},
            {"Hâlé - f (Dégradé)", "Tanned - f (Gradient)", "Bronceada - f (Degradado)"},
            {"Sable - c", "Sand - c", "Arena - c"},
            {"Ossature blanche", "White bones", "Huesos blancos"},
            {"Sable - b (Dégradé +)", "Sand - b (Gradient +)", "Arena - b (Degradado +)"},
            {"Degrade aurore (Dégradé +)", "Aurora gradient (Gradient +)", "Degradado aurora (Degradado +)"},
            {"Châssis d’acier (Dégradé)", "Steel chassis (Gradient)", "Chasis de acero (Degradado)"},
            {"Pâle - c", "Pale - c", "Pálida - c"},
            {"Doré - b (Dégradé)", "Golden - b (Gradient)", "Dorada - b (Degradado)"},
            {"Clair - i (Dégradé +)", "Fair - i (Gradient +)", "Clara - i (Degradado +)"},
            {"Dégradé (Bare Bones)", "Gradient (Bare Bones)", "Degradado (Bare Bones)"},
            {"Hâlé - b", "Tanned - b", "Bronceada - b"},
        }));
        categories.add(category("hair", "head", "Cheveux", "Hair", "Cabello", ThumbCrop.HEAD, new String[][] {
            {"Carré pointes gelées", "Frozen-tip bob", "Melena puntas heladas"},
            {"Carré pointes gelées (Dégradé +)", "Frozen-tip bob (Gradient +)", "Melena puntas heladas (Degradado +)"},
            {"Tresses d'hiver (Dégradé)", "Winter braids (Gradient)", "Trenzas de invierno (Degradado)"},
            {"Boucles de neige (Dégradé)", "Snowy curls (Gradient)", "Rizos de nieve (Degradado)"},
            {"Chevelure sang", "Blood-red hair", "Cabello rojo sangre"},
            {"Gomina du comte (Bare Bones)", "Count's slick-back (Bare Bones)", "Peinado del conde (Bare Bones)"},
            {"Voile de cheveux (Dégradé)", "Veil of hair (Gradient)", "Velo de cabello (Degradado)"},
            {"Mèches framboise (Dégradé)", "Raspberry locks (Gradient)", "Mechones frambuesa (Degradado)"},
            {"Chevelure d’argent (Bare Bones)", "Silver hair (Bare Bones)", "Cabello de plata (Bare Bones)"},
            {"Chevelure de jais (Dégradé)", "Jet-black hair (Gradient)", "Cabello azabache (Degradado)"},
            {"Chignon auburn", "Auburn bun", "Moño castaño rojizo"},
            {"Cheveux d’encre", "Ink-black hair", "Cabello de tinta"},
            {"Longue chevelure d’encre", "Long ink-black hair", "Melena larga de tinta"},
            {"Longue chevelure brune", "Long brown hair", "Melena larga castaña"},
            {"Frange cendrée", "Ashen fringe", "Flequillo ceniza"},
            {"Chevelure châtain nattée", "Braided chestnut hair", "Melena castaña trenzada"},
            {"Chevelure blanche d’elfe (Bare Bones)", "White elf hair (Bare Bones)", "Melena blanca de elfo (Bare Bones)"},
            {"Cheveux à barrette (Dégradé)", "Red hair with clasp (Gradient)", "Pelo con pasador (Degradado)"},
            {"Tresse blonde (Dégradé +)", "Blonde braid (Gradient +)", "Trenza rubia (Degradado +)"},
            {"Chevelure noire perlée (Bare Bones)", "Pearled black hair (Bare Bones)", "Melena con perlas (Bare Bones)"},
            {"Chevelure noisette", "Hazel hair", "Cabello avellana"},
            {"Chevelure de flammes", "Flame hair", "Cabellera de llamas"},
            {"Casque jaune", "Yellow Helmet", "Casco amarillo"},
            {"Coupe noire - a", "Black crop - a", "Corte negro - a"},
            {"Longue chevelure fauve", "Long Fawn Hair", "Melena leonada"},
            {"Meches chataignes (Dégradé)", "Chestnut Locks (Gradient)", "Mechones castanos (Degradado)"},
            {"Cheveux bruns - c (Dégradé)", "Brown hair - c (Gradient)", "Cabello marrón - c (Degradado)"},
            {"Cheveux châtains - d (Dégradé)", "Chestnut hair - d (Gradient)", "Cabello castaño - d (Degradado)"},
            {"Cheveux bruns - d", "Brown hair - d", "Cabello marrón - d"},
            {"Longue tresse brune - a", "Long brown braid - a", "Trenza larga castaña - a"},
        }));
        categories.add(category("eyes", "head", "Yeux", "Eyes", "Ojos", ThumbCrop.HEAD, new String[][] {
            {"Yeux à facettes", "Faceted eyes", "Ojos facetados"},
            {"Gouttes de glaçage", "Icing drops", "Gotas de glaseado"},
            {"Classiques bas", "Low classic", "Clásicos bajos"},
            {"Yeux cernés", "Rimmed eyes", "Ojos delineados"},
            {"Classiques hauts", "High classic", "Clásicos altos"},
            {"Yeux turquoise", "Turquoise eyes", "Ojos turquesa"},
        }));
        categories.add(category("mouth", "head", "Bouche", "Mouth", "Boca", ThumbCrop.HEAD, new String[][] {
            {"Fêlure lumineuse", "Glowing crack", "Grieta luminosa"},
            {"Sourire en guirlande", "Fairy-light smile", "Sonrisa de guirnalda"},
            {"Sourire de charbon", "Coal smile", "Sonrisa de carbón"},
            {"Sourire cousu", "Stitched grin", "Sonrisa cosida"},
            {"Bouche rosée", "Rosy mouth", "Boca rosada"},
            {"Percing", "Piercing", "Piercing"},
        }));
        categories.add(category("facedet", "head", "Visage", "Face", "Rostro", ThumbCrop.HEAD, new String[][] {
            {"Barbe à glaçons", "Icicle beard", "Barba de carámbanos"},
            {"Museau d'ours (Dégradé)", "Bear muzzle (Gradient)", "Hocico de oso (Degradado)"},
            {"Griffures sanglantes", "Bloody scratches", "Arañazos sangrientos"},
            {"Visage blafard", "Wan face", "Rostro pálido"},
            {"Oreilles pointues (Bare Bones)", "Fair pointed ears (Bare Bones)", "Orejas puntiagudas (Bare Bones)"},
            {"Moustache tombante (Dégradé)", "Drooping moustache (Gradient)", "Bigote caído (Degradado)"},
        }));
        categories.add(category("hat", "head", "Chapeaux", "Hats", "Sombreros", ThumbCrop.HEAD, new String[][] {
            {"Capuche fourrée", "Fur-lined hood", "Capucha con pelo"},
            {"Bonnet du Père Noël (Dégradé +)", "Santa hat (Gradient +)", "Gorro de Papá Noel (Degradado +)"},
            {"Citrouille rieuse (Dégradé)", "Grinning pumpkin (Gradient)", "Calabaza risueña (Degradado)"},
            {"Heaume solaire", "Solar helm", "Yelmo solar"},
            {"Bandeau écarlate", "Scarlet headband", "Cinta escarlata"},
            {"Bonnet rouge", "Festive hat", "Gorro festivo"},
        }));
        categories.add(category("headacc", "head", "Accessoires", "Accessories", "Accesorios", ThumbCrop.HEAD, new String[][] {
            {"Casque de DJ", "DJ headphones", "Cascos de DJ"},
            {"Oreilles d'ourson (Dégradé +)", "Bear cub ears (Gradient +)", "Orejas de osezno (Degradado +)"},
            {"Cornes de diable (Dégradé +)", "Devil horns (Gradient +)", "Cuernos de diablo (Degradado +)"},
            {"Loup de papillon", "Butterfly domino mask", "Antifaz de mariposa"},
            {"Ornements d’or", "Gold ornaments", "Adornos de oro"},
            {"Oreilles félines (Dégradé)", "Feline ears (Gradient)", "Orejas felinas (Degradado)"},
        }));
        categories.add(category("top", "torso", "Hauts", "Tops", "Prendas", ThumbCrop.TORSO, new String[][] {
            {"T-shirt flocon brisé", "Broken snowflake tee", "Camiseta copo roto"},
            {"Tunique d’errant (Bare Bones)", "Wanderer tunic (Bare Bones)", "Túnica de errante (Bare Bones)"},
            {"Cotte de mailles de dame (Dégradé +)", "Lady's chain mail (Gradient +)", "Cota de malla de dama (Degradado +)"},
            {"Robe d’ardoise", "Slate gown", "Vestido pizarra"},
            {"Armure ailée de guêpe", "Winged wasp armor", "Armadura alada de avispa"},
            {"Haut noir - d", "Black top - d", "Prenda negra - d"},
        }));
        categories.add(category("jacket", "torso", "Vestes", "Jackets", "Chaquetas", ThumbCrop.TORSO, new String[][] {
            {"Épaules de cristal", "Crystal shoulders", "Hombros de cristal"},
            {"Dolman de parade (Dégradé +)", "Parade dolman (Gradient +)", "Dolmán de desfile (Degradado +)"},
            {"Mantelet beige", "Beige capelet", "Esclavina beige"},
            {"Veste croisée prune (Dégradé)", "Plum wrap jacket (Gradient)", "Chaqueta cruzada ciruela (Degradado)"},
            {"Manteau de corsaire", "Privateer coat", "Casaca de corsario"},
            {"Veste marine à parements", "Navy coat with cuffs", "Casaca marina con puños"},
        }));
        categories.add(category("arm", "arms", "Bras", "Arms", "Brazos", ThumbCrop.ARMS, new String[][] {
            {"Brassards d'archerie", "Archer bracers", "Brazales de arquero"},
            {"Manchettes ardentes (Dégradé)", "Blazing cuffs (Gradient)", "Puños ardientes (Degradado)"},
            {"Manches à poignets", "Cuffed sleeves", "Mangas con puños"},
            {"Brassards elfiques (Dégradé)", "Elven vambraces (Gradient)", "Brazales élficos (Degradado)"},
            {"Gants d’officier (Dégradé +)", "Officer gloves (Gradient +)", "Guantes de oficial (Degradado +)"},
            {"Gant rouge sombre (Dégradé)", "Dark red glove (Gradient)", "Guante rojo oscuro (Degradado)"},
        }));
        categories.add(category("back", "torso", "Dos & accessoires", "Back & gear", "Espalda y accesorios", ThumbCrop.TORSO, new String[][] {
            {"Carquois de gel", "Frost quiver", "Carcaj de escarcha"},
            {"Clous dorés", "Golden studs", "Tachuelas doradas"},
            {"Ceinture noire étroite", "Narrow black belt", "Cinturón negro estrecho"},
            {"Ceinturon de soie (Bare Bones)", "Silk sash (Bare Bones)", "Fajín de seda (Bare Bones)"},
            {"Baudrier de cuir brun (Dégradé +)", "Brown leather baldric (Gradient +)", "Tahalí de cuero pardo (Degradado +)"},
            {"Bijoux solaires (Dégradé)", "Solar jewels (Gradient)", "Joyas solares (Degradado)"},
        }));
        categories.add(category("pant", "legs", "Pantalons", "Pants", "Pantalones", ThumbCrop.LEGS, new String[][] {
            {"Pantalon alpin", "Alpine trousers", "Pantalón alpino"},
            {"Jupe aux hibiscus", "Hibiscus skirt", "Falda de hibiscos"},
            {"Chausses d’errant (Dégradé +)", "Wanderer's hose (Gradient +)", "Calzas de errante (Degradado +)"},
            {"Legging anthracite", "Charcoal leggings", "Mallas antracita"},
            {"Jupe longue gris-bleu (Dégradé)", "Long grey-blue skirt (Gradient)", "Falda larga gris azulado (Degradado)"},
            {"Chausses écarlates", "Scarlet Hose", "Calzas escarlata"},
        }));
        categories.add(category("low", "legs", "Bas (superpositions)", "Legs (overlays)", "Piernas (capas)", ThumbCrop.LEGS, new String[][] {
            {"Baudrier d'escalade", "Climbing harness", "Arnés de escalada"},
            {"Ourlet rouge (Bare Bones)", "Red hem (Bare Bones)", "Dobladillo rojo (Bare Bones)"},
            {"Tablier brodé", "Embroidered apron", "Delantal bordado"},
            {"Bas vin et nacre (Dégradé)", "Wine and pearl stockings (Gradient)", "Medias vino y nácar (Degradado)"},
            {"Jarretières brunes", "Brown garters", "Ligas marrones"},
            {"Écharpe blanche nouée (Dégradé +)", "Knotted white sash (Gradient +)", "Fajín blanco anudado (Degradado +)"},
        }));
        categories.add(category("shoe", "legs", "Chaussures", "Shoes", "Zapatos", ThumbCrop.LEGS, new String[][] {
            {"Baskets boréales", "Boreal sneakers", "Zapatillas boreales"},
            {"Bottes de sorcière (Bare Bones)", "Witch boots (Bare Bones)", "Botas de bruja (Bare Bones)"},
            {"Souliers noirs plats (Bare Bones)", "Flat black shoes (Bare Bones)", "Zapatos negros planos (Bare Bones)"},
            {"Semelles grises (Dégradé)", "Grey soles (Gradient)", "Suelas grises (Degradado)"},
            {"Bottes à liseré doré (Dégradé +)", "Gold-trimmed boots (Gradient +)", "Botas con ribete de oro (Degradado +)"},
            {"Chaussures noires - d (Dégradé)", "Black shoes - d (Gradient)", "Zapatos negros - d (Degradado)"},
        }));
        return new Catalog(categories, java.util.Map.of(),
                ready(CatalogModel.Kind.MODEL, "Aventurier", "Adventurer", "Aventurero"),
                ready(CatalogModel.Kind.OUTFIT, "Parure de cristal", "Crystal regalia",
                        "Atuendo de cristal"));
    }

    private static List<CatalogModel> ready(CatalogModel.Kind kind,
                                            String name, String en, String es) {
        return List.of(new CatalogModel(kind.name(), new CatalogText(name, en, es), kind,
                false, List.of(new CatalogModel.Piece("skin", "skin/0"))));
    }

    private static CatalogCategory category(String id, String region,
                                            String name, String en, String es,
                                            ThumbCrop crop, String[][] itemNames) {
        List<CatalogItem> items = new ArrayList<>();
        for (String[] itemName : itemNames) {
            items.add(new CatalogItem(id + "/" + items.size(),
                    new CatalogText(itemName[0], itemName[1], itemName[2]), items.size(),
                    CatalogItem.NONE, null, "", sampleColors(id)));
        }
        // Eyes have no twin in the derived styles, on the site either.
        if (!"eyes".equals(id)) {
            for (SkinStyle style : List.of(SkinStyle.BARE_BONES, SkinStyle.GRADIENT,
                    SkinStyle.GRADIENT_DETAILED)) {
                for (CatalogItem classic : List.copyOf(items.subList(0, itemNames.length))) {
                    items.add(new CatalogItem(classic.id() + "-" + style.id(), classic.name(),
                            items.size(), CatalogItem.NONE, null, "", classic.colors(), null, null, style));
                }
            }
        }
        return new CatalogCategory(id, region, new CatalogText(name, en, es),
                "skin".equals(id), crop, "", items);
    }

    /**
     * Colour keys the way the catalogue gives them: most elements have one or two, and
     * the selected top has enough to show how the swatch row wraps — or does not.
     */
    private static java.util.Map<String, Integer> sampleColors(String categoryId) {
        java.util.Map<String, Integer> colors = new java.util.LinkedHashMap<>();
        switch (categoryId) {
            case "skin" -> colors.put("tone", 0xC89878);
            case "top" -> {
                colors.put("main", 0x3C6E9E);
                colors.put("accent", 0xE0C060);
                colors.put("collar", 0xF2F2F2);
                colors.put("button", 0x5A3A22);
                colors.put("stripe", 0xA03B31);
            }
            default -> colors.put("main", 0x6A8A4A);
        }
        return colors;
    }

    /** The one call a caller needs when all it wants is a picture. */
    public static BufferedImage of(int width, int height, int scale) {
        return of(LANGUAGE, width, height, scale);
    }

    public static BufferedImage of(String language, int width, int height, int scale) {
        return new EditorPreview(language).withCatalog(sampleCatalog()).withLayers(5)
                .render(width, height, scale);
    }

    /** Measuring alone, for a caller that wants the geometry rather than the picture. */
    public Canvas measuring(int width, int height) {
        return new ImageCanvas(width, height, 1);
    }
}
