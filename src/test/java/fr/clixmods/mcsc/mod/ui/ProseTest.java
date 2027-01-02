/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class ProseTest {
    @Test
    void aWordStaysWhole() {
        assertEquals(List.of("https://mcskincreator.app/"), Prose.pieces("https://mcskincreator.app/"));
        assertEquals(List.of("스킨을"), Prose.pieces("스킨을"));
        assertEquals(List.of(""), Prose.pieces(""));
    }

    @Test
    void chineseAndJapaneseBreakBetweenCharacters() {
        assertEquals(List.of("图", "层"), Prose.pieces("图层"));
        assertEquals(List.of("保", "存", "PNG", "文", "件"), Prose.pieces("保存PNG文件"));
    }

    /** No row starts with a full stop or a small kana, and none ends with an opening bracket. */
    @Test
    void marksStayWithTheirWord() {
        assertEquals(List.of("皮", "肤。"), Prose.pieces("皮肤。"));
        assertEquals(List.of("「ス", "キ", "ン」"), Prose.pieces("「スキン」"));
        assertEquals(List.of("チェッ", "ク"), Prose.pieces("チェック"));
    }
}
