/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.preview;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.skin.PackedSkin;
import fr.clixmods.mcsc.mod.studio.StudioActor;
import fr.clixmods.mcsc.mod.studio.StudioScene;
import fr.clixmods.mcsc.mod.studio.StudioWardrobe;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.panel.StudioBar;
import fr.clixmods.mcsc.mod.ui.panel.StudioPanel;
import fr.clixmods.mcsc.mod.ui.window.StudioSkinWindow;
import org.junit.jupiter.api.Test;

/**
 * The studio's column, its bar and its window, laid out and painted without a world behind.
 * The pictures are in {@code build/ui-preview/studio/}, like the editor's.
 */
class StudioPreviewTest {
    private static final Path OUTPUT = Paths.get("build", "ui-preview", "studio");
    private static final int GROUND = 0xFF6A8AB0;

    private final StudioScene scene = new StudioScene();
    private final StudioPanel panel = new StudioPanel(new Host());
    private final StudioBar bar = new StudioBar(this.scene, () -> 70, fov -> { }, () -> { }, () -> { },
            () -> { }, () -> { });

    private final class Host implements StudioPanel.Host {
        @Override
        public StudioScene scene() {
            return StudioPreviewTest.this.scene;
        }

        @Override
        public List<StudioActor> here() {
            return scene().actors();
        }

        @Override
        public void add() {
        }

        @Override
        public void dress() {
        }

        @Override
        public void duplicate() {
        }

        @Override
        public void remove() {
        }

        @Override
        public boolean armed(boolean hands) {
            return hands;
        }

        @Override
        public void arm(boolean hands, boolean equipped) {
        }

        @Override
        public void relayout() {
        }
    }

    private void populate(int actors) {
        for (int index = 0; index < actors; index++) {
            this.scene.add(new StudioActor("actor" + index, index % 2 == 0 ? "Chevalier" : "Mon skin du dimanche",
                    new StudioActor.Spot("minecraft:overworld", 0, 64, 0, 45), StudioActor.Stance.STANDING,
                    new StudioActor.Look("a".repeat(64), false)));
        }
    }

    private void layout(ImageCanvas canvas, int width, int height) {
        this.bar.setBounds(0, 0, width, Metrics.TOP_BAR_HEIGHT);
        this.bar.layout(canvas);
        this.panel.setBounds(0, Metrics.TOP_BAR_HEIGHT, this.panel.widthIn(width), height - Metrics.TOP_BAR_HEIGHT);
        this.panel.layout(canvas);
    }

    private void write(String name, int width, int height, StudioSkinWindow window) throws IOException {
        Files.createDirectories(OUTPUT);
        ImageCanvas canvas = EditorPreview.canvas(width, height, 2);
        canvas.fill(0, 0, width, height, GROUND);
        layout(canvas, width, height);
        Paint paint = new Paint(canvas, -1, -1, 0L, null);
        this.bar.draw(paint);
        this.panel.draw(paint);
        if (window != null) {
            window.layout(canvas, width, height, () -> { });
            window.draw(paint, width, height);
        }
        BufferedImage picture = canvas.image();
        ImageIO.write(picture, "png", OUTPUT.resolve(name + "-" + width + "x" + height + ".png").toFile());
    }

    @Test
    void theStudioRenders() throws IOException {
        write("empty", 960, 540, null);
        populate(3);
        for (int[] size : new int[][] {{960, 540}, {640, 360}, {427, 240}, {320, 240}}) {
            write("selected", size[0], size[1], null);
        }
        this.panel.setFolded(true);
        write("folded", 960, 540, null);
    }

    @Test
    void theSkinWindowRenders() throws IOException {
        List<StudioWardrobe.Entry> entries = new ArrayList<>();
        for (int index = 0; index < 8; index++) {
            entries.add(new StudioWardrobe.Entry("Mon skin " + index, false, SkinStyle.CLASSIC,
                    PackedSkin.of(new byte[64 * 64 * 4]), index));
        }
        write("skins", 960, 540, new StudioSkinWindow(shelf -> new StudioWardrobe.Stock(entries, null, false, false),
                entry -> { }, () -> StudioSkinWindow.Search.NONE, query -> { }, () -> { }));
        write("skins-missing", 427, 240, new StudioSkinWindow(
                shelf -> new StudioWardrobe.Stock(List.of(), null, false, true),
                entry -> { }, () -> StudioSkinWindow.Search.NONE, query -> { }, () -> { }));
    }

    @Test
    void nothingLeavesTheScreenNorItsPanel() {
        populate(5);
        for (int width = 200; width <= 1500; width += 13) {
            for (int height : new int[] {200, 360, 540, 900}) {
                layout(EditorPreview.canvas(1, 1, 1), width, height);
                String at = width + "x" + height;
                for (Element child : this.panel.children()) {
                    int[] box = child.hitBox();
                    assertTrue(child.width() > 0 && box[0] >= 0
                            && box[0] + box[2] <= this.panel.x() + this.panel.width(), at);
                    assertTrue(box[1] >= this.panel.y() && box[1] + box[3] <= height, at);
                }
                List<Element> controls = this.bar.children();
                assertTrue(controls.size() >= 4, "the picture and the way out stay, at " + at);
                for (Element control : controls) {
                    assertTrue(control.x() >= 0 && control.x() + control.width() <= width, at);
                    for (Element other : controls) {
                        assertTrue(control == other || control.x() + control.width() <= other.x()
                                || other.x() + other.width() <= control.x(), at);
                    }
                }
            }
        }
    }

    /** Scrolled out of the column is out of reach, not only out of sight. */
    @Test
    void aShortScreenScrollsToEverySetting() {
        populate(5);
        ImageCanvas canvas = EditorPreview.canvas(1, 1, 1);
        layout(canvas, 640, 240);
        List<String> seen = new ArrayList<>();
        for (int step = 0; step < 40; step++) {
            layout(canvas, 640, 240);
            this.panel.children().forEach(child -> seen.add(child.getClass().getSimpleName()));
            this.panel.scroll(10, 200, -1);
        }
        assertTrue(seen.containsAll(List.of("ListEntry", "Dropdown", "Slider", "Described")), seen.toString());
    }
}
