/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CapitalsTest {
    /** Under either name the game and the players give the language. */
    @Test
    void turkishKeepsTheDotOfItsI() {
        assertEquals("GÖRÜNÜMLERİM", Capitals.of("Görünümlerim", "tur_TR"));
        assertEquals("DIŞA AKTAR", Capitals.of("Dışa aktar", "tr_tr"));
    }

    @Test
    void theOthersFollowTheNeutralRules() {
        assertEquals("LIBRARY", Capitals.of("Library", "eng_US"));
        assertEquals("БИБЛИОТЕКА", Capitals.of("Библиотека", "rus_RU"));
        assertEquals("レイヤー", Capitals.of("レイヤー", "jpn_JP"));
    }
}
