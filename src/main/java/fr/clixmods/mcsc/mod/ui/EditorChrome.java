/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.util.ArrayList;
import java.util.List;

import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.panel.LayersPanel;
import fr.clixmods.mcsc.mod.ui.panel.LibraryPanel;
import fr.clixmods.mcsc.mod.ui.panel.Panel;
import fr.clixmods.mcsc.mod.ui.panel.ScenePanel;
import fr.clixmods.mcsc.mod.ui.panel.TopBar;
import fr.clixmods.mcsc.mod.ui.widget.PanelEdge;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.window.SideWindow;
import net.minecraft.network.chat.Component;

/**
 * The four zones of the editor, and where they go.
 *
 * <p>Three columns — library, scene, layers — under a top bar, while the width allows
 * it; below that the side columns become drawers driven by a tab bar at the bottom,
 * and the drawer lands under the scene in portrait and beside it in landscape. The
 * scene never goes away whatever the width: choosing an element while the model is
 * hidden is choosing blind, and the site tried two arrangements that did exactly that
 * before settling on this one.
 *
 * <p>The columns' inner edges are dragged to resize them ({@link PanelEdge}), within what
 * {@link PanelWidths} allows. A folded column and a drawer have no edge to drag.
 *
 * <p>Separate from {@link SkinCreatorScreen} because the screen is also the editor's
 * network, its history, its windows and its export, and none of that has anything to
 * say about where a panel goes. What is here is geometry and paint order and nothing
 * else — it holds no Minecraft screen, so the same arrangement can be laid out and
 * painted onto any {@link Canvas}, which is what the preview tool in the tests does.
 */
public final class EditorChrome {
    /** Which side column is open, when the width is too small to show both. */
    public enum Drawer {
        NONE, LIBRARY, LAYERS
    }

    private final TopBar topBar;
    private final LibraryPanel library;
    private final ScenePanel scene;
    private final LayersPanel layers;
    private final PanelWidths widths;
    private final Runnable relayout;
    private final PanelEdge libraryEdge;
    private final PanelEdge layersEdge;

    private int width;
    private int height;
    private Drawer drawer = Drawer.NONE;
    private PixelButton libraryTab;
    private PixelButton layersTab;
    private boolean overlaid;
    private boolean foldedLibrary;
    private boolean foldedLayers;
    /** The window standing in the library's place, or null. */
    private SideWindow<?> guest;
    /** Another stack drawn in the layers' place, or null for the project's own. */
    private LayersPanel shownStack;

    public EditorChrome(TopBar topBar, LibraryPanel library, ScenePanel scene, LayersPanel layers,
                        PanelWidths widths, Runnable relayout) {
        this.topBar = topBar;
        this.library = library;
        this.scene = scene;
        this.layers = layers;
        this.widths = widths;
        this.relayout = relayout;
        this.libraryEdge = edge(library, PanelWidths.Side.LIBRARY);
        this.layersEdge = edge(layers, PanelWidths.Side.LAYERS);
    }

    private PanelEdge edge(Panel panel, PanelWidths.Side side) {
        return new PanelEdge(panel, side == PanelWidths.Side.LIBRARY,
                // What the scene can give up, so the column across it never moves away
                // from the edge being dragged.
                () -> panel.width() + this.scene.width() - Metrics.MIN_SCENE_WIDTH,
                chosen -> {
                    this.widths.choose(side, chosen);
                    this.relayout.run();
                },
                () -> {
                    this.widths.reset(side);
                    this.relayout.run();
                },
                this.widths::save, System::currentTimeMillis);
    }

    public TopBar topBar() {
        return this.topBar;
    }

    public LibraryPanel library() {
        return this.library;
    }

    public ScenePanel scene() {
        return this.scene;
    }

    public LayersPanel layers() {
        return this.layers;
    }

    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }

    /**
     * Works out where everything goes. Redone on resize, on a fold, and whenever the
     * contents change.
     *
     * <p>The canvas it measures with need not be able to draw: laying out only ever
     * asks the surface how wide a label is.
     */
    public void layout(Canvas canvas, int width, int height) {
        this.width = width;
        this.height = height;
        foldForTheWorld();

        this.topBar.setBounds(0, 0, width, Metrics.TOP_BAR_HEIGHT);
        this.topBar.layout(canvas, height);

        int top = Metrics.TOP_BAR_HEIGHT;
        if (this.guest != null) {
            layoutBesideGuest(top);
        } else if (width >= columnsMinimum()) {
            this.drawer = Drawer.NONE;
            this.libraryTab = null;
            this.layersTab = null;
            this.library.setVisible(true);
            this.layers.setVisible(true);

            PanelWidths.Columns columns =
                    this.widths.fit(width, this.library.folded(), this.layers.folded());
            int libraryWidth = columns.library();
            int layersWidth = columns.layers();
            this.library.setBounds(0, top, libraryWidth, height - top);
            this.layers.setBounds(width - layersWidth, top, layersWidth, height - top);
            this.scene.setBounds(libraryWidth, top,
                    width - libraryWidth - layersWidth, height - top);
            this.libraryEdge.setVisible(!this.library.folded());
            this.layersEdge.setVisible(!this.layers.folded());
            this.libraryEdge.follow();
            this.layersEdge.follow();
        } else {
            this.libraryEdge.setVisible(false);
            this.layersEdge.setVisible(false);
            layoutDrawers(canvas, top);
        }

        // The figure may paint over everything below the top bar, not only over the
        // column it stands in: zoomed in, a head that stopped at the library's edge was
        // simply cut off in mid-air. The columns are painted after it, so what spills
        // under them is covered rather than seen.
        this.scene.setStage(0, top, width, height - top);

        this.library.layout(canvas);
        this.layers.layout(canvas);
        this.scene.layout(canvas);
        layoutShownStack(canvas);
    }

    /** Gives the library's place to a window, or takes it back with null. */
    public void host(SideWindow<?> guest) {
        if (this.guest != null && guest == null) {
            this.library.comeBack();
        }
        this.guest = guest;
    }

    /**
     * Draws another stack where the layers are: the one of the skin being pointed at in a
     * window. The project's own panel is left as it is, and null brings it back.
     */
    public void showStack(Canvas canvas, LayersPanel stack) {
        this.shownStack = stack;
        layoutShownStack(canvas);
    }

    private void layoutShownStack(Canvas canvas) {
        if (this.shownStack != null) {
            this.shownStack.setFolded(this.layers.folded());
            this.shownStack.setBounds(this.layers.x(), this.layers.y(),
                    this.layers.width(), this.layers.height());
            this.shownStack.layout(canvas);
        }
    }

    /**
     * The arrangement around a window that lists skins: the window on the left, in the
     * library's place and wider than it, and the scene beside it.
     *
     * <p>The layers keep their column while there is room for all three. Then they go,
     * and the window gives the scene half the screen — the half above it in portrait.
     * The scene never does: it is what the window is being read against. The open drawer
     * is left alone, so closing the window finds it where it was.
     */
    private void layoutBesideGuest(int top) {
        this.libraryTab = null;
        this.layersTab = null;
        this.library.setVisible(false);
        this.library.setBounds(0, top, Metrics.libraryWidth(this.width), this.height - top);
        // The columns' edges go with them: nothing is resized under a window.
        this.libraryEdge.setVisible(false);
        this.layersEdge.setVisible(false);

        int layersWidth = this.layers.folded() ? Metrics.COLLAPSED_WIDTH
                : narrow() ? Metrics.layersWidth(this.width)
                : this.widths.fit(this.width, true, false).layers();
        boolean room = this.width >= Metrics.SIDE_WINDOW_WIDTH + layersWidth + Metrics.MIN_SCENE_WIDTH;
        this.layers.setVisible(room);
        this.layers.setBounds(this.width - layersWidth, top, layersWidth, this.height - top);

        if (!room && this.height >= this.width) {
            int sceneHeight = (this.height - top) / 2;
            this.scene.setBounds(0, top, this.width, sceneHeight);
            this.guest.place(0, top + sceneHeight, this.width, this.height - top - sceneHeight, this.scene);
            return;
        }
        int guestWidth = room ? Metrics.SIDE_WINDOW_WIDTH
                : Math.min(Metrics.SIDE_WINDOW_WIDTH, this.width / 2);
        this.scene.setBounds(guestWidth, top,
                this.width - guestWidth - (room ? layersWidth : 0), this.height - top);
        this.guest.place(0, top, guestWidth, this.height - top, this.scene);
    }

    /**
     * The narrow arrangement: a tab bar at the bottom, and the open column as a drawer.
     *
     * <p>Portrait puts the drawer under the scene, landscape beside it, and in both the
     * scene only shrinks. Two arrangements that hid it were tried on the site and
     * dropped: stacking all three left the preview 21 pixels, and swapping them through
     * one slot made the model disappear the moment the library opened.
     */
    private void layoutDrawers(Canvas canvas, int top) {
        int tabHeight = Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD_TIGHT * 2;
        int usableBottom = this.height - tabHeight;

        this.libraryTab = new PixelButton(Component.translatable("panel.mcskincreator.library"),
                PixelButton.Style.TAB, () -> toggleDrawer(Drawer.LIBRARY));
        this.layersTab = new PixelButton(Component.translatable("panel.mcskincreator.layers"),
                PixelButton.Style.TAB, () -> toggleDrawer(Drawer.LAYERS));
        this.libraryTab.fit(canvas).setActive(this.drawer == Drawer.LIBRARY);
        this.layersTab.fit(canvas).setActive(this.drawer == Drawer.LAYERS);

        int tabsWidth = this.libraryTab.width() + this.layersTab.width() + Metrics.SEGMENT_GAP;
        int tabsX = (this.width - tabsWidth) / 2;
        int tabsY = usableBottom + Metrics.PAD_TIGHT;
        this.libraryTab.setBounds(tabsX, tabsY, this.libraryTab.width(), Metrics.BUTTON_HEIGHT_COMPACT);
        this.layersTab.setBounds(tabsX + this.libraryTab.width() + Metrics.SEGMENT_GAP, tabsY,
                this.layersTab.width(), Metrics.BUTTON_HEIGHT_COMPACT);

        this.library.setFolded(false);
        this.layers.setFolded(false);
        this.library.setVisible(this.drawer == Drawer.LIBRARY);
        this.layers.setVisible(this.drawer == Drawer.LAYERS);

        if (this.drawer == Drawer.NONE) {
            this.scene.setBounds(0, top, this.width, usableBottom - top);
            this.library.setBounds(0, usableBottom, 0, 0);
            this.layers.setBounds(0, usableBottom, 0, 0);
            return;
        }

        Element open = this.drawer == Drawer.LIBRARY ? this.library : this.layers;
        if (this.height >= this.width) {
            int drawerHeight = (usableBottom - top) / 2;
            this.scene.setBounds(0, top, this.width, usableBottom - top - drawerHeight);
            open.setBounds(0, usableBottom - drawerHeight, this.width, drawerHeight);
        } else {
            int drawerWidth = Math.min(Metrics.libraryWidth(this.width), this.width / 2);
            open.setBounds(0, top, drawerWidth, usableBottom - top);
            this.scene.setBounds(drawerWidth, top, this.width - drawerWidth, usableBottom - top);
        }
    }

    private void toggleDrawer(Drawer requested) {
        this.drawer = this.drawer == requested ? Drawer.NONE : requested;
        this.relayout.run();
    }

    /** Below this width the two columns and the scene no longer fit side by side. */
    private int columnsMinimum() {
        return Metrics.MIN_LIBRARY_WIDTH + Metrics.MIN_LAYERS_WIDTH + Metrics.MIN_SCENE_WIDTH;
    }

    /** True while the side columns are drawers rather than columns. */
    public boolean narrow() {
        return this.width < columnsMinimum();
    }

    /** The "+" of the layers panel: bring the library forward. */
    public void revealLibrary() {
        this.library.setFolded(false);
        if (narrow()) {
            this.drawer = Drawer.LIBRARY;
        }
        this.relayout.run();
    }

    /**
     * Paints the four zones, in the order they have to be painted in.
     *
     * <p>The ground is the game's own: the panorama behind a menu, the world behind a
     * pause screen. Painting over it would be replacing something the player's resource
     * pack may well have chosen. The scene paints its own over its own rectangle, but
     * only when the backdrop chooser says to — that is the player asking.
     */
    public void draw(Paint paint, float delta) {
        // A window beside the scene leaves the scene in reach and nothing else, so nothing
        // else may light up under the pointer.
        Paint around = this.guest == null ? paint
                : new Paint(paint.canvas(), -1, -1, paint.time(), null);
        this.topBar.draw(around);
        this.scene.draw(paint, delta);
        if (this.library.visible()) {
            this.library.draw(paint);
        }
        if (this.layers.visible()) {
            (this.shownStack == null ? this.layers : this.shownStack).draw(around);
        }
        this.libraryEdge.draw(paint);
        this.layersEdge.draw(paint);
        drawTabs(paint);
    }

    /**
     * Gets the columns out of the way when the game is drawing the character.
     *
     * <p>A camera looking at the world needs the window, not a third of it: the game
     * draws the first-person arm low and to the right, which is exactly where the layers
     * column was. The fold is this screen's, not the player's, so their own choice is
     * remembered on the way in and given back on the way out.
     */
    private void foldForTheWorld() {
        boolean overlay = this.scene.overlaysGame();
        if (overlay == this.overlaid) {
            return;
        }
        this.overlaid = overlay;
        if (overlay) {
            this.foldedLibrary = this.library.folded();
            this.foldedLayers = this.layers.folded();
            this.drawer = Drawer.NONE;
        }
        this.library.setFolded(overlay || this.foldedLibrary);
        this.layers.setFolded(overlay || this.foldedLayers);
    }

    private void drawTabs(Paint paint) {
        if (this.libraryTab == null) {
            return;
        }
        Canvas canvas = paint.canvas();
        int barTop = this.libraryTab.y() - Metrics.PAD_TIGHT;
        Surface.panel(canvas, 0, barTop, this.width, this.height - barTop);
        this.libraryTab.draw(paint);
        this.layersTab.draw(paint);
    }

    /**
     * Everything in the chrome that can be clicked or focused, front to back.
     *
     * <p>A band comes after its own contents: it is in the list for the rail down its
     * edge, and a tile sitting on top of the rail would otherwise never be hit.
     */
    public List<Element> targets() {
        List<Element> targets = new ArrayList<>();
        targets.addAll(this.topBar.children());
        targets.addAll(this.scene.controls());
        if (this.library.visible()) {
            targets.addAll(this.library.hitTargets());
            if (this.libraryEdge.visible()) {
                targets.add(this.libraryEdge);
            }
            targets.add(this.library);
        }
        if (this.layers.visible()) {
            targets.addAll(this.layers.hitTargets());
            if (this.layersEdge.visible()) {
                targets.add(this.layersEdge);
            }
            targets.add(this.layers);
        }
        if (this.libraryTab != null) {
            targets.add(this.libraryTab);
            targets.add(this.layersTab);
        }
        targets.add(this.scene);
        return targets;
    }
}
