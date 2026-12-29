/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import java.util.List;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.catalog.ThumbCrop;
import fr.clixmods.mcsc.mod.skin.CategorySprites;
import fr.clixmods.mcsc.mod.skin.FrontSprite;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import net.minecraft.network.chat.Component;

/**
 * A whole character: its full-length picture, its name, and the whole tile is the button.
 *
 * <p>For the lists of finished skins. A library element has a tile of its own,
 * {@link ItemTile}, cut to the part of the body it covers.
 */
public final class PortraitTile extends Element {
    private final Component label;
    private final Supplier<CategorySprites> sprites;
    private final int index;
    private final Runnable action;

    /**
     * @param sprites the sheet holding the picture, which may be null while it is on its way
     * @param index   the picture's rank in that sheet
     */
    public PortraitTile(Component label, Supplier<CategorySprites> sprites, int index, Runnable action) {
        this.label = label;
        this.sprites = sprites;
        this.index = index;
        this.action = action;
    }

    public static int height(Canvas canvas, int tileWidth) {
        int inset = Metrics.OUTLINE + Metrics.PAD_TIGHT;
        // A character is twice as tall as it is wide, so the box follows the picture
        // rather than the other way round. Floored at a pixel: a window narrow enough
        // to make this negative would otherwise lay the whole body out upside down.
        int picture = Math.max(1, (tileWidth - inset * 2) * FrontSprite.HEIGHT / FrontSprite.WIDTH);
        return inset * 2 + picture + Metrics.PAD_TIGHT + canvas.lineHeight();
    }

    @Override
    public void draw(Paint paint) {
        Canvas canvas = paint.canvas();
        boolean hot = paint.hot(this);
        Surface.slot(canvas, this.x, this.y, this.width, this.height,
                hot ? Palette.SLOT_HOVER : Palette.SLOT);

        int inset = Metrics.OUTLINE + Metrics.PAD_TIGHT;
        int boxX = this.x + inset;
        int boxY = this.y + inset;
        int boxWidth = this.width - inset * 2;
        int boxHeight = this.height - inset * 2 - Metrics.PAD_TIGHT - canvas.lineHeight();
        Surface.checker(canvas, boxX, boxY, boxWidth, boxHeight);
        // Nothing while its categories are still downloading: a model drawn
        // half-dressed looks like a model that comes half-dressed.
        Thumbnail.draw(canvas, this.sprites.get(), this.index, ThumbCrop.ALL,
                boxX, boxY, boxWidth, boxHeight);

        // Cut to the tile rather than clipped to it. A scissor flushes the
        // interface's draw batch, so one per tile was one flush per tile — which is
        // why the models window crawled with a few dozen models in it.
        canvas.textCentered(Component.literal(Marquee.cut(canvas, this.label.getString(), boxWidth)),
                boxX + boxWidth / 2, boxY + boxHeight + Metrics.PAD_TIGHT,
                hot ? Palette.GOLD : Palette.INK_MUTED);
    }

    @Override
    public List<Component> tooltip() {
        // The name alone, which is cut on the tile.
        return List.of(this.label);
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
        this.action.run();
        return true;
    }
}
