/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.imageio.ImageIO;

import com.mojang.blaze3d.platform.InputConstants;
import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.paint.Brush;
import fr.clixmods.mcsc.mod.paint.RecentColors;
import fr.clixmods.mcsc.mod.project.ElementLayer;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.widget.ColorField;
import fr.clixmods.mcsc.mod.ui.widget.ColorSwatch;
import fr.clixmods.mcsc.mod.ui.widget.HexField;
import fr.clixmods.mcsc.mod.ui.widget.HueStrip;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.window.ColorWindow;

/** The colour window: what its square, its strip and its field do to the colour. */
class ColorWindowTest {
    private static final Path OUTPUT = Path.of("build", "ui-preview", "windows");
    private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;

    private final Brush brush = new Brush();
    private final RecentColors recent = new RecentColors(null);

    private static void render(ColorWindow window) {
        over(window).render(960, 540);
    }

    private static EditorPreview over(ColorWindow window) {
        return new EditorPreview().withCatalog(EditorPreview.sampleCatalog()).withLayers(5).withWindow(window);
    }

    private static <T extends Element> List<T> all(ColorWindow window, Class<T> kind) {
        return window.children().stream().filter(kind::isInstance).map(kind::cast).toList();
    }

    private static <T extends Element> T one(ColorWindow window, Class<T> kind) {
        return all(window, kind).get(0);
    }

    private static void press(Element element, double across, double down) {
        assertTrue(element.mouseDown(element.x() + across, element.y() + down, LEFT));
        element.mouseUp(element.x() + across, element.y() + down, LEFT);
    }

    @Test
    void theCornersOfTheSquareAreWhiteTheHueAndBlack() {
        this.brush.setColor(0x336633);
        ColorWindow window = ColorWindow.ofBrush(this.brush, this.recent);
        render(window);
        ColorField field = one(window, ColorField.class);

        press(field, field.width() - 1, 0);
        assertEquals(0x00FF00, this.brush.color());
        press(field, 0, 0);
        assertEquals(0xFFFFFF, this.brush.color());
        press(field, field.width() - 1, field.height() - 1);
        assertEquals(0x000000, this.brush.color());
    }

    /** A drag that leaves the square goes on along its edge. */
    @Test
    void aDragGoesOnOutsideTheSquare() {
        this.brush.setColor(0x336633);
        ColorWindow window = ColorWindow.ofBrush(this.brush, this.recent);
        render(window);
        ColorField field = one(window, ColorField.class);

        field.mouseDown(field.x() + 20, field.y() + 20, LEFT);
        field.mouseDrag(field.x() + 5000, field.y() - 5000, 1, 1, LEFT);
        assertEquals(0x00FF00, this.brush.color());
        field.mouseUp(0, 0, LEFT);
        field.mouseDrag(field.x(), field.y(), 1, 1, LEFT);
        assertEquals(0x00FF00, this.brush.color());
    }

    @Test
    void theStripTurnsTheHueAndTheFieldFollows() {
        this.brush.setColor(0xFF0000);
        ColorWindow window = ColorWindow.ofBrush(this.brush, this.recent);
        render(window);
        HueStrip hues = one(window, HueStrip.class);
        press(hues, hues.width() / 2.0, 3);
        assertEquals(0x00FFFF, this.brush.color());
        render(window);
        assertEquals("#00ffff", one(window, HexField.class).value());
    }

    /** What is half typed is left alone, and what is whole is taken to the letter. */
    @Test
    void aTypedColourIsTakenExactly() {
        ColorWindow window = ColorWindow.ofBrush(this.brush, this.recent);
        render(window);
        HexField hex = one(window, HexField.class);
        hex.setValue("#12AB");
        render(window);
        assertEquals("#12AB", hex.value());
        hex.setValue("#12AB9");
        hex.takeFocus();
        hex.charTyped('F');
        render(window);
        assertEquals("#12AB9F", hex.value());
        assertEquals(0x12AB9F, this.brush.color());
    }

    @Test
    void theColourLeftBehindIsFoundAgainInTheNextWindow() {
        ColorWindow window = ColorWindow.ofBrush(this.brush, this.recent);
        render(window);
        window.dismissed();
        assertEquals(List.of(), this.recent.all(), "nothing was chosen");

        one(window, HexField.class).setValue("#123456");
        window.dismissed();
        this.brush.setColor(0xFFFFFF);

        ColorWindow next = ColorWindow.ofBrush(this.brush, this.recent);
        render(next);
        one(next, ColorSwatch.class).activate();
        assertEquals(0x123456, this.brush.color());
    }

    /** However much is done in the window, one undo takes it all back, and cancel too. */
    @Test
    void aLayerIsRecolouredInOneStep() {
        Catalog catalog = EditorPreview.sampleCatalog();
        SkinProject project = new SkinProject();
        for (CatalogCategory category : catalog.categories()) {
            for (CatalogItem item : category.items()) {
                if (project.isEmpty() && !item.colors().isEmpty()) {
                    project.add(category, item, "en");
                }
            }
        }
        ElementLayer layer = (ElementLayer) project.layers().get(0);
        String key = layer.colorKeys().iterator().next();
        int before = layer.color(key);
        History history = new History(project);

        ColorWindow window = new ColorWindow(project, history, layer, key, this.recent);
        render(window);
        assertTrue(!history.canUndo());
        one(window, HexField.class).setValue("#123456");
        one(window, HexField.class).setValue("#654321");
        assertEquals(0x654321, layer.color(key));

        List<PixelButton> buttons = all(window, PixelButton.class);
        buttons.get(buttons.size() - 2).activate();
        assertEquals(before, layer.color(key), "cancelled");

        one(window, HexField.class).setValue("#654321");
        history.undo();
        assertEquals(before, ((ElementLayer) project.layers().get(0)).color(key));
        assertTrue(!history.canUndo());
    }

    /** At every size, inside the screen, and never over the figure it colours. */
    @Test
    void theWindowStandsBesideTheScene() throws IOException {
        Files.createDirectories(OUTPUT);
        for (int rgb = 0; rgb < 15; rgb++) {
            this.recent.note(0x3C6E9E * (rgb + 1) & 0xFFFFFF);
        }
        for (int[] size : new int[][] {{960, 540}, {640, 360}, {427, 240}, {320, 240}, {360, 640}}) {
            ColorWindow window = ColorWindow.ofBrush(this.brush, this.recent);
            EditorPreview preview = over(window);
            ImageIO.write(preview.render(size[0], size[1], 2), "png",
                    OUTPUT.resolve("color-" + size[0] + "x" + size[1] + ".png").toFile());
            Element scene = preview.chrome().scene();
            for (Element child : window.children()) {
                String at = child.getClass().getSimpleName() + " at " + size[0] + "x" + size[1];
                assertTrue(child.x() >= 0 && child.x() + child.width() <= size[0], at);
                assertTrue(child.width() > 0 && child.height() > 0, at);
                assertTrue(child.x() + child.width() <= scene.x()
                        || child.y() + child.height() > scene.y() + scene.height(), at);
            }
        }
    }
}
