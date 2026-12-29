/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.ui.widget.TextInput;
import net.minecraft.network.chat.Component;

/**
 * When the game's text input is opened and closed. Left closed, a field takes no
 * character from 26.3 on; left open, the game stays in text input behind the editor.
 */
class TypingSessionTest {
    private final List<String> calls = new ArrayList<>();
    private final TypingSession session = new TypingSession(new TypingSession.Input() {
        @Override
        public void open() {
            TypingSessionTest.this.calls.add("open");
        }

        @Override
        public void close() {
            TypingSessionTest.this.calls.add("close");
        }

        @Override
        public void area(int x, int y, int width, int height) {
            TypingSessionTest.this.calls.add("area " + x + " " + y + " " + width + " " + height);
        }
    });

    private static TextInput field(int y) {
        TextInput field = new TextInput(Component.literal(""), 10, value -> {
        });
        field.setBounds(5, y, 80, 16);
        return field;
    }

    @Test
    void opensOnceForAFieldAndFollowsWhereItIs() {
        TextInput field = field(20);
        this.session.follow(field);
        field.setBounds(5, 30, 80, 16);
        this.session.follow(field);
        assertEquals(List.of("open", "area 5 20 80 16", "area 5 30 80 16"), this.calls);
    }

    @Test
    void closesOnceWhenNothingIsTypedInto() {
        this.session.follow(field(20));
        this.calls.clear();
        this.session.follow(null);
        this.session.follow(null);
        assertEquals(List.of("close"), this.calls);
    }

    @Test
    void startsAfreshFromOneFieldToAnother() {
        this.session.follow(field(20));
        this.calls.clear();
        this.session.follow(field(40));
        assertEquals(List.of("close", "open", "area 5 40 80 16"), this.calls);
    }

    @Test
    void closesWithTheEditorAndOpensAgainAfterIt() {
        TextInput field = field(20);
        this.session.follow(field);
        this.session.end();
        this.session.end();
        this.session.follow(field);
        assertEquals(List.of("open", "area 5 20 80 16", "close", "open", "area 5 20 80 16"), this.calls);
    }

    @Test
    void leavesTheGameAloneWhenNothingWasTypedInto() {
        this.session.follow(null);
        this.session.end();
        assertEquals(List.of(), this.calls);
    }
}
