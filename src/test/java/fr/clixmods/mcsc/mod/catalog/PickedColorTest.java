/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Where the markers stay while the colour under them changes. */
class PickedColorTest {
    private final List<Integer> told = new ArrayList<>();

    private PickedColor picked(int rgb) {
        return new PickedColor(rgb, this.told::add);
    }

    @Test
    void aGreyAndABlackKeepTheHueTheyWereMadeFrom() {
        PickedColor color = picked(0x3366CC);
        double hue = color.hue();

        color.setShade(0, 0.5);
        assertEquals(0x808080, color.rgb());
        color.setShade(0.7, 0);
        assertEquals(0x000000, color.rgb());
        assertEquals(hue, color.hue());
        assertEquals(0.7, color.saturation());

        color.setShade(0.75, 0.8);
        assertEquals(0x3366CC, color.rgb());
    }

    /** Pasted whites and blacks say nothing of a hue either. */
    @Test
    void aGreyTakenWholeLeavesTheHueAlone() {
        PickedColor color = picked(0x3366CC);
        double hue = color.hue();
        color.take(0xFFFFFF);
        assertEquals(hue, color.hue());
        assertEquals(0, color.saturation());
        assertEquals(1, color.brightness());
    }

    @Test
    void onlyARealChangeIsTold() {
        PickedColor color = picked(0x808080);
        color.take(0x808080);
        color.setHue(120);
        assertEquals(List.of(), this.told, "a grey is the same grey in every hue");

        color.setShade(1, 1);
        color.take(0x123456);
        assertEquals(List.of(0x00FF00, 0x123456), this.told);
    }

    @Test
    void theEdgesHold() {
        PickedColor color = picked(0xFF0000);
        color.setShade(4, -2);
        assertEquals(1, color.saturation());
        assertEquals(0, color.brightness());
        color.setHue(900);
        assertEquals(360, color.hue());
        color.setShade(1, 1);
        assertEquals(0xFF0000, color.rgb());
    }
}
