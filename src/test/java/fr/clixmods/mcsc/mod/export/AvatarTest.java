/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The square picture around the figure: its size, its backdrop, its shape and its GIF. */
class AvatarTest {
    private static final int GREY = 0x808080;

    private static Avatar avatar(AvatarStyle style, Backdrop.Kind backdrop, boolean round) {
        return new Avatar(new SkinSheet(SiteExports.skin(), false), style, 80, style.yaw(), style.pitch(),
                null, ChestItem.COOKIE, new Backdrop(backdrop, GREY), round);
    }

    @ParameterizedTest
    @EnumSource(AvatarStyle.class)
    void everyStyleDrawsASquareWithSomethingInIt(AvatarStyle style) {
        Picture picture = avatar(style, Backdrop.Kind.NONE, false).draw(128, 0);
        assertEquals(128, picture.width());
        assertEquals(128, picture.height());
        assertEquals(0, picture.at(0, 0) >>> 24, "nothing in the corner");
        long solid = java.util.Arrays.stream(picture.argb()).filter(argb -> argb >>> 24 != 0).count();
        assertTrue(solid > 128 * 128 / 10, solid + " pixels drawn");
        // A bust runs off the bottom; the others keep clear of it.
        long foot = 0;
        for (int x = 0; x < 128; x++) {
            foot += picture.at(x, 127) >>> 24 != 0 ? 1 : 0;
        }
        assertEquals(style.seated(), foot > 0);
    }

    @ParameterizedTest
    @EnumSource(value = AvatarStyle.class, mode = EnumSource.Mode.EXCLUDE, names = "MEDAL")
    void aColourLeavesNoHoleAndADiscLeavesFourCorners(AvatarStyle style) {
        for (int argb : avatar(style, Backdrop.Kind.COLOR, false).draw(96, 0).argb()) {
            assertEquals(0xFF, argb >>> 24);
        }
        Picture round = avatar(style, Backdrop.Kind.COLOR, true).draw(96, 0);
        for (int corner : new int[] {round.at(0, 0), round.at(95, 0), round.at(0, 95), round.at(95, 95)}) {
            assertEquals(0, corner >>> 24);
        }
        assertEquals(0xFF, round.at(48, 1) >>> 24);
        assertEquals(0xFF, round.at(1, 48) >>> 24);
    }

    @Test
    void theGradientRunsFromLightToDark() {
        Picture picture = avatar(AvatarStyle.FACE, Backdrop.Kind.GRADIENT, false).draw(100, 0);
        assertEquals(0xFF9C9C9C, picture.at(0, 0));
        assertEquals(0xFF4D4D4D, picture.at(0, 99));
    }

    @Test
    void theMedalsRingTakesTheColour() {
        Picture picture = avatar(AvatarStyle.MEDAL, Backdrop.Kind.COLOR, false).draw(200, 0);
        assertEquals(0, picture.at(2, 2) >>> 24);
        // Halfway up, between the two rims.
        assertEquals(0xFF808080, picture.at(9, 99) | 0x010101 & 0xFF808080);
        assertEquals(0xFF0D0D0F, picture.at(1, 100));
    }

    @Test
    void aFlatFigureIsEnlargedByAWholeNumber() {
        assertEquals(new Avatar.Place(51, 52, 52), Avatar.Place.of(8, 8, 512, 0.8, false));
        assertEquals(new Avatar.Place(24, 64, 128), Avatar.Place.of(16, 16, 512, 0.75, true));
        assertEquals(1, Avatar.Place.of(16, 40, 16, 0.5, false).scale());
    }

    @Test
    void aMovingStyleMakesALoopingGif() throws IOException {
        for (AvatarStyle style : new AvatarStyle[] {AvatarStyle.MASCOT, AvatarStyle.WALK}) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            avatar(style, Backdrop.Kind.NONE, false).writeGif(out, 128);
            GifEncoderTest.Read read = GifEncoderTest.Read.of(out.toByteArray());
            assertEquals(style.frames(), read.frames().size());
            assertEquals(style.delay() / 10, read.delays().get(0));
            assertTrue(read.endless());
            for (BufferedImage frame : read.frames()) {
                assertEquals(128, frame.getWidth());
                assertEquals(0, frame.getRGB(0, 0) >>> 24);
            }
        }
    }
}
