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

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The scale the editor takes, checked against the windows people actually have.
 *
 * <p>Two versions of this rule were wrong without anything failing: one drew the editor at
 * a scale of one on a 1080p window, the next gave a 1440p window the scale of a 1080p one.
 * The answers are written down here, so that class of mistake has somewhere to be caught.
 *
 * <p>The auto scale in each row is the game's own for that window, which is what
 * {@code Window#calculateScale(0, false)} returns.
 */
class EditorScaleTest {
    @ParameterizedTest(name = "{0}x{1} -> scale {3}")
    @CsvSource({
        // width, height, the game's auto scale, the scale the editor takes
        " 640,  360, 1, 1",
        " 854,  480, 2, 2",
        "1280,  720, 3, 2",
        "1366,  768, 3, 2",
        "1600,  900, 3, 2",
        "1920, 1080, 4, 2",
        "1920, 1200, 5, 2",
        "2560, 1440, 6, 3",
        "3440, 1440, 6, 3",
        "3840, 2160, 9, 4",
    })
    void automaticFollowsTheWindow(int width, int height, int auto, int expected) {
        assertEquals(expected, EditorScale.scaleFor(width, height, auto, EditorScale.AUTOMATIC));
    }

    /** A narrow window is not given a scale its columns do not fit in, however tall it is. */
    @Test
    void automaticLooksAtTheWidthToo() {
        assertEquals(2, EditorScale.scaleFor(1920, 2160, 6, EditorScale.AUTOMATIC));
    }

    @ParameterizedTest(name = "asked for {0} -> {1}")
    @CsvSource({"1, 1", "2, 2", "3, 3", "4, 4", "6, 4"})
    void aChosenScaleIsTakenAsFarAsTheWindowHoldsIt(int chosen, int expected) {
        assertEquals(expected, EditorScale.scaleFor(1920, 1080, 4, chosen));
    }

    @Test
    void theMenuOffersAutomaticThenEveryScaleTheWindowHolds() {
        assertEquals(List.of(0, 1, 2, 3, 4), EditorScale.choices(4));
        assertEquals(List.of(0, 1), EditorScale.choices(1));
    }

    @Test
    void theKeyboardStopsAtBothEnds() {
        assertEquals(3, EditorScale.step(2, 1, 4));
        assertEquals(4, EditorScale.step(4, 1, 4));
        assertEquals(1, EditorScale.step(1, -1, 4));
    }

    /** Whatever the window, automatic leaves the editor a screen it was laid out for. */
    @Test
    void automaticNeverLeavesLessThanTheSmallestScreenTheEditorKnows() {
        for (int height = 480; height <= 2160; height += 60) {
            int width = height * 16 / 9;
            int auto = Math.max(1, Math.min(width / 320, height / 240));
            int scale = EditorScale.scaleFor(width, height, auto, EditorScale.AUTOMATIC);
            assertTrue(height / scale >= 240 && width / scale >= 320,
                    width + "x" + height + " was given a scale of " + scale);
        }
    }
}
