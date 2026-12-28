/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

/**
 * Keeps the game's text input open exactly while a field of the editor is typed into.
 *
 * <p>From 26.3 the game runs on SDL, which sends no character at all until text input is
 * opened. The game's own {@code EditBox} opens it when it takes the focus; the editor's
 * fields are not {@code EditBox}es, so the editor has to.
 *
 * <p>It follows what is being typed into rather than being told by the field. A field
 * loses the cursor in many ways - a click elsewhere, its window closing, its column
 * folding away - and a single one forgotten would leave the game in text input.
 */
final class TypingSession {
    /** The game's side of it, apart so the rules can be tested without the game. */
    interface Input {
        void open();

        void close();

        /** Where the typing happens, which an input method puts its suggestions under. */
        void area(int x, int y, int width, int height);
    }

    private final Input input;
    private Element typing;

    TypingSession(Input input) {
        this.input = input;
    }

    /** @param target the field being typed into right now, or null for none */
    void follow(Element target) {
        if (target != this.typing) {
            if (this.typing != null) {
                // Closed between two fields as well: a word half composed in the first
                // must not land in the second.
                this.input.close();
            }
            this.typing = target;
            if (target != null) {
                this.input.open();
            }
        }
        if (target != null) {
            this.input.area(target.x(), target.y(), target.width(), target.height());
        }
    }

    /** The editor is going away: whatever was being typed into, nothing is any more. */
    void end() {
        follow(null);
    }
}
