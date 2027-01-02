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

import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.ScrollPane;
import fr.clixmods.mcsc.mod.ui.widget.LayerRow;

/**
 * A band of rows that scrolls on its own and whose rows swap with their neighbours: the
 * layers, and what is worn above them. A row never leaves its band.
 */
final class RowList {
    /** Moves an item one place, +1 being up the screen; false when it cannot. */
    @FunctionalInterface
    interface Mover {
        boolean move(Object item, int direction);
    }

    static final int STEP = Metrics.LAYER_ROW + Metrics.SEGMENT_GAP;

    private record PlacedRow(LayerRow row, int contentY) {
    }

    private final ScrollPane scroll = new ScrollPane();
    private final List<PlacedRow> rows = new ArrayList<>();
    private final Mover mover;
    /** What was selected when the list was last laid out. */
    private Object revealed;
    private int top;
    private int height;

    RowList(Mover mover) {
        this.mover = mover;
    }

    void clear() {
        this.rows.clear();
        this.height = 0;
    }

    int top() {
        return this.top;
    }

    int height() {
        return this.height;
    }

    boolean isEmpty() {
        return this.rows.isEmpty();
    }

    void lay(List<LayerRow> rows, int left, int right, int top, int height, Object selected) {
        this.top = top;
        this.height = height;
        // The rail's gutter is only taken when there is a rail. This list is a handful
        // of rows and they are the width of the column, so reserving a gutter that is
        // never used left a strip of nothing down the right of every one of them — and
        // unlike the element grid, a stack of rows changing width by nine pixels when
        // it overflows is not something anybody notices.
        int gutter = rows.size() * STEP > height ? ScrollPane.BAR_WIDTH + Metrics.PAD_TIGHT : 0;
        int selectedY = -1;
        int cursorY = 0;
        for (LayerRow row : rows) {
            row.setBounds(left, cursorY, right - left - gutter, Metrics.LAYER_ROW);
            this.rows.add(new PlacedRow(row, cursorY));
            if (selected != null && selected.equals(row.item())) {
                selectedY = cursorY;
            }
            cursorY += STEP;
        }
        this.scroll.setContent(cursorY, height);
        // A layer lands above the selected one, which can be far down a long stack. Only
        // when the selection changes: the wheel is free to leave it afterwards.
        if (selectedY >= 0 && !selected.equals(this.revealed)) {
            this.scroll.reveal(selectedY, Metrics.LAYER_ROW);
        }
        this.revealed = selected;
    }

    /** Moves the rows to where the offset now puts them. */
    void place(int x, int width, Object dragged) {
        for (PlacedRow placed : this.rows) {
            LayerRow row = placed.row();
            row.setBounds(row.x(), this.top - this.scroll.offset() + placed.contentY(), row.width(), row.height());
            row.clipTo(x, this.top, width, this.height);
            row.setDragging(dragged != null && dragged.equals(row.item()));
        }
    }

    /** The rows on screen; the ones scrolled out of the band are out of reach. */
    List<LayerRow> shown() {
        List<LayerRow> shown = new ArrayList<>();
        for (PlacedRow placed : this.rows) {
            LayerRow row = placed.row();
            if (row.y() + row.height() > this.top && row.y() < this.top + this.height) {
                shown.add(row);
            }
        }
        return shown;
    }

    void draw(Paint paint, int left, int right) {
        Canvas canvas = paint.canvas();
        canvas.pushScissor(left, this.top, right - left, this.height);
        shown().forEach(row -> row.draw(paint));
        canvas.popScissor();
        this.scroll.drawBar(canvas, right, this.top, this.height);
    }

    boolean wheel(double mouseY, double amount) {
        return mouseY >= this.top && mouseY < this.top + this.height && this.scroll.scroll(amount);
    }

    boolean barDown(double mouseX, double mouseY, int right) {
        return this.scroll.barMouseDown(mouseX, mouseY, right, this.top, this.height);
    }

    void barDrag(double mouseY) {
        this.scroll.barMouseDrag(mouseY, this.top, this.height);
    }

    void barUp() {
        this.scroll.barMouseUp();
    }

    /** Swaps {@code dragged} with the neighbour the pointer has reached. @return whether it moved */
    boolean drag(Object dragged, double mouseY) {
        for (PlacedRow placed : this.rows) {
            if (!dragged.equals(placed.row().item())) {
                continue;
            }
            int centre = placed.row().y() + placed.row().height() / 2;
            if (mouseY < centre - Metrics.LAYER_ROW / 2) {
                return this.mover.move(dragged, 1);
            }
            return mouseY > centre + Metrics.LAYER_ROW / 2 && this.mover.move(dragged, -1);
        }
        return false;
    }
}
