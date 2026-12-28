/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.paint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What is in the hand, and the colours that have been. */
class BrushTest {
    @Test
    void theEyedropperGivesThePreviousToolBack() {
        Brush brush = new Brush();
        brush.take(PaintTool.BUCKET);
        brush.take(PaintTool.PICKER);
        brush.take(PaintTool.PICKER);
        brush.pick(0x80123456);

        assertSame(PaintTool.BUCKET, brush.tool());
        assertEquals(0x123456, brush.color());
    }

    @Test
    void aBrushIsOneToSixTexelsAcross() {
        Brush brush = new Brush();
        brush.setSize(0);
        assertEquals(1, brush.size());
        brush.setSize(9);
        assertEquals(6, brush.size());
    }

    @Test
    void theLatestColourComesFirstAndOnlyOnce(@TempDir Path folder) {
        Path file = folder.resolve("nested").resolve("colors.json");
        RecentColors recent = new RecentColors(file);
        assertTrue(recent.note(0x111111));
        assertTrue(recent.note(0x222222));
        assertFalse(recent.note(0x222222));
        assertTrue(recent.note(0x111111));
        recent.save();

        assertEquals(List.of(0x111111, 0x222222), recent.all());
        assertEquals(recent.all(), new RecentColors(file).all());
    }

    @Test
    void theOldestColoursAreLetGo() {
        RecentColors recent = new RecentColors(null);
        for (int color = 0; color < RecentColors.MAX + 5; color++) {
            recent.note(color);
        }
        assertEquals(RecentColors.MAX, recent.all().size());
        assertEquals(RecentColors.MAX + 4, recent.all().get(0));
        recent.save();
    }

    @Test
    void aBrokenFileIsAnEmptyRow(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("colors.json");
        Files.writeString(file, "[\"#123456\", \"no\", 3");
        assertTrue(new RecentColors(file).all().isEmpty());
        Files.writeString(file, "[\"#123456\", \"no\"]");
        assertEquals(List.of(0x123456), new RecentColors(file).all());
    }
}
