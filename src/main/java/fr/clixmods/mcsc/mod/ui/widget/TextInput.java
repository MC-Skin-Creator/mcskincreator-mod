/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import java.util.function.Consumer;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.ScreenCompat;
import net.minecraft.network.chat.Component;

/**
 * A text field.
 *
 * <p>The game's own field sprite, which already tells a box you can type into from a
 * slot you cannot, and already has a lit variant for the one holding the cursor. The
 * site draws its own and turns the border gold; there is nothing to gain by copying
 * that when the player already knows this one.
 *
 * <p>While it has the focus it reports {@link #capturesTyping()}, and the screen
 * holds back every shortcut. Someone typing "band" into the search box is not asking
 * for the bucket tool.
 */
public class TextInput extends Element {
    private final Component placeholder;
    private final Consumer<String> onChange;
    private final int limit;
    private Runnable onEnter;

    private String value = "";
    private int cursor;
    private boolean focused;
    /** Whether the whole value is selected: what is typed next then takes its place. */
    private boolean selected;

    public TextInput(Component placeholder, int limit, Consumer<String> onChange) {
        this.placeholder = placeholder;
        this.limit = limit;
        this.onChange = onChange;
        this.height = Metrics.BUTTON_HEIGHT_COMPACT;
    }

    /** What Enter does while the field is typed into. Without it, Enter is not the field's. */
    public TextInput onEnter(Runnable action) {
        this.onEnter = action;
        return this;
    }

    public String value() {
        return this.value;
    }

    public void setValue(String value) {
        this.value = value.length() > this.limit ? value.substring(0, this.limit) : value;
        this.cursor = this.value.length();
        this.selected = false;
        this.onChange.accept(this.value);
    }

    /** Selects everything there is, so that it can be replaced, copied or deleted at once. */
    public void selectAll() {
        this.cursor = this.value.length();
        this.selected = !this.value.isEmpty();
    }

    /** Clears without telling anyone — for when the caller is about to act anyway. */
    public void clearQuietly() {
        this.value = "";
        this.cursor = 0;
        this.selected = false;
    }

    @Override
    public void blur() {
        this.focused = false;
        this.selected = false;
    }

    public boolean isEmpty() {
        return this.value.isEmpty();
    }

    /** Puts the cursor at the end and selects nothing — a name box opens ready to type. */
    public void takeFocus() {
        this.focused = true;
        this.selected = false;
        this.cursor = this.value.length();
    }

    @Override
    public void draw(Paint paint) {
        if (!visible()) {
            return;
        }
        Canvas canvas = paint.canvas();
        boolean lit = this.focused || paint.focused() == this;
        Surface.field(canvas, this.x, this.y, this.width, this.height, lit);

        int textX = this.x + Metrics.FIELD_INSET + Metrics.PAD_TIGHT;
        int textY = this.y + (this.height - canvas.lineHeight()) / 2;
        int room = this.width - (textX - this.x) - Metrics.PAD_TIGHT - Metrics.FIELD_INSET;

        if (this.value.isEmpty() && !lit) {
            // Placeholder text carries no shadow: it is not content, and a shadow would
            // make it look like content that happens to be grey.
            canvas.textFlat(Component.literal(Marquee.cut(canvas, this.placeholder.getString(), room)),
                    textX, textY, Palette.INK_FAINT);
        } else {
            // A value longer than the box slides left until the caret is in it: an address
            // pasted whole would otherwise be typed into out of sight.
            int from = 0;
            while (this.focused && from < this.cursor
                    && canvas.textWidth(this.value.substring(from, this.cursor)) >= room) {
                from++;
            }
            String shown = canvas.trimToWidth(this.value.substring(from), room);
            if (this.selected) {
                canvas.fill(textX - 1, textY - 1, canvas.textWidth(shown) + 1, canvas.lineHeight() + 1,
                        Palette.GREEN);
            }
            canvas.text(Component.literal(shown), textX, textY, Palette.INK);
            if (this.focused && !this.selected && (paint.time() / 500L) % 2L == 0L) {
                int caret = textX + canvas.textWidth(shown.substring(0, Math.min(this.cursor - from, shown.length())));
                canvas.fill(caret, textY - 1, 1, canvas.lineHeight() + 1, Palette.INK);
            }
        }
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        this.selected = false;
        if (!contains(mouseX, mouseY)) {
            this.focused = false;
            return false;
        }
        this.focused = true;
        this.cursor = this.value.length();
        return true;
    }

    @Override
    public boolean capturesTyping() {
        return this.focused;
    }

    @Override
    public boolean charTyped(int codepoint) {
        if (!this.focused || Character.isISOControl(codepoint)
                || !this.selected && this.value.length() >= this.limit) {
            return false;
        }
        dropSelected();
        this.value = this.value.substring(0, this.cursor)
                + Character.toString(codepoint)
                + this.value.substring(this.cursor);
        this.cursor++;
        this.onChange.accept(this.value);
        return true;
    }

    /** Empties a field that is wholly selected, for what is about to take its place. */
    private void dropSelected() {
        if (this.selected) {
            clearQuietly();
        }
    }

    /**
     * Puts text in at the cursor, or in place of what is selected, on one line and cut to
     * what the field may still take.
     */
    public void insert(String text) {
        String line = text.strip().replaceAll("\\p{Cntrl}", "");
        if (line.isEmpty()) {
            return;
        }
        dropSelected();
        String kept = line.substring(0, Math.min(line.length(), this.limit - this.value.length()));
        this.value = this.value.substring(0, this.cursor) + kept + this.value.substring(this.cursor);
        this.cursor += kept.length();
        this.onChange.accept(this.value);
    }

    @Override
    public boolean keyDown(int key, int modifiers) {
        if (!this.focused) {
            return false;
        }
        if (ScreenCompat.isPaste(key, modifiers)) {
            insert(ScreenCompat.clipboard());
            return true;
        }
        if (ScreenCompat.isSelectAll(key, modifiers)) {
            selectAll();
            return true;
        }
        if (this.selected) {
            boolean cut = ScreenCompat.isCut(key, modifiers);
            if (cut || ScreenCompat.isCopy(key, modifiers)) {
                ScreenCompat.copy(this.value);
            }
            if (cut || key == InputConstants.KEY_BACKSPACE || key == InputConstants.KEY_DELETE) {
                setValue("");
                return true;
            }
        }
        switch (key) {
            case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> {
                if (this.onEnter == null) {
                    return false;
                }
                this.onEnter.run();
                return true;
            }
            case InputConstants.KEY_BACKSPACE -> {
                if (this.cursor > 0) {
                    this.value = this.value.substring(0, this.cursor - 1) + this.value.substring(this.cursor);
                    this.cursor--;
                    this.onChange.accept(this.value);
                }
                return true;
            }
            case InputConstants.KEY_DELETE -> {
                if (this.cursor < this.value.length()) {
                    this.value = this.value.substring(0, this.cursor) + this.value.substring(this.cursor + 1);
                    this.onChange.accept(this.value);
                }
                return true;
            }
            case InputConstants.KEY_LEFT -> {
                // Out of a selection, the arrows lead to its ends.
                this.cursor = this.selected ? 0 : Math.max(0, this.cursor - 1);
                this.selected = false;
                return true;
            }
            case InputConstants.KEY_RIGHT -> {
                this.cursor = Math.min(this.value.length(), this.cursor + 1);
                this.selected = false;
                return true;
            }
            case InputConstants.KEY_HOME -> {
                this.cursor = 0;
                this.selected = false;
                return true;
            }
            case InputConstants.KEY_END -> {
                this.cursor = this.value.length();
                this.selected = false;
                return true;
            }
            default -> {
                return false;
            }
        }
    }
}
