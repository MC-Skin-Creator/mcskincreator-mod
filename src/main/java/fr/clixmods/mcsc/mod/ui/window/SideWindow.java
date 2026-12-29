/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Paint;

/**
 * A window that stands beside the scene instead of over it: one that lists whole skins, or
 * {@link ColorWindow}, which has no entries and shows its colour on the figure all the same.
 *
 * <p>Pointing at an entry shows it on the figure, so the figure has to be in sight: the
 * window takes the library's place, as the site's own panels do, and
 * {@link fr.clixmods.mcsc.mod.ui.EditorChrome} says where that is. The scene stays lit
 * and in reach — a skin is something one turns round to look at — and the rest of the
 * editor is dimmed, because it still belongs to the window.
 *
 * <p>The window says what is pointed at and nothing more. It asks after everything is
 * drawn, once, rather than letting each entry report the pointer coming and going: the
 * entries are made again on every scroll, and one that is thrown away while it is under
 * the pointer would never report it leaving.
 */
public abstract class SideWindow<T> extends ModalWindow {
    /** How much of the layers column is taken away, out of 255. */
    private static final int STACK_DIMMING = 112;

    private final Consumer<T> onPoint;
    private final Map<Element, T> entries = new IdentityHashMap<>();

    private int[] placement;
    private Element scene;
    private T pointed;

    /** @param onPoint told the entry pointed at each time it changes, null for none */
    protected SideWindow(String titleKey, ModalWindow returnsTo, Consumer<T> onPoint) {
        super(titleKey, returnsTo);
        this.onPoint = onPoint;
    }

    /** Stands the window in this rectangle, beside {@code scene}. */
    public void place(int x, int y, int width, int height, Element scene) {
        this.placement = new int[] {x, y, width, height};
        this.scene = scene;
    }

    @Override
    protected int[] placement() {
        return this.placement;
    }

    /** Adds a body control that stands for {@code entry}. */
    protected void addEntry(Element control, T entry) {
        this.entries.put(addBodyChild(control), entry);
    }

    @Override
    protected void clearChildren() {
        super.clearChildren();
        this.entries.clear();
    }

    /** Whether the scene, which this window leaves in reach, is under the pointer. */
    public boolean overScene(double mouseX, double mouseY) {
        return this.scene != null && !super.contains(mouseX, mouseY)
                && this.scene.contains(mouseX, mouseY);
    }

    /** The scene counts as inside: pressing it turns the figure and closes nothing. */
    @Override
    public boolean contains(double mouseX, double mouseY) {
        return super.contains(mouseX, mouseY) || overScene(mouseX, mouseY);
    }

    @Override
    protected void drawBackdrop(Canvas canvas, int screenWidth, int screenHeight) {
        if (this.scene == null) {
            super.drawBackdrop(canvas, screenWidth, screenHeight);
            return;
        }
        // Everything but the scene, which is the band above it and the column to its right.
        // That column is dimmed less: it lists the layers of the skin pointed at, greyed
        // because they are not the project's, and still there to be read.
        int right = this.scene.x() + this.scene.width();
        canvas.fill(0, 0, screenWidth, this.scene.y(), Palette.BACKDROP);
        canvas.fill(right, this.scene.y(), Math.max(0, screenWidth - right),
                Math.max(0, screenHeight - this.scene.y()),
                Palette.withAlpha(Palette.BACKDROP, STACK_DIMMING));
    }

    @Override
    public void draw(Paint paint, int screenWidth, int screenHeight) {
        super.draw(paint, screenWidth, screenHeight);
        point(entryUnder(paint));
    }

    /** What is pointed at, or failing that what the keyboard is on. */
    private T entryUnder(Paint paint) {
        if (paint.over(x(), bodyTop(), width(), bodyHeight())) {
            for (Map.Entry<Element, T> entry : this.entries.entrySet()) {
                if (entry.getKey().contains(paint.mouseX(), paint.mouseY())) {
                    return entry.getValue();
                }
            }
        }
        return paint.blocked() || paint.focused() == null ? null : this.entries.get(paint.focused());
    }

    private void point(T entry) {
        if (!Objects.equals(entry, this.pointed)) {
            this.pointed = entry;
            this.onPoint.accept(entry);
        }
    }

    @Override
    public void reset() {
        super.reset();
        point(null);
    }
}
