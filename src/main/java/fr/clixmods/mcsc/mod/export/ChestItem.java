/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What the open chest of one avatar holds: the site's own drawings, one letter a pixel.
 * Nothing here is taken from the game.
 */
public enum ChestItem {
    COOKIE(List.of(
            "......dddd......",
            "....ooOOOOoo....",
            "...oOOOOLOOOo...",
            "..oLOOOOOOOOOo..",
            ".eOOOcOOOOOOOOo.",
            ".eOOOOOObbbOOOo.",
            "eeccOOOOOOOLOOOd",
            "eeccOOOOOOOOOOOd",
            "eeOOcOOOcccOOOOd",
            ".eOOcOOOcccOOOo.",
            ".eOOOOLOOOOOcco.",
            "..oOOOOOOOOOcc..",
            "...oOOccOOOOo...",
            "....ooOOOOoo....",
            "......ddde......"),
            Map.of('e', 0x462A14, 'o', 0xC87C3A, 'O', 0xE69850, 'L', 0xF4B46A,
                    'c', 0x422210, 'b', 0x703E1E, 'd', 0x965828)),
    DIAMOND(List.of("..bbbb..", ".bLLWLb.", "bLLWLLmb", "bLLLLmmb", ".bLLmmb.", "..bLmb..",
            "...bb...", "........"),
            Map.of('b', 0x1A7076, 'L', 0x7EECE6, 'W', 0xECFFFF, 'm', 0x34BEBE)),
    APPLE(List.of("....bg..", "...bgg..", ".rrrrrr.", "rrWrrrrr", "rrWrrrrr", "rrrrrrdr",
            ".rrrrdr.", "..rr.rr."),
            Map.of('r', 0xC8282C, 'W', 0xFFA8A4, 'd', 0x8A161C, 'b', 0x704828, 'g', 0x48A034));

    private final List<String> rows;
    private final Map<Character, Integer> colors;

    ChestItem(List<String> rows, Map<Character, Integer> colors) {
        this.rows = rows;
        this.colors = colors;
    }

    public String labelKey() {
        return "export.mcskincreator.item." + name().toLowerCase(Locale.ROOT);
    }

    List<String> rows() {
        return this.rows;
    }

    /** The colour of a letter, or null for the dot that is nothing. */
    Integer color(char letter) {
        return this.colors.get(letter);
    }
}
