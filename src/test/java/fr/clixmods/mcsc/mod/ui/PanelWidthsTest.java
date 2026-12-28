/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.ui.PanelWidths.Columns;
import fr.clixmods.mcsc.mod.ui.PanelWidths.Side;

/** What is chosen, what a window gives of it, and what survives a restart. */
class PanelWidthsTest {
    private static Columns original(int screenWidth) {
        return new Columns(Metrics.libraryWidth(screenWidth), Metrics.layersWidth(screenWidth));
    }

    /** The narrowest window that still shows three columns. */
    private static final int NARROWEST =
            Metrics.MIN_LIBRARY_WIDTH + Metrics.MIN_LAYERS_WIDTH + Metrics.MIN_SCENE_WIDTH;

    @TempDir
    Path folder;

    @Test
    void nothingChosenIsTheOriginalLayout() {
        assertEquals(original(NARROWEST), PanelWidths.unsaved().fit(NARROWEST, false, false));
        assertEquals(original(1920), PanelWidths.unsaved().fit(1920, false, false));
    }

    @Test
    void aChoiceStaysWithinItsBounds() {
        PanelWidths widths = PanelWidths.unsaved();
        widths.choose(Side.LIBRARY, 5000);
        widths.choose(Side.LAYERS, 5000);
        assertEquals(new Columns(Metrics.LIBRARY_MAX_WIDTH, Metrics.LAYERS_MAX_WIDTH),
                widths.fit(1920, false, false));
        widths.choose(Side.LIBRARY, -20);
        widths.choose(Side.LAYERS, 1);
        assertEquals(new Columns(Metrics.LIBRARY_MIN_WIDTH, Metrics.LAYERS_MIN_WIDTH),
                widths.fit(1920, false, false));
    }

    @Test
    void aSmallWindowNarrowsAChoiceWithoutForgettingIt() {
        PanelWidths widths = PanelWidths.unsaved();
        widths.choose(Side.LIBRARY, 500);
        widths.choose(Side.LAYERS, 280);
        Columns wide = widths.fit(1280, false, false);
        assertEquals(new Columns(500, 280), wide);

        for (int window = NARROWEST; window < 1280; window++) {
            Columns columns = widths.fit(window, false, false);
            assertTrue(window - columns.library() - columns.layers() >= Metrics.MIN_SCENE_WIDTH,
                    "the scene lost its room at " + window);
            assertTrue(columns.library() >= Math.min(500, Metrics.libraryWidth(window))
                            && columns.layers() >= Math.min(280, Metrics.layersWidth(window)),
                    "a widened column fell below its original width at " + window);
        }
        assertEquals(wide, widths.fit(1280, false, false));
    }

    @Test
    void theColumnResizedLastIsServedFirst() {
        PanelWidths widths = PanelWidths.unsaved();
        widths.choose(Side.LIBRARY, 400);
        widths.choose(Side.LAYERS, 280);
        assertEquals(new Columns(860 - Metrics.MIN_SCENE_WIDTH - 280, 280),
                widths.fit(860, false, false));
        widths.choose(Side.LIBRARY, 400);
        assertEquals(new Columns(400, 860 - Metrics.MIN_SCENE_WIDTH - 400),
                widths.fit(860, false, false));
    }

    @Test
    void aFoldedColumnKeepsItsChoice() {
        PanelWidths widths = PanelWidths.unsaved();
        widths.choose(Side.LIBRARY, 250);
        assertEquals(new Columns(Metrics.COLLAPSED_WIDTH, Metrics.layersWidth(960)),
                widths.fit(960, true, false));
        assertEquals(new Columns(250, Metrics.layersWidth(960)), widths.fit(960, false, false));
        assertEquals(new Columns(Metrics.COLLAPSED_WIDTH, Metrics.COLLAPSED_WIDTH),
                widths.fit(960, true, true));
    }

    @Test
    void theChoiceSurvivesARestart() {
        PanelWidths widths = PanelWidths.in(this.folder);
        widths.choose(Side.LIBRARY, 250);
        widths.choose(Side.LAYERS, 280);
        widths.save();
        PanelWidths read = PanelWidths.in(this.folder);
        assertEquals(new Columns(250, 280), read.fit(1280, false, false));
        assertEquals(widths.fit(700, false, false), read.fit(700, false, false));

        read.reset(Side.LIBRARY);
        read.save();
        assertEquals(new Columns(Metrics.libraryWidth(1280), 280),
                PanelWidths.in(this.folder).fit(1280, false, false));
    }

    @Test
    void aFileThatMakesNoSenseIsTheOriginalLayout() throws IOException {
        for (String content : new String[] {"", "not json", "[]", "{\"library\":\"wide\",\"layers\":null}",
            "{\"library\":-4,\"layers\":{},\"latest\":[]}"}) {
            Files.writeString(this.folder.resolve(PanelWidths.FILE_NAME), content);
            assertEquals(original(960), PanelWidths.in(this.folder).fit(960, false, false), content);
        }
        Files.writeString(this.folder.resolve(PanelWidths.FILE_NAME), "{\"library\":99999,\"layers\":3}");
        assertEquals(new Columns(Metrics.LIBRARY_MAX_WIDTH, Metrics.LAYERS_MIN_WIDTH),
                PanelWidths.in(this.folder).fit(1920, false, false));
    }
}
