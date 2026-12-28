/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.paint;

import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.LayerLabel;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.LiveSheet;

/**
 * One stroke at a time, from the press to the release, onto the selected drawing layer.
 *
 * <p>The project is not touched until something is really painted, and then twice: when
 * the stroke opens - one history entry, and a drawing layer above the selected one if that
 * is not a drawing already - and when it ends, with the finished pixels. In between the
 * stroke is painted on a {@link LiveSheet}, which is what is shown. So a stroke is one
 * undo whatever its length, and a press that paints nothing leaves no empty step behind.
 */
public final class Stroke implements PixelTools.Sheet {
    private final SkinProject project;
    private final History history;
    private final Composite.Pixels atlas;
    /** The composed stack, 64x64 RGBA, or null when there is nothing in it. */
    private final Supplier<byte[]> composed;

    private PixelTools tools;
    private PaintTool tool;
    private boolean onFigure;
    private int[] from;
    private int[] last;

    private PaintLayer layer;
    private LiveSheet live;
    private boolean fresh;
    private boolean madeLayer;

    public Stroke(SkinProject project, History history, Composite.Pixels atlas, Supplier<byte[]> composed) {
        this.project = project;
        this.history = history;
        this.atlas = atlas;
        this.composed = composed;
    }

    public boolean active() {
        return this.tools != null;
    }

    /** Starts a stroke on the sheet, where shapes are dragged out. */
    public void begin(Brush brush, boolean lighten, int x, int y) {
        start(brush, lighten, x, y, false);
        this.tools.press(x, y);
    }

    /**
     * Starts a stroke on the character. The next texel can be on another face of the
     * sheet, so nothing is joined up: a shape has no meaning there, and draws like the
     * pencil, as on the site.
     */
    public void beginOnFigure(Brush brush, boolean lighten, int x, int y) {
        start(brush, lighten, x, y, true);
        if (this.tool.isShape()) {
            this.tools.stamp(x, y);
        } else {
            this.tools.press(x, y);
        }
    }

    private void start(Brush brush, boolean lighten, int x, int y, boolean onFigure) {
        this.tools = new PixelTools(this, brush, this.project.isSlim(), lighten);
        this.tool = brush.tool();
        this.onFigure = onFigure;
        this.from = new int[] {x, y};
        this.last = this.from;
    }

    /** Whether the stroke in progress was started on the character. */
    public boolean onFigure() {
        return active() && this.onFigure;
    }

    /** Draws on to this texel, or stretches the shape to it. */
    public void moveTo(int x, int y) {
        if (!active() || this.last[0] == x && this.last[1] == y) {
            return;
        }
        if (!this.onFigure) {
            this.tools.drag(this.last[0], this.last[1], x, y);
        } else if (this.tool != PaintTool.BUCKET) {
            this.tools.stamp(x, y);
        }
        this.last = new int[] {x, y};
    }

    /** The two ends of the shape being dragged out, or null when there is none. */
    public int[][] shape() {
        return active() && !this.onFigure && this.tool.isShape() && this.last != this.from
                ? new int[][] {this.from, this.last} : null;
    }

    /**
     * Finishes the stroke and hands its pixels to the layer.
     *
     * @return whether anything was painted
     */
    public boolean end() {
        if (!active()) {
            return false;
        }
        int[][] shape = shape();
        if (shape != null) {
            this.tools.shape(shape[0][0], shape[0][1], shape[1][0], shape[1][1]);
        }
        boolean painted = this.live != null;
        // The stack can have been replaced under the stroke - the account's skin arriving -
        // and then the layer it was on is nobody's any more.
        if (painted && this.project.layers().contains(this.layer)) {
            this.layer.setPixels(this.live.pixels());
            this.project.touch();
        }
        this.tools = null;
        this.live = null;
        this.layer = null;
        this.fresh = false;
        return painted;
    }

    /** The sheet to show, when the stroke has changed it since the last time; or null. */
    public byte[] unseen() {
        if (!this.fresh) {
            return null;
        }
        this.fresh = false;
        return this.live.composed();
    }

    /** The composed sheet as it is now, the stroke in progress included; null when empty. */
    public byte[] sheet() {
        return this.live != null ? this.live.composed() : this.composed.get();
    }

    /** Whether a drawing layer had to be made since this was last asked. */
    public boolean takeMadeLayer() {
        boolean made = this.madeLayer;
        this.madeLayer = false;
        return made;
    }

    @Override
    public int seen(int x, int y) {
        if (this.live != null) {
            return this.live.seen(x, y);
        }
        byte[] sheet = this.composed.get();
        return sheet == null ? 0 : LiveSheet.argb(sheet, x, y);
    }

    @Override
    public void paint(int x, int y, int argb) {
        if (this.live == null) {
            open();
        }
        this.live.paint(x, y, argb);
        this.fresh = true;
    }

    private void open() {
        this.history.record();
        if (this.project.selected() instanceof PaintLayer drawing) {
            this.layer = drawing;
        } else {
            this.layer = addDrawing(this.project);
            this.madeLayer = true;
        }
        this.live = new LiveSheet(this.project, this.layer, this.atlas);
    }

    /** Whether a stroke has a layer to go on, or room to make one. */
    public static boolean hasRoom(SkinProject project) {
        return project.selected() instanceof PaintLayer || !project.isFull();
    }

    /**
     * An empty drawing layer, just above the selected one and selected in its turn, named
     * after how many there are. The caller has recorded the history and checked the room.
     */
    public static PaintLayer addDrawing(SkinProject project) {
        int drawings = (int) project.layers().stream().filter(PaintLayer.class::isInstance).count();
        PaintLayer drawing = PaintLayer.empty(LayerLabel.translated(LayerLabel.DRAWING, drawings + 1));
        project.addAboveSelected(drawing);
        return drawing;
    }
}
