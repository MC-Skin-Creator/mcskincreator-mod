/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.paint.Brush;
import fr.clixmods.mcsc.mod.paint.PaintTool;
import fr.clixmods.mcsc.mod.paint.RecentColors;
import fr.clixmods.mcsc.mod.paint.SkinShell;
import fr.clixmods.mcsc.mod.paint.Stroke;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.scene.FigureAim;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.LiveSheet;
import net.minecraft.network.chat.Component;

/**
 * Drawing by hand: the brush, the stroke in progress, and what the two say to the player.
 *
 * <p>The sheet and the character are two places to paint the same thing from, so what they
 * share is here and neither of them knows the project: they say which texel was pressed.
 */
public final class Painting {
    /** What drawing needs from the editor around it. */
    public interface Host {
        /** The composed stack as it is now, 64x64 RGBA, or null when it is empty. */
        byte[] composed();

        /** Puts a sheet on the model and in the texture view, for a stroke in progress. */
        void show(byte[] sheet);

        void relayout();

        /** Opens the window the brush's colour is chosen in. */
        void chooseColor();

        void tell(Component message, boolean ok);
    }

    /** A stroke brushing past the protected shell says so once in a while, not at every texel. */
    private static final long REFUSAL_MILLIS = 1500;

    /** The game leaves out a texel fainter than a tenth. */
    private static final int SEEN_ALPHA = 26;

    private final SkinProject project;
    private final History history;
    private final Host host;
    private final RecentColors recent;
    private final Brush brush = new Brush();
    private final Stroke stroke;

    private boolean grid = true;
    private boolean onFigure = true;
    private boolean suspended;
    private int[] hovered;
    private long refusedAt;

    public Painting(SkinProject project, History history, Composite.Pixels atlas, RecentColors recent,
                    Host host) {
        this.project = project;
        this.history = history;
        this.host = host;
        this.recent = recent;
        this.stroke = new Stroke(project, history, atlas, host::composed);
    }

    public Brush brush() {
        return this.brush;
    }

    public RecentColors recent() {
        return this.recent;
    }

    public Stroke stroke() {
        return this.stroke;
    }

    public boolean slim() {
        return this.project.isSlim();
    }

    public boolean grid() {
        return this.grid;
    }

    public void setGrid(boolean grid) {
        this.grid = grid;
    }

    /** Whether a press on the character paints it rather than turning it. */
    public boolean onFigure() {
        return this.onFigure;
    }

    public void setOnFigure(boolean onFigure) {
        this.onFigure = onFigure;
    }

    /**
     * Whether nothing may be drawn for now. A window that stands beside the scene leaves it
     * in reach, and what it shows there may be a skin only pointed at: a press on it would
     * paint the project, out of sight.
     */
    public boolean suspended() {
        return this.suspended;
    }

    public void setSuspended(boolean suspended) {
        this.suspended = suspended;
    }

    /** The texel under the pointer, on the sheet or on the character; or null. */
    public int[] hovered() {
        return this.hovered;
    }

    public void hover(int[] texel) {
        this.hovered = texel;
    }

    public void chooseColor() {
        this.host.chooseColor();
    }

    /**
     * A new empty drawing above the selected layer, ready to be drawn on.
     *
     * @return false when the stack has no room for one
     */
    public boolean addLayer() {
        finish();
        if (this.project.isFull()) {
            this.host.tell(Component.translatable("toast.mcskincreator.full"), false);
            return false;
        }
        this.history.record();
        Stroke.addDrawing(this.project);
        this.host.relayout();
        this.host.tell(Component.translatable("toast.mcskincreator.new_drawing"), true);
        return true;
    }

    /** A press on a texel, on the character or on the sheet. */
    public void press(int x, int y, boolean figure) {
        finish();
        if (this.suspended) {
            return;
        }
        if (this.brush.tool() == PaintTool.PICKER) {
            pick(this.stroke.seen(x, y));
            return;
        }
        if (!this.brush.mayPaint(x, y, slim())) {
            refuse();
            return;
        }
        if (!Stroke.hasRoom(this.project)) {
            this.host.tell(Component.translatable("toast.mcskincreator.full"), false);
            return;
        }
        if (this.brush.tool().laysColor() && this.recent.note(this.brush.color())) {
            this.host.relayout();
        }
        boolean lighten = ScreenCompat.hasAltDown();
        if (figure) {
            this.stroke.beginOnFigure(this.brush, lighten, x, y);
        } else {
            this.stroke.begin(this.brush, lighten, x, y);
        }
    }

    public void moveTo(int x, int y) {
        if (!this.stroke.active()) {
            return;
        }
        if (!this.brush.mayPaint(x, y, slim())) {
            refuse();
        }
        this.stroke.moveTo(x, y);
    }

    /** Ends the stroke in progress, if there is one. */
    public void finish() {
        if (!this.stroke.end()) {
            return;
        }
        // The rows are laid out from the stack, and a layer may have come into it.
        this.host.relayout();
        if (this.stroke.takeMadeLayer()) {
            this.host.tell(Component.translatable("toast.mcskincreator.new_drawing"), true);
        }
    }

    /**
     * Shows what the stroke has changed since the last frame.
     *
     * @return whether a stroke is in progress, and so owns the picture on the model
     */
    public boolean frame() {
        byte[] sheet = this.stroke.unseen();
        if (sheet != null) {
            this.host.show(sheet);
        }
        return this.stroke.active();
    }

    private void pick(int argb) {
        if (argb >>> 24 == 0) {
            return;
        }
        this.brush.pick(argb);
        this.recent.note(this.brush.color());
        this.host.relayout();
        this.host.tell(Component.translatable("toast.mcskincreator.color_copied",
                Rgb.format(this.brush.color())), true);
    }

    private void refuse() {
        long now = System.currentTimeMillis();
        if (now - this.refusedAt < REFUSAL_MILLIS) {
            return;
        }
        this.refusedAt = now;
        this.host.tell(Component.translatable(this.brush.only() == SkinShell.INNER
                ? "toast.mcskincreator.inner_only" : "toast.mcskincreator.outer_only"), false);
    }

    /** The site's letters, one to a tool. */
    public boolean keyDown(int key) {
        PaintTool tool = switch (key) {
            case InputConstants.KEY_B -> PaintTool.PENCIL;
            case InputConstants.KEY_E -> PaintTool.ERASER;
            case InputConstants.KEY_G -> PaintTool.BUCKET;
            case InputConstants.KEY_I -> PaintTool.PICKER;
            case InputConstants.KEY_L -> PaintTool.LINE;
            case InputConstants.KEY_R -> PaintTool.RECTANGLE;
            case InputConstants.KEY_S -> PaintTool.SHADE;
            default -> null;
        };
        if (tool == null) {
            return false;
        }
        // A tool changed under a stroke would finish it as something else.
        if (!this.stroke.active()) {
            this.brush.take(tool);
        }
        return true;
    }

    /** The brackets: a smaller brush, a bigger one. */
    public boolean typed(int codepoint) {
        if (codepoint != '[' && codepoint != ']') {
            return false;
        }
        this.brush.setSize(this.brush.size() + (codepoint == ']' ? 1 : -1));
        return true;
    }

    /**
     * What a press on the character is aimed through, texel by texel.
     *
     * <p>Kept to one shell, the brush lands on it even where it is bare or covered:
     * otherwise "outer only" could never do more than touch up what is there already, and
     * "inner only" would stop at the clothes. The eyedropper reads what is seen.
     */
    public FigureAim.Seen aim() {
        SkinShell only = this.brush.tool() == PaintTool.PICKER ? null : this.brush.only();
        if (only != null) {
            return (shell, x, y) -> shell == only;
        }
        byte[] sheet = this.stroke.sheet();
        if (sheet == null) {
            // An empty stack leaves the default skin on the figure: its body is there to paint.
            return (shell, x, y) -> shell == SkinShell.INNER;
        }
        return (shell, x, y) -> LiveSheet.argb(sheet, x, y) >>> 24 >= SEEN_ALPHA;
    }

    public void close() {
        this.recent.save();
    }
}
