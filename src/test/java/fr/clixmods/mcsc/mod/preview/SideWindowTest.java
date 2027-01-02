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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.Fixtures;
import fr.clixmods.mcsc.mod.catalog.CatalogModel;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.skin.SkinThumbnails;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.panel.ScenePanel;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.ItemTile;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.TextInput;
import fr.clixmods.mcsc.mod.ui.window.ModelsWindow;
import fr.clixmods.mcsc.mod.ui.window.NewWindow;
import fr.clixmods.mcsc.mod.ui.window.SideWindow;
import fr.clixmods.mcsc.mod.ui.window.SkinsWindow;
import net.minecraft.network.chat.Component;

/** The windows that list skins: where they stand, and what they say is pointed at. */
class SideWindowTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 540;

    private final List<CatalogModel> models = new ArrayList<>();
    /** Every report the window made, in order; null is "nothing any more". */
    private final List<Object> reports = new ArrayList<>();
    /** What the "New" window was asked to start from, in order. */
    private final List<Object> chosen = new ArrayList<>();

    SideWindowTest() {
        for (int index = 0; index < 40; index++) {
            this.models.add(Fixtures.readyMade("model" + index, CatalogModel.Kind.MODEL, false));
        }
    }

    private ModelsWindow modelsWindow() {
        return new ModelsWindow(() -> this.models, text -> Component.literal(text.base()), () -> null,
                model -> { }, this.reports::add, List.of(SkinStyle.CLASSIC, SkinStyle.GRADIENT),
                () -> SkinStyle.CLASSIC, style -> { }, null);
    }

    private static final NewWindow.Player NOTCH = new NewWindow.Player("a", "Notch", null, null);

    private NewWindow newWindow() {
        return new NewWindow(() -> new NewWindow.Players(List.of(NOTCH,
                new NewWindow.Player("b", "a_very_long_name", null, Component.literal("no answer"))), false, null),
                player -> null, () -> null,
                new NewWindow.Models(() -> this.models, text -> Component.literal(text.base()), () -> null,
                        () -> List.of(SkinStyle.CLASSIC, SkinStyle.GRADIENT), () -> SkinStyle.CLASSIC,
                        style -> { }, () -> null),
                new NewWindow.Actions(() -> this.chosen.add("blank"), this.chosen::add, this.chosen::add,
                        player -> this.chosen.add("removed " + player.key()), this.chosen::add),
                this.reports::add, null);
    }

    /** A press and its release on the middle of a control, offered the way the screen does. */
    private static void click(SideWindow<?> window, Element control) {
        double x = control.x() + control.width() / 2.0;
        double y = control.y() + control.height() / 2.0;
        for (Element child : window.children()) {
            if (child.mouseDown(x, y, InputConstants.MOUSE_BUTTON_LEFT)) {
                child.mouseUp(x, y, InputConstants.MOUSE_BUTTON_LEFT);
                return;
            }
        }
    }

    /** "New" shows what is pointed at, and starts nothing until something is pressed. */
    @Test
    void eachStartIsShownThenChosen() {
        NewWindow window = newWindow();
        EditorPreview preview = over(window);
        preview.render(WIDTH, HEIGHT);
        List<Element> starts = tiles(window).stream().filter(child -> !(child instanceof TextInput)).toList();

        pointAt(preview, starts.get(0));
        pointAt(preview, starts.get(1));
        assertEquals(List.of(new NewWindow.Blank(), NOTCH), this.reports);
        assertEquals(List.of(), this.chosen);

        click(window, starts.get(0));
        click(window, starts.get(1));
        click(window, starts.get(3));
        assertEquals(List.of("blank", NOTCH, this.models.get(0)), this.chosen);
    }

    /** The cross stands on the player's tile, and a press on it must not start from them. */
    @Test
    void removingAPlayerDoesNotStartFromThem() {
        NewWindow window = newWindow();
        over(window).render(WIDTH, HEIGHT);
        Element tile = tiles(window).stream().filter(child -> !(child instanceof TextInput)).toList().get(1);
        Element cross = window.children().stream().filter(PixelButton.class::isInstance)
                .filter(child -> child.y() == tile.y() && child.x() > tile.x()).findFirst().orElseThrow();
        click(window, cross);
        assertEquals(List.of("removed a"), this.chosen);
    }

    /** The plain body and the field are in sight without a scroll, in the smallest automatic size. */
    @Test
    void theFieldIsInSightAsTheWindowOpens() {
        NewWindow window = newWindow();
        over(window).render(640, 360);
        Element field = window.children().stream().filter(TextInput.class::isInstance).findFirst().orElseThrow();
        assertTrue(field.y() + field.height() < 340);
    }

    private SkinsWindow skinsWindow() {
        List<SavedSkin> skins = List.of(new SavedSkin("a", "Knight", 2, new JsonObject()),
                new SavedSkin("b", "A very long name for a skin", 1, new JsonObject()));
        return new SkinsWindow(() -> new SkinsWindow.Library(skins, false, Component.empty()), () -> "a",
                new SkinThumbnails(), new SkinsWindow.Actions(skin -> { }, skin -> { }, skin -> { },
                        skin -> { }, () -> { }, () -> { }, () -> { }, () -> { }), this.reports::add);
    }

    private static EditorPreview over(SideWindow<?> window) {
        return new EditorPreview().withCatalog(EditorPreview.sampleCatalog()).withLayers(5).withWindow(window);
    }

    /** The controls of the body: neither the cross nor the style. */
    private static List<Element> tiles(SideWindow<?> window) {
        return window.children().stream().filter(child -> !(child instanceof PixelButton) && !(child instanceof Dropdown<?>)).toList();
    }

    private static void pointAt(EditorPreview preview, Element element) {
        preview.pointingAt(element.x() + element.width() / 2, element.y() + element.height() / 2)
                .render(WIDTH, HEIGHT);
    }

    @Test
    void theWindowNeverCoversTheSceneNorLeavesTheScreen() {
        for (int width = 200; width <= 1500; width += 17) {
            for (int height : new int[] {240, 360, 540, 900}) {
                for (SideWindow<?> window : List.of(modelsWindow(), skinsWindow(), newWindow())) {
                    EditorPreview preview = over(window);
                    preview.render(width, height);
                    ScenePanel scene = preview.chrome().scene();
                    String at = window.getClass().getSimpleName() + " at " + width + "x" + height;

                    assertTrue(scene.width() >= Math.min(width / 2, 200) && scene.height() >= 100, at);
                    for (Element child : window.children()) {
                        assertTrue(child.width() > 0 && child.height() > 0, at);
                        assertTrue(child.x() >= 0 && child.x() + child.width() <= width, at);
                        assertTrue(child.x() + child.width() <= scene.x()
                                || child.y() + child.height() > scene.y() + scene.height(), at);
                    }
                }
            }
        }
    }

    @Test
    void pointingIsReportedOncePerEntryAndOnceOnLeaving() {
        ModelsWindow window = modelsWindow();
        EditorPreview preview = over(window);
        preview.render(WIDTH, HEIGHT);

        pointAt(preview, tiles(window).get(1));
        pointAt(preview, tiles(window).get(1));
        // Backwards, so the tile reached is drawn before the one left.
        pointAt(preview, tiles(window).get(0));
        preview.pointingAt(WIDTH / 2 + 50, HEIGHT / 2).render(WIDTH, HEIGHT);

        List<Object> expected = new ArrayList<>(List.of(this.models.get(1), this.models.get(0)));
        expected.add(null);
        assertEquals(expected, this.reports);
    }

    /** The tiles are made again by a scroll, under a pointer that has not moved. */
    @Test
    void scrollingUnderAStillPointerReportsTheEntryThatArrives() {
        ModelsWindow window = modelsWindow();
        EditorPreview preview = over(window);
        preview.render(WIDTH, HEIGHT);
        pointAt(preview, tiles(window).get(3));

        assertTrue(window.scroll(-20));
        preview.render(WIDTH, HEIGHT);

        assertEquals(2, this.reports.size());
        assertTrue(this.models.indexOf(this.reports.get(1)) > 3);
    }

    @Test
    void aWindowOpenedAgainStartsWithNothingPointedAt() {
        ModelsWindow window = modelsWindow();
        EditorPreview preview = over(window);
        preview.render(WIDTH, HEIGHT);
        pointAt(preview, tiles(window).get(0));

        window.reset();

        assertEquals(2, this.reports.size());
        assertEquals(null, this.reports.get(1));
    }

    /** A skin is something one turns round to look at: the scene is not the backdrop. */
    @Test
    void pressingTheSceneDoesNotCloseTheWindowAndPressingTheLayersDoes() {
        ModelsWindow window = modelsWindow();
        EditorPreview preview = over(window);
        preview.render(WIDTH, HEIGHT);

        assertFalse(window.pressOutside(WIDTH / 2, HEIGHT / 2));
        assertFalse(window.releaseClosesWindow(WIDTH - 20, HEIGHT / 2));
        assertTrue(window.pressOutside(WIDTH - 20, HEIGHT / 2));
        assertTrue(window.releaseClosesWindow(WIDTH - 20, HEIGHT / 2));
    }

    /** The buttons of a row sit on it, and a press on one must not open the skin. */
    @Test
    void theRowLeavesItsButtonsTheirPress() {
        SkinsWindow window = skinsWindow();
        for (int width : new int[] {320, 427, WIDTH}) {
            over(window).render(width, HEIGHT);
            List<Element> rows = tiles(window);
            for (Element child : window.children()) {
                if (!(child instanceof PixelButton) || rows.stream().noneMatch(row ->
                        row.contains(child.x() + 1, child.y() + 1))) {
                    continue;
                }
                for (Element row : rows) {
                    assertFalse(row.mouseDown(child.x() + 1, child.y() + 1, 0));
                    assertFalse(row.mouseDown(child.x() + child.width() - 1, child.y() + 1, 0));
                }
            }
        }
    }

    /** Closing the window gives the library and the open drawer back as they were. */
    @Test
    void closingGivesTheLibraryItsPlaceBack() {
        EditorPreview preview = over(modelsWindow());
        preview.render(WIDTH, HEIGHT);
        assertFalse(preview.chrome().library().visible());

        preview.withWindow(null).render(WIDTH, HEIGHT);
        assertTrue(preview.chrome().library().visible());
    }

    /** What lands under the pointer as the library comes back was not pointed at. */
    @Test
    void theLibraryWaitsForThePointerToMoveOnceItIsBack() {
        EditorPreview preview = over(modelsWindow());
        preview.render(WIDTH, HEIGHT);
        preview.withWindow(null).render(WIDTH, HEIGHT);
        Element tile = preview.elements().stream().filter(ItemTile.class::isInstance).findFirst().orElseThrow();

        preview.withWindow(modelsWindow()).render(WIDTH, HEIGHT);
        preview.withWindow(null).pointingAt(tile.x() + 5, tile.y() + 5).render(WIDTH, HEIGHT);
        preview.render(WIDTH, HEIGHT);
        assertNull(preview.pointed());

        preview.pointingAt(tile.x() + 6, tile.y() + 5).render(WIDTH, HEIGHT);
        assertNotNull(preview.pointed());
    }
}
