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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.ui.EditorChrome;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.PanelWidths;
import fr.clixmods.mcsc.mod.ui.panel.Panel;
import fr.clixmods.mcsc.mod.ui.panel.ScenePanel;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.ItemTile;
import fr.clixmods.mcsc.mod.ui.widget.ListEntry;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import net.minecraft.network.chat.Component;

/**
 * Where everything landed, checked rather than looked at.
 *
 * <p>The preview says what the screen looks like at five sizes. This says that it
 * holds together at every size, which is a different question and not one anybody is
 * going to answer by eye: the arrangement changes at three thresholds and every panel
 * measures itself against the width it was given.
 *
 * <p>The rules are the ones that were actually broken. A control drawn outside the
 * screen is a control nobody can press. A control drawn outside its own panel is drawn
 * over the panel beside it. A control of no width is one that was laid out against a
 * number that came out negative, which is how a column too narrow for its contents
 * fails — quietly, with everything piled at one pixel.
 */
class EditorGeometryTest {
    @Test
    void nothingLandsOutsideTheScreen() {
        forEverySize((chrome, width, height) -> {
            for (Element element : chrome.targets()) {
                if (!element.visible()) {
                    continue;
                }
                int[] box = element.hitBox();
                if (box[2] == 0 || box[3] == 0) {
                    // Clipped away entirely, which is how a band too short for its
                    // contents gives up: they are out of reach, not off screen.
                    continue;
                }
                assertTrue(box[0] >= 0 && box[1] >= 0
                                && box[0] + box[2] <= width && box[1] + box[3] <= height,
                        () -> describe(element) + " is outside a " + width + "x" + height + " screen");
            }
        });
    }

    @Test
    void nothingLandsOutsideItsOwnPanel() {
        forEverySize((chrome, width, height) -> {
            for (Panel panel : List.of(chrome.library(), chrome.layers())) {
                if (!panel.visible()) {
                    continue;
                }
                for (Element child : panel.children()) {
                    if (!child.visible() || child == panel) {
                        continue;
                    }
                    int[] box = child.hitBox();
                    assertTrue(box[2] == 0 || box[3] == 0 || (box[0] >= panel.x()
                                    && box[0] + box[2] <= panel.x() + panel.width()),
                            () -> describe(child) + " runs past its panel at "
                                    + width + "x" + height);
                }
            }
        });
    }

    @Test
    void nothingIsLaidOutWithNoRoomAtAll() {
        forEverySize((chrome, width, height) -> {
            for (Element element : chrome.targets()) {
                if (!element.visible()) {
                    continue;
                }
                assertFalse(element.width() <= 0 || element.height() <= 0,
                        () -> describe(element) + " has no size at " + width + "x" + height);
            }
        });
    }

    /** The scene never disappears, whatever the width does. */
    @Test
    void theSceneIsAlwaysOnScreen() {
        forEverySize((chrome, width, height) -> assertTrue(
                chrome.scene().width() > 0 && chrome.scene().height() > 0,
                () -> "the scene vanished at " + width + "x" + height));
    }

    @Test
    void theColumnsLeaveTheSceneItsRoom() {
        forEverySize((chrome, width, height) -> assertTrue(
                chrome.narrow() || chrome.scene().width() >= Metrics.MIN_SCENE_WIDTH,
                () -> "the scene is squeezed at " + width + "x" + height));
    }

    /** A wider library shows more elements on a row. */
    @Test
    void theLibraryFillsItsWidthWithThumbnails() {
        int narrowest = tilesPerRow(960, Metrics.LIBRARY_MIN_WIDTH);
        int original = tilesPerRow(960, Metrics.libraryWidth(960));
        int widest = tilesPerRow(1400, Metrics.LIBRARY_MAX_WIDTH);
        assertEquals(Metrics.MIN_GRID_COLUMNS, narrowest);
        assertTrue(original > narrowest, "only " + original + " on a row at the original width");
        assertTrue(widest > original, "only " + widest + " on a row at the widest");
    }

    private static int tilesPerRow(int width, int libraryWidth) {
        EditorPreview preview = new EditorPreview().withCatalog(EditorPreview.sampleCatalog());
        preview.widths().choose(PanelWidths.Side.LIBRARY, libraryWidth);
        preview.render(width, 540);
        List<Element> tiles = preview.chrome().library().children().stream()
                .filter(ItemTile.class::isInstance).toList();
        return (int) tiles.stream().filter(tile -> tile.y() == tiles.get(0).y()).count();
    }

    /** What stands on the picture stands beside its neighbours, not on them. */
    @Test
    void theSceneControlsNeverOverlap() {
        forEverySize((chrome, width, height) -> {
            List<Element> controls = chrome.scene().controls().stream()
                    .filter(element -> element instanceof Dropdown || element instanceof PixelButton)
                    .toList();
            for (int first = 0; first < controls.size(); first++) {
                for (int second = first + 1; second < controls.size(); second++) {
                    Element one = controls.get(first);
                    Element other = controls.get(second);
                    assertFalse(overlap(one.hitBox(), other.hitBox()),
                            () -> describe(one) + " is on " + describe(other)
                                    + " at " + width + "x" + height);
                }
            }
        });
    }

    /** From the smallest screen the automatic scale gives, nothing of the scene is missing. */
    @Test
    void theSceneKeepsAllItsControls() {
        forEverySize((chrome, width, height) -> {
            if (width < 427 || chrome.scene().texture() != null) {
                return;
            }
            long menus = chrome.scene().controls().stream()
                    .filter(Dropdown.class::isInstance).count();
            assertEquals(4, menus, "view, camera, backdrop and pose at " + width + "x" + height);
        });
    }

    /** The size menu is the way back from a size that was too big: it cannot go missing. */
    @Test
    void theSizeMenuAndExportAreAlwaysInTheBar() {
        forEverySize((chrome, width, height) -> {
            if (width < 320) {
                return;
            }
            List<Element> bar = chrome.topBar().children();
            assertTrue(bar.stream().anyMatch(Dropdown.class::isInstance),
                    "no size menu at " + width + "x" + height);
            Element last = barButton(chrome, "gui.mcskincreator.export");
            assertTrue(last.x() + last.width() > width - 10,
                    "export left the end of the bar at " + width + "x" + height);
        });
    }

    /** The way out never goes, at any width, and nothing stands on it. */
    @Test
    void theWayOutIsAlwaysAtTheLeftOfTheBar() {
        forEverySize((chrome, width, height) -> {
            Element back = barButton(chrome, "gui.mcskincreator.back");
            assertTrue(back.x() < 10 && back.width() >= Metrics.BUTTON_HEIGHT_COMPACT,
                    () -> "the way out left its place at " + width + "x" + height);
            for (Element other : chrome.topBar().children()) {
                assertFalse(other != back && overlap(back.hitBox(), other.hitBox()),
                        () -> describe(other) + " is on the way out at " + width + "x" + height);
            }
        });
    }

    private static PixelButton barButton(EditorChrome chrome, String key) {
        return chrome.topBar().children().stream()
                .filter(PixelButton.class::isInstance).map(PixelButton.class::cast)
                .filter(button -> button.label().equals(Component.translatable(key)))
                .findFirst().orElseThrow();
    }

    /** Every category is one press away, or in the one menu that stands in for the list. */
    @Test
    void everyCategoryCanBeReached() {
        forEverySize((chrome, width, height) -> {
            if (!chrome.library().visible() || chrome.library().folded()) {
                return;
            }
            List<Element> targets = chrome.library().hitTargets();
            long lines = targets.stream().filter(ListEntry.class::isInstance).count();
            // The style has a menu of its own above them.
            boolean menu = targets.stream().filter(Dropdown.class::isInstance).count() > 1;
            assertTrue(menu != lines > 0,
                    "either the list or the menu, never both, at " + width + "x" + height);
            if (lines > 0 && height >= 360) {
                assertTrue(lines >= 14, "only " + lines + " categories on screen at "
                        + width + "x" + height);
            }
        });
    }

    private static boolean overlap(int[] one, int[] other) {
        return one[0] < other[0] + other[2] && other[0] < one[0] + one[2]
                && one[1] < other[1] + other[3] && other[1] < one[1] + one[3];
    }

    private interface Check {
        void run(EditorChrome chrome, int width, int height);
    }

    /**
     * Every size worth trying: the game's own, and a sweep across the thresholds.
     *
     * <p>The sweep is what finds the trouble. The three-column arrangement gives way to
     * drawers at a width that depends on the column width, which itself depends on the
     * width — so the interesting sizes are not round numbers and nobody would have
     * picked them by hand.
     *
     * <p>Every size is tried at the original column widths, the narrowest and the widest.
     */
    private static void forEverySize(Check check) {
        for (Sized sized : EVERY_SIZE) {
            check.run(sized.chrome(), sized.width(), sized.height());
        }
    }

    private record Sized(EditorChrome chrome, int width, int height) {
    }

    /** Laid out once for the whole class: no check changes what it looks at. */
    private static final List<Sized> EVERY_SIZE = everySize();

    private static List<Sized> everySize() {
        List<Sized> sizes = new ArrayList<>();
        for (int width = 200; width <= 1500; width += 17) {
            for (int height : new int[] {240, 360, 540, 720, 900}) {
                for (int asked : new int[] {0, 1, 5000}) {
                    sizes.add(laidOut(ScenePanel.View.MODEL, asked, width, height));
                }
            }
        }
        // The texture's own bars wrap and give way inside the scene: a coarser sweep, over
        // the widths that decide it.
        for (int width = 200; width <= 1500; width += 51) {
            for (int height : new int[] {240, 540}) {
                sizes.add(laidOut(ScenePanel.View.TEXTURE, 0, width, height));
                sizes.add(laidOut(ScenePanel.View.BOTH, 0, width, height));
            }
        }
        return sizes;
    }

    /** @param asked the width chosen for both columns, or 0 for none */
    private static Sized laidOut(ScenePanel.View view, int asked, int width, int height) {
        EditorPreview preview = new EditorPreview(EditorPreview.LONGEST_LANGUAGE, true)
                .withCatalog(EditorPreview.sampleCatalog())
                .withLayers(5);
        if (asked > 0) {
            preview.widths().choose(PanelWidths.Side.LIBRARY, asked);
            preview.widths().choose(PanelWidths.Side.LAYERS, asked);
        }
        preview.chrome().scene().show(view);
        preview.render(width, height);
        return new Sized(preview.chrome(), width, height);
    }

    private static String describe(Element element) {
        int[] box = element.hitBox();
        return element.getClass().getSimpleName()
                + "[" + box[0] + "," + box[1] + " " + box[2] + "x" + box[3] + "]";
    }
}
