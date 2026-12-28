/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import java.util.List;
import java.util.function.Consumer;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import net.minecraft.network.chat.Component;

/**
 * A closed dropdown is a button with a pixel arrow; an open one is a menu of our own
 * making.
 *
 * <p>Minecraft has no dropdown to borrow, so this is assembled out of the parts it
 * does have: the button sprite when closed, the page arrow for the marker, and the
 * panel the game puts behind its own pop-ups for the open menu. Nothing is drawn that
 * the game does not already draw somewhere.
 *
 * <p>It is fully navigable from the keyboard — arrows, Home, End, Enter, Escape — and
 * Escape closes the menu and stops there. Closing the window underneath as well is
 * the kind of thing that loses someone's work.
 *
 * <p>A menu longer than the room on its side of the button shows what fits and scrolls,
 * with the wheel or with the arrows.
 *
 * <p>An option may be null, which is how a list offers "any of them": the naming
 * function is asked what to call it like any other.
 *
 * @param <T> what the options stand for
 */
public class Dropdown<T> extends Element {
    /** {@code select { padding-right: 22px }} — the room the caret is given. */
    private static final int ARROW = Metrics.CARET_ROOM;

    private final List<T> options;
    private final java.util.function.Function<T, Component> naming;
    private final java.util.function.Supplier<T> read;
    private final Consumer<T> write;
    private final java.util.function.Predicate<T> available;

    private Component label;
    private boolean open;
    private int highlighted;
    /** The first row shown, when the menu holds more than there is room for. */
    private int firstRow;
    /** How many fitted, the last time the menu was measured. */
    private int rowsShown = 1;
    private List<Component> tooltip = List.of();
    private int screenHeight = Integer.MAX_VALUE;

    public Dropdown(List<T> options,
                    java.util.function.Function<T, Component> naming,
                    java.util.function.Supplier<T> read,
                    Consumer<T> write,
                    java.util.function.Predicate<T> available) {
        this.options = options;
        this.naming = naming;
        this.read = read;
        this.write = write;
        this.available = available;
        this.height = Metrics.BUTTON_HEIGHT_COMPACT;
    }

    /**
     * Sizes the control to its label and its longest option, so the value never slides
     * under the caret as it changes.
     */
    public Dropdown<T> fit(Canvas canvas) {
        int widest = 0;
        for (T option : this.options) {
            widest = Math.max(widest, canvas.textWidth(this.naming.apply(option)));
        }
        int labelWidth = this.label == null ? 0
                : canvas.textWidth(this.label) + Metrics.PAD_TIGHT;
        this.width = (Metrics.BUTTON_INSET + Metrics.PAD_HAIR) * 2
                + labelWidth + widest + ARROW;
        return this;
    }

    private int rowHeight(Canvas canvas) {
        return canvas.lineHeight() + Metrics.PAD_TIGHT * 2;
    }

    @Override
    public void draw(Paint paint) {
        if (!visible()) {
            return;
        }
        Canvas canvas = paint.canvas();
        boolean hot = paint.hot(this) || this.open;
        Surface.button(canvas, this.x, this.y, this.width, this.height,
                hot ? Surface.State.HOVERED : Surface.State.NORMAL);

        int inset = Metrics.BUTTON_INSET + Metrics.PAD_HAIR;
        int cursorX = this.x + inset;
        int room = this.width - inset - ARROW;
        int textY = this.y + (this.height - canvas.lineHeight()) / 2;
        if (this.label != null) {
            // Quieter than the value: what the control decides is context, what it holds
            // is the answer, and the answer is what the eye should land on.
            int labelWidth = canvas.textWidth(this.label);
            if (labelWidth + Metrics.PAD_TIGHT < room) {
                canvas.text(this.label, cursorX, textY, Palette.INK_MUTED);
                cursorX += labelWidth + Metrics.PAD_TIGHT;
                room -= labelWidth + Metrics.PAD_TIGHT;
            }
        }
        Component current = this.naming.apply(this.read.get());
        canvas.text(Component.literal(Marquee.cut(
                        canvas, current.getString(), room)),
                cursorX, textY, hot ? Palette.INK_HOVERED : Palette.INK);

        Surface.caret(canvas,
                this.x + this.width - Metrics.BUTTON_INSET - Metrics.PAD_HAIR
                        - (ARROW + Metrics.CARET_WIDTH) / 2,
                this.y + (this.height - Metrics.CARET_HEIGHT) / 2,
                hot ? Palette.INK_HOVERED : Palette.INK);
    }

    @Override
    public boolean overlayActive() {
        return this.open;
    }

    @Override
    public void drawOverlay(Paint paint) {
        if (!this.open) {
            return;
        }
        Canvas canvas = paint.canvas();
        int row = rowHeight(canvas);
        Menu menu = menu(canvas);
        int top = menu.top();
        int inset = Metrics.PANEL_INSET;
        int height = menu.height(row);

        // A hard shadow, offset down and right. No blur: the game has none anywhere.
        canvas.fill(this.x + Metrics.PAD_TIGHT, top + Metrics.PAD_TIGHT,
                this.width, height, Palette.SHADOW);
        Surface.panel(canvas, this.x, top, this.width, height);

        boolean scrolls = menu.rows() < this.options.size();
        int rowWidth = this.width - inset * 2 - (scrolls ? Metrics.RAIL_WIDTH : 0);
        for (int shown = 0; shown < menu.rows(); shown++) {
            int index = this.firstRow + shown;
            T option = this.options.get(index);
            int rowY = top + inset + shown * row;
            boolean usable = this.available.test(option);
            boolean current = java.util.Objects.equals(option, this.read.get());
            boolean lit = usable && (index == this.highlighted
                    || paint.over(this.x, rowY, this.width, row));

            // The chosen row is the game's selected tab; a row under the pointer takes
            // the plain one. Neither needs a colour the game does not use.
            if (current || lit) {
                Surface.tab(canvas, this.x + inset, rowY, rowWidth, row, current, lit);
            }

            int ink = !usable ? Palette.INK_FAINT : lit ? Palette.INK_HOVERED : Palette.INK;
            canvas.text(Component.literal(Marquee.cut(canvas,
                            this.naming.apply(option).getString(), rowWidth - Metrics.PAD_TIGHT * 2)),
                    this.x + inset + Metrics.PAD_TIGHT,
                    rowY + (row - canvas.lineHeight()) / 2, ink);
        }
        if (scrolls) {
            drawRail(canvas, this.x + inset + rowWidth, top + inset, menu.rows() * row, menu.rows());
        }
    }

    /** How much of the list is on screen, and where: a sign that there is more of it. */
    private void drawRail(Canvas canvas, int railX, int railY, int railHeight, int rows) {
        int count = this.options.size();
        int handle = Math.max(Metrics.RAIL_WIDTH, railHeight * rows / count);
        Surface.slot(canvas, railX, railY, Metrics.RAIL_WIDTH, railHeight);
        Surface.button(canvas, railX,
                railY + (railHeight - handle) * this.firstRow / Math.max(1, count - rows),
                Metrics.RAIL_WIDTH, handle, Surface.State.NORMAL);
    }

    /**
     * Names what the dropdown is for, shown in front of the value it holds.
     *
     * <p>For a control that stands on its own rather than under a panel's title. A
     * dropdown reading "3D" is perfectly clear about what it says and silent about what
     * it decides; "View: 3D" answers both, and answers the second one before it is
     * opened. The punctuation after the name belongs to the translation, because where
     * a colon goes and whether it takes a space before it is a question about a
     * language and not about a control.
     */
    public Dropdown<T> withLabel(Component label) {
        this.label = label;
        return this;
    }

    /** Told by the screen, so the menu knows when it would fall off the bottom. */
    public Dropdown<T> inScreen(int screenHeight) {
        this.screenHeight = screenHeight;
        return this;
    }

    /** Where the open menu is, and how many of the options it shows at once. */
    private record Menu(int top, int rows) {
        int height(int rowHeight) {
            return this.rows * rowHeight + Metrics.PANEL_INSET * 2;
        }
    }

    /**
     * The menu hangs below the button while it fits there or there is no more room above;
     * otherwise it hangs above. It never leaves the screen on either side: what does not
     * fit is reached by scrolling.
     */
    private Menu menu(Canvas canvas) {
        int row = rowHeight(canvas);
        int frame = Metrics.PANEL_INSET * 2;
        int below = this.screenHeight - (this.y + this.height);
        int above = this.y;
        int count = this.options.size();
        boolean down = count * row + frame <= below || below >= above;
        int rows = Math.min(count, Math.max(1, ((down ? below : above) - frame) / row));
        this.rowsShown = rows;
        this.firstRow = Math.max(0, Math.min(count - rows, this.firstRow));
        Menu menu = new Menu(this.y + this.height, rows);
        return down ? menu : new Menu(this.y - menu.height(row), rows);
    }

    @Override
    public void overlayScroll(double amount) {
        // A wheel notch is one row whatever the device calls it; the next frame clamps it.
        this.firstRow -= (int) Math.signum(amount);
    }

    /** What the control decides, for one whose label cannot say it all. */
    public Dropdown<T> withTooltip(Component text) {
        this.tooltip = List.of(text);
        return this;
    }

    @Override
    public List<Component> tooltip() {
        return this.tooltip;
    }

    @Override
    public boolean overlayContains(double mouseX, double mouseY) {
        // While the menu is open every click belongs to it: one either chooses a row
        // or dismisses the menu, and neither reaches what is behind it.
        return this.open;
    }

    @Override
    public void closeOverlay() {
        this.open = false;
    }

    @Override
    public boolean clickSound() {
        return true;
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        if (this.open) {
            return true;
        }
        if (!contains(mouseX, mouseY)) {
            return false;
        }
        return activate();
    }

    /** Called by the screen with the row height it drew the menu at. */
    public boolean overlayMouseDown(double mouseX, double mouseY, Canvas canvas) {
        if (!this.open) {
            return false;
        }
        int row = rowHeight(canvas);
        Menu menu = menu(canvas);
        int shown = (int) Math.floor((mouseY - menu.top() - Metrics.PANEL_INSET) / row);
        if (mouseX >= this.x && mouseX < this.x + this.width
                && shown >= 0 && shown < menu.rows()) {
            T option = this.options.get(this.firstRow + shown);
            if (this.available.test(option)) {
                this.write.accept(option);
                this.open = false;
            }
            return true;
        }
        // A click anywhere else closes the menu and is swallowed, so the first click
        // outside dismisses instead of also pressing whatever it landed on.
        this.open = false;
        return true;
    }

    @Override
    public boolean keyDown(int key, int modifiers) {
        if (!this.open) {
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_SPACE) {
                return activate();
            }
            return false;
        }
        switch (key) {
            case InputConstants.KEY_ESCAPE -> {
                this.open = false;
                return true;
            }
            case InputConstants.KEY_UP -> {
                highlight(step(-1));
                return true;
            }
            case InputConstants.KEY_DOWN -> {
                highlight(step(1));
                return true;
            }
            case InputConstants.KEY_HOME -> {
                highlight(0);
                return true;
            }
            case InputConstants.KEY_END -> {
                highlight(this.options.size() - 1);
                return true;
            }
            case InputConstants.KEY_RETURN, InputConstants.KEY_SPACE -> {
                T option = this.options.get(this.highlighted);
                if (this.available.test(option)) {
                    this.write.accept(option);
                    this.open = false;
                }
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /** Moves the keyboard's row, and brings it into the menu when it is out of it. */
    private void highlight(int index) {
        this.highlighted = index;
        this.firstRow = Math.max(index - this.rowsShown + 1, Math.min(index, this.firstRow));
    }

    /** Steps over options that cannot be chosen rather than stopping on them. */
    private int step(int direction) {
        int index = this.highlighted;
        for (int tries = 0; tries < this.options.size(); tries++) {
            index = Math.floorMod(index + direction, this.options.size());
            if (this.available.test(this.options.get(index))) {
                return index;
            }
        }
        return this.highlighted;
    }

    @Override
    public boolean activate() {
        this.open = !this.open;
        if (this.open) {
            // Opened on what it holds, a row or two down so the ones above it show too.
            this.highlighted = Math.max(0, this.options.indexOf(this.read.get()));
            this.firstRow = Math.max(0, this.highlighted - 2);
        }
        return true;
    }
}
