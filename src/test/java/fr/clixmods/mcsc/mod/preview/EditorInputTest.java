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

import com.mojang.blaze3d.platform.InputConstants;
import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.paint.SheetView;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.ui.EditorChrome;
import fr.clixmods.mcsc.mod.ui.panel.Panel;
import fr.clixmods.mcsc.mod.ui.panel.ScenePanel;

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
}
