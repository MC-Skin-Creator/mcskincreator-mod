/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.ui.widget.TextInput;
import net.minecraft.network.chat.Component;

/** Pasting into a field, and answering Enter. */
class TextInputTest {
    private static TextInput field(int limit) {
        TextInput field = new TextInput(Component.empty(), limit, value -> {
        });
        field.takeFocus();
        return field;
    }

    @Test
    void whatIsPastedGoesInAtTheCursorOnOneLine() {
        TextInput field = field(20);
        field.setValue("ad");
        field.keyDown(InputConstants.KEY_LEFT, 0);
        field.insert(" b\nc\n");
        field.charTyped('-');

        assertEquals("abc-d", field.value());
    }

    @Test
    void whatIsPastedStopsAtTheLimit() {
        TextInput field = field(5);
        field.setValue("abc");
        field.insert("defgh");

        assertEquals("abcde", field.value());
    }

    @Test
    void enterIsTheFieldsOnlyWhenItHasAUseForIt() {
        AtomicInteger entered = new AtomicInteger();
        assertFalse(field(5).keyDown(InputConstants.KEY_RETURN, 0));

        TextInput field = field(5).onEnter(entered::incrementAndGet);
        assertTrue(field.keyDown(InputConstants.KEY_RETURN, 0));
        field.blur();
        assertFalse(field.keyDown(InputConstants.KEY_RETURN, 0));
        assertEquals(1, entered.get());
    }
}
