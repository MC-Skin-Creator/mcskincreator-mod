/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import fr.clixmods.mcsc.mod.preview.EditorPreview;
import fr.clixmods.mcsc.mod.ui.Canvas;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

/** A menu longer than the screen: every option is reached, and none is off the edge. */
class DropdownTest {
    private static final int SCREEN = 240;
    private static final List<Integer> OPTIONS = IntStream.range(0, 40).boxed().toList();

    private final Canvas canvas = new EditorPreview().measuring(320, SCREEN);
    private int chosen = -1;

    private Dropdown<Integer> open(int y) {
        Dropdown<Integer> dropdown = new Dropdown<>(OPTIONS,
                option -> Component.literal("Option " + option), () -> 0,
                option -> this.chosen = option, option -> true);
        dropdown.setBounds(10, y, 100, 20);
        dropdown.inScreen(SCREEN);
        dropdown.activate();
        assertTrue(dropdown.overlayActive());
        return dropdown;
    }

    @Test
    void theFirstRowIsStraightUnderTheButton() {
        open(10).overlayMouseDown(20, 40, this.canvas);
        assertEquals(0, this.chosen);
    }

    /** Wherever the button is, the first and the last option each come to a row on screen. */
    @Test
    void everyOptionIsReachedByScrolling() {
        for (int y : new int[] {0, 100, 200}) {
            assertTrue(reached(y, 0).contains(0), "the first option, from a button at " + y);
            assertTrue(reached(y, 100).contains(39), "the last option, from a button at " + y);
        }
    }

    /** What a press on each line of the screen chooses, once scrolled that many notches. */
    private Set<Integer> reached(int y, int notches) {
        Set<Integer> reached = new HashSet<>();
        for (int pressed = 0; pressed < SCREEN; pressed++) {
            Dropdown<Integer> dropdown = open(y);
            for (int notch = 0; notch < notches; notch++) {
                dropdown.overlayScroll(-1);
            }
            this.chosen = -1;
            dropdown.overlayMouseDown(20, pressed, this.canvas);
            reached.add(this.chosen);
        }
        return reached;
    }

    @Test
    void aPressOutsideClosesItAndChoosesNothing() {
        Dropdown<Integer> dropdown = open(10);
        assertTrue(dropdown.overlayMouseDown(300, 40, this.canvas));
        assertFalse(dropdown.overlayActive());
        assertEquals(-1, this.chosen);
    }
}
