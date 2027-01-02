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
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Flow;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The strip across the top: the way out, the mark, the beta badge, and the tools.
 *
 * <p>The way out is at the left end, where a back button is looked for, and it never
 * goes: Escape does the same, but nothing on the screen says so.
 *
 * <p>Export sits at the right end and stays there: it is the control that finishes the
 * job, and one that finishes the job belongs at the end of the row rather than floating
 * in the middle of it, where it moved every time a neighbour appeared. Beside it is the
 * size of the interface itself. Everything else runs from the mark leftwards.
 *
 * <p>A narrow window takes the words before it takes the controls: the size loses its
 * label, then the mark its name and its badge, then the way out its word, for an arrow.
 * Only after all three does a button go, the ones furthest from either end first, rather
 * than wrap onto a second row the bar has not got. The size never goes either, because it
 * is the way back from a size that was too big.
 *
 * <p>A button whose target is empty disappears instead of opening onto nothing, which is
 * why the models button only appears once the catalogue turns out to carry some. The
 * site's language picker is deliberately absent: in the game the language is the game's,
 * and the mod follows it.
 */
public class TopBar extends Element {
    /**
     * The mark's picture: its texture and the size of the file it came from.
     *
     * <p>The icon ships far larger than the 16 pixels it is drawn at, so whatever draws
     * it has to sample the whole image rather than a corner of it — which means the bar
     * needs the source size along with the texture.
     */
    public record Mark(Identifier texture, int size) {
    }

    /**
     * The size of the interface, as the bar offers it: what there is to choose from, what
     * was chosen, and how to choose. The bar knows nothing of windows and scales.
     */
    public interface Size {
        List<Integer> choices();

        int chosen();

        void choose(int scale);
    }

    /** The mark, drawn from the icon the mod already ships. */
    private static final int LOGO_SIZE = 16;

    private final History history;
    private final Supplier<Mark> logo;
    private final Runnable onBack;
    private final Runnable onNew;
    private final Runnable onModels;
    private final Runnable onExport;
    private final Runnable onSkins;
    private final Runnable onAbout;
    private final BooleanSupplier hasModels;
    private final Size size;

    /** Whether the bar has room for the product's name and its badge beside the mark. */
    private boolean named = true;
    private final List<Element> children = new ArrayList<>();
    private final List<Integer> separators = new ArrayList<>();
    private Brand brand;
    private PixelButton undo;
    private PixelButton redo;

    /**
     * @param logo the mark to draw, or null for none. Asked for rather than looked up,
     *             so that the bar can be laid out and painted where there is no game to
     *             look it up in.
     * @param onBack leaves the editor
     */
    public TopBar(History history, Supplier<Mark> logo, Runnable onBack, Runnable onNew,
                  Runnable onModels, BooleanSupplier hasModels, Runnable onExport,
                  Runnable onSkins, Runnable onAbout, Size size) {
        this.history = history;
        this.logo = logo;
        this.onBack = onBack;
        this.onNew = onNew;
        this.onModels = onModels;
        this.hasModels = hasModels;
        this.onExport = onExport;
        this.onSkins = onSkins;
        this.onAbout = onAbout;
        this.size = size;
        this.height = Metrics.TOP_BAR_HEIGHT;
    }

    public List<Element> children() {
        return this.children;
    }

    /** @param screenHeight how far down the menu of sizes may open */
    public void layout(Canvas canvas, int screenHeight) {
        this.children.clear();
        this.separators.clear();

        PixelButton export = new PixelButton(Component.translatable("gui.mcskincreator.export"),
                PixelButton.Style.PRIMARY, this.onExport)
                .withTooltip(Component.translatable("gui.mcskincreator.export.tooltip"));
        PixelButton undo = new PixelButton(Component.translatable("gui.mcskincreator.undo"),
                PixelButton.Style.NORMAL, () -> this.history.undo())
                .withGlyph(PixelButton.Glyph.UNDO)
                .withTooltip(List.of(Component.translatable("gui.mcskincreator.undo"),
                        Component.translatable("gui.mcskincreator.undo.tooltip")));
        PixelButton redo = new PixelButton(Component.translatable("gui.mcskincreator.redo"),
                PixelButton.Style.NORMAL, () -> this.history.redo())
                .withGlyph(PixelButton.Glyph.REDO)
                .withTooltip(List.of(Component.translatable("gui.mcskincreator.redo"),
                        Component.translatable("gui.mcskincreator.redo.tooltip")));
        PixelButton fresh = new PixelButton(Component.translatable("gui.mcskincreator.new"),
                PixelButton.Style.NORMAL, this.onNew)
                .withTooltip(Component.translatable("gui.mcskincreator.new.tooltip"));
        PixelButton skins = new PixelButton(Component.translatable("gui.mcskincreator.skins"),
                PixelButton.Style.NORMAL, this.onSkins)
                .withTooltip(Component.translatable("gui.mcskincreator.skins.tooltip"));
        PixelButton models = new PixelButton(Component.translatable("gui.mcskincreator.models"),
                PixelButton.Style.NORMAL, this.onModels)
                .withTooltip(Component.translatable("gui.mcskincreator.models.tooltip"));
        this.undo = undo;
        this.redo = redo;
        followHistory();

        List<PixelButton> starting = this.hasModels.getAsBoolean()
                ? List.of(fresh, models, skins) : List.of(fresh, skins);
        List<List<PixelButton>> groups = List.of(starting, List.of(undo, redo));
        export.fit(canvas);
        int tools = export.width() + Metrics.PAD * 2;
        for (List<PixelButton> group : groups) {
            for (PixelButton button : group) {
                button.fit(canvas);
            }
            tools += Flow.width(group) + Metrics.SEGMENT_GAP + Metrics.PAD;
        }

        // The words go before the controls do.
        PixelButton back = back(canvas, true);
        int room = this.width - Metrics.PAD_TIGHT * 2 - tools - back.width() - Metrics.PAD;
        int nameless = LOGO_SIZE + Metrics.PAD;
        int full = brandWidth(canvas) + Metrics.PAD_TIGHT + betaWidth(canvas) + Metrics.PAD;
        Dropdown<Integer> sizes = sizes(canvas, true, screenHeight);
        if (full + sizes.width() > room) {
            sizes = sizes(canvas, false, screenHeight);
        }
        this.named = full + sizes.width() <= room;
        if (!this.named && nameless + sizes.width() > room) {
            back = back(canvas, false);
        }

        int buttonY = this.y + (this.height - Metrics.BUTTON_HEIGHT_COMPACT) / 2;
        back.setBounds(this.x + Metrics.PAD_TIGHT, buttonY, back.width(), Metrics.BUTTON_HEIGHT_COMPACT);
        this.children.add(back);
        this.brand = new Brand(this.logo, this.onAbout, this.named);
        this.brand.setBounds(back.x() + back.width() + Metrics.PAD, this.y + (this.height - LOGO_SIZE) / 2,
                this.named ? brandWidth(canvas) : LOGO_SIZE, LOGO_SIZE);
        this.children.add(this.brand);

        // Export is pinned to the right end of the bar, with the size beside it.
        int right = this.x + this.width - Metrics.PAD_TIGHT;
        export.setBounds(right - export.width(), buttonY, export.width(),
                Metrics.BUTTON_HEIGHT_COMPACT);
        this.children.add(export);
        right -= export.width() + Metrics.PAD;
        this.separators.add(right + Metrics.PAD / 2);
        sizes.setBounds(right - sizes.width(), buttonY, sizes.width(),
                Metrics.BUTTON_HEIGHT_COMPACT);
        this.children.add(sizes);
        right -= sizes.width() + Metrics.PAD_TIGHT;

        int cursorX = this.brand.x() + (this.named ? full : nameless);
        boolean firstGroup = true;
        for (List<PixelButton> group : groups) {
            // A separator stands between two groups, so the leading one has none.
            if (!firstGroup) {
                this.separators.add(cursorX);
                cursorX += Metrics.PAD;
            }
            firstGroup = false;
            for (PixelButton button : group) {
                if (cursorX + button.width() > right) {
                    // No room left: the button is dropped rather than drawn off the edge
                    // or wrapped onto a second row the bar does not have.
                    continue;
                }
                button.setBounds(cursorX, buttonY, button.width(), Metrics.BUTTON_HEIGHT_COMPACT);
                this.children.add(button);
                cursorX += button.width() + Metrics.SEGMENT_GAP;
            }
        }
    }

    /** The way out: its name while there is room for it, an arrow when there is not. */
    private PixelButton back(Canvas canvas, boolean named) {
        PixelButton back = new PixelButton(Component.translatable("gui.mcskincreator.back"),
                PixelButton.Style.NORMAL, this.onBack)
                .withTooltip(Component.translatable("gui.mcskincreator.back.tooltip"));
        return (named ? back : back.withGlyph(PixelButton.Glyph.BACK)).fit(canvas);
    }

    /**
     * Greys out whichever of the two has nothing to do. Asked on every frame, because an
     * edit that moves nothing — hiding a layer, a slider — is recorded without a layout.
     */
    private void followHistory() {
        this.undo.setEnabled(this.history.canUndo());
        this.redo.setEnabled(this.history.canRedo());
    }

    private Dropdown<Integer> sizes(Canvas canvas, boolean labelled, int screenHeight) {
        Dropdown<Integer> dropdown = new Dropdown<>(this.size.choices(), TopBar::sizeLabel,
                this.size::chosen, this.size::choose, scale -> true);
        if (labelled) {
            dropdown.withLabel(Component.translatable("gui.mcskincreator.size"));
        }
        return dropdown.withTooltip(Component.translatable("gui.mcskincreator.size.tooltip"))
                .inScreen(screenHeight).fit(canvas);
    }

    private static Component sizeLabel(int scale) {
        return scale == 0 ? Component.translatable("gui.mcskincreator.size.auto")
                : Component.translatable("gui.mcskincreator.size.times", scale);
    }

    private static int brandWidth(Canvas canvas) {
        return LOGO_SIZE + Metrics.PAD_TIGHT
                + canvas.textWidth(Component.translatable("gui.mcskincreator.brand"));
    }

    /** The badge is small: it says what the product is, not what to do next. */
    private int betaWidth(Canvas canvas) {
        return canvas.smallTextWidth(Component.translatable("gui.mcskincreator.beta"))
                + Metrics.PAD_TIGHT * 2;
    }

    @Override
    public void draw(Paint paint) {
        followHistory();
        Canvas canvas = paint.canvas();
        // The site's header strip: one flat dark band, ruled off from the columns that
        // hang under it. Not the panel material — a panel's frame at this height is
        // frame all the way through.
        Surface.flat(canvas, this.x, this.y, this.width, this.height, Palette.PANEL_HEADER);
        canvas.fill(this.x, this.y + this.height - 1, this.width, 1, Palette.OUTLINE);

        if (this.named) {
            int badgeHeight = canvas.smallLineHeight() + Metrics.PAD_HAIR * 2;
            int badgeX = this.brand.x() + this.brand.width() + Metrics.PAD_TIGHT;
            int badgeY = this.y + (this.height - badgeHeight) / 2;
            Surface.slot(canvas, badgeX, badgeY, betaWidth(canvas), badgeHeight);
            canvas.textSmall(Component.translatable("gui.mcskincreator.beta"),
                    badgeX + Metrics.PAD_TIGHT, badgeY + Metrics.PAD_HAIR + 1, Palette.INK_MUTED);
        }

        // A separator is the hairline the game rules its own headings with, stood on end.
        for (int separatorX : this.separators) {
            canvas.fill(separatorX, this.y + Metrics.PAD_TIGHT, 1,
                    this.height - Metrics.PAD_TIGHT * 2, Palette.RULE);
        }

        for (Element child : this.children) {
            child.draw(paint);
        }
    }

    /**
     * The mark: the mod's own icon and the product name, together one button that opens
     * About.
     *
     * <p>The icon is the one in {@code assets/mcskincreator/icon.png} — the same mark
     * the game's mod list shows. There is no second logo drawn for this screen, because
     * there is no second MC Skin Creator.
     */
    private static final class Brand extends Element {
        private final Supplier<Mark> logo;
        private final Runnable action;
        private final boolean named;

        private Brand(Supplier<Mark> logo, Runnable action, boolean named) {
            this.logo = logo;
            this.action = action;
            this.named = named;
        }

        @Override
        public void draw(Paint paint) {
            Canvas canvas = paint.canvas();
            boolean hot = paint.hot(this);

            Mark mark = this.logo.get();
            if (mark != null && mark.texture() != null && mark.size() > 0) {
                // The whole icon, scaled down to the mark: the file is 128 px and the
                // mark is 16, so the source rectangle is the image, not a corner of it.
                int source = mark.size();
                canvas.blit(mark.texture(), this.x, this.y, LOGO_SIZE, LOGO_SIZE,
                        0.0F, 0.0F, source, source, source, source);
            }
            if (this.named) {
                canvas.text(Component.translatable("gui.mcskincreator.brand"),
                        this.x + LOGO_SIZE + Metrics.PAD_TIGHT,
                        this.y + (LOGO_SIZE - canvas.lineHeight()) / 2,
                        hot ? Palette.INK_HOVERED : Palette.INK);
            }
        }

        @Override
        public boolean clickSound() {
            return true;
        }

        @Override
        public boolean mouseDown(double mouseX, double mouseY, int button) {
            return button == InputConstants.MOUSE_BUTTON_LEFT && contains(mouseX, mouseY)
                    && activate();
        }

        @Override
        public boolean activate() {
            this.action.run();
            return true;
        }

        @Override
        public List<Component> tooltip() {
            return List.of(Component.translatable("gui.mcskincreator.brand.tooltip"));
        }
    }
}
