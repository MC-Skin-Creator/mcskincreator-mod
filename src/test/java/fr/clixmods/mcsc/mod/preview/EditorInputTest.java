/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import org.junit.jupiter.api.Test;

import com.mojang.blaze3d.platform.InputConstants;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.paint.SheetView;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.scene.CameraMode;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.ui.EditorChrome;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.PanelWidths;
import fr.clixmods.mcsc.mod.ui.panel.Panel;
import fr.clixmods.mcsc.mod.ui.panel.ScenePanel;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.ItemTile;
import fr.clixmods.mcsc.mod.ui.widget.LayerRow;
import fr.clixmods.mcsc.mod.ui.widget.PanelEdge;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import net.minecraft.network.chat.Component;

/**
 * Where the pointer's input actually goes, which a picture cannot show.
 *
 * <p>The preview draws the editor; this asks the laid-out editor the questions the
 * screen asks it when something is clicked or scrolled. Both columns are on screen at
 * once and both answer the wheel, so which one answers is not a detail — it is the
 * difference between scrolling the list under the pointer and scrolling the other one.
 */
class EditorInputTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 540;

    private static EditorChrome laidOut() {
        return laidOut(HEIGHT);
    }

    private static EditorChrome laidOut(int height) {
        EditorPreview preview = new EditorPreview()
                .withCatalog(EditorPreview.sampleCatalog())
                .withLayers(5);
        preview.render(WIDTH, height);
        return preview.chrome();
    }

    /**
     * The wheel goes to the column the pointer is over.
     *
     * <p>Both columns used to test the pointer's height and nothing else, and the screen
     * offers the wheel to the library first — so with the pointer over the layers, the
     * library took it and scrolled itself. The layer list simply would not scroll to the
     * wheel, though dragging its handle worked, which is what made it look like a focus
     * problem rather than a hit test with a dimension missing.
     */
    @Test
    void theLibraryDoesNotTakeAWheelOverTheLayers() {
        EditorChrome chrome = laidOut();
        Panel library = chrome.library();
        Panel layers = chrome.layers();
        int middle = HEIGHT / 2;

        assertTrue(layers.x() > library.x() + library.width(),
                "this size should put the two columns side by side");
        assertFalse(library.scroll(layers.x() + 2, middle, -1.0),
                "the library answered a wheel over the layers column");
        assertFalse(library.scroll(layers.x() + layers.width() - 2, middle, -1.0),
                "the library answered a wheel over the far edge of the layers column");
    }

    /** And the other way about, so the fix is a hit test and not an ordering accident. */
    @Test
    void theLayersDoNotTakeAWheelOverTheLibrary() {
        EditorChrome chrome = laidOut();
        Panel library = chrome.library();
        int middle = HEIGHT / 2;

        assertFalse(chrome.layers().scroll(library.x() + 2, middle, -1.0),
                "the layers answered a wheel over the library column");
    }

    /**
     * The library still scrolls when the pointer really is on it.
     *
     * <p>Short on purpose: at the full height the sample catalogue fits in the column
     * and there is nothing to scroll to, which is a true answer to a different question.
     */
    @Test
    void theLibraryTakesAWheelOverItself() {
        EditorChrome chrome = laidOut(300);
        Panel library = chrome.library();
        assertTrue(library.scroll(library.x() + library.width() / 2, 150, -1.0),
                "the library should scroll to a wheel inside its own column");
    }

    /** The scene is between them, and neither column reaches into it. */
    @Test
    void neitherColumnTakesAWheelOverTheScene() {
        EditorChrome chrome = laidOut();
        int middleOfScene = chrome.scene().x() + chrome.scene().width() / 2;
        assertFalse(chrome.library().scroll(middleOfScene, HEIGHT / 2, -1.0));
        assertFalse(chrome.layers().scroll(middleOfScene, HEIGHT / 2, -1.0));
    }

    /**
     * Choosing a style shows that style's elements and leaves the player in the
     * category they were browsing.
     */
    @Test
    void aStyleChangesTheElementsAndNotThePlace() {
        EditorPreview preview = new EditorPreview().withCatalog(EditorPreview.sampleCatalog());
        preview.render(WIDTH, HEIGHT);
        List<CatalogItem> classic = tiles(preview);
        assertFalse(classic.isEmpty());
        assertTrue(classic.stream().allMatch(item -> item.style() == SkinStyle.CLASSIC),
                "the library opens on the classic style alone");

        choose(preview, SkinStyle.GRADIENT);

        List<CatalogItem> gradient = tiles(preview);
        assertEquals(SkinStyle.GRADIENT, preview.style());
        assertTrue(gradient.stream().allMatch(item -> item.style() == SkinStyle.GRADIENT));
        assertEquals(classic.stream().map(CatalogItem::name).toList(),
                gradient.stream().map(CatalogItem::name).toList());
    }

    /** The random button needs something to draw from, and is absent until there is. */
    @Test
    void theRandomButtonWaitsForACatalogue() {
        EditorPreview empty = new EditorPreview("en_us");
        empty.render(WIDTH, HEIGHT);
        assertFalse(hasButton(empty, "Random"));

        EditorPreview loaded = new EditorPreview("en_us").withCatalog(EditorPreview.sampleCatalog());
        loaded.render(WIDTH, HEIGHT);
        assertTrue(hasButton(loaded, "Random"));
    }

    private static boolean hasButton(EditorPreview preview, String label) {
        return preview.elements().stream().filter(PixelButton.class::isInstance).map(PixelButton.class::cast)
                .anyMatch(button -> button.label().getString().equals(label));
    }

    /**
     * Going back to the tile before is still pointing at a tile. The one left used to
     * report it after the one reached had, and took the preview off with it.
     */
    @Test
    void movingBackToThePreviousTileKeepsPointingAtIt() {
        EditorPreview preview = new EditorPreview().withCatalog(EditorPreview.sampleCatalog());
        preview.render(WIDTH, HEIGHT);
        List<ItemTile> tiles = preview.elements().stream().filter(ItemTile.class::isInstance)
                .map(ItemTile.class::cast).toList();

        for (int index : new int[] {1, 0}) {
            ItemTile tile = tiles.get(index);
            preview.redraw(tile.x() + tile.width() / 2, tile.y() + tile.height() / 2);
            assertSame(tile, preview.pointed());
        }
        preview.redraw(-1, -1);
        assertNull(preview.pointed());
    }

    /** A tile made again under the pointer still has to be left when the pointer goes. */
    @Test
    void aLayoutUnderThePointerDoesNotLoseTheLeaving() {
        EditorPreview preview = new EditorPreview().withCatalog(EditorPreview.sampleCatalog());
        preview.render(WIDTH, HEIGHT);
        ItemTile tile = preview.elements().stream().filter(ItemTile.class::isInstance)
                .map(ItemTile.class::cast).findFirst().orElseThrow();
        preview.redraw(tile.x() + 1, tile.y() + 1);
        assertSame(tile, preview.pointed());

        preview.render(WIDTH, HEIGHT);
        assertNull(preview.pointed());
    }

    private static List<CatalogItem> tiles(EditorPreview preview) {
        return preview.elements().stream().filter(ItemTile.class::isInstance)
                .map(element -> ((ItemTile) element).item()).toList();
    }

    /** Opens the library's first dropdown and picks {@code style} with the keyboard. */
    private static void choose(EditorPreview preview, SkinStyle style) {
        Dropdown<?> chooser = preview.chrome().library().hitTargets().stream()
                .filter(Dropdown.class::isInstance)
                .map(element -> (Dropdown<?>) element).findFirst().orElseThrow();
        chooser.activate();
        for (int steps = style.ordinal() - preview.style().ordinal(); steps > 0; steps--) {
            chooser.keyDown(InputConstants.KEY_DOWN, 0);
        }
        chooser.keyDown(InputConstants.KEY_RETURN, 0);
        preview.render(WIDTH, HEIGHT);
    }

    // ------------------------------------------------------- the columns' edges

    private static EditorPreview editor(int width) {
        EditorPreview preview = new EditorPreview()
                .withCatalog(EditorPreview.sampleCatalog())
                .withLayers(5);
        preview.render(width, HEIGHT);
        return preview;
    }

    /** Offers a press to the editor the way the screen does, and says who took it. */
    private static Element press(EditorPreview preview, double x) {
        for (Element element : preview.chrome().targets()) {
            if (element.mouseDown(x, HEIGHT / 2.0, InputConstants.MOUSE_BUTTON_LEFT)) {
                return element;
            }
        }
        return null;
    }

    /** One whole gesture, laid out again after every move as the screen does. */
    private static void drag(EditorPreview preview, int screenWidth, double from, double to) {
        Element edge = press(preview, from);
        assertTrue(edge instanceof PanelEdge, "the press at " + from + " missed the edge: " + edge);
        for (int step = 1; step <= 10; step++) {
            double x = from + (to - from) * step / 10;
            edge.mouseDrag(x, HEIGHT / 2.0, 0, 0, InputConstants.MOUSE_BUTTON_LEFT);
            preview.render(screenWidth, HEIGHT);
        }
        edge.mouseUp(to, HEIGHT / 2.0, InputConstants.MOUSE_BUTTON_LEFT);
    }

    private static int libraryEdge(EditorPreview preview) {
        return preview.chrome().library().x() + preview.chrome().library().width();
    }

    private static int layersEdge(EditorPreview preview) {
        return preview.chrome().layers().x();
    }

    @Test
    void eachColumnFollowsItsEdge() {
        EditorPreview preview = editor(WIDTH);
        drag(preview, WIDTH, libraryEdge(preview) - 1, libraryEdge(preview) + 49);
        assertEquals(Metrics.libraryWidth(WIDTH) + 50, preview.chrome().library().width());
        assertEquals(Metrics.layersWidth(WIDTH), preview.chrome().layers().width());

        drag(preview, WIDTH, layersEdge(preview), layersEdge(preview) - 40);
        assertEquals(Metrics.layersWidth(WIDTH) + 40, preview.chrome().layers().width());
        assertEquals(Metrics.libraryWidth(WIDTH) + 50, preview.chrome().library().width());
        assertEquals(WIDTH, preview.chrome().layers().x() + preview.chrome().layers().width());
    }

    @Test
    void anEdgeStopsWhereTheSceneNeedsItsRoom() {
        int width = 640;
        EditorPreview preview = editor(width);
        drag(preview, width, libraryEdge(preview), width);
        assertEquals(Metrics.MIN_SCENE_WIDTH, preview.chrome().scene().width());
        assertEquals(Metrics.layersWidth(width), preview.chrome().layers().width(),
                "dragging one column moved the other");
        drag(preview, width, libraryEdge(preview), 0);
        assertEquals(Metrics.LIBRARY_MIN_WIDTH, preview.chrome().library().width());
    }

    @Test
    void aDoubleClickGivesTheOriginalWidthBack() {
        EditorPreview preview = editor(WIDTH);
        drag(preview, WIDTH, libraryEdge(preview), libraryEdge(preview) + 60);
        for (int click = 0; click < 2; click++) {
            Element edge = press(preview, libraryEdge(preview));
            assertTrue(edge instanceof PanelEdge);
            edge.mouseUp(0, 0, InputConstants.MOUSE_BUTTON_LEFT);
        }
        preview.render(WIDTH, HEIGHT);
        assertEquals(Metrics.libraryWidth(WIDTH), preview.chrome().library().width());
    }

    /** A click in a window too small for the choice must not make the small width the choice. */
    @Test
    void aClickThatGoesNowhereChoosesNothing() {
        EditorPreview preview = editor(1480);
        preview.widths().choose(PanelWidths.Side.LIBRARY, 480);
        preview.render(620, HEIGHT);
        assertTrue(preview.chrome().library().width() < 480);
        Element edge = press(preview, libraryEdge(preview));
        edge.mouseDrag(libraryEdge(preview), 10, 0, 0, InputConstants.MOUSE_BUTTON_LEFT);
        edge.mouseUp(libraryEdge(preview), 10, InputConstants.MOUSE_BUTTON_LEFT);
        preview.render(1480, HEIGHT);
        assertEquals(480, preview.chrome().library().width());
    }

    /** The scroll rail and the layer rows run along the edges, and keep all their pixels. */
    @Test
    void anEdgeTakesNothingFromWhatIsBesideIt() {
        EditorPreview preview = new EditorPreview()
                .withCatalog(EditorPreview.sampleCatalog())
                .withLayers(12);
        preview.render(WIDTH, 300);
        EditorChrome chrome = preview.chrome();
        List<Element> edges = chrome.targets().stream().filter(PanelEdge.class::isInstance).toList();
        assertEquals(2, edges.size());
        int barRight = libraryEdge(preview) - Metrics.PANEL_INSET;
        for (int x = barRight - Metrics.RAIL_WIDTH; x < barRight; x++) {
            assertFalse(edges.get(0).contains(x, 200), "the edge covers the scroll rail");
        }
        for (Element target : chrome.targets()) {
            if (target instanceof LayerRow || target instanceof ItemTile) {
                for (Element edge : edges) {
                    int[] box = target.hitBox();
                    assertTrue(box[0] >= edge.x() + edge.width() || box[0] + box[2] <= edge.x(),
                            "an edge covers a row or a tile");
                }
            }
        }
    }

    @Test
    void aFoldedColumnAndADrawerHaveNoEdge() {
        EditorPreview preview = editor(WIDTH);
        preview.widths().choose(PanelWidths.Side.LIBRARY, 240);
        preview.chrome().library().setFolded(true);
        preview.render(WIDTH, HEIGHT);
        assertEquals(1, preview.elements().stream().filter(PanelEdge.class::isInstance).count());
        preview.chrome().library().setFolded(false);
        preview.render(WIDTH, HEIGHT);
        assertEquals(240, preview.chrome().library().width());

        preview.render(500, HEIGHT);
        assertEquals(0, preview.elements().stream().filter(PanelEdge.class::isInstance).count());
    }

    /** Held, the edge owns the pointer, and a press does not leave the focus on it. */
    @Test
    void aHeldEdgeOwnsThePointer() {
        EditorPreview preview = editor(WIDTH);
        Element edge = press(preview, layersEdge(preview));
        assertTrue(edge.overlayActive());
        assertFalse(edge.focusable());
        edge.mouseUp(0, 0, InputConstants.MOUSE_BUTTON_LEFT);
        assertFalse(edge.overlayActive());
        assertTrue(edge.focusable());
    }

    /** The cursor is a double arrow on an edge or while one is held, and nowhere else. */
    @Test
    void theCursorFollowsTheEdge() {
        EditorPreview preview = editor(WIDTH);
        int edgeX = layersEdge(preview);
        assertTrue(resizing(preview, edgeX, false));
        assertFalse(resizing(preview, edgeX, true), "an open menu owns the pointer");
        assertFalse(resizing(preview, edgeX - Metrics.PANEL_INSET - 1, false));
        assertFalse(resizing(preview, edgeX + Metrics.PANEL_INSET, false));

        Element edge = press(preview, edgeX);
        assertTrue(resizing(preview, edgeX - 200, true), "a held edge keeps the cursor");
        edge.mouseUp(0, 0, InputConstants.MOUSE_BUTTON_LEFT);
        assertFalse(resizing(preview, edgeX - 200, false));
    }

    private static boolean resizing(EditorPreview preview, int x, boolean blocked) {
        return PanelEdge.pointedAt(preview.chrome().targets(),
                new Paint(null, x, HEIGHT / 2, 0L, null, blocked));
    }

    /** The "+" of the layers: one drawing above the selected layer, in every view, and one undo. */
    @Test
    void thePlusMakesOneDrawingAboveTheSelectedLayer() {
        for (ScenePanel.View view : ScenePanel.View.values()) {
            EditorPreview preview = editor(WIDTH);
            preview.chrome().scene().show(view);
            preview.render(WIDTH, HEIGHT);
            Layer below = preview.project().layers().get(1);
            preview.project().select(below);

            PixelButton plus = preview.chrome().layers().hitTargets().stream()
                    .filter(PixelButton.class::isInstance).map(PixelButton.class::cast)
                    .filter(button -> button.label().equals(Component.translatable("gui.mcskincreator.add")))
                    .findFirst().orElseThrow();
            plus.activate();

            assertEquals(6, preview.project().layers().size());
            assertTrue(preview.project().layers().get(2) instanceof PaintLayer);
            assertSame(preview.project().layers().get(2), preview.project().selected());
            assertNotNull(preview.chrome().scene().texture(), "nowhere to draw from " + view);

            preview.history().undo();
            assertEquals(5, preview.project().layers().size());
            assertFalse(preview.history().canUndo(), "more than one step from " + view);
        }
    }

    @Test
    void theArrowsMoveTheEdgeTheWayTheyPoint() {
        EditorPreview preview = editor(WIDTH);
        for (Element edge : preview.elements().stream().filter(PanelEdge.class::isInstance).toList()) {
            assertTrue(edge.keyDown(InputConstants.KEY_RIGHT, 0));
        }
        preview.render(WIDTH, HEIGHT);
        assertTrue(preview.chrome().library().width() > Metrics.libraryWidth(WIDTH));
        assertTrue(preview.chrome().layers().width() < Metrics.layersWidth(WIDTH));
    }

    // ------------------------------------------------------------------ drawing with the mouse

    private static EditorPreview drawing() {
        EditorPreview preview = new EditorPreview();
        preview.chrome().scene().show(ScenePanel.View.BOTH);
        preview.render(WIDTH, HEIGHT);
        return preview;
    }

    /** The middle of a texel, on the screen. */
    private static double[] at(EditorPreview preview, int x, int y) {
        SheetView view = preview.chrome().scene().texture().view();
        return new double[] {view.originX() + (x + 0.5) * view.texel(), view.originY() + (y + 0.5) * view.texel()};
    }

    private static int alpha(EditorPreview preview, int x, int y) {
        return preview.project().isEmpty() ? 0
                : ((PaintLayer) preview.project().layers().get(0)).pixels()[(y * 64 + x) * 4 + 3] & 0xFF;
    }

    /**
     * A stroke goes all the way to where the button came up. The game hands moves out once
     * a frame and a release at once, so a quick stroke ends further than its last move.
     */
    @Test
    void aStrokeEndsWhereTheButtonIsReleased() {
        EditorPreview preview = drawing();
        ScenePanel scene = preview.chrome().scene();
        double[] from = at(preview, 8, 8);
        double[] on = at(preview, 10, 8);
        double[] to = at(preview, 14, 8);

        assertTrue(scene.mouseDown(from[0], from[1], InputConstants.MOUSE_BUTTON_LEFT));
        scene.mouseDrag(on[0], on[1], on[0] - from[0], 0, InputConstants.MOUSE_BUTTON_LEFT);
        scene.mouseUp(to[0], to[1], InputConstants.MOUSE_BUTTON_LEFT);

        for (int x = 8; x <= 14; x++) {
            assertEquals(255, alpha(preview, x, 8), "texel " + x);
        }
        assertEquals(0, alpha(preview, 15, 8));
        assertFalse(preview.painting().stroke().active());
    }

    /** Under a window the sheet may show another skin: a press must not paint the project. */
    @Test
    void nothingIsDrawnUnderAWindow() {
        EditorPreview preview = drawing();
        preview.painting().setSuspended(true);
        ScenePanel scene = preview.chrome().scene();
        double[] texel = at(preview, 20, 20);

        scene.mouseDown(texel[0], texel[1], InputConstants.MOUSE_BUTTON_LEFT);
        scene.mouseUp(texel[0], texel[1], InputConstants.MOUSE_BUTTON_LEFT);

        assertTrue(preview.project().isEmpty());
    }

    /** The other buttons slide the sheet, and one pressed during a stroke does not end it. */
    @Test
    void onlyTheLeftButtonDraws() {
        EditorPreview preview = drawing();
        ScenePanel scene = preview.chrome().scene();
        SheetView view = preview.chrome().scene().texture().view();
        double[] from = at(preview, 20, 20);
        scene.scroll(from[0], from[1], 1);
        scene.scroll(from[0], from[1], 1);
        int left = view.originX();

        scene.mouseDown(from[0], from[1], InputConstants.MOUSE_BUTTON_RIGHT);
        scene.mouseDrag(from[0] + 5, from[1], 5, 0, InputConstants.MOUSE_BUTTON_RIGHT);
        scene.mouseUp(from[0] + 5, from[1], InputConstants.MOUSE_BUTTON_RIGHT);
        assertEquals(left + 5, view.originX());
        assertTrue(preview.project().isEmpty());

        double[] texel = at(preview, 20, 20);
        scene.mouseDown(texel[0], texel[1], InputConstants.MOUSE_BUTTON_LEFT);
        scene.mouseDown(texel[0], texel[1], InputConstants.MOUSE_BUTTON_RIGHT);
        scene.mouseUp(texel[0], texel[1], InputConstants.MOUSE_BUTTON_RIGHT);
        assertTrue(preview.painting().stroke().active());
        scene.mouseUp(texel[0], texel[1], InputConstants.MOUSE_BUTTON_LEFT);
        assertEquals(255, alpha(preview, 20, 20));
    }

    /** The game centres the character in the window, so half of it would be under the texture. */
    @Test
    void theTextureAndTheWorldAreNeverOnScreenTogether() {
        ScenePanel scene = new EditorPreview(EditorPreview.LONGEST_LANGUAGE, true).chrome().scene();
        scene.show(ScenePanel.View.BOTH);
        scene.chooseCamera(CameraMode.IN_GAME);
        assertTrue(scene.overlaysGame());
        assertEquals(ScenePanel.View.MODEL, scene.view());

        scene.show(ScenePanel.View.TEXTURE);
        assertFalse(scene.overlaysGame());
        assertEquals(ScenePanel.View.TEXTURE, scene.view());
    }
}
