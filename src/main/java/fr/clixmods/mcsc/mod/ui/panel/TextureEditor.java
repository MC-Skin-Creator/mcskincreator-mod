/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.panel;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.engine.Model;
import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.paint.Brush;
import fr.clixmods.mcsc.mod.paint.PaintTool;
import fr.clixmods.mcsc.mod.paint.PixelTools;
import fr.clixmods.mcsc.mod.paint.SheetView;
import fr.clixmods.mcsc.mod.paint.SkinShell;
import fr.clixmods.mcsc.mod.skin.PreviewSkin;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.Painting;
import fr.clixmods.mcsc.mod.ui.widget.Checkbox;
import fr.clixmods.mcsc.mod.ui.widget.ColorSwatch;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.Slider;
import fr.clixmods.mcsc.mod.ui.widget.ToggleButton;
import net.minecraft.network.chat.Component;

/**
 * The 64x64 sheet, drawn on: the tools above it, the sheet itself, and the zoom below.
 *
 * <p>Part of the scene rather than a panel of its own, because it shows what the scene
 * shows - the skin - unfolded. {@link ScenePanel} says where it goes and hands it the
 * gestures that land on it; its buttons are among the scene's controls.
 *
 * <p>The sheet keeps its frame whatever the zoom, and the row of recent colours is there
 * before it has any: nothing on this screen moves because of what is being drawn.
 */
public final class TextureEditor {
    /** How many texture pixels one square of the checker behind the sheet covers. */
    private static final int CHECKER_TEXELS = 8;
    /** The grid under four pixels to a texel is a veil over the drawing, not a grid. */
    private static final int GRID_FROM = 4;
    /** The outer shell's outline is dashed, this many texels on and as many off. */
    private static final int DASH = 2;

    /** As narrow as the brush size gets; a language with a longer word for it widens it. */
    private static final int SLIDER_WIDTH = Metrics.ui(90);
    private static final int RECENT_SIZE = Metrics.ui(20);
    private static final int ROW_STEP = Metrics.TAB_HEIGHT + Metrics.PAD_HAIR;

    /** What the pointer is doing between a press and its release. */
    private enum Gesture {
        NONE, DRAWING, PANNING
    }

    private record Outline(Model.Rect face, int color, boolean dashed) {
    }

    private static final List<Outline> WIDE = outlines(false);
    private static final List<Outline> SLIM = outlines(true);

    private final PreviewSkin preview;
    private final Painting painting;
    private final SheetView view = new SheetView(Metrics.PAD);
    private final List<Element> controls = new ArrayList<>();

    private int x;
    private int y;
    private int width;
    private int height;
    private int sheetTop;
    private int sheetHeight;
    private int recentY;
    private int recentTextX;
    private boolean recentShown;
    private int statusRoom;
    /** The middle of the room kept for the percentage, or -1 when its buttons did not fit. */
    private int percentX;

    private Gesture gesture = Gesture.NONE;
    private int gestureButton;
    /** Space held over the sheet, which makes any drag a pan. */
    private boolean hand;
    private boolean pointed;

    public TextureEditor(PreviewSkin preview, Painting painting) {
        this.preview = preview;
        this.painting = painting;
    }

    public Painting painting() {
        return this.painting;
    }

    public SheetView view() {
        return this.view;
    }

    public List<Element> controls() {
        return this.controls;
    }

    /** Where it starts, under the scene's own bar. */
    public int top() {
        return this.y;
    }

    // ------------------------------------------------------------------ layout

    /** @param besideFigure whether the character is on screen too, and so can be painted */
    public void layout(Canvas canvas, int x, int y, int width, int height, boolean besideFigure) {
        this.x = x;
        this.y = y;
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
        this.controls.clear();

        // The tools never take more than half of the room from the sheet: what does not fit
        // is left out, the last of the list first, and every tool still has its key.
        int cursorX = x + Metrics.PAD_TIGHT;
        int cursorY = y + Metrics.PAD_HAIR;
        int right = x + width - Metrics.PAD_TIGHT;
        int floor = y + height / 2;
        for (Element control : tools(canvas, besideFigure)) {
            if (cursorX > x + Metrics.PAD_TIGHT && cursorX + control.width() > right) {
                cursorX = x + Metrics.PAD_TIGHT;
                cursorY += ROW_STEP;
            }
            if (cursorX + control.width() > right || cursorY + Metrics.TAB_HEIGHT > floor) {
                continue;
            }
            control.setBounds(cursorX, cursorY + (Metrics.TAB_HEIGHT - control.height()) / 2,
                    control.width(), control.height());
            this.controls.add(control);
            cursorX += control.width()
                    + (control instanceof PixelButton ? Metrics.SEGMENT_GAP : Metrics.PAD);
        }
        cursorY += ROW_STEP;
        cursorY = layoutRecent(canvas, cursorY, right, floor);

        int statusTop = y + height - ROW_STEP - Metrics.PAD_HAIR;
        layoutZoom(canvas, statusTop + Metrics.PAD_HAIR, right);
        this.sheetTop = cursorY;
        this.sheetHeight = Math.max(0, statusTop - cursorY);
        this.view.frame(x, this.sheetTop, this.width, this.sheetHeight);
    }

    private List<Element> tools(Canvas canvas, boolean besideFigure) {
        Brush brush = this.painting.brush();
        List<Element> tools = new ArrayList<>();
        for (PaintTool tool : PaintTool.values()) {
            tools.add(ToggleButton.tool(tool, () -> brush.tool() == tool, () -> brush.take(tool)));
        }
        tools.add(new ColorSwatch(Component.translatable("gui.mcskincreator.brush_color"),
                brush::color, this.painting::chooseColor));

        Slider size = new Slider(Component.translatable("setting.mcskincreator.brush_size"),
                Brush.SIZE_MIN, Brush.SIZE_MAX, brush::size, brush::setSize,
                value -> Component.literal(Integer.toString(value)), () -> { }, () -> { });
        size.setBounds(0, 0, Math.max(SLIDER_WIDTH, size.fullWidth(canvas)), Metrics.SLIDER_BAR);
        tools.add(size);

        tools.add(new Checkbox(Component.translatable("gui.mcskincreator.mirror"),
                brush::mirror, brush::setMirror).fit(canvas));
        tools.add(new Checkbox(Component.translatable("gui.mcskincreator.grid"),
                this.painting::grid, this.painting::setGrid).fit(canvas));
        if (besideFigure) {
            tools.add(new Checkbox(Component.translatable("gui.mcskincreator.paint_figure"),
                    this.painting::onFigure, this.painting::setOnFigure).fit(canvas));
        }
        tools.add(only(canvas, SkinShell.OUTER, "outer"));
        tools.add(only(canvas, SkinShell.INNER, "inner"));

        PixelButton layer = new PixelButton(Component.translatable("gui.mcskincreator.new_drawing"),
                PixelButton.Style.NORMAL, this.painting::addLayer);
        layer.withTooltip(Component.translatable("gui.mcskincreator.new_drawing.tooltip"));
        tools.add(layer.fit(canvas));
        return tools;
    }

    /** One of the two shells the brush can be kept to; pressed again, it lets go. */
    private PixelButton only(Canvas canvas, SkinShell shell, String id) {
        Brush brush = this.painting.brush();
        ToggleButton button = new ToggleButton(Component.translatable("gui.mcskincreator." + id + "_only"),
                () -> brush.only() == shell, () -> brush.toggleOnly(shell));
        button.withTooltip(Component.translatable("gui.mcskincreator." + id + "_only.tooltip"));
        return button.fit(canvas);
    }

    /** The colours painted with, the latest first; the oldest are cut off, never wrapped. */
    private int layoutRecent(Canvas canvas, int top, int right, int floor) {
        this.recentShown = top + RECENT_SIZE <= floor;
        if (!this.recentShown) {
            return top;
        }
        this.recentY = top;
        int cursorX = this.x + Metrics.PAD_TIGHT
                + canvas.smallTextWidth(Component.translatable("gui.mcskincreator.recent_colors"))
                + Metrics.PAD_TIGHT;
        this.recentTextX = cursorX;
        for (int rgb : this.painting.recent().all()) {
            if (cursorX + RECENT_SIZE > right) {
                break;
            }
            ColorSwatch swatch = new ColorSwatch(Component.literal(Rgb.format(rgb)), () -> rgb,
                    () -> this.painting.brush().setColor(rgb));
            swatch.setBounds(cursorX, top, RECENT_SIZE, RECENT_SIZE);
            this.controls.add(swatch);
            cursorX += RECENT_SIZE + Metrics.SEGMENT_GAP;
        }
        return top + RECENT_SIZE + Metrics.PAD_HAIR;
    }

    private void layoutZoom(Canvas canvas, int top, int right) {
        PixelButton fit = new PixelButton(Component.translatable("gui.mcskincreator.zoom_fit"),
                PixelButton.Style.NORMAL, this.view::fit);
        fit.withTooltip(Component.translatable("gui.mcskincreator.zoom_fit.tooltip"));
        fit.fit(canvas);
        PixelButton closer = zoom("in", PixelButton.Glyph.PLUS, true);
        PixelButton farther = zoom("out", PixelButton.Glyph.MINUS, false);

        int cursorX = right;
        this.percentX = -1;
        for (PixelButton button : List.of(fit, closer, farther)) {
            cursorX -= button.width();
            if (cursorX < this.x + Metrics.PAD_TIGHT) {
                break;
            }
            button.setBounds(cursorX, top, button.width(), Metrics.TAB_HEIGHT);
            this.controls.add(button);
            // Between the minus and the plus, what they have come to.
            if (button == farther) {
                this.percentX = (farther.x() + farther.width() + closer.x()) / 2;
            }
            cursorX -= button == closer ? percentWidth(canvas) : Metrics.SEGMENT_GAP;
        }
        this.statusRoom = Math.max(0, cursorX - this.x - Metrics.PAD_TIGHT * 2);
    }

    private PixelButton zoom(String id, PixelButton.Glyph glyph, boolean closer) {
        PixelButton button = new PixelButton(Component.translatable("gui.mcskincreator.zoom_" + id),
                PixelButton.Style.NORMAL, () -> this.view.step(closer));
        button.withGlyph(glyph);
        button.withTooltip(Component.translatable("gui.mcskincreator.zoom_" + id));
        return button;
    }

    private static int percentWidth(Canvas canvas) {
        return canvas.textWidth("1600%") + Metrics.PAD_TIGHT * 2;
    }

    // ------------------------------------------------------------------ drawing

    public void draw(Paint paint) {
        Canvas canvas = paint.canvas();
        Surface.flat(canvas, this.x, this.y, this.width, this.height, Palette.DARK);
        if (this.recentShown) {
            int textY = this.recentY + (RECENT_SIZE - canvas.smallLineHeight()) / 2;
            canvas.textSmall(Component.translatable("gui.mcskincreator.recent_colors"),
                    this.x + Metrics.PAD_TIGHT, textY, Palette.INK_MUTED);
            if (this.painting.recent().all().isEmpty()) {
                small(canvas, Component.translatable("empty.mcskincreator.recent_colors"), this.recentTextX,
                        textY, this.x + this.width - Metrics.PAD_TIGHT - this.recentTextX, Palette.INK_FAINT);
            }
        }
        drawStatus(canvas);
        if (this.sheetHeight <= 0 || this.width <= 0) {
            return;
        }

        this.pointed = !paint.blocked() && over(paint.mouseX(), paint.mouseY());
        canvas.startAbove();
        canvas.pushScissor(this.x, this.sheetTop, this.width, this.sheetHeight);
        Surface.flat(canvas, this.x, this.sheetTop, this.width, this.sheetHeight, Palette.VOID);
        drawSheet(canvas);
        drawShape(canvas);
        drawBrush(canvas);
        canvas.popScissor();
        canvas.startAbove();
        canvas.fill(this.x, this.sheetTop, this.width, 1, Palette.OUTLINE);
        canvas.fill(this.x, this.sheetTop + this.sheetHeight - 1, this.width, 1, Palette.OUTLINE);
    }

    private void drawSheet(Canvas canvas) {
        int texel = this.view.texel();
        int left = this.view.originX();
        int top = this.view.originY();
        int size = PixelTools.Sheet.SIZE * texel;
        Surface.checker(canvas, left, top, size, size, CHECKER_TEXELS * texel);
        if (this.preview.hasTexture()) {
            canvas.blit(this.preview.texture(), left, top, size, size, 0, 0,
                    PixelTools.Sheet.SIZE, PixelTools.Sheet.SIZE,
                    PixelTools.Sheet.SIZE, PixelTools.Sheet.SIZE);
        }
        if (this.painting.grid() && texel >= GRID_FROM) {
            // Only what is in the frame: close up that is a fraction of the lines.
            for (int line = 1; line < PixelTools.Sheet.SIZE; line++) {
                int across = left + line * texel;
                if (across >= this.x && across < this.x + this.width) {
                    canvas.fill(across, top, 1, size, Palette.GRID);
                }
                int down = top + line * texel;
                if (down >= this.sheetTop && down < this.sheetTop + this.sheetHeight) {
                    canvas.fill(left, down, size, 1, Palette.GRID);
                }
            }
        }
        for (Outline outline : this.painting.slim() ? SLIM : WIDE) {
            outline(canvas, outline, left, top, texel);
        }
    }

    private void outline(Canvas canvas, Outline outline, int left, int top, int texel) {
        int faceX = left + outline.face().x() * texel;
        int faceY = top + outline.face().y() * texel;
        int faceWidth = outline.face().w() * texel;
        int faceHeight = outline.face().h() * texel;
        if (faceX >= this.x + this.width || faceX + faceWidth <= this.x
                || faceY >= this.sheetTop + this.sheetHeight || faceY + faceHeight <= this.sheetTop) {
            return;
        }
        int stepX = outline.dashed() ? DASH * texel * 2 : faceWidth;
        int dashX = outline.dashed() ? DASH * texel : faceWidth;
        for (int along = 0; along < faceWidth; along += stepX) {
            int length = Math.min(dashX, faceWidth - along);
            canvas.fill(faceX + along, faceY, length, 1, outline.color());
            canvas.fill(faceX + along, faceY + faceHeight - 1, length, 1, outline.color());
        }
        int stepY = outline.dashed() ? DASH * texel * 2 : faceHeight;
        int dashY = outline.dashed() ? DASH * texel : faceHeight;
        for (int along = 0; along < faceHeight; along += stepY) {
            int length = Math.min(dashY, faceHeight - along);
            canvas.fill(faceX, faceY + along, 1, length, outline.color());
            canvas.fill(faceX + faceWidth - 1, faceY + along, 1, length, outline.color());
        }
    }

    /** The line or the rectangle being dragged out, exactly where letting go would lay it. */
    private void drawShape(Canvas canvas) {
        int[][] shape = this.painting.stroke().shape();
        if (shape == null) {
            return;
        }
        BitSet laid = PixelTools.preview(this.painting.brush(), this.painting.slim(),
                shape[0][0], shape[0][1], shape[1][0], shape[1][1]);
        int texel = this.view.texel();
        int color = Palette.withAlpha(this.painting.brush().color(), 0xAA);
        for (int from = laid.nextSetBit(0); from >= 0; ) {
            int row = from / PixelTools.Sheet.SIZE;
            int to = Math.min(laid.nextClearBit(from), (row + 1) * PixelTools.Sheet.SIZE);
            canvas.fill(this.view.originX() + from % PixelTools.Sheet.SIZE * texel,
                    this.view.originY() + row * texel, (to - from) * texel, texel, color);
            from = laid.nextSetBit(to);
        }
    }

    /** What the next press would touch, and where the mirror would touch it again. */
    private void drawBrush(Canvas canvas) {
        int[] at = this.painting.hovered();
        if (at == null) {
            return;
        }
        Brush brush = this.painting.brush();
        boolean aiming = brush.tool() == PaintTool.PICKER || brush.tool() == PaintTool.BUCKET;
        int size = aiming ? 1 : brush.size();
        int before = PixelTools.before(size);
        boolean refused = brush.tool() != PaintTool.PICKER
                && !brush.mayPaint(at[0], at[1], this.painting.slim());
        ring(canvas, at[0] - before, at[1] - before, size, 1,
                refused ? Palette.BRUSH_REFUSED : Palette.INK);
        ring(canvas, at[0] - before, at[1] - before, size, 2, Palette.OUTLINE);
        if (brush.mirror()) {
            int[] reflection = Model.mirrorTexel(at[0], at[1], this.painting.slim());
            if (reflection != null) {
                ring(canvas, reflection[0], reflection[1], 1, 1, Palette.BRUSH_MIRROR);
            }
        }
    }

    /** A one-pixel frame around a square of texels, {@code out} pixels off it. */
    private void ring(Canvas canvas, int column, int row, int texels, int out, int color) {
        int texel = this.view.texel();
        int left = this.view.originX() + column * texel - out;
        int top = this.view.originY() + row * texel - out;
        int size = texels * texel + out * 2;
        canvas.fill(left, top, size, 1, color);
        canvas.fill(left, top + size - 1, size, 1, color);
        canvas.fill(left, top + 1, 1, size - 2, color);
        canvas.fill(left + size - 1, top + 1, 1, size - 2, color);
    }

    /** The texel under the pointer and the part it is of, or what the gestures are. */
    private void drawStatus(Canvas canvas) {
        int rowTop = this.y + this.height - ROW_STEP;
        int[] at = this.painting.hovered();
        small(canvas, at == null ? Component.translatable("gesture.mcskincreator.sheet") : describe(at),
                this.x + Metrics.PAD_TIGHT, rowTop + (Metrics.TAB_HEIGHT - canvas.smallLineHeight()) / 2,
                this.statusRoom, at == null ? Palette.INK_MUTED : Palette.INK_HOVERED);
        if (this.percentX >= 0) {
            canvas.textCentered(Component.literal(this.view.percent() + "%"), this.percentX,
                    rowTop + (Metrics.TAB_HEIGHT - canvas.lineHeight()) / 2, Palette.INK);
        }
    }

    private Component describe(int[] at) {
        String place = "(" + at[0] + ", " + at[1] + ")";
        Model.Texel texel = Model.texelInfo(at[0], at[1], this.painting.slim());
        if (texel == null) {
            return Component.translatable("sheet.mcskincreator.unused", place);
        }
        return Component.translatable("over".equals(texel.layer())
                        ? "sheet.mcskincreator.outer" : "sheet.mcskincreator.inner", place,
                Component.translatable("part.mcskincreator." + texel.part()),
                Component.translatable("face.mcskincreator." + texel.face()));
    }

    private static void small(Canvas canvas, Component text, int x, int y, int room, int color) {
        canvas.textSmall(Component.literal(Marquee.cutSmall(canvas, text.getString(), Math.max(0, room))),
                x, y, color);
    }

    // ------------------------------------------------------------------ input

    /** Whether the whole of the editor, its bars included, is under this point. */
    public boolean contains(double mouseX, double mouseY) {
        return mouseX >= this.x && mouseX < this.x + this.width
                && mouseY >= this.y && mouseY < this.y + this.height;
    }

    /** Whether the sheet's own frame is. */
    public boolean over(double mouseX, double mouseY) {
        return this.view.contains(mouseX, mouseY);
    }

    public void mouseDown(double mouseX, double mouseY, int button) {
        if (this.gesture != Gesture.NONE || !over(mouseX, mouseY)) {
            return;
        }
        boolean left = button == InputConstants.MOUSE_BUTTON_LEFT;
        if (!left || this.hand) {
            this.gesture = Gesture.PANNING;
            this.gestureButton = button;
            return;
        }
        int[] texel = this.view.texelAt(mouseX, mouseY);
        if (texel != null) {
            this.gesture = Gesture.DRAWING;
            this.gestureButton = button;
            this.painting.press(texel[0], texel[1], false);
        }
    }

    public void mouseDrag(double mouseX, double mouseY, double dragX, double dragY) {
        if (this.gesture == Gesture.PANNING) {
            this.view.pan(dragX, dragY);
        } else if (this.gesture == Gesture.DRAWING) {
            int[] texel = this.view.texelAt(mouseX, mouseY);
            if (texel != null) {
                this.painting.moveTo(texel[0], texel[1]);
            }
        }
    }

    public void mouseUp(double mouseX, double mouseY, int button) {
        if (this.gesture == Gesture.NONE || button != this.gestureButton) {
            return;
        }
        if (this.gesture == Gesture.DRAWING) {
            // The game hands out moves once a frame and a release at once, so the last of
            // the way is only known from where the button came up.
            mouseDrag(mouseX, mouseY, 0, 0);
            this.painting.finish();
        }
        this.gesture = Gesture.NONE;
    }

    /** Whether a press on the sheet is still being held. */
    public boolean dragging() {
        return this.gesture != Gesture.NONE;
    }

    public void scroll(double mouseX, double mouseY, double amount) {
        if (over(mouseX, mouseY)) {
            this.view.wheel(amount, mouseX, mouseY);
        }
    }

    /** @return true when the key was for the sheet, whatever holds the focus */
    public boolean spaceDown() {
        if (!this.pointed) {
            return false;
        }
        this.hand = true;
        return true;
    }

    public void spaceUp() {
        this.hand = false;
    }

    /** The signs that zoom: read as characters, since a keyboard puts them where it likes. */
    public boolean typed(int codepoint) {
        switch (codepoint) {
            case '+', '=' -> this.view.step(true);
            case '-' -> this.view.step(false);
            case '0' -> this.view.fit();
            default -> {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ the parts

    private static List<Outline> outlines(boolean slim) {
        List<Outline> outlines = new ArrayList<>();
        for (String part : Model.PART_IDS) {
            int color = switch (part) {
                case "head" -> Palette.PART_HEAD;
                case "body" -> Palette.PART_TORSO;
                case "armR", "armL" -> Palette.PART_ARMS;
                default -> Palette.PART_LEGS;
            };
            for (SkinShell shell : SkinShell.values()) {
                boolean outer = shell == SkinShell.OUTER;
                for (String face : Model.FACES) {
                    outlines.add(new Outline(Model.faceRect(part, face, shell.id(), slim),
                            Palette.withAlpha(color, outer ? 0x55 : 0x99), outer));
                }
            }
        }
        return List.copyOf(outlines);
    }
}
