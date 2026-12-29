/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.catalog;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalInt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The server takes {@code #rrggbb} and nothing else, and the colour window moves
 * through hue, saturation and brightness: both directions have to hold.
 */
class RgbTest {
    @Test
    void theCataloguesFormIsRead() {
        assertEquals(OptionalInt.of(0x359E61), Rgb.parse("#359e61"));
        assertEquals(OptionalInt.of(0x359E61), Rgb.parse("#359E61"));
        assertEquals(OptionalInt.of(0x359E61), Rgb.parse("359e61"), "a pasted colour may lose its hash");
    }

    @ParameterizedTest(name = "\"{0}\" is not a colour")
    @ValueSource(strings = {"", "#", "red", "#fff", "#12345", "#1234567", "#12345g", "#ff00ff00"})
    void anythingElseIsRefused(String text) {
        assertTrue(Rgb.parse(text).isEmpty());
    }

    @Test
    void aColourIsWrittenTheOneWayTheServerAccepts() {
        assertEquals("#359e61", Rgb.format(0x359E61));
        assertEquals("#000000", Rgb.format(0));
        assertEquals("#0a0b0c", Rgb.format(0xFF0A0B0C), "the alpha is not the skin's");
    }

    @Test
    void thePrimariesLandWhereTheyShould() {
        assertArrayEquals(new double[] {0, 1, 1}, Rgb.toHsv(0xFF0000));
        assertArrayEquals(new double[] {120, 1, 1}, Rgb.toHsv(0x00FF00));
        assertArrayEquals(new double[] {240, 1, 1}, Rgb.toHsv(0x0000FF));
        assertArrayEquals(new double[] {0, 0, 1}, Rgb.toHsv(0xFFFFFF));
        assertArrayEquals(new double[] {0, 0, 0}, Rgb.toHsv(0x000000));
        assertEquals(0xFF0000, Rgb.fromHsv(0, 1, 1));
        assertEquals(0xFF0000, Rgb.fromHsv(360, 1, 1));
        assertEquals(0xFFFF00, Rgb.fromHsv(60, 1, 1));
        assertEquals(0x00FFFF, Rgb.fromHsv(180, 1, 1));
        assertEquals(0xFF00FF, Rgb.fromHsv(300, 1, 1));
        assertEquals(0xFFFFFF, Rgb.fromHsv(200, 0, 1));
        assertEquals(0x000000, Rgb.fromHsv(200, 0.3, 0));
    }

    /** Opening the window on a colour and touching nothing must not be able to change it. */
    @Test
    void everyColourSurvivesTheRoundTrip() {
        for (int rgb = 0; rgb <= 0xFFFFFF; rgb += 251) {
            double[] hsv = Rgb.toHsv(rgb);
            assertEquals(rgb, Rgb.fromHsv(hsv[0], hsv[1], hsv[2]), Rgb.format(rgb));
        }
    }
}
