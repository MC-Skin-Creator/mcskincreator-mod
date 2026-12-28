/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.paint;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.LayerLabel;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.LiveSheet;
import fr.clixmods.mcsc.mod.skin.ProjectJson;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/** A stroke, from the press to the undo. */
class StrokeTest {
    private static final int RED = 0xFFFF0000;

    private final SkinProject project = new SkinProject();
    private final History history = new History(this.project);
    private final Stroke stroke = new Stroke(this.project, this.history, (category, index) -> null, this::sheet);
    private final Brush brush = new Brush();

    StrokeTest() {
        this.brush.setColor(RED);
    }

    private byte[] sheet() {
        return Composite.of(this.project, (category, index) -> null);
    }

    private int texel(int x, int y) {
        return LiveSheet.argb(sheet(), x, y);
    }

    private void draw(int... points) {
        this.stroke.begin(this.brush, false, points[0], points[1]);
        for (int next = 2; next < points.length; next += 2) {
            this.stroke.moveTo(points[next], points[next + 1]);
        }
        this.stroke.end();
    }

    private static PaintLayer filled(int argb) {
        byte[] pixels = new byte[PaintLayer.BYTES];
        for (int at = 0; at < pixels.length; at += 4) {
            pixels[at] = (byte) (argb >> 16);
            pixels[at + 1] = (byte) (argb >> 8);
            pixels[at + 2] = (byte) argb;
            pixels[at + 3] = (byte) (argb >>> 24);
        }
        return PaintLayer.imported(pixels);
    }

    // ------------------------------------------------------------------ the layer it goes on

    @Test
    void drawingWithNoDrawingSelectedMakesOneAboveTheSelectedLayer() {
        PaintLayer below = filled(0xFF00FF00);
        PaintLayer above = PaintLayer.imported(new byte[PaintLayer.BYTES]);
        this.project.addOnTop(below);
        this.project.addOnTop(above);
        this.project.select(null);
        draw(8, 8);

        Layer onTop = this.project.layers().get(2);
        assertSame(onTop, this.project.selected());
        assertEquals(LayerLabel.translated(LayerLabel.DRAWING, 3), ((PaintLayer) onTop).label());
        assertEquals("base", onTop.region());
        assertTrue(this.stroke.takeMadeLayer());
        assertFalse(this.stroke.takeMadeLayer());
        assertEquals(RED, texel(8, 8));
        assertEquals(0xFF00FF00, texel(9, 8));
    }

    @Test
    void aNewDrawingGoesJustAboveTheSelectedLayer() {
        PaintLayer bottom = PaintLayer.imported(new byte[PaintLayer.BYTES]);
        PaintLayer top = PaintLayer.imported(new byte[PaintLayer.BYTES]);
        this.project.addOnTop(bottom);
        this.project.addOnTop(top);
        this.project.select(bottom);

        PaintLayer drawing = Stroke.addDrawing(this.project);

        assertEquals(List.of(bottom, drawing, top), this.project.layers());
        assertSame(drawing, this.project.selected());
    }

    @Test
    void aSecondStrokeGoesOnTheSameLayer() {
        draw(8, 8);
        draw(9, 9);

        assertEquals(1, this.project.layers().size());
        assertEquals(RED, texel(8, 8));
        assertEquals(RED, texel(9, 9));
    }

    @Test
    void aFullStackHasNoRoomForANewDrawing() {
        for (int count = 0; count < SkinProject.MAX_LAYERS; count++) {
            this.project.addOnTop(PaintLayer.imported(new byte[PaintLayer.BYTES]));
        }
        assertTrue(Stroke.hasRoom(this.project));
        this.project.select(null);
        assertFalse(Stroke.hasRoom(this.project));
    }

    // ------------------------------------------------------------------ one stroke, one undo

    @Test
    void aStrokeHoweverLongIsOneUndo() {
        this.project.addOnTop(PaintLayer.imported(new byte[PaintLayer.BYTES]));
        byte[] before = sheet();
        draw(8, 8, 15, 8, 15, 15, 8, 15);
        byte[] after = sheet();

        assertTrue(this.history.undo());
        assertArrayEquals(before, sheet());
        assertFalse(this.history.canUndo());
        assertTrue(this.history.redo());
        assertArrayEquals(after, sheet());
    }

    @Test
    void theLayerAStrokeMadeGoesWithIt() {
        draw(8, 8, 12, 12);
        this.history.undo();
        assertTrue(this.project.isEmpty());
    }

    @Test
    void aStrokeThatPaintsNothingLeavesNoStepBehind() {
        this.project.addOnTop(PaintLayer.imported(new byte[PaintLayer.BYTES]));
        int revision = this.project.revision();

        this.brush.take(PaintTool.SHADE);
        draw(8, 8, 12, 8);
        this.brush.take(PaintTool.LINE);
        draw(8, 8);

        assertFalse(this.history.canUndo());
        assertEquals(revision, this.project.revision());
    }

    @Test
    void theLayersOwnBufferIsNeverWrittenInto() {
        byte[] pixels = new byte[PaintLayer.BYTES];
        PaintLayer drawing = PaintLayer.imported(pixels);
        this.project.addOnTop(drawing);
        draw(8, 8);

        assertArrayEquals(new byte[PaintLayer.BYTES], pixels);
        assertNotNull(drawing.pixels());
        assertEquals(RED, texel(8, 8));
    }

    // ------------------------------------------------------------------ what is shown meanwhile

    @Test
    void theStrokeIsShownWithoutTouchingTheProject() {
        PaintLayer under = filled(0xFF0000FF);
        PaintLayer drawing = PaintLayer.imported(new byte[PaintLayer.BYTES]);
        PaintLayer over = PaintLayer.imported(new byte[PaintLayer.BYTES]);
        over.setPixels(filled(0x8000FF00).pixels());
        drawing.setOpacity(50);
        drawing.setHue(120);
        this.project.addOnTop(under);
        this.project.addOnTop(drawing);
        this.project.addOnTop(over);
        this.project.select(drawing);

        this.stroke.begin(this.brush, false, 8, 8);
        int opened = this.project.revision();
        this.stroke.moveTo(20, 8);
        byte[] live = this.stroke.unseen();

        assertNotNull(live);
        assertNull(this.stroke.unseen(), "nothing new to show until something is painted");
        assertEquals(opened, this.project.revision());

        this.stroke.end();
        assertArrayEquals(sheet(), live, "the sheet shown is the one the project composes to");
    }

    @Test
    void aStrokeWhoseLayerHasGoneIsDropped() {
        this.project.addOnTop(PaintLayer.imported(new byte[PaintLayer.BYTES]));
        this.stroke.begin(this.brush, false, 8, 8);
        this.project.startFrom(filled(0xFF00FF00), SkinModel.WIDE);
        this.stroke.end();

        assertEquals(0xFF00FF00, texel(8, 8));
        assertFalse(this.stroke.active());
    }

    // ------------------------------------------------------------------ the tools

    @Test
    void theBucketStopsAtTheEdgeOfTheFace() {
        this.brush.take(PaintTool.BUCKET);
        draw(10, 10, 30, 30);

        // The front of the head is 8 to 16 both ways.
        assertEquals(RED, texel(8, 8));
        assertEquals(RED, texel(15, 15));
        assertEquals(0, texel(16, 10));
        assertEquals(0, texel(10, 7));
        assertEquals(0, texel(30, 30), "a pointer that slips does not draw");
    }

    @Test
    void theEraserEmptiesTheDrawingAndNotWhatIsUnderIt() {
        this.project.addOnTop(filled(0xFF00FF00));
        this.project.select(null);
        draw(8, 8, 12, 8);
        this.brush.take(PaintTool.ERASER);
        draw(8, 8, 10, 8);

        assertEquals(0xFF00FF00, texel(9, 8));
        assertEquals(RED, texel(11, 8));
    }

    @Test
    void aRectangleIsAnOutline() {
        this.brush.take(PaintTool.RECTANGLE);
        draw(12, 14, 9, 9, 8, 10);

        assertEquals(RED, texel(8, 10));
        assertEquals(RED, texel(12, 14));
        assertEquals(0, texel(10, 12));
        assertEquals(0, texel(9, 9), "only where it was let go counts");
    }

    @Test
    void aShapeOnTheCharacterDrawsLikeThePencil() {
        this.brush.take(PaintTool.LINE);
        this.stroke.beginOnFigure(this.brush, false, 8, 8);
        this.stroke.moveTo(30, 30);
        assertNull(this.stroke.shape());
        this.stroke.end();

        assertEquals(RED, texel(8, 8));
        assertEquals(RED, texel(30, 30));
        assertEquals(0, texel(19, 19), "two texels of the character are not joined across the sheet");
    }

    @Test
    void whatAShapeWouldLayIsWhatItLays() {
        this.brush.take(PaintTool.RECTANGLE);
        this.brush.setSize(2);
        this.brush.setMirror(true);
        this.brush.toggleOnly(SkinShell.INNER);
        java.util.BitSet shown = PixelTools.preview(this.brush, false, 18, 18, 30, 34);
        draw(18, 18, 30, 34);

        for (int at = 0; at < 64 * 64; at++) {
            assertEquals(shown.get(at), texel(at % 64, at / 64) != 0, "texel " + at % 64 + ", " + at / 64);
        }
    }

    /** A texel of one arm and its reflection on the other, for both widths of arm. */
    @ParameterizedTest
    @CsvSource({
        // the front of the right arm: 4 wide from 44, then 3 wide
        "false, 44, 20, 39, 52", "false, 47, 31, 36, 63",
        "true, 44, 20, 38, 52", "true, 46, 31, 36, 63",
        // its back: at 52, then 51
        "false, 52, 20, 47, 52", "true, 51, 20, 45, 52",
        // its outer side is the other's outer side, in the same order
        "false, 40, 20, 40, 52", "true, 40, 20, 39, 52",
        // over the sleeve
        "false, 44, 36, 55, 52", "true, 44, 36, 54, 52",
    })
    void theMirrorFollowsTheWidthOfTheArms(boolean slim, int x, int y, int otherX, int otherY) {
        this.project.setModel(slim ? SkinModel.SLIM : SkinModel.WIDE);
        this.brush.setMirror(true);
        draw(x, y);

        assertEquals(RED, texel(x, y));
        assertEquals(RED, texel(otherX, otherY));
        int painted = 0;
        for (int at = 0; at < 64 * 64; at++) {
            painted += texel(at % 64, at / 64) != 0 ? 1 : 0;
        }
        assertEquals(2, painted);
    }

    @Test
    void aProtectedShellIsPassedOver() {
        this.brush.toggleOnly(SkinShell.OUTER);
        this.brush.setSize(6);
        // Across the edge between the head's left side and the hat's right one.
        this.stroke.begin(this.brush, false, 32, 12);
        this.stroke.end();

        assertEquals(0, texel(31, 12));
        assertEquals(RED, texel(32, 12));
        this.brush.toggleOnly(SkinShell.OUTER);
        assertNull(this.brush.only());
    }

    // ------------------------------------------------------------------ saved and read back

    @Test
    void aDrawingComesBackFromItsFileTexelForTexel() {
        this.brush.setMirror(true);
        draw(8, 8, 15, 15, 40, 20);
        byte[] drawn = sheet();
        String written = ProjectJson.project(this.project);

        SkinProject read = new SkinProject();
        assertEquals(0, ProjectJson.read(JsonParser.parseString(written).getAsJsonObject(), read,
                Catalog.EMPTY, "en_us"));

        assertArrayEquals(drawn, Composite.of(read, (category, index) -> null));
        assertEquals(((PaintLayer) this.project.layers().get(0)).label(),
                ((PaintLayer) read.layers().get(0)).label());
    }
}
