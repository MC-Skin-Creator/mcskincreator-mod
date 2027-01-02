/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.skin.SkinThumbnails;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * One saved skin in a list: its picture, its name and a line under it. The row is the
 * button.
 *
 * <p>A chosen row is marked the way a selected layer is, a tinted slot with a green band
 * down its flank.
 */
public class SkinRow extends Element {
    private static final int PICTURE_WIDTH = 16 * SkinThumbnails.SCALE;
    private static final int PICTURE_HEIGHT = 32 * SkinThumbnails.SCALE;

    /** The height of a row: the front view at two pixels per texel, plus its padding. */
    public static final int HEIGHT = PICTURE_HEIGHT + Metrics.PAD_TIGHT * 2 + Metrics.SLOT_INSET * 2;

    private final SavedSkin skin;
    private final SkinThumbnails thumbnails;
    private final Runnable onPress;
    private final Marquee marquee = new Marquee();

    private Component subtitle = Component.empty();
    private int subtitleInk = Palette.INK_FAINT;
    private List<Component> tooltip = List.of();
    private boolean chosen;

    public SkinRow(SavedSkin skin, SkinThumbnails thumbnails, Runnable onPress) {
        this.skin = skin;
        this.thumbnails = thumbnails;
        this.onPress = onPress;
        this.height = HEIGHT;
    }

    public SkinRow withSubtitle(Component text, int ink) {
        this.subtitle = text;
        this.subtitleInk = ink;
        return this;
    }

    public SkinRow withTooltip(Component text) {
        this.tooltip = List.of(text);
        return this;
    }

    public SkinRow setChosen(boolean chosen) {
        this.chosen = chosen;
        return this;
    }

    public int textX() {
        return this.x + Metrics.SLOT_INSET + Metrics.PAD_TIGHT + PICTURE_WIDTH + Metrics.PAD;
    }

    /** Where the text starts: centred in the row, unless something sits under them. */
    protected int textY(Canvas canvas) {
        int lines = this.subtitle.getString().isEmpty() ? 0 : canvas.lineHeight() + Metrics.PAD_TIGHT;
        return this.y + (this.height - canvas.lineHeight() - lines) / 2;
    }

    /** Where the name has to stop. */
    protected int textRight() {
        return this.x + this.width - Metrics.SLOT_INSET - Metrics.PAD_TIGHT;
    }

    @Override
    public void draw(Paint paint) {
        Canvas canvas = paint.canvas();
        boolean hot = paint.hot(this);
        if (this.chosen) {
            Surface.slot(canvas, this.x, this.y, this.width, this.height, Palette.GREEN_FILL);
            canvas.fill(this.x + Metrics.OUTLINE, this.y + Metrics.OUTLINE,
                    Metrics.LIST_BAND, this.height - Metrics.OUTLINE * 2, Palette.GREEN);
        } else {
            Surface.slot(canvas, this.x, this.y, this.width, this.height);
        }
        if (hot) {
            Surface.slotHighlight(canvas, this.x, this.y, this.width, this.height);
        }

        int inset = Metrics.SLOT_INSET + Metrics.PAD_TIGHT;
        int pictureX = this.x + inset;
        int pictureY = this.y + inset;
        Surface.checker(canvas, pictureX, pictureY, PICTURE_WIDTH, PICTURE_HEIGHT);
        Identifier picture = this.thumbnails.of(this.skin.id());
        if (picture != null) {
            canvas.blit(picture, pictureX, pictureY, PICTURE_WIDTH, PICTURE_HEIGHT, 0, 0,
                    this.thumbnails.width(this.skin.id()), this.thumbnails.height(this.skin.id()),
                    this.thumbnails.width(this.skin.id()), this.thumbnails.height(this.skin.id()));
        }

        int textX = textX();
        int textWidth = Math.max(0, textRight() - textX);
        int textY = textY(canvas);
        this.marquee.draw(paint, Component.literal(this.skin.name()), textX, textY, textWidth,
                hot ? Palette.INK_HOVERED : Palette.INK, hot);
        canvas.textFlat(Component.literal(Marquee.cut(canvas, this.subtitle.getString(), textWidth)),
                textX, textY + canvas.lineHeight() + Metrics.PAD_TIGHT, this.subtitleInk);
    }

    @Override
    public boolean clickSound() {
        return true;
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        return button == InputConstants.MOUSE_BUTTON_LEFT && contains(mouseX, mouseY) && activate();
    }

    @Override
    public boolean activate() {
        this.onPress.run();
        return true;
    }

    @Override
    public List<Component> tooltip() {
        return this.tooltip;
    }
}
