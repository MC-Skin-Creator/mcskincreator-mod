/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.style;

/**
 * The site's measurements, converted once to the units the game draws in.
 *
 * <p>The site is laid out around an <strong>11 px</strong> font; the game's is 8 px
 * tall. Every spacing, every line height and every control height is therefore
 * {@code 8/11} of its reference value — {@link #ui(int)} does that conversion and
 * nothing else does it ad hoc. The reference values are not guesses: they are the
 * numbers in the site's own stylesheet, and each one is named in the comment beside
 * its constant.
 *
 * <p><strong>A column is the exception, and it is not converted that way.</strong> A
 * spacing is a length and scales with the font; a column is a share of the screen and
 * scales with the screen. {@link #libraryWidth} and {@link #layersWidth} are that second
 * kind: they are asked for with the width of the screen in hand, and kept between a
 * floor that still holds their contents and a ceiling past which they only waste it.
 *
 * <p>One thing is deliberately <em>not</em> converted: a whole multiple stays whole —
 * a thumbnail is drawn at x1 or x2, never at x1.4.
 *
 * <p>These numbers hold from 640 by 360, a 720p window at the scale
 * {@link fr.clixmods.mcsc.mod.ui.EditorScale} takes for it, up to whatever the player
 * picks. Below that the columns fold into drawers.
 */
public final class Metrics {
    private Metrics() {
    }

    /**
     * The three gaps this interface uses, and there is no fourth.
     *
     * <p>The site's are 8, 5–6 and 3. A gap is a gap: a screen with five of them is a
     * screen where nothing lines up with anything.
     */
    public static final int PAD = ui(8);
    public static final int PAD_TIGHT = ui(6);
    public static final int PAD_HAIR = ui(3);

    /**
     * The black frame around every material, and the bevel drawn just inside it.
     *
     * <p>{@code border: 2px solid var(--edge)} appears 36 times in the site's
     * stylesheet, and these were 2 here as well on the reasoning that the frame is the
     * graphic identity and would stop reading at one pixel. Seen in a client, it was
     * the opposite: two and two is four pixels of frame around a control sixteen
     * across, which leaves eight for the glyph and makes a button look like a hole
     * with something at the bottom of it.
     *
     * <p>The frame is a length like any other, so it converts like one. The site sets
     * it in a layout whose font is 11; at {@code 8/11} that is one and a half, and a
     * frame is either a pixel or two, never one and a half. One — and at the GUI scales
     * this editor takes, one interface pixel is at least two on the screen, which is the
     * thickness the site's frame has there too.
     */
    public static final int OUTLINE = 1;
    public static final int BEVEL = 1;
    /** A window is told from a panel by a deeper bevel and a black rim, not by a colour. */
    public static final int WINDOW_BEVEL = 2;
    public static final int WINDOW_RIM = 1;

    // Where a material's content starts, so a label sits clear of the frame around it.
    /** A panel's frame and bevel, and a pixel of air past them. */
    public static final int PANEL_INSET = OUTLINE + BEVEL + 2;
    /** A slot's frame and bevel. */
    public static final int SLOT_INSET = OUTLINE + BEVEL;
    /** A button's frame and bevel. */
    public static final int BUTTON_INSET = OUTLINE + BEVEL;
    /** A field's border, and a pixel that keeps the caret clear of it. */
    public static final int FIELD_INSET = OUTLINE + 1;

    /**
     * One control height, and there is no second.
     *
     * <p>The site draws every button, every segment of a group and every dropdown at
     * {@code padding: 5px 10px} over an 11 px line, which is 27 px tall. Converted, 20.
     * Three heights on adjacent rows was the whole of why nothing used to line up.
     */
    public static final int BUTTON_HEIGHT = ui(27);
    public static final int TAB_HEIGHT = BUTTON_HEIGHT;
    public static final int BUTTON_HEIGHT_COMPACT = BUTTON_HEIGHT;
    /** {@code .btn { padding: 5px 10px }} — the horizontal half of it. */
    public static final int BUTTON_PAD_X = ui(10);
    /** {@code .seg { gap: 3px }} between the segments of one group. */
    public static final int SEGMENT_GAP = ui(3);

    /**
     * A button in a panel's header: the fold chevron, and the plus that adds a layer.
     *
     * <p>{@code .head-actions .btn.add-layer { padding: 2px 7px }} — the site's header
     * buttons are shorter than its ordinary ones, and they are buttons. Drawing them as
     * bare glyphs, as this did, left two of the interface's most used controls with no
     * edge to aim at.
     */
    public static final int HEADER_BUTTON = ui(22);

    /** {@code input[type=checkbox] { width: 16px }}. */
    public static final int CHECKBOX = ui(16);
    /** {@code .layer .eye { width: 26px }} — the toggle on a layer row is bigger. */
    public static final int LAYER_TOGGLE = ui(26);
    /** {@code input[type=range]::-webkit-slider-thumb { width: 10px }}. */
    public static final int SLIDER_HANDLE = ui(10);
    /**
     * A slider: one bar that carries its own name and value, the way the game's do. Tall
     * enough for a line of the font inside its frame, and for a hand to land on.
     */
    public static final int SLIDER_BAR = ui(21);
    /** {@code .layer .ops button { width: 26px }} and the window's close cross. */
    public static final int CROSS = ui(22);
    /** A scroll rail, narrow enough to be a gutter rather than a column. */
    public static final int RAIL_WIDTH = ui(9);
    /** The triangle that says a control opens onto a list, and the room kept for it. */
    public static final int CARET_WIDTH = 7;
    public static final int CARET_HEIGHT = 4;
    /** {@code select { padding-right: 22px }} — the room a dropdown keeps for its caret. */
    public static final int CARET_ROOM = ui(22);

    /** {@code .cat-body { gap: 5px; padding: 7px }}. */
    public static final int GRID_GAP = ui(5);
    /** Fewer than two tiles side by side is a list, more than six is a wall. */
    public static final int MIN_GRID_COLUMNS = 2;
    public static final int MAX_GRID_COLUMNS = 6;
    /**
     * {@code .thumb canvas { height: 58px }} — and it is a <em>fixed</em> height.
     *
     * <p>The site letterboxes every thumbnail into the same box, whatever the crop, so
     * the grid is a grid. Sizing each tile to its own crop instead gave a column of
     * ragged rows, and full-body elements tiles twice as tall as head ones.
     */
    public static final int THUMB_RENDER = ui(58);
    /** {@code .thumb .lbl { margin-top: 3px }} and {@code padding: 3px 2px 2px}. */
    public static final int THUMB_PAD = ui(3);
    /** {@code .thumb.used:after { width: 7px }} — the mark on an element already in play. */
    public static final int THUMB_MARK = ui(7);
    /** {@code .thumb .info { width: 15px }} — the "i" that says where an element came from. */
    public static final int INFO_MARK = ui(15);
    /** Transparency checker squares: {@code background-size: 8px 8px}. */
    public static final int CHECKER = ui(8);
    /**
     * The narrowest a tile may be while its label still says anything: seven or eight
     * letters, which with the picture above them is enough to tell two elements apart.
     * The grid takes as many tiles of at least this width as its column holds.
     */
    public static final int MIN_TILE_WIDTH = ui(80);

    // Panels. A column is a share of the screen, so it is worked out from the width the
    // screen turned out to have rather than fixed once for every window. That is its
    // original width: the player can drag it to another.
    private static final double LIBRARY_SHARE = 0.34;
    /** The list of categories beside two thumbnails. */
    public static final int MIN_LIBRARY_WIDTH = 214;
    private static final int MAX_LIBRARY_WIDTH = 420;
    private static final double LAYERS_SHARE = 0.2;
    /** A layer row's controls beside a name of a dozen letters. */
    public static final int MIN_LAYERS_WIDTH = 162;
    private static final int MAX_LAYERS_WIDTH = 230;

    /** How wide the library is, on a screen this wide. */
    public static int libraryWidth(int screenWidth) {
        return share(screenWidth, LIBRARY_SHARE, MIN_LIBRARY_WIDTH, MAX_LIBRARY_WIDTH);
    }

    /** How wide the layers column is, on a screen this wide. */
    public static int layersWidth(int screenWidth) {
        return share(screenWidth, LAYERS_SHARE, MIN_LAYERS_WIDTH, MAX_LAYERS_WIDTH);
    }

    private static int share(int screenWidth, double share, int least, int most) {
        return Math.max(least, Math.min(most, (int) Math.round(screenWidth * share)));
    }

    /** The list of categories takes this much of the library, and the grid the rest. */
    public static final double CATEGORY_LIST_SHARE = 0.36;
    /** Under this the library cannot hold the list beside the grid, and drops it for a menu. */
    public static final int MIN_WIDTH_WITH_LIST = 180;

    // How far a column can be dragged. The scene's own floor is MIN_SCENE_WIDTH, below.
    /** Two thumbnails across, the categories folded into a menu: the narrowest grid there is. */
    public static final int LIBRARY_MIN_WIDTH = MIN_GRID_COLUMNS * MIN_TILE_WIDTH
            + (MIN_GRID_COLUMNS - 1) * GRID_GAP + PANEL_INSET * 2 + RAIL_WIDTH;
    /** The list beside six thumbnails, past which a wider column only spreads them. */
    public static final int LIBRARY_MAX_WIDTH = 600;
    public static final int LAYERS_MIN_WIDTH = MIN_LAYERS_WIDTH;
    public static final int LAYERS_MAX_WIDTH = 320;
    /** {@code .resizer::after { width: 2px }} — the line on an edge under the pointer, a frame's width. */
    public static final int EDGE_LINE = OUTLINE;
    /** The handle on that edge, at rest: what says the column can be dragged at all. */
    public static final int EDGE_HANDLE_WIDTH = PANEL_INSET + 2;
    public static final int EDGE_HANDLE_HEIGHT = ui(33);
    /** The same under the pointer: as wide as the strip that answers, and no wider. */
    public static final int EDGE_HANDLE_WIDTH_HOT = PANEL_INSET * 2;
    public static final int EDGE_HANDLE_HEIGHT_HOT = ui(55);
    /** {@code .workspace.lib-collapsed { grid-template-columns: 40px … }}. */
    public static final int COLLAPSED_WIDTH = ui(40);
    /** {@code .topbar { min-height: 46px }}. */
    public static final int TOP_BAR_HEIGHT = ui(46);

    /** The scene below this width is not worth showing, so the columns become drawers. */
    public static final int MIN_SCENE_WIDTH = ui(320);

    /** A setting of the scene is not cut under this to fit two on a line. */
    public static final int MIN_SCENE_CONTROL = ui(130);

    /** A scene shorter than this has no corner to spare for the reminder of the gestures. */
    public static final int MIN_HEIGHT_WITH_REMINDER = 160;

    /** A tile is never drawn narrower than this, however little room there is. */
    public static final int SMALLEST_TILE = ui(38);

    /**
     * The model is given most of the scene but not all of it: the strips and the
     * reminder in the corners need somewhere to sit that is not on top of the player.
     */
    public static final double SCENE_MODEL_SHARE = 0.78;

    /** A layer row: two lines of text and their air. Every pixel here is paid once per layer. */
    public static final int LAYER_ROW = ui(38);
    /** {@code .layer .mini-prev { width: 26px }}. */
    public static final int LAYER_PREVIEW = ui(26);

    /** A window is 600 site px wide at most and 88 % of the screen tall. */
    public static final int WINDOW_MAX_WIDTH = ui(600);
    /** A window that stands beside the scene: three full-length portraits across. */
    public static final int SIDE_WINDOW_WIDTH = ui(400);
    public static final double WINDOW_MAX_HEIGHT_RATIO = 0.88;
    /**
     * A window's margin, from its outer edge to its content. The panel inset alone put
     * text a pixel or two off the bevel, which is where a column can afford to put it
     * and a dialogue cannot: a window is read, not scanned.
     */
    public static final int WINDOW_PAD = PANEL_INSET + PAD;

    /** A notification stays up for 2.4 s. */
    public static final long TOAST_MILLIS = 2400L;
    /** Coloured band on the left flank of a notification, a warning or a chosen row. */
    public static final int BAND = ui(6);

    /** The same band on a line of a list, which is half as tall as a row. */
    public static final int LIST_BAND = ui(4);

    /** A label too long to fit scrolls at 45 site px per second... */
    public static final double MARQUEE_SPEED = ui(45);
    /** ...and rests 450 ms at each end. */
    public static final long MARQUEE_PAUSE = 450L;

    /** {@code .panel-head h2 { letter-spacing: 1.5px }}, rounded to a whole pixel. */
    public static final int TITLE_TRACKING = 1;

    /** The history keeps 60 states. */
    public static final int HISTORY_DEPTH = 60;

    /** An element name is never shown beyond 24 characters, in any language. */
    public static final int MAX_NAME_CHARS = 24;

    /**
     * Converts a site measurement to a game one: {@code 8/11}, rounded, never below 2.
     *
     * <p>The floor of 2 is not cosmetic. A 1 px gap between two dark surfaces is
     * invisible, so anything that rounded down to 1 would silently merge the two
     * elements it was meant to separate.
     */
    public static int ui(int sitePixels) {
        return Math.max(2, Math.round(sitePixels * 8.0f / 11.0f));
    }
}
