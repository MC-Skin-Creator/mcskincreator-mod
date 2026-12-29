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

import fr.clixmods.mcsc.mod.style.Metrics;
import org.junit.jupiter.api.Test;

/** Controls that go on to a second line instead of going missing. */
class FlowTest {
    private static final int GAP = Metrics.SEGMENT_GAP;

    @Test
    void whatFitsStaysOnOneLine() {
        List<Box> boxes = List.of(new Box(40), new Box(30));
        assertEquals(1, Flow.lines(boxes, 70 + GAP).size());
        assertEquals(2, Flow.lines(boxes, 69 + GAP).size());
    }

    @Test
    void nothingIsLeftOutHoweverNarrowTheRoom() {
        List<Box> boxes = List.of(new Box(40), new Box(30), new Box(50));
        for (int room = 1; room <= 200; room++) {
            assertEquals(boxes, Flow.lines(boxes, room).stream().flatMap(List::stream).toList());
        }
    }

    @Test
    void aLineEndsAgainstTheEdgeItStartsFrom() {
        List<Box> boxes = List.of(new Box(40), new Box(30));
        Flow.place(boxes, Flow.From.RIGHT, 0, 200, 5, 20);
        assertEquals(200, boxes.get(1).x() + boxes.get(1).width());
        assertEquals(200 - 30 - GAP - 40, boxes.get(0).x());
        Flow.place(boxes, Flow.From.LEFT, 10, 200, 5, 20);
        assertEquals(10, boxes.get(0).x());
        assertEquals(10 + 40 + GAP, boxes.get(1).x());
    }

    @Test
    void aControlWiderThanTheRoomIsCutToIt() {
        Box wide = new Box(300);
        Flow.place(List.of(wide), Flow.From.RIGHT, 10, 110, 0, 20);
        assertTrue(wide.x() == 10 && wide.width() == 100);
    }

    private static final class Box extends Element {
        private Box(int width) {
            this.width = width;
        }

        @Override
        public void draw(Paint paint) {
        }
    }
}
