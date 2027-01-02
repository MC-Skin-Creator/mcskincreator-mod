/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.face.FaceAnim;
import fr.clixmods.mcsc.mod.paint.SheetView;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.ui.widget.Checkbox;
import fr.clixmods.mcsc.mod.ui.EditorScale;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.PanelWidths;
import fr.clixmods.mcsc.mod.ui.panel.ScenePanel;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.PanelRail;

/**
 * Renders the editor and writes the pictures out.
 *
 * <p>This is not a screenshot test: nothing here compares against a stored image, and
 * a change of layout breaks no assertion. It exists so that changing this interface
 * stops being blind work — {@code build/ui-preview/} holds what the screen looks like
 * at the sizes the game actually gives it, and looking is a great deal faster than
 * launching a client.
 *
 * <p>What it does assert is the one thing a picture cannot say for itself: that the
 * font and the sprites were really found. A preview drawn without them would be a
 * plausible-looking lie.
 */
class EditorPreviewTest {
    private static final Path OUTPUT = Paths.get("build", "ui-preview");

    /**
     * The windows this screen is looked at in, and what the game says each one holds.
     *
     * <p>These are screen sizes, not editor sizes. {@link EditorScale#scaleFor} turns
     * each into the scale the editor takes and the rows it gets, exactly as it does in
     * the game, so the pictures move when that rule moves and there is no second table
     * to keep in step with the first.
     *
     * <p>Each picture is written at the window's own size, magnified by the scale that
     * window uses. What comes out is therefore what a photograph of that screen would
     * show, at the size it would show it — which is the whole point, because the fault
     * these are for catching is an editor drawn too small, and an editor drawn too small
     * looks perfectly correct when you magnify the picture of it.
     */
    private static final int[][] WINDOWS = {
        {1280, 720, 3}, {1366, 768, 3}, {1600, 900, 3},
        {1920, 1080, 4}, {2560, 1440, 6}, {3840, 2160, 9},
    };

    @Test
    void theEditorRendersAtEverySizeTheGameGivesIt() throws IOException {
        Files.createDirectories(OUTPUT);
        for (int[] window : WINDOWS) {
            int scale = EditorScale.scaleFor(window[0], window[1], window[2],
                    EditorScale.AUTOMATIC);
            int width = window[0] / scale;
            int height = window[1] / scale;
            String name = window[0] + "x" + window[1];
            BufferedImage image = EditorPreview.of(width, height, scale);
            assertNotNull(image);
            ImageIO.write(image, "png", OUTPUT.resolve(name + ".png").toFile());
            ImageIO.write(EditorPreview.of("en_us", width, height, scale), "png",
                    OUTPUT.resolve(name + "-en.png").toFile());
        }
    }

    /**
     * The layers column on its own, blown up, because that is where the small controls
     * are and a whole screen at screen size cannot show whether one of them works.
     *
     * <p>A frame, a bevel and a glyph are three or four pixels each. Looked at in a
     * 1920 by 1080 picture they are a smudge; looked at here they are what a player
     * leaning towards their monitor sees, which is the only way to tell a button with
     * a border from a hole with something at the bottom of it.
     */
    @Test
    void theSmallControlsAreWrittenOutBlownUp() throws IOException {
        Files.createDirectories(OUTPUT);
        EditorPreview preview = new EditorPreview()
                .withCatalog(EditorPreview.sampleCatalog())
                .withLayers(5);
        int scale = EditorScale.scaleFor(1920, 1080, 4, EditorScale.AUTOMATIC);
        BufferedImage screen = preview.render(1920 / scale, 1080 / scale, scale);
        int layers = preview.chrome().layers().x() * scale;
        int library = preview.chrome().library().width() * scale;
        detail(preview, screen, "layers", layers, 0, 1920 - layers, 700);
        detail(preview, screen, "library", 0, 0, library, 700);
        detail(preview, screen, "settings", layers, 1080 - 320, 1920 - layers, 320);
        detail(preview, screen, "topbar-left", 0, 0, 640, 80);
        detail(preview, screen, "topbar-right", 620, 0, 640, 80);
        detail(preview, screen, "scene-foot", library, 1080 - 120, 900, 120);
        ImageIO.write(preview.magnify(preview.crop(screen, layers, 130, 1920 - layers, 60), 6),
                "png", OUTPUT.resolve("detail-layers-head.png").toFile());
    }

    private static void detail(EditorPreview preview, BufferedImage screen, String name,
                               int x, int y, int width, int height) throws IOException {
        ImageIO.write(preview.magnify(preview.crop(screen, x, y, width, height), 3), "png",
                OUTPUT.resolve("detail-" + name + ".png").toFile());
    }

    /** The sizes a player can ask for by hand, in the window most of them have. */
    @Test
    void theEditorRendersAtEveryChosenSize() throws IOException {
        Files.createDirectories(OUTPUT);
        for (int chosen = 1; chosen <= 4; chosen++) {
            ImageIO.write(EditorPreview.of(1920 / chosen, 1080 / chosen, chosen), "png",
                    OUTPUT.resolve("1920x1080@" + chosen + ".png").toFile());
        }
    }

    /** In a game the scene has two more settings, and the smallest window has to take them. */
    @Test
    void theEditorRendersInAWorld() throws IOException {
        Files.createDirectories(OUTPUT);
        ImageIO.write(new EditorPreview(EditorPreview.LONGEST_LANGUAGE, true)
                        .withCatalog(EditorPreview.sampleCatalog()).withLayers(5)
                        .render(640, 360, 2), "png",
                OUTPUT.resolve("1280x720-world.png").toFile());
        ImageIO.write(new EditorPreview(EditorPreview.LONGEST_LANGUAGE, true)
                        .withCatalog(EditorPreview.sampleCatalog()).withLayers(5)
                        .render(960, 540, 2), "png",
                OUTPUT.resolve("1920x1080-world.png").toFile());
    }

    /** Each menu of the smallest window, open: none may leave the screen. */
    @Test
    void theMenusRenderOpen() throws IOException {
        Files.createDirectories(OUTPUT);
        List<Element> menus = laidOut(640, 360).elements().stream()
                .filter(Dropdown.class::isInstance).toList();
        for (int index = 0; index < menus.size(); index++) {
            int[] box = menus.get(index).hitBox();
            ImageIO.write(laidOut(640, 360)
                            .pressing(element -> Arrays.equals(element.hitBox(), box))
                            .render(640, 360, 2), "png",
                    OUTPUT.resolve("1280x720-menu-" + index + ".png").toFile());
        }
    }

    private static EditorPreview laidOut(int width, int height) {
        EditorPreview preview = new EditorPreview(EditorPreview.LONGEST_LANGUAGE, true)
                .withCatalog(EditorPreview.sampleCatalog()).withLayers(5);
        preview.render(width, height);
        return preview;
    }

    /** The design size on its own, drawn four times up, to be looked at closely. */
    @Test
    void theDesignSizeIsWrittenOutMagnifiedToBeLookedAt() throws IOException {
        Files.createDirectories(OUTPUT);
        ImageIO.write(EditorPreview.of(960, 540, 4), "png",
                OUTPUT.resolve("960x540@4.png").toFile());
    }

    /**
     * Both columns folded: each becomes a rail, its unfold button on top and the
     * panel's name written down the strip, which unfolds it wherever it is pressed.
     */
    @Test
    void foldedPanelsBecomeRailsCarryingTheirName() throws IOException {
        Files.createDirectories(OUTPUT);
        EditorPreview preview = new EditorPreview()
                .withCatalog(EditorPreview.sampleCatalog())
                .withLayers(5);
        preview.chrome().library().setFolded(true);
        preview.chrome().layers().setFolded(true);
        BufferedImage image = preview.render(960, 540, 2);
        ImageIO.write(image, "png", OUTPUT.resolve("960x540-folded.png").toFile());

        assertEquals(2, preview.elements().stream().filter(PanelRail.class::isInstance).count());
    }

    /** The columns at their narrowest and at their widest, the pointer on an edge. */
    @Test
    void theColumnsRenderAtBothEndsOfTheirWidths() throws IOException {
        Files.createDirectories(OUTPUT);
        for (int asked : new int[] {1, 5000}) {
            EditorPreview preview = new EditorPreview()
                    .withCatalog(EditorPreview.sampleCatalog())
                    .withLayers(5);
            preview.widths().choose(PanelWidths.Side.LIBRARY, asked);
            preview.widths().choose(PanelWidths.Side.LAYERS, asked);
            preview.render(960, 540);
            preview.pointingAt(preview.chrome().library().width(), 270);
            ImageIO.write(preview.render(960, 540, 2), "png", OUTPUT.resolve(
                    asked == 1 ? "960x540-narrow-columns.png" : "960x540-wide-columns.png").toFile());
        }
    }

    /** The texture drawn on, alone and beside the character, at the sizes that matter. */
    @Test
    void theTextureEditorIsWrittenOut() throws IOException {
        Files.createDirectories(OUTPUT);
        int[][] sizes = {{960, 540, 2}, {640, 360, 2}, {420, 700, 2}};
        for (ScenePanel.View view : List.of(ScenePanel.View.TEXTURE, ScenePanel.View.BOTH)) {
            for (int[] size : sizes) {
                EditorPreview preview = new EditorPreview()
                        .withCatalog(EditorPreview.sampleCatalog())
                        .withLayers(5);
                preview.chrome().scene().show(view);
                for (int rgb : new int[] {0x3C6E9E, 0xF2F2F2, 0x5A3A22, 0xE05A47}) {
                    preview.painting().recent().note(rgb);
                }
                preview.painting().brush().setMirror(true);
                preview.painting().brush().setSize(3);
                preview.render(size[0], size[1]);
                SheetView sheet = preview.chrome().scene().texture().view();
                preview.pointingAt(sheet.originX() + 21 * sheet.texel(), sheet.originY() + 24 * sheet.texel());
                ImageIO.write(preview.render(size[0], size[1], size[2]), "png", OUTPUT.resolve(
                        size[0] + "x" + size[1] + "-" + view.name().toLowerCase(Locale.ROOT) + ".png").toFile());
            }
        }
    }

    /** A drawing chosen: the two boxes that animate its eyes and its mouth, where the layers end. */
    @Test
    void theBoxesOfTheAnimatedFaceRender() throws IOException {
        Files.createDirectories(OUTPUT);
        EditorPreview preview = new EditorPreview()
                .withCatalog(EditorPreview.sampleCatalog())
                .withLayers(5);
        preview.project().addAboveSelected(PaintLayer.imported(new byte[PaintLayer.BYTES]));
        preview.render(960, 540);
        assertEquals(2, preview.elements().stream().filter(Checkbox.class::isInstance).count());
        ImageIO.write(preview.render(960, 540, 2), "png", OUTPUT.resolve("960x540-face.png").toFile());
    }

    /** Once one of the two is on, a third says whether the face reacts to the game. */
    @Test
    void theBoxOfTheReactingFaceRenders() throws IOException {
        Files.createDirectories(OUTPUT);
        EditorPreview preview = new EditorPreview()
                .withCatalog(EditorPreview.sampleCatalog())
                .withLayers(5);
        PaintLayer drawn = PaintLayer.imported(new byte[PaintLayer.BYTES]);
        drawn.setExtras(FaceAnim.with(drawn.extras(), null, FaceAnim.EYES, true));
        preview.project().addAboveSelected(drawn);
        preview.render(960, 540);
        assertEquals(3, preview.elements().stream().filter(Checkbox.class::isInstance).count());
        ImageIO.write(preview.render(960, 540, 2), "png", OUTPUT.resolve("960x540-expressions.png").toFile());
        ImageIO.write(preview.render(640, 360, 2), "png", OUTPUT.resolve("640x360-expressions.png").toFile());
    }

    @Test
    void anEmptyEditorRenders() throws IOException {
        Files.createDirectories(OUTPUT);
        BufferedImage image = new EditorPreview()
                .withCatalog(EditorPreview.sampleCatalog())
                .render(960, 540, 2);
        ImageIO.write(image, "png", OUTPUT.resolve("960x540-empty.png").toFile());
    }

    /** The game's font is on the classpath, and its advances are the game's own. */
    @Test
    void theFontIsTheGames() {
        PixelFont font = PixelFont.vanilla();
        assertTrue(font.advance('A') == 6, "an A is six pixels wide in vanilla");
        assertTrue(font.advance('i') == 2, "an i is two");
        assertTrue(font.advance(' ') == 4, "a space is four");
        assertTrue(font.width("Export") > 0);
    }

    //? if >=1.20.2 {
    /**
     * The game's sprites are there too — a preview without them shows nothing at all.
     *
     * <p>From 1.20.2: 1.20.1 has no sprite atlas, and keeps its widgets in sheets.
     */
    @Test
    void theSpritesAreTheGames() {
        assertNotNull(GameAssets.image("assets/minecraft/textures/gui/sprites/widget/button.png"),
                "the button sprite should come out of the Minecraft jar on the test classpath");
        assertNotNull(GameAssets.json(
                "assets/minecraft/textures/gui/sprites/popup/background.png.mcmeta"),
                "and its nine-slice metadata with it");
    }
    //?}
}
