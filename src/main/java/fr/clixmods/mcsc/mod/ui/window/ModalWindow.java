/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Flow;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.ScrollPane;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import net.minecraft.network.chat.Component;

/**
 * One window at a time, over a dimmed screen.
 *
 * <p>Opening a window replaces whatever was showing, and a window can say what its
 * closing should bring back: shutting the provenance sheet opened from the templates
 * list returns to the list rather than to a bare screen.
 *
 * <p>The frame is the panel the game puts behind its own pop-ups, and the cross is
 * the game's close button. What is the mod's own is the arrangement — a dark header
 * band, the body, a ruled-off footer with the accepting action last and green — which
 * is the site's.
 *
 * <p>Closing by clicking the backdrop only counts when the gesture <em>started</em> on
 * the backdrop. Otherwise selecting text in a field and letting go outside the window
 * closes it and throws the typing away, which is the kind of loss nobody reports as a
 * bug because it looks like their own mistake.
 */
public abstract class ModalWindow {
    private final String titleKey;
    private final ModalWindow returnsTo;
    /** The frame's own controls: the close cross, the footer. They never scroll. */
    private final List<Element> chrome = new ArrayList<>();
    /** The body's controls, which move with the scroll and are clipped to it. */
    private final List<Element> body = new ArrayList<>();
    private final ScrollPane scroll = new ScrollPane();

    private PixelButton closeButton;
    private int x;
    private int y;
    private int width;
    private int height;
    private int bodyTop;
    private int bodyHeight;
    private int bodyWidth;
    private int screenHeight;
    private boolean pressStartedOnBackdrop;
    private int footerHeight;
    private boolean hasFooter;

    protected ModalWindow(String titleKey, ModalWindow returnsTo) {
        this.titleKey = titleKey;
        this.returnsTo = returnsTo;
    }

    /** The window to show once this one closes, or null to return to the screen. */
    public ModalWindow returnsTo() {
        return this.returnsTo;
    }

    protected int x() {
        return this.x;
    }

    protected int y() {
        return this.y;
    }

    protected int width() {
        return this.width;
    }

    protected int bodyTop() {
        return this.bodyTop;
    }

    protected int bodyHeight() {
        return this.bodyHeight;
    }

    /**
     * How wide the body is: the window less its margins, and less the rail when the
     * body scrolls. What a subclass wraps its prose to, so a row measured for
     * {@link #contentHeight} is the row {@link #drawBody} draws.
     */
    protected int bodyWidth() {
        return this.bodyWidth;
    }

    /** How tall the screen is, for a menu that must know when it would fall off it. */
    protected int screenHeight() {
        return this.screenHeight;
    }

    protected int scrollOffset() {
        return this.scroll.offset();
    }

    /** Adds one of the frame's own controls. */
    protected <T extends Element> T addChild(T child) {
        this.chrome.add(child);
        return child;
    }

    /**
     * Adds a control that belongs to the body.
     *
     * <p>Body controls are clipped to the body and, once scrolled out of it, are left
     * out of {@link #children()} entirely — not merely hidden. Invisible but still
     * clickable is how people press buttons they never saw.
     */
    protected <T extends Element> T addBodyChild(T child) {
        this.body.add(child);
        return child;
    }

    protected void clearChildren() {
        this.chrome.clear();
        this.body.clear();
    }

    /** Everything that can be clicked or focused, scrolled-away body controls aside. */
    public List<Element> children() {
        List<Element> reachable = new ArrayList<>(this.chrome);
        for (Element child : this.body) {
            if (inBody(child)) {
                reachable.add(child);
            }
        }
        return reachable;
    }

    private boolean inBody(Element child) {
        return child.y() + child.height() > this.bodyTop
                && child.y() < this.bodyTop + this.bodyHeight;
    }

    /** How tall the body wants to be; the window clamps it and scrolls the rest. */
    protected abstract int contentHeight(Canvas canvas);

    /** Lays the body out, with {@code top} already in screen coordinates. */
    protected abstract void layoutBody(Canvas canvas, int left, int top, int width);

    protected abstract void drawBody(Paint paint, int left, int top, int width);

    /**
     * How tall the band above the body is, the gap under it included; none by default.
     *
     * <p>For a control that decides what the body holds, which has to stay in reach
     * however far the body is scrolled.
     */
    protected int bandHeight(Canvas canvas, int width) {
        return 0;
    }

    /** Lays that band out, through {@link #addChild}. */
    protected void layoutBand(Canvas canvas, int left, int top, int width) {
    }

    /**
     * The footer buttons, right aligned, the primary one last. The primary one is
     * {@link PixelButton.Style#PRIMARY}: in a row of identical grey buttons the one that
     * does the thing is the one nobody can find.
     */
    protected List<PixelButton> footer(Canvas canvas, Runnable close) {
        return List.of();
    }

    /**
     * What should hold the keyboard the moment the window opens, or null for nothing.
     *
     * <p>A window that asks for one thing should be ready to be typed into and
     * answered with Enter, without a click first.
     */
    public Element initialFocus() {
        return null;
    }

    /** A window reopened starts at the top of its scroll, never where it was left. */
    public void reset() {
        this.scroll.reset();
    }

    /**
     * The window has gone from the screen, for one that holds something to let go of. It may
     * come back: another window can return to it.
     */
    public void dismissed() {
    }

    /**
     * Where the window has to stand, as {@code x, y, width, height}, or null to be centred
     * over the screen at the size of its contents.
     */
    protected int[] placement() {
        return null;
    }

    /** What the window puts between itself and the editor: the whole screen dimmed. */
    protected void drawBackdrop(Canvas canvas, int screenWidth, int screenHeight) {
        canvas.fill(0, 0, screenWidth, screenHeight, Palette.BACKDROP);
    }

    /** The frame's own thickness: the outline and the window's deeper bevel. */
    private static final int FRAME = Metrics.OUTLINE + Metrics.WINDOW_BEVEL;

    /** The header band: the frame, then the close cross with room above and below it. */
    private static int headerHeight() {
        return FRAME + Metrics.CROSS + Metrics.PAD_TIGHT * 2;
    }

    /** The footer, from its rule to the window's bottom edge; just the frame without one. */
    private static int footerHeight(int lines) {
        return lines > 0
                ? 1 + Metrics.PAD + Flow.height(lines, Metrics.BUTTON_HEIGHT) + Metrics.PAD_TIGHT + FRAME
                : FRAME;
    }

    public void layout(Canvas canvas, int screenWidth, int screenHeight, Runnable close) {
        clearChildren();
        this.screenHeight = screenHeight;

        int headerHeight = headerHeight();
        List<PixelButton> footer = footer(canvas, close);

        int[] placement = placement();
        this.width = placement != null ? placement[2]
                : Math.min(Metrics.WINDOW_MAX_WIDTH, screenWidth - Metrics.PAD * 4);
        this.bodyWidth = this.width - Metrics.WINDOW_PAD * 2;
        for (PixelButton button : footer) {
            button.fit(canvas);
        }
        // Buttons that do not fit side by side go on a second line rather than off the window.
        List<List<PixelButton>> footerLines = Flow.lines(footer, this.bodyWidth);
        this.footerHeight = footerHeight(footerLines.size());
        int bandWidth = this.bodyWidth;
        int bandHeight = bandHeight(canvas, bandWidth);
        int chrome = headerHeight + bandHeight + Metrics.PAD * 2 + this.footerHeight;
        int maximum = (int) (screenHeight * Metrics.WINDOW_MAX_HEIGHT_RATIO);
        int content = contentHeight(canvas);
        this.height = placement != null ? placement[3] : Math.min(maximum, chrome + content);
        this.x = placement != null ? placement[0] : (screenWidth - this.width) / 2;
        this.y = placement != null ? placement[1] : (screenHeight - this.height) / 2;

        int bandTop = this.y + headerHeight + Metrics.PAD;
        this.bodyTop = bandTop + bandHeight;
        this.bodyHeight = Math.max(0, this.height - chrome);
        if (content > this.bodyHeight) {
            // The rail takes its width out of the body rather than out of the text
            // under it; the content is measured again at the width it will really have.
            this.bodyWidth -= ScrollPane.BAR_WIDTH + Metrics.PAD_TIGHT;
            content = contentHeight(canvas);
        }
        this.scroll.setContent(content, this.bodyHeight);

        this.closeButton = new PixelButton(Component.empty(), PixelButton.Style.CROSS, close);
        this.closeButton.fit(canvas);
        this.closeButton.withTooltip(Component.translatable("gui.mcskincreator.close.tooltip"));
        this.closeButton.setBounds(
                this.x + this.width - Metrics.WINDOW_PAD - this.closeButton.width(),
                this.y + FRAME + (headerHeight - FRAME - this.closeButton.height()) / 2,
                this.closeButton.width(), this.closeButton.height());
        addChild(this.closeButton);

        layoutBand(canvas, this.x + Metrics.WINDOW_PAD, bandTop, bandWidth);
        layoutBody(canvas, this.x + Metrics.WINDOW_PAD, this.bodyTop - this.scroll.offset(),
                this.bodyWidth);

        int footerTop = this.y + this.height - this.footerHeight + 1 + Metrics.PAD;
        for (List<PixelButton> line : footerLines) {
            Flow.place(line, Flow.From.RIGHT, this.x + Metrics.WINDOW_PAD,
                    this.x + this.width - Metrics.WINDOW_PAD, footerTop, Metrics.BUTTON_HEIGHT);
            line.forEach(this::addChild);
            footerTop += Metrics.BUTTON_HEIGHT + Metrics.SEGMENT_GAP;
        }
        this.hasFooter = !footer.isEmpty();
    }

    public void draw(Paint paint, int screenWidth, int screenHeight) {
        Canvas canvas = paint.canvas();
        drawBackdrop(canvas, screenWidth, screenHeight);
        Surface.window(canvas, this.x, this.y, this.width, this.height);

        // The header is a dark band across the top, ruled off, the way the editor's own
        // top bar is: a title floating on the stone read as the first line of the body.
        int headerHeight = headerHeight();
        int innerWidth = this.width - FRAME * 2;
        Surface.flat(canvas, this.x + FRAME, this.y + FRAME, innerWidth, headerHeight - FRAME,
                Palette.PANEL_HEADER);
        Surface.rule(canvas, this.x + FRAME, this.y + headerHeight, innerWidth);
        String title = Component.translatable(this.titleKey).getString().toUpperCase(Locale.ROOT);
        canvas.textTracked(title, this.x + Metrics.WINDOW_PAD,
                this.y + FRAME + (headerHeight - FRAME - canvas.lineHeight()) / 2 + 1,
                Palette.INK, Metrics.TITLE_TRACKING);

        if (this.hasFooter) {
            Surface.rule(canvas, this.x + FRAME, this.y + this.height - this.footerHeight,
                    innerWidth);
        }

        canvas.pushScissor(this.x, this.bodyTop, this.width, this.bodyHeight);
        drawBody(paint, this.x + Metrics.WINDOW_PAD, this.bodyTop - this.scroll.offset(),
                this.bodyWidth);
        for (Element child : this.body) {
            if (inBody(child)) {
                child.draw(paint);
            }
        }
        canvas.popScissor();
        this.scroll.drawBar(canvas, this.x + this.width - Metrics.WINDOW_PAD,
                this.bodyTop, this.bodyHeight);

        for (Element child : this.chrome) {
            child.draw(paint);
        }
    }

    public boolean contains(double mouseX, double mouseY) {
        return mouseX >= this.x && mouseX < this.x + this.width
                && mouseY >= this.y && mouseY < this.y + this.height;
    }

    /** @return true when the press was on the backdrop and should close on release */
    public boolean pressOutside(double mouseX, double mouseY) {
        this.pressStartedOnBackdrop = !contains(mouseX, mouseY);
        return this.pressStartedOnBackdrop;
    }

    public boolean releaseClosesWindow(double mouseX, double mouseY) {
        boolean closes = this.pressStartedOnBackdrop && !contains(mouseX, mouseY);
        this.pressStartedOnBackdrop = false;
        return closes;
    }

    public boolean scroll(double amount) {
        return this.scroll.scroll(amount);
    }

    /** @return true when the press took hold of the rail down the window's edge */
    public boolean barMouseDown(double mouseX, double mouseY) {
        return this.scroll.barMouseDown(mouseX, mouseY,
                this.x + this.width - Metrics.WINDOW_PAD, this.bodyTop, this.bodyHeight);
    }

    /**
     * @return true when the drag moved the body, and the window therefore has to be
     *     laid out again — its children are placed at the offset they were laid out at
     */
    public boolean barMouseDrag(double mouseY) {
        int before = this.scroll.offset();
        this.scroll.barMouseDrag(mouseY, this.bodyTop, this.bodyHeight);
        return this.scroll.offset() != before;
    }

    public void barMouseUp() {
        this.scroll.barMouseUp();
    }

    /** True while the rail is held, so the window keeps the drag wherever it goes. */
    public boolean draggingBar() {
        return this.scroll.draggingBar();
    }
}
