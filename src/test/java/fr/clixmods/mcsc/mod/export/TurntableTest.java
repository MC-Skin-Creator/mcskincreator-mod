/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.imageio.ImageIO;

import fr.clixmods.mcsc.mod.export.Turntable.Shot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The render, the GIF and the sheet: their size, their holes, and the loop. */
class TurntableTest {
    private static final Backdrop NONE = new Backdrop(Backdrop.Kind.NONE, 0);
    private static final Backdrop BLUE = new Backdrop(Backdrop.Kind.COLOR, 0x4F7FC4);

    private static Shot shot(FigurePose pose, Backdrop backdrop, int frames) {
        return new Shot(SiteExports.plain(false), pose, 0.5, 0.17, backdrop, frames, true);
    }

    private static int[] bounds(Picture picture) {
        int[] bounds = {picture.width(), picture.height(), -1, -1};
        for (int y = 0; y < picture.height(); y++) {
            for (int x = 0; x < picture.width(); x++) {
                if (picture.at(x, y) >>> 24 != 0) {
                    bounds[0] = Math.min(bounds[0], x);
                    bounds[1] = Math.min(bounds[1], y);
                    bounds[2] = Math.max(bounds[2], x);
                    bounds[3] = Math.max(bounds[3], y);
                }
            }
        }
        return bounds;
    }

    @ParameterizedTest
    @EnumSource(FigurePose.class)
    void everyPoseFitsAndFillsThePicture(FigurePose pose) {
        Picture picture = Turntable.still(shot(pose, NONE, 1), 256);
        assertEquals(192, picture.width());
        assertEquals(256, picture.height());
        int[] bounds = bounds(picture);
        assertTrue(bounds[0] > 0 && bounds[1] > 0 && bounds[2] < 191 && bounds[3] < 255,
                "cut off by the edge");
        // The outer layer the framing allows for is empty on this skin, hence the slack.
        assertTrue(bounds[2] - bounds[0] > 192 * 0.85 || bounds[3] - bounds[1] > 256 * 0.85,
                "lost in the middle");
    }

    @Test
    void aBackdropFillsWhatTransparencyLeaves() {
        Picture clear = Turntable.still(shot(FigurePose.IDLE, NONE, 1), 128);
        Picture blue = Turntable.still(shot(FigurePose.IDLE, BLUE, 1), 128);
        assertEquals(0, clear.at(0, 0));
        for (int index = 0; index < clear.argb().length; index++) {
            int expected = Picture.blend(0xFF4F7FC4, clear.argb()[index]);
            assertEquals(expected, blue.argb()[index]);
        }
    }

    @ParameterizedTest
    @EnumSource(FigurePose.class)
    void theTurnClosesWithoutAJump(FigurePose pose) {
        // The cycle itself: its end is its beginning, for every part.
        pose.at(0).forEach((part, placed) -> {
            double[] start = placed.apply(1, 2, 3);
            double[] end = pose.at(1 - 1e-9).get(part).apply(1, 2, 3);
            assertArrayEquals(start, end, 1e-5, pose + " " + part);
        });

        // And the pictures: from the last frame to the first is a step like the others.
        Turntable turn = Turntable.turning(shot(pose, NONE, 48));
        List<Integer> steps = new ArrayList<>();
        Picture previous = turn.frame(0, 96);
        for (int index = 1; index <= 48; index++) {
            Picture next = turn.frame(index, 96);
            int changed = 0;
            for (int pixel = 0; pixel < next.argb().length; pixel++) {
                changed += next.argb()[pixel] == previous.argb()[pixel] ? 0 : 1;
            }
            steps.add(changed);
            previous = next;
        }
        int last = steps.remove(47);
        assertTrue(last <= Collections.max(steps) * 1.1, last + " against " + steps);
    }

    @Test
    void noFrameLeavesThePicture() {
        for (FigurePose pose : FigurePose.values()) {
            Turntable turn = Turntable.turning(shot(pose, NONE, 16));
            for (int index = 0; index < 16; index++) {
                int[] bounds = bounds(turn.frame(index, 128));
                assertTrue(bounds[0] > 0 && bounds[1] > 0 && bounds[2] < 95 && bounds[3] < 127,
                        pose + " frame " + index);
            }
        }
    }

    @Test
    void theGifReadsBack() throws IOException {
        for (Backdrop backdrop : List.of(NONE, BLUE)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Turntable.turning(shot(FigurePose.WALK, backdrop, 16)).writeGif(out, 128, 15);
            GifEncoderTest.Read read = GifEncoderTest.Read.of(out.toByteArray());

            assertEquals(16, read.frames().size());
            assertTrue(read.endless());
            assertEquals(Collections.nCopies(16, 7), read.delays());
            for (BufferedImage frame : read.frames()) {
                assertEquals(96, frame.getWidth());
                assertEquals(128, frame.getHeight());
                assertEquals(backdrop == NONE ? 0 : 0xFF4F7FC4, frame.getRGB(0, 0));
                assertEquals(0xFF, frame.getRGB(48, 64) >>> 24, "the character is not see-through");
            }
        }
    }

    @Test
    void theSheetHoldsEveryFrameInOrder() throws IOException {
        Turntable turn = Turntable.turning(shot(FigurePose.RUN, NONE, 16));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        turn.writeSheet(out, 64);
        BufferedImage sheet = ImageIO.read(new ByteArrayInputStream(out.toByteArray()));

        assertEquals(6 * 48, sheet.getWidth());
        assertEquals(3 * 64, sheet.getHeight());
        for (int index = 0; index < 18; index++) {
            Picture frame = index < 16 ? turn.frame(index, 64) : new Picture(48, 64);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 48; x++) {
                    assertEquals(frame.at(x, y), sheet.getRGB(index % 6 * 48 + x, index / 6 * 64 + y),
                            "frame " + index + " at " + x + "," + y);
                }
            }
        }
    }

    @Test
    void theSheetsBackdropCoversTheCellsLeftOver() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Turntable.turning(shot(FigurePose.IDLE, BLUE, 16)).writeSheet(out, 32);
        BufferedImage sheet = ImageIO.read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(0xFF4F7FC4, sheet.getRGB(sheet.getWidth() - 1, sheet.getHeight() - 1));
    }
}
