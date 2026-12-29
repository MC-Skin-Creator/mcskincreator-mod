/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.panel;

import java.util.ArrayList;
import java.util.List;

import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.ScrollPane;
import fr.clixmods.mcsc.mod.ui.widget.ListEntry;
import net.minecraft.network.chat.Component;

/**
 * Every category of the library, in one list that is always on screen.
 *
 * <p>It replaces two menus, one inside the other: the part of the body, then the category
 * within it. Going from hair to trousers was four clicks, two of them to find out what the
 * menus held. Here it is one, and the whole of what the library has is read at a glance.
 *
 * <p>The entries keep the catalogue's order and a hairline stands between two parts of the
 * body, which says where one ends without spending a line on naming it. The lines grow
 * with the room up to the height of a button and shrink to the font, and only past that
 * does the list scroll.
 */
final class CategoryList {
    /**
     * One line.
     *
     * @param region   the part of the body, which is what the hairlines are drawn between
     * @param category what picking the line opens
     */
    record Entry(String region, CatalogCategory category, Component label,
                 List<Component> tooltip, Runnable pick) {
    }

    /** The air on each side of the hairline between two parts of the body. */
    private static final int RULE_AIR = 2;

    private record Placed(Element line, int contentY) {
    }

    private final ScrollPane scroll = new ScrollPane();
    private final List<Placed> lines = new ArrayList<>();
    private final List<Integer> rules = new ArrayList<>();

    private int x;
    private int y;
    private int width;
    private int height;

    void clear() {
        this.lines.clear();
        this.rules.clear();
        this.width = 0;
        this.height = 0;
    }

    boolean isEmpty() {
        return this.lines.isEmpty();
    }

    /** The width that shows every name whole, rail included. */
    static int widthFor(Canvas canvas, List<Entry> entries) {
        int widest = 0;
        for (Entry entry : entries) {
            widest = Math.max(widest, ListEntry.widthFor(canvas, entry.label()));
        }
        return widest;
    }

    /** @param current the identifier of the open category, or null while the grid is showing a search */
    void layout(Canvas canvas, List<Entry> entries, String current,
                int x, int y, int width, int height) {
        clear();
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;

        int parts = 0;
        for (int index = 1; index < entries.size(); index++) {
            parts += entries.get(index).region().equals(entries.get(index - 1).region()) ? 0 : 1;
        }
        int ruleHeight = RULE_AIR * 2 + 1;
        int least = canvas.smallLineHeight() + Metrics.SLOT_INSET * 2;
        int line = Math.max(least, Math.min(Metrics.BUTTON_HEIGHT,
                (height - parts * ruleHeight) / Math.max(1, entries.size())));
        int total = entries.size() * line + parts * ruleHeight;
        int lineWidth = total > height ? width - ScrollPane.BAR_WIDTH - 1 : width;

        int cursorY = 0;
        String region = null;
        for (Entry entry : entries) {
            if (region != null && !region.equals(entry.region())) {
                this.rules.add(cursorY + RULE_AIR);
                cursorY += ruleHeight;
            }
            region = entry.region();
            ListEntry built = new ListEntry(entry.label(), entry.pick())
                    .withTooltip(entry.tooltip())
                    .setActive(entry.category().id().equals(current));
            built.setBounds(x, y + cursorY, lineWidth, line);
            this.lines.add(new Placed(built, cursorY));
            cursorY += line;
        }
        this.scroll.setContent(cursorY, height);
    }

    /** The lines on screen, where the scroll has put them. */
    List<Element> visible() {
        List<Element> visible = new ArrayList<>();
        int offset = this.y - this.scroll.offset();
        for (Placed placed : this.lines) {
            Element line = placed.line();
            line.setBounds(line.x(), offset + placed.contentY(), line.width(), line.height());
            line.clipTo(this.x, this.y, this.width, this.height);
            if (line.y() + line.height() > this.y && line.y() < this.y + this.height) {
                visible.add(line);
            }
        }
        return visible;
    }

    void draw(Paint paint) {
        if (isEmpty()) {
            return;
        }
        Canvas canvas = paint.canvas();
        canvas.pushScissor(this.x, this.y, this.width, this.height);
        int offset = this.y - this.scroll.offset();
        for (int rule : this.rules) {
            Surface.rule(canvas, this.x, offset + rule, this.width);
        }
        for (Element line : visible()) {
            line.draw(paint);
        }
        canvas.popScissor();
        this.scroll.drawBar(canvas, this.x + this.width, this.y, this.height);
    }

    boolean contains(double mouseX, double mouseY) {
        return mouseX >= this.x && mouseX < this.x + this.width
                && mouseY >= this.y && mouseY < this.y + this.height;
    }

    boolean scroll(double amount) {
        return this.scroll.scroll(amount);
    }

    boolean barMouseDown(double mouseX, double mouseY) {
        return this.scroll.barMouseDown(mouseX, mouseY, this.x + this.width, this.y, this.height);
    }

    void barMouseDrag(double mouseY) {
        this.scroll.barMouseDrag(mouseY, this.y, this.height);
    }

    void barMouseUp() {
        this.scroll.barMouseUp();
    }
}
