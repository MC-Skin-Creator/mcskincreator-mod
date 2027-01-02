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

import fr.clixmods.mcsc.mod.accessory.Accessories;
import fr.clixmods.mcsc.mod.accessory.WornAccessory;
import fr.clixmods.mcsc.mod.companion.Companion;
import fr.clixmods.mcsc.mod.catalog.PickedColor;
import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.paint.Brush;
import fr.clixmods.mcsc.mod.paint.RecentColors;
import fr.clixmods.mcsc.mod.project.ElementLayer;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.scene.BackdropSettings;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.widget.ColorField;
import fr.clixmods.mcsc.mod.ui.widget.ColorSwatch;
import fr.clixmods.mcsc.mod.ui.widget.HexField;
import fr.clixmods.mcsc.mod.ui.widget.HueStrip;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import net.minecraft.network.chat.Component;

/**
 * Choosing a colour: that of one key of one layer, the brush's, or the flat backdrop's.
 *
 * <p>A square of every shade of one hue, a strip of every hue, and the hexadecimal field
 * for a colour copied from anywhere else. Under them, the colours used lately, so that a
 * hat can be given the colour of the shirt.
 *
 * <p>The colour is applied while it is being chosen, and the window stands beside the
 * scene rather than over it, so that it is chosen on the figure and not on a square.
 *
 * <p>Everything done to a layer in the window is one entry in the history, recorded on the
 * first change and not before, so opening a window and closing it leaves no step behind.
 * Cancel puts the colour back as it was when the window opened.
 */
public class ColorWindow extends SideWindow<Void> {
    private static final int RECENT_SIZE = Metrics.ui(26);
    /** The square's height: as much of the window as leaves the rest in it. */
    private static final int FIELD_MIN = Metrics.ui(80);
    private static final double FIELD_SHARE = 0.32;

    /** The colour being chosen, wherever it is kept. */
    private interface Target {
        int color();

        void set(int rgb);

        /** What the first button of the footer puts back, or null without one. */
        default Integer original() {
            return null;
        }

        /** What that button says. */
        default String originalKey() {
            return "";
        }

        Component name();

        /** What it is the colour of, in smaller ink beside its name. */
        default String owner() {
            return "";
        }
    }

    private final Target target;
    private final RecentColors recent;
    private final boolean ofLayer;
    private final int opening;
    private final PickedColor color;
    private final ColorField field;
    private final HueStrip hues;
    private final HexField hex;

    /** One key of one layer. */
    public ColorWindow(SkinProject project, History history, ElementLayer layer, String key,
                       RecentColors recent) {
        this(new Target() {
            private boolean recorded;

            @Override
            public int color() {
                return layer.color(key);
            }

            @Override
            public void set(int rgb) {
                if (!this.recorded) {
                    this.recorded = true;
                    history.record();
                }
                layer.setColor(key, rgb);
                project.touch();
            }

            @Override
            public Integer original() {
                return layer.defaultColor(key);
            }

            @Override
            public String originalKey() {
                return "gui.mcskincreator.color_original";
            }

            @Override
            public Component name() {
                return keyName(key);
            }

            @Override
            public String owner() {
                return layer.name().getString();
            }
        }, recent, true);
    }

    /** One key of the 3D hat, which the project keeps beside its layers. */
    public static ColorWindow ofHat(SkinProject project, History history, String key, RecentColors recent) {
        WornAccessory opened = project.hat();
        return new ColorWindow(new Target() {
            private boolean recorded;

            @Override
            public int color() {
                WornAccessory hat = project.hat();
                return (hat == null ? opened : hat).colors().get(key);
            }

            @Override
            public void set(int rgb) {
                WornAccessory hat = project.hat();
                if (hat == null) {
                    return;
                }
                if (!this.recorded) {
                    this.recorded = true;
                    history.record();
                }
                project.setHat(hat.withColor(key, rgb));
            }

            @Override
            public Integer original() {
                return Accessories.byId(opened.id()).colors().get(key);
            }

            @Override
            public String originalKey() {
                return "gui.mcskincreator.color_original";
            }

            @Override
            public Component name() {
                return keyName(key);
            }

            @Override
            public String owner() {
                return accessoryName(opened.id()).getString();
            }
        }, recent, true);
    }

    /**
     * One key of the companion. Its original colour is the skin's, and going back to it makes
     * the companion follow the skin again.
     *
     * @param skin the colours the skin in progress gives
     */
    public static ColorWindow ofCompanion(SkinProject project, History history, String key,
                                          java.util.function.Supplier<java.util.Map<String, Integer>> skin,
                                          RecentColors recent) {
        int original = skin.get().get(key);
        Companion opened = project.companion();
        return new ColorWindow(new Target() {
            private boolean recorded;

            @Override
            public int color() {
                Companion companion = project.companion();
                return (companion == null ? opened : companion).colors().getOrDefault(key, original);
            }

            @Override
            public void set(int rgb) {
                Companion companion = project.companion();
                if (companion == null) {
                    return;
                }
                if (!this.recorded) {
                    this.recorded = true;
                    history.record();
                }
                project.setCompanion(companion.withColor(key, rgb == original ? null : Integer.valueOf(rgb)));
            }

            @Override
            public Integer original() {
                return original;
            }

            @Override
            public String originalKey() {
                return "companion.mcskincreator.color_of_skin";
            }

            @Override
            public Component name() {
                return keyName(key);
            }

            @Override
            public String owner() {
                return companionName(opened.id()).getString();
            }
        }, recent, true);
    }

    /** What a companion is called; null is the choice of none. */
    public static Component companionName(String id) {
        return Component.translatable("companion.mcskincreator." + (id == null ? "none" : id));
    }

    /** What a 3D accessory is called; null is the choice of none. */
    public static Component accessoryName(String id) {
        return Component.translatable("accessory.mcskincreator." + (id == null ? "none" : id.replace('-', '_')));
    }

    /** The colour of the brush, which is no part of the project: nothing to undo. */
    public static ColorWindow ofBrush(Brush brush, RecentColors recent) {
        return new ColorWindow(new Target() {
            @Override
            public int color() {
                return brush.color();
            }

            @Override
            public void set(int rgb) {
                brush.setColor(rgb);
            }

            @Override
            public Component name() {
                return Component.translatable("gui.mcskincreator.brush_color");
            }
        }, recent, false);
    }

    /** The colour of the flat backdrop, a preference and no part of the project either. */
    public static ColorWindow ofBackdrop(BackdropSettings settings, RecentColors recent) {
        return new ColorWindow(new Target() {
            @Override
            public int color() {
                return settings.color();
            }

            @Override
            public void set(int rgb) {
                settings.setColor(rgb);
            }

            @Override
            public Integer original() {
                return BackdropSettings.DEFAULT_COLOR;
            }

            @Override
            public String originalKey() {
                return "gui.mcskincreator.backdrop_color_default";
            }

            @Override
            public Component name() {
                return Component.translatable("window.mcskincreator.backdrop_color");
            }
        }, recent, false);
    }

    private ColorWindow(Target target, RecentColors recent, boolean ofLayer) {
        super("window.mcskincreator.color", null, nothing -> { });
        this.target = target;
        this.recent = recent;
        this.ofLayer = ofLayer;
        this.opening = target.color();
        this.color = new PickedColor(this.opening, target::set);
        this.field = new ColorField(this.color);
        this.hues = new HueStrip(this.color);
        this.hex = new HexField(this.color);
    }

    /**
     * What a colour key is called, in the player's language.
     *
     * <p>The names are the site's own table, key for key. A key the table does not name
     * yet is shown as it is written in the catalogue rather than hidden: it can still be
     * recoloured, and a raw name is better than a swatch nobody can tell apart.
     */
    public static Component keyName(String key) {
        return Component.translatableWithFallback("color.mcskincreator." + key, key);
    }

    /** Whether it holds on to a layer, which an undo replaces with a copy. */
    public boolean ofLayer() {
        return this.ofLayer;
    }

    private int fieldHeight() {
        // Half the screen in portrait, nearly all of it otherwise.
        int window = placement() == null ? screenHeight() : placement()[3];
        return Math.max(FIELD_MIN, (int) (window * FIELD_SHARE));
    }

    private int recentPerLine() {
        return Math.max(1, (bodyWidth() + Metrics.SEGMENT_GAP) / (RECENT_SIZE + Metrics.SEGMENT_GAP));
    }

    @Override
    protected int contentHeight(Canvas canvas) {
        int height = canvas.lineHeight() + Metrics.PAD
                + fieldHeight() + Metrics.PAD_TIGHT
                + Metrics.SLIDER_BAR + Metrics.PAD
                + Metrics.BUTTON_HEIGHT_COMPACT;
        int colors = this.recent.all().size();
        if (colors > 0) {
            int lines = (colors + recentPerLine() - 1) / recentPerLine();
            height += Metrics.PAD + canvas.smallLineHeight() + Metrics.PAD_HAIR
                    + lines * (RECENT_SIZE + Metrics.SEGMENT_GAP);
        }
        return height;
    }

    @Override
    protected void layoutBody(Canvas canvas, int left, int top, int width) {
        int cursorY = top + canvas.lineHeight() + Metrics.PAD;
        this.field.setBounds(left, cursorY, width, fieldHeight());
        addBodyChild(this.field);
        cursorY += fieldHeight() + Metrics.PAD_TIGHT;

        this.hues.setBounds(left, cursorY, width, Metrics.SLIDER_BAR);
        addBodyChild(this.hues);
        cursorY += Metrics.SLIDER_BAR + Metrics.PAD;

        // The swatches beside it are drawn, not laid out: they are the colour, not a control.
        int hexLeft = left + Metrics.BUTTON_HEIGHT_COMPACT * 2 + Metrics.PAD;
        this.hex.setBounds(hexLeft, cursorY, Math.max(0, left + width - hexLeft),
                Metrics.BUTTON_HEIGHT_COMPACT);
        addBodyChild(this.hex);
        cursorY += Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD
                + canvas.smallLineHeight() + Metrics.PAD_HAIR;

        List<Integer> colors = this.recent.all();
        for (int index = 0; index < colors.size(); index++) {
            int rgb = colors.get(index);
            ColorSwatch swatch = new ColorSwatch(Component.literal(Rgb.format(rgb)), () -> rgb,
                    () -> this.color.take(rgb));
            int step = RECENT_SIZE + Metrics.SEGMENT_GAP;
            swatch.setBounds(left + index % recentPerLine() * step, cursorY + index / recentPerLine() * step,
                    RECENT_SIZE, RECENT_SIZE);
            addBodyChild(swatch);
        }
    }

    @Override
    protected void drawBody(Paint paint, int left, int top, int width) {
        Canvas canvas = paint.canvas();
        String name = Marquee.cut(canvas, this.target.name().getString(), width);
        canvas.text(Component.literal(name), left, top, Palette.INK);
        int nameWidth = canvas.textWidth(name);
        int room = Math.max(0, width - nameWidth - Metrics.PAD);
        canvas.text(Component.literal(Marquee.cut(canvas, this.target.owner(), room)),
                left + nameWidth + Metrics.PAD, top, Palette.INK_MUTED);

        // Before and after, side by side: the colour the window opened on, and the one
        // it would leave.
        int size = Metrics.BUTTON_HEIGHT_COMPACT;
        swatch(canvas, left, this.hex.y(), size, this.opening);
        swatch(canvas, left + size, this.hex.y(), size, this.color.rgb());

        if (!this.recent.all().isEmpty()) {
            canvas.textSmall(Component.translatable("gui.mcskincreator.recent_colors"),
                    left, this.hex.y() + size + Metrics.PAD, Palette.INK_FAINT);
        }
    }

    private static void swatch(Canvas canvas, int x, int y, int size, int rgb) {
        Surface.slot(canvas, x, y, size, size);
        int inset = Metrics.SLOT_INSET + 1;
        canvas.fill(x + inset, y + inset, size - inset * 2, size - inset * 2, Rgb.argb(rgb));
    }

    @Override
    public Element initialFocus() {
        return null;
    }

    @Override
    protected List<PixelButton> footer(Canvas canvas, Runnable close) {
        List<PixelButton> footer = new ArrayList<>();
        Integer first = this.target.original();
        if (first != null) {
            PixelButton original = new PixelButton(Component.translatable(this.target.originalKey()),
                    PixelButton.Style.NORMAL, () -> this.color.take(first));
            if (this.ofLayer) {
                original.withTooltip(Component.translatable("gui.mcskincreator.color_original.tooltip"));
            }
            footer.add(original);
        }
        footer.add(new PixelButton(Component.translatable("gui.mcskincreator.cancel"),
                PixelButton.Style.NORMAL, () -> {
                    this.color.take(this.opening);
                    close.run();
                }));
        footer.add(new PixelButton(Component.translatable("gui.mcskincreator.confirm"),
                PixelButton.Style.PRIMARY, close));
        return footer;
    }

    /** However the window was closed, a colour it leaves behind is one to find again. */
    @Override
    public void dismissed() {
        if (this.color.rgb() != this.opening) {
            this.recent.note(this.color.rgb());
        }
    }
}
