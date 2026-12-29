/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.panel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.UnaryOperator;

import fr.clixmods.mcsc.mod.scene.ScenePose;
import fr.clixmods.mcsc.mod.studio.StudioActor;
import fr.clixmods.mcsc.mod.studio.StudioScene;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.Prose;
import fr.clixmods.mcsc.mod.ui.ScrollPane;
import fr.clixmods.mcsc.mod.ui.widget.Checkbox;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.ListEntry;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.Slider;
import net.minecraft.network.chat.Component;

/**
 * The studio's one column: who is in the scene, and everything about the one selected.
 *
 * <p>One column and not two, because what matters is what it does not cover. It folds to a
 * strip like any other for the moment of framing the picture.
 */
public final class StudioPanel extends Panel {
    /** The last instant a pose can be stopped at, in tenths of a second: past it they repeat. */
    private static final int LAST_MOMENT = 30;
    private static final int LINE = Metrics.ui(24);

    /** What the panel asks of the studio. */
    public interface Host {
        StudioScene scene();

        /** The characters of this dimension, the only ones there is anything to do with. */
        List<StudioActor> here();

        void add();

        void dress();

        void duplicate();

        void remove();

        boolean armed(boolean hands);

        /** Gives the character what the player holds, or wears, or takes it back. */
        void arm(boolean hands, boolean equipped);

        void relayout();
    }

    private final Host host;
    private final ScrollPane pane = new ScrollPane();
    /** What scrolls, in the order it is laid out. */
    private final List<Element> body = new ArrayList<>();
    private PanelTitle title;
    private boolean revealing;
    private int bodyTop;
    private int bodyHeight;

    public StudioPanel(Host host) {
        super("panel.mcskincreator.studio", true);
        this.host = host;
    }

    // ------------------------------------------------------------------ layout

    /** How wide the column is on such a screen: never so much that it hides half the picture. */
    public int widthIn(int screenWidth) {
        return folded() ? Metrics.COLLAPSED_WIDTH : Math.min(Metrics.layersWidth(screenWidth), screenWidth / 2);
    }

    @Override
    public void layout(Canvas canvas) {
        clearChildren();
        this.body.clear();
        PixelButton fold = new PixelButton(foldLabel(), PixelButton.Style.GHOST, this::fold)
                .withGlyph(foldGlyph()).withTooltip(Component.translatable(foldTooltipKey()));
        fold.setBounds(folded() ? this.x + (this.width - Metrics.HEADER_BUTTON) / 2
                : contentRight() - Metrics.HEADER_BUTTON, headerButtonY(), Metrics.HEADER_BUTTON, Metrics.HEADER_BUTTON);
        if (folded()) {
            addChild(fold);
            addChild(rail(this::fold));
            return;
        }

        this.bodyTop = this.y + headerHeight(canvas) + Metrics.PAD_TIGHT;
        this.bodyHeight = Math.max(0, this.y + this.height - Metrics.PANEL_INSET - this.bodyTop);
        int content = arrange(canvas, contentWidth());
        if (content > this.bodyHeight) {
            content = arrange(canvas, contentWidth() - ScrollPane.BAR_WIDTH - Metrics.PAD_HAIR);
        }
        this.pane.setContent(content, this.bodyHeight);
        if (this.revealing && this.title != null) {
            this.pane.reveal(this.title.y() - this.bodyTop, this.bodyHeight);
        }
        this.revealing = false;
        for (Element element : this.body) {
            element.setBounds(element.x(), element.y() - this.pane.offset(), element.width(), element.height());
            element.clipTo(this.x, this.bodyTop, this.width, this.bodyHeight);
            if (element.y() + element.height() > this.bodyTop && element.y() < this.bodyTop + this.bodyHeight) {
                addChild(element);
            }
        }
        addChild(fold);
    }

    private void fold() {
        toggleFolded();
        this.host.relayout();
    }

    /** Puts everything one under the other from the top of the body, and says how tall it is. */
    private int arrange(Canvas canvas, int width) {
        this.body.clear();
        this.title = null;
        int left = contentLeft();
        int cursorY = this.bodyTop;

        cursorY = line(new PixelButton(Component.translatable("studio.mcskincreator.add"),
                PixelButton.Style.PRIMARY, this.host::add)
                .withTooltip(Component.translatable("studio.mcskincreator.add.tooltip"))
                .setEnabled(!this.host.scene().isFull()), left, cursorY, width, Metrics.BUTTON_HEIGHT);

        StudioActor selected = this.host.scene().selected();
        List<StudioActor> here = this.host.here();
        if (here.isEmpty()) {
            return line(new Note(canvas, Component.translatable("studio.mcskincreator.empty"), width),
                    left, cursorY, width, Note.height(canvas, Component.translatable("studio.mcskincreator.empty"),
                            width)) - this.bodyTop;
        }
        for (StudioActor actor : here) {
            cursorY = line(new ListEntry(Component.literal(actor.name()), () -> {
                this.host.scene().select(actor.id());
                this.host.relayout();
            }).setActive(actor.equals(selected)), left, cursorY, width, LINE) - Metrics.PAD_TIGHT;
        }
        cursorY += Metrics.PAD;
        if (selected == null || !here.contains(selected)) {
            return cursorY - this.bodyTop;
        }

        this.title = new PanelTitle(Component.literal(selected.name()));
        cursorY = line(this.title, left, cursorY, width, canvas.lineHeight() + Metrics.PAD_TIGHT);
        cursorY = line(new PixelButton(Component.translatable("studio.mcskincreator.dress"),
                PixelButton.Style.NORMAL, this.host::dress), left, cursorY, width, Metrics.BUTTON_HEIGHT);
        int half = (width - Metrics.SEGMENT_GAP) / 2;
        line(new PixelButton(Component.translatable("studio.mcskincreator.duplicate"),
                PixelButton.Style.NORMAL, this.host::duplicate)
                .withTooltip(Component.translatable("studio.mcskincreator.duplicate.tooltip"))
                .setEnabled(!this.host.scene().isFull()), left, cursorY, half, Metrics.BUTTON_HEIGHT);
        cursorY = line(new PixelButton(Component.translatable("studio.mcskincreator.remove"),
                PixelButton.Style.DANGER, this.host::remove)
                .withTooltip(Component.translatable("studio.mcskincreator.remove.tooltip")),
                left + width - half, cursorY, half, Metrics.BUTTON_HEIGHT) + Metrics.PAD_TIGHT;

        Dropdown<ScenePose> pose = new Dropdown<>(Arrays.asList(ScenePose.values()),
                option -> Component.translatable(option.labelKey()), () -> current().stance().pose(),
                option -> {
                    stance(stance -> stance.posed(option));
                    this.host.relayout();
                }, option -> true);
        pose.withLabel(Component.translatable("studio.mcskincreator.pose"));
        pose.inScreen(this.y + this.height);
        cursorY = line(pose, left, cursorY, width, Metrics.TAB_HEIGHT);
        cursorY = check("animated", () -> current().stance().animated(), animated -> {
            stance(stance -> stance.animated(animated));
            this.host.relayout();
        }, left, cursorY, width);
        if (!selected.stance().animated()) {
            cursorY = slider("moment", 0, LAST_MOMENT, Math.round(selected.stance().moment() * 10),
                    value -> Component.translatable("studio.mcskincreator.seconds", value / 10 + "." + value % 10),
                    value -> stance(stance -> stance.at(value / 10.0F)), left, cursorY, width);
        }
        cursorY += Metrics.PAD_TIGHT;

        cursorY = slider("turn", -180, 180, Math.round(selected.spot().yaw()), StudioPanel::degrees,
                value -> change(actor -> actor.with(actor.spot().turned(value))), left, cursorY, width);
        cursorY = slider("head_turn", -90, 90, Math.round(selected.stance().headYaw()), StudioPanel::degrees,
                value -> stance(stance -> stance.looking(value, stance.headPitch())), left, cursorY, width);
        cursorY = slider("head_tilt", -90, 90, Math.round(selected.stance().headPitch()), StudioPanel::degrees,
                value -> stance(stance -> stance.looking(stance.headYaw(), value)), left, cursorY, width);
        cursorY = slider("height", -20, 40, Math.round(selected.stance().lift() * 10),
                value -> Component.literal((value < 0 ? "-" : "") + Math.abs(value) / 10 + "." + Math.abs(value) % 10),
                value -> stance(stance -> stance.lifted(value / 10.0F)), left, cursorY, width) + Metrics.PAD_TIGHT;

        cursorY = check("slim", () -> current().look().slim(),
                slim -> change(actor -> actor.with(actor.look().slim(slim))), left, cursorY, width);
        cursorY = check("hands", () -> this.host.armed(true), on -> this.host.arm(true, on), left, cursorY, width);
        cursorY = check("armor", () -> this.host.armed(false), on -> this.host.arm(false, on), left, cursorY, width);
        return cursorY - this.bodyTop;
    }

    private int line(Element element, int left, int top, int width, int height) {
        element.setBounds(left, top, width, height);
        this.body.add(element);
        return top + height + Metrics.PAD_TIGHT;
    }

    private int check(String key, BooleanSupplier read, Consumer<Boolean> write,
                      int left, int top, int width) {
        return line(new Described(Component.translatable("studio.mcskincreator." + key), read, write,
                Component.translatable("studio.mcskincreator." + key + ".tooltip")),
                left, top, width, Metrics.CHECKBOX);
    }

    /** Every one of them rests at zero, where a right click puts it back. */
    private int slider(String key, int least, int most, int value,
                       IntFunction<Component> format, IntConsumer write,
                       int left, int top, int width) {
        // Read back from what it was last given: the scene holds the value in other units.
        int[] shown = {value};
        Slider slider = new Slider(Component.translatable("studio.mcskincreator." + key), least, most,
                () -> shown[0], chosen -> {
                    shown[0] = chosen;
                    write.accept(chosen);
                }, format, this.host.scene()::beginGesture, this.host.scene()::endGesture);
        slider.restingAt(0);
        return line(slider, left, top, width, Metrics.SLIDER_BAR);
    }

    private static Component degrees(int value) {
        return Component.literal(value + "°");
    }

    // ------------------------------------------------------------------ what the controls change

    private StudioActor current() {
        return this.host.scene().selected();
    }

    private void change(UnaryOperator<StudioActor> change) {
        StudioActor actor = current();
        if (actor != null) {
            this.host.scene().change(actor.id(), change);
        }
    }

    private void stance(UnaryOperator<StudioActor.Stance> change) {
        change(actor -> actor.with(change.apply(actor.stance())));
    }

    // ------------------------------------------------------------------ drawing and scrolling

    @Override
    public void draw(Paint paint) {
        drawFrame(paint);
        Canvas canvas = paint.canvas();
        if (!folded()) {
            canvas.pushScissor(this.x, this.bodyTop, this.width, this.bodyHeight);
            for (Element element : this.body) {
                element.draw(paint);
            }
            canvas.popScissor();
            this.pane.drawBar(canvas, contentRight(), this.bodyTop, this.bodyHeight);
        }
        for (Element child : children()) {
            if (!this.body.contains(child)) {
                child.draw(paint);
            }
        }
    }

    @Override
    public boolean scroll(double mouseX, double mouseY, double amount) {
        if (inBody(mouseX, mouseY, this.bodyTop, this.bodyHeight) && this.pane.scroll(amount)) {
            this.host.relayout();
        }
        return true;
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        if (!folded() && this.pane.barMouseDown(mouseX, mouseY, contentRight(), this.bodyTop, this.bodyHeight)) {
            this.host.relayout();
            return true;
        }
        return false;
    }

    @Override
    public void mouseDrag(double mouseX, double mouseY, double dragX, double dragY, int button) {
        if (this.pane.draggingBar()) {
            this.pane.barMouseDrag(mouseY, this.bodyTop, this.bodyHeight);
            this.host.relayout();
        }
    }

    @Override
    public void mouseUp(double mouseX, double mouseY, int button) {
        this.pane.barMouseUp();
    }

    /** Brings the settings of the character just selected into view, at the next layout. */
    public void reveal() {
        this.revealing = true;
    }

    /** A tick box that says what it takes, which its label has no room for. */
    private static final class Described extends Checkbox {
        private final Component text;

        private Described(Component label, BooleanSupplier read, Consumer<Boolean> write,
                          Component text) {
            super(label, read, write);
            this.text = text;
        }

        @Override
        public List<Component> tooltip() {
            return List.of(this.text);
        }
    }

    /** The name of the character everything below is about, ruled off from the list. */
    private static final class PanelTitle extends Element {
        private final Component name;

        private PanelTitle(Component name) {
            this.name = name;
            setFocusable(false);
        }

        @Override
        public void draw(Paint paint) {
            Surface.rule(paint.canvas(), this.x, this.y, this.width);
            paint.canvas().text(Component.literal(Marquee.cut(paint.canvas(), this.name.getString(), this.width)),
                    this.x, this.y + Metrics.PAD_TIGHT, Palette.INK);
        }
    }

    /** A paragraph among the controls. */
    private static final class Note extends Element {
        private final List<String> rows;

        private Note(Canvas canvas, Component text, int width) {
            this.rows = Prose.wrap(canvas, text, width);
            setFocusable(false);
        }

        private static int height(Canvas canvas, Component text, int width) {
            return Prose.wrap(canvas, text, width).size() * (canvas.lineHeight() + 1);
        }

        @Override
        public void draw(Paint paint) {
            int rowY = this.y;
            for (String row : this.rows) {
                paint.canvas().text(Component.literal(row), this.x, rowY, Palette.INK_MUTED);
                rowY += paint.canvas().lineHeight() + 1;
            }
        }
    }
}
