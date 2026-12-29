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

import java.util.List;

import org.junit.jupiter.api.Test;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.ui.widget.LayerRow;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;

/** The top bar's Undo and Redo, and the editor that has to follow them. */
class HistoryButtonsTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 540;

    /**
     * The bar's Undo and Redo leave the column listing the stack as it now is. Both
     * replace every layer with a copy, so a row laid out before them edits nothing.
     */
    @Test
    void theHistoryButtonsRefreshTheLayers() {
        EditorPreview preview = editor();
        preview.history().record();
        preview.project().remove(preview.project().layers().get(4));
        preview.render(WIDTH, HEIGHT);

        click(preview, "Undo");
        assertEquals(5, preview.project().layers().size());
        assertEquals(preview.project().displayOrder(), listed(preview));

        click(preview, "Redo");
        assertEquals(4, preview.project().layers().size());
        assertEquals(preview.project().displayOrder(), listed(preview));
    }

    /** Hiding a layer lays nothing out again, and can be undone from the bar all the same. */
    @Test
    void undoIsOfferedAfterAnEditThatMovesNothing() {
        EditorPreview preview = editor();
        assertFalse(button(preview, "Undo").enabled());

        preview.history().record();
        preview.paintAgain(WIDTH, HEIGHT);
        assertTrue(button(preview, "Undo").enabled());
    }

    private static EditorPreview editor() {
        EditorPreview preview = new EditorPreview("en_us")
                .withCatalog(EditorPreview.sampleCatalog()).withLayers(5);
        preview.render(WIDTH, HEIGHT);
        return preview;
    }

    private static PixelButton button(EditorPreview preview, String label) {
        return preview.elements().stream().filter(PixelButton.class::isInstance)
                .map(PixelButton.class::cast)
                .filter(button -> button.label().getString().equals(label))
                .findFirst().orElseThrow();
    }

    private static void click(EditorPreview preview, String label) {
        PixelButton button = button(preview, label);
        int x = button.x() + button.width() / 2;
        int y = button.y() + button.height() / 2;
        button.mouseDown(x, y, InputConstants.MOUSE_BUTTON_LEFT);
        button.mouseUp(x, y, InputConstants.MOUSE_BUTTON_LEFT);
        preview.settle(WIDTH, HEIGHT);
    }

    private static List<Layer> listed(EditorPreview preview) {
        return preview.elements().stream().filter(LayerRow.class::isInstance)
                .map(element -> ((LayerRow) element).layer()).toList();
    }
}
