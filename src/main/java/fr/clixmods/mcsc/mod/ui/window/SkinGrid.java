/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.util.List;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.catalog.ThumbCrop;
import fr.clixmods.mcsc.mod.skin.FrontSprite;
import fr.clixmods.mcsc.mod.skin.LayerPicture;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.widget.Thumbnail;
import net.minecraft.network.chat.Component;

/**
 * A grid of whole characters, each a full-length portrait over its name: the starter models,
 * and the players one starts from.
 *
 * @param narrowest the narrowest a tile may be, which decides how many stand on a row
 */
record SkinGrid(int narrowest) {
    private int columns(int width) {
        return Math.max(2, (width + Metrics.PAD_TIGHT) / (this.narrowest + Metrics.PAD_TIGHT));
    }

    private int tileWidth(int width) {
        int columns = columns(width);
        return (width - Metrics.PAD_TIGHT * (columns - 1)) / columns;
    }

    private int tileHeight(Canvas canvas, int width) {
        int inset = Metrics.OUTLINE + Metrics.PAD_TIGHT;
        // A character is twice as tall as it is wide, so the box follows the picture
        // rather than the other way round. Floored at a pixel: a window narrow enough
        // to make this negative would otherwise lay the whole body out upside down.
        int picture = Math.max(1, (tileWidth(width) - inset * 2) * FrontSprite.HEIGHT / FrontSprite.WIDTH);
        return inset * 2 + picture + Metrics.PAD_TIGHT + canvas.lineHeight();
    }

    /** How tall {@code count} tiles come out in {@code width}, the gap under the last row included. */
    int height(Canvas canvas, int width, int count) {
        int columns = columns(width);
        return (count + columns - 1) / columns * (tileHeight(canvas, width) + Metrics.PAD_TIGHT);
    }

    /** Puts a tile in its place, in a grid that starts at {@code left}, {@code top}. */
    void place(Canvas canvas, Element tile, int index, int left, int top, int width) {
        int columns = columns(width);
        tile.setBounds(left + index % columns * (tileWidth(width) + Metrics.PAD_TIGHT),
                top + index / columns * (tileHeight(canvas, width) + Metrics.PAD_TIGHT),
                tileWidth(width), tileHeight(canvas, width));
    }

    /** One character: its picture, its name, and the whole tile is the button. */
    static final class Tile extends Element {
        private final Component label;
        private final List<Component> tooltip;
        private final Supplier<LayerPicture> picture;
        private final Runnable onChoose;
        /** A control standing on the tile, whose presses are its own; or null. */
        private Element corner;

        /** @param picture the front view, or null while its pixels are not all here */
        Tile(Component label, List<Component> tooltip, Supplier<LayerPicture> picture, Runnable onChoose) {
            this.label = label;
            this.tooltip = tooltip;
            this.picture = picture;
            this.onChoose = onChoose;
        }

        void setCorner(Element corner) {
            this.corner = corner;
        }

        /** Not under its corner: the press, the glow and the tooltip there are the corner's. */
        @Override
        public boolean contains(double mouseX, double mouseY) {
            return super.contains(mouseX, mouseY)
                    && (this.corner == null || !this.corner.contains(mouseX, mouseY));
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
            LayerPicture front = this.picture.get();
            if (front != null) {
                Thumbnail.draw(canvas, front.sprites(), front.index(), ThumbCrop.ALL,
                        boxX, boxY, boxWidth, boxHeight);
            }

            // Cut to the tile rather than clipped to it. A scissor flushes the
            // interface's draw batch, so one per tile was one flush per tile — which is
            // why the models crawled with a few dozen of them in the window.
            canvas.textCentered(Component.literal(Marquee.cut(canvas, this.label.getString(), boxWidth)),
                    boxX + boxWidth / 2, boxY + boxHeight + Metrics.PAD_TIGHT,
                    hot ? Palette.GOLD : Palette.INK_MUTED);
        }

        @Override
        public List<Component> tooltip() {
            return this.tooltip;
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
            this.onChoose.run();
            return true;
        }
    }
}
