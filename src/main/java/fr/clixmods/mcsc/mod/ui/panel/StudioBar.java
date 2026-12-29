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
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import fr.clixmods.mcsc.mod.studio.StudioScene;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.Slider;
import net.minecraft.network.chat.Component;

/**
 * The strip across the top of the studio: the way back, the zoom, and the picture.
 *
 * <p>Taking the picture sits at the right end, green, as exporting does in the editor: it is
 * what the studio is for. Beside it is the cross, since the studio has no other frame to put
 * one in. A narrow window loses the folder first, then shortens the zoom.
 */
public final class StudioBar extends Element {
    /** The game's own bounds for the angle of the view, in degrees. */
    private static final int WIDEST = 110;
    private static final int NARROWEST = 30;
    private static final int USUAL = 70;

    private static final int ZOOM_WIDTH = Metrics.ui(170);
    private static final int LEAST_ZOOM_WIDTH = Metrics.ui(90);

    private final StudioScene scene;
    private final IntSupplier fov;
    private final IntConsumer onFov;
    private final Runnable onHistory;
    private final Runnable onPicture;
    private final Runnable onFolder;
    private final Runnable onLeave;
    private final List<Element> children = new ArrayList<>();
    private PixelButton undo;
    private PixelButton redo;

    /** @param onHistory called after going back or forward, when the scene is another one */
    public StudioBar(StudioScene scene, IntSupplier fov, IntConsumer onFov, Runnable onHistory,
                     Runnable onPicture, Runnable onFolder, Runnable onLeave) {
        this.scene = scene;
        this.fov = fov;
        this.onFov = onFov;
        this.onHistory = onHistory;
        this.onPicture = onPicture;
        this.onFolder = onFolder;
        this.onLeave = onLeave;
        setFocusable(false);
    }

    public List<Element> children() {
        return this.children;
    }

    public void layout(Canvas canvas) {
        this.children.clear();
        int top = this.y + (this.height - Metrics.BUTTON_HEIGHT_COMPACT) / 2;
        this.undo = history("undo", PixelButton.Glyph.UNDO, this.scene::undo);
        this.redo = history("redo", PixelButton.Glyph.REDO, this.scene::redo);
        PixelButton picture = new PixelButton(Component.translatable("studio.mcskincreator.picture"),
                PixelButton.Style.PRIMARY, this.onPicture)
                .withTooltip(Component.translatable("studio.mcskincreator.picture.tooltip"));
        PixelButton folder = new PixelButton(Component.translatable("studio.mcskincreator.folder"),
                PixelButton.Style.NORMAL, this.onFolder)
                .withTooltip(Component.translatable("studio.mcskincreator.folder.tooltip"));
        PixelButton leave = new PixelButton(Component.empty(), PixelButton.Style.CROSS, this.onLeave)
                .withTooltip(Component.translatable("studio.mcskincreator.leave.tooltip"));

        int left = this.x + Metrics.PAD_TIGHT;
        for (PixelButton button : List.of(this.undo, this.redo)) {
            button.fit(canvas).setBounds(left, top, button.width(), Metrics.BUTTON_HEIGHT_COMPACT);
            this.children.add(button);
            left += button.width() + Metrics.SEGMENT_GAP;
        }

        leave.fit(canvas);
        int right = this.x + this.width - Metrics.PAD_TIGHT - leave.width();
        leave.setBounds(right, this.y + (this.height - leave.height()) / 2, leave.width(), leave.height());
        this.children.add(leave);
        right -= Metrics.PAD;
        picture.fitWithin(canvas, right - left);
        right -= picture.width();
        picture.setBounds(right, top, picture.width(), Metrics.BUTTON_HEIGHT_COMPACT);
        this.children.add(picture);
        right -= Metrics.SEGMENT_GAP;
        folder.fit(canvas);
        if (right - folder.width() - Metrics.PAD * 2 - ZOOM_WIDTH >= left) {
            right -= folder.width();
            folder.setBounds(right, top, folder.width(), Metrics.BUTTON_HEIGHT_COMPACT);
            this.children.add(folder);
            right -= Metrics.SEGMENT_GAP;
        }
        int zoom = Math.min(ZOOM_WIDTH, right - Metrics.PAD - left);
        if (zoom >= LEAST_ZOOM_WIDTH) {
            Slider slider = new Slider(Component.translatable("studio.mcskincreator.zoom"), 0, WIDEST - NARROWEST,
                    () -> WIDEST - this.fov.getAsInt(), value -> this.onFov.accept(WIDEST - value),
                    value -> Component.literal(times(WIDEST - value)), () -> { }, () -> { }).restingAt(WIDEST - USUAL);
            slider.setBounds(right - zoom, this.y + (this.height - Metrics.SLIDER_BAR) / 2, zoom, Metrics.SLIDER_BAR);
            this.children.add(slider);
        }
    }

    private PixelButton history(String key, PixelButton.Glyph glyph, Runnable travel) {
        PixelButton button = new PixelButton(Component.translatable("gui.mcskincreator." + key),
                PixelButton.Style.NORMAL, () -> {
                    travel.run();
                    this.onHistory.run();
                }).withGlyph(glyph);
        return button.withTooltip(Component.translatable("gui.mcskincreator." + key));
    }

    /** How much larger things look than at the game's usual angle. */
    static String times(int fov) {
        double zoom = Math.tan(Math.toRadians(USUAL) / 2) / Math.tan(Math.toRadians(fov) / 2);
        return String.format(Locale.ROOT, "x%.1f", zoom);
    }

    /** An angle one step of the wheel away, within the game's bounds. */
    public static int step(int fov, double notches) {
        return Math.max(NARROWEST, Math.min(WIDEST, fov - (int) Math.round(notches * 4)));
    }

    @Override
    public void draw(Paint paint) {
        this.undo.setEnabled(this.scene.canUndo());
        this.redo.setEnabled(this.scene.canRedo());
        Surface.flat(paint.canvas(), this.x, this.y, this.width, this.height, Palette.PANEL_HEADER);
        paint.canvas().fill(this.x, this.y + this.height - 1, this.width, 1, Palette.OUTLINE);
        for (Element child : this.children) {
            child.draw(paint);
        }
    }
}
