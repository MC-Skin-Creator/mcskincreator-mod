/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.style;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The size of the secondary text, which is what this editor was unreadable for. */
class SmallTextTest {
    @ParameterizedTest(name = "scale {0} -> {1}")
    @CsvSource({"1, 1", "2, 2", "3, 2", "4, 3", "5, 4", "6, 4"})
    void aFontPixelIsAWholeNumberOfScreenPixels(int guiScale, int expected) {
        assertEquals(expected, SmallText.pixels(guiScale));
    }

    @Test
    void itIsNeverUnderTwoScreenPixelsNorOverTheFullSize() {
        for (int scale = 2; scale <= 12; scale++) {
            assertTrue(SmallText.pixels(scale) >= 2, "unreadable at " + scale);
            assertTrue(SmallText.pixels(scale) <= scale, "larger than the text at " + scale);
        }
    }

    /** What is measured to fit has to fit once it is drawn. */
    @Test
    void whatFitsInTheRoomStillFitsOnceDrawn() {
        for (int scale = 1; scale <= 6; scale++) {
            for (int room = 0; room <= 200; room++) {
                assertTrue(SmallText.shrink(SmallText.grow(room, scale), scale) <= room,
                        room + " overflows at " + scale);
            }
        }
    }
}
