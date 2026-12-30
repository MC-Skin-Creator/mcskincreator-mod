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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import javax.imageio.ImageIO;

import com.mojang.blaze3d.platform.InputConstants;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.paint.RecentColors;
import fr.clixmods.mcsc.mod.scene.BackdropSettings;
import fr.clixmods.mcsc.mod.scene.SceneBackdrop;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.EditorScale;
import fr.clixmods.mcsc.mod.ui.widget.ColorSwatch;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.window.ColorWindow;
import net.minecraft.network.chat.Component;

/** Choosing the backdrop from the scene's bar, and what the choice does to the bar. */
class SceneBackdropChoiceTest {
    private static final Path OUTPUT = Paths.get("build", "ui-preview", "backdrops");

    private static EditorPreview over(SceneBackdrop backdrop) {
        BackdropSettings settings = BackdropSettings.unsaved();
        settings.setBackdrop(backdrop);
        return over(settings);
    }

    private static EditorPreview over(BackdropSettings settings) {
        return new EditorPreview("fr_fr", settings)
                .withCatalog(EditorPreview.sampleCatalog()).withLayers(5);
    }

    private static boolean offersColor(EditorPreview preview) {
        return preview.chrome().scene().controls().stream().anyMatch(ColorSwatch.class::isInstance);
    }

    @Test
    void theColourIsOfferedForTheFlatBackdropAlone() {
        EditorPreview flat = over(SceneBackdrop.PANEL);
        flat.render(960, 540);
        assertTrue(offersColor(flat));

        EditorPreview landscape = over(SceneBackdrop.LAGOON);
        landscape.render(960, 540);
        assertFalse(offersColor(landscape));
    }

    @Test
    void theChosenColourIsWhatIsDrawn() {
        BackdropSettings settings = BackdropSettings.unsaved();
        settings.setColor(0x336699);
        EditorPreview preview = over(settings);
        int rgb = preview.render(960, 540).getRGB(preview.chrome().scene().x() + 2, 300);
        assertEquals(0xFF336699, rgb);
    }

    /** With no world loaded the flat one stands in, and the choice is not forgotten. */
    @Test
    void aWorldThatIsNotThereDoesNotUndoTheChoice() {
        BackdropSettings settings = BackdropSettings.unsaved();
        settings.setBackdrop(SceneBackdrop.WORLD);
        EditorPreview preview = over(settings);
        preview.render(960, 540);
        preview.chrome().scene().tick();
        assertTrue(offersColor(preview));
        assertFalse(preview.chrome().scene().showsWorld());
        assertSame(SceneBackdrop.WORLD, settings.backdrop());
    }

    /** Eleven rows are taller than what is left of a small window under the bar. */
    @Test
    void everyRowOfALongMenuCanBeChosenInASmallWindow() {
        for (int height : new int[] {220, 240, 300, 540}) {
            Canvas canvas = new EditorPreview().measuring(320, height);
            List<Integer> options = IntStream.range(0, SceneBackdrop.values().length).boxed().toList();
            List<Integer> chosen = new ArrayList<>(List.of(0));
            Dropdown<Integer> dropdown = new Dropdown<>(options, option -> Component.literal("" + option),
                    () -> chosen.get(chosen.size() - 1), chosen::add, option -> true);
            dropdown.setBounds(10, 38, 100, 20);
            dropdown.inScreen(height);

            Set<Integer> reached = new HashSet<>();
            for (int y = 0; y < height; y++) {
                assertTrue(dropdown.mouseDown(20, 40, InputConstants.MOUSE_BUTTON_LEFT));
                int before = chosen.size();
                dropdown.overlayMouseDown(20, y, canvas);
                if (chosen.size() > before) {
                    reached.add(chosen.get(before));
                }
                dropdown.closeOverlay();
            }
            assertEquals(Set.copyOf(options), reached, "in a window " + height + " high");
        }
    }

    /** Written out to be looked at: every landscape, then one of them at every size. */
    @Test
    void theLandscapesAreDrawnBehindTheEditor() throws IOException {
        Files.createDirectories(OUTPUT);
        for (SceneBackdrop backdrop : SceneBackdrop.values()) {
            if (backdrop.isLandscape()) {
                ImageIO.write(over(backdrop).render(960, 540, 2), "png",
                        OUTPUT.resolve(backdrop.id() + ".png").toFile());
            }
        }
        for (int[] window : new int[][] {{640, 480, 2}, {854, 480, 2}, {600, 900, 2}, {2560, 1080, 4}}) {
            int scale = window[2];
            ImageIO.write(over(SceneBackdrop.MEADOW).render(window[0] / scale, window[1] / scale, scale),
                    "png", OUTPUT.resolve("meadow-" + window[0] + "x" + window[1] + ".png").toFile());
        }
        ImageIO.write(over(SceneBackdrop.PANEL)
                        .withWindow(ColorWindow.ofBackdrop(BackdropSettings.unsaved(), new RecentColors(null)))
                        .render(960, 540, 2), "png", OUTPUT.resolve("color-window.png").toFile());
    }
}
