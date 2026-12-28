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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.ui.EditorChrome;
import fr.clixmods.mcsc.mod.ui.panel.Panel;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.ItemTile;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;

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
}
