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
import java.util.function.Consumer;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.export.Avatar;
import fr.clixmods.mcsc.mod.export.AvatarStyle;
import fr.clixmods.mcsc.mod.export.Backdrop;
import fr.clixmods.mcsc.mod.export.ChestItem;
import fr.clixmods.mcsc.mod.export.Picture;
import fr.clixmods.mcsc.mod.export.SkinSheet;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.LivePicture;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.widget.Checkbox;
import fr.clixmods.mcsc.mod.ui.widget.Slider;
import net.minecraft.network.chat.Component;

/**
 * A profile picture of the skin: the sixteen styles drawn with the skin itself, and the
 * settings of the chosen one under them.
 *
 * <p>The tiles show the style and nothing else - no backdrop, no shape, no angle - or
 * sixteen squares of one colour would all look alike.
 */
public class AvatarWindow extends PictureWindow {
    /** What was set: the avatar, its side, and whether it is written as a GIF. */
    public record Choice(Avatar avatar, int size, boolean moving) {
    }

    /** What the preview is a picture of. */
    private record Seen(Avatar avatar, int frame) {
    }

    private static final int COLUMNS = 8;
    /** A tile's picture, in pixels of the screen at the scale the editor takes: one to one. */
    private static final int TILE_PIXELS = 88;
    private static final int PREVIEW_PIXELS = 320;
    private static final List<Integer> SIZES = List.of(128, 256, 512, 1024);

    private final SkinSheet skin;
    private final LivePicture tiles;
    private final Consumer<Choice> onAccept;
    private AvatarStyle style = AvatarStyle.DROPS;
    private AvatarStyle.Facing facing = AvatarStyle.DROPS.facings().get(0);
    private ChestItem item = ChestItem.COOKIE;
    private int size = 512;
    private int fill = 80;
    private int yaw;
    private int pitch;
    private boolean dressed = true;
    private boolean moving = true;
    private boolean round;

    /** @param tiles where the sixteen styles are drawn, one sheet for them all */
    public AvatarWindow(SkinSheet skin, LivePicture preview, LivePicture tiles, Runnable relayout,
                        Consumer<Choice> onAccept, ModalWindow returnsTo) {
        // The colour the site's own window starts from.
        super("export.mcskincreator.avatar", preview, new Backdrop(Backdrop.Kind.GRADIENT, 0x4F7FC4),
                relayout, returnsTo);
        this.skin = skin;
        this.tiles = tiles;
        this.onAccept = onAccept;
    }

    private void choose(AvatarStyle chosen) {
        this.style = chosen;
        this.yaw = chosen.yaw();
        this.pitch = chosen.pitch();
        this.facing = chosen.facings().isEmpty() ? null : chosen.facings().get(0);
        relayout();
    }

    private Avatar avatar() {
        return new Avatar(this.skin.dressed(this.dressed), this.style, this.fill, this.yaw, this.pitch,
                this.facing, this.item, backdrop(), this.round);
    }

    // ------------------------------------------------------------- the styles

    private static int tileWidth(int width) {
        return (width - Metrics.PAD_HAIR * (COLUMNS - 1)) / COLUMNS;
    }

    private static int tileHeight(Canvas canvas, int width) {
        return tileWidth(width) + canvas.smallLineHeight() + Metrics.PAD_HAIR;
    }

    @Override
    protected int headHeight(Canvas canvas, int width) {
        int rows = (AvatarStyle.values().length + COLUMNS - 1) / COLUMNS;
        return rows * (tileHeight(canvas, width) + Metrics.PAD_HAIR) + Metrics.PAD_TIGHT;
    }

    @Override
    protected void layoutHead(Canvas canvas, int left, int top, int width) {
        for (AvatarStyle offered : AvatarStyle.values()) {
            Tile tile = new Tile(offered);
            tile.setBounds(left + offered.ordinal() % COLUMNS * (tileWidth(width) + Metrics.PAD_HAIR),
                    top + offered.ordinal() / COLUMNS * (tileHeight(canvas, width) + Metrics.PAD_HAIR),
                    tileWidth(width), tileHeight(canvas, width));
            addBodyChild(tile);
        }
    }

    /** The sixteen styles on one picture, eight to a row. */
    private static Picture sheet(SkinSheet skin) {
        AvatarStyle[] styles = AvatarStyle.values();
        Picture sheet = new Picture(COLUMNS * TILE_PIXELS,
                (styles.length + COLUMNS - 1) / COLUMNS * TILE_PIXELS);
        Backdrop none = new Backdrop(Backdrop.Kind.NONE, 0x4F7FC4);
        for (AvatarStyle style : styles) {
            Picture drawn = new Avatar(skin, style, 90, style.yaw(), style.pitch(), null, ChestItem.COOKIE,
                    none, false).draw(TILE_PIXELS, 0);
            sheet.over(drawn, style.ordinal() % COLUMNS * TILE_PIXELS, style.ordinal() / COLUMNS * TILE_PIXELS);
        }
        return sheet;
    }

    // ----------------------------------------------------------- the settings

    @Override
    protected List<Element> settings(Canvas canvas) {
        List<Element> settings = new ArrayList<>();
        settings.add(choice("export.mcskincreator.size", SIZES,
                side -> Component.literal(side + " x " + side), () -> this.size, side -> this.size = side));
        if (!this.style.facings().isEmpty()) {
            settings.add(choice("export.mcskincreator.facing", this.style.facings(),
                    way -> Component.translatable(way.labelKey()), () -> this.facing, way -> this.facing = way));
        }
        if (this.style == AvatarStyle.CHEST) {
            settings.add(choice("export.mcskincreator.item", List.of(ChestItem.values()),
                    held -> Component.translatable(held.labelKey()), () -> this.item, held -> this.item = held));
        }
        settings.add(slider(canvas, "export.mcskincreator.fill", 40, 100,
                () -> this.fill, value -> this.fill = value, value -> value + "%"));
        if (this.style.turns()) {
            settings.add(slider(canvas, "export.mcskincreator.turn", -180, 180,
                    () -> this.yaw, value -> this.yaw = value, value -> value + "°"));
            settings.add(slider(canvas, "export.mcskincreator.tilt", -30, 45,
                    () -> this.pitch, value -> this.pitch = value, value -> value + "°"));
        }
        if (this.style.moves()) {
            settings.add(new Checkbox(Component.translatable("export.mcskincreator.moving"),
                    () -> this.moving, ticked -> this.moving = ticked));
        }
        settings.add(new Checkbox(Component.translatable("export.mcskincreator.outer_layer"),
                () -> this.dressed, ticked -> this.dressed = ticked));
        if (this.style == AvatarStyle.MEDAL) {
            // Round by definition, on its own ground: the colour is its ring's.
            settings.addAll(colorSettings(canvas));
        } else {
            settings.add(new Checkbox(Component.translatable("export.mcskincreator.round"),
                    () -> this.round, ticked -> this.round = ticked));
            settings.addAll(backdropSettings(canvas, Backdrop.Kind.GRADIENT, Backdrop.Kind.COLOR,
                    Backdrop.Kind.NONE));
        }
        return settings;
    }

    /** The chest has the most to set: five rows a button tall, four sliders, two boxes. */
    @Override
    protected int settingsRoom(Canvas canvas) {
        return Metrics.BUTTON_HEIGHT_COMPACT * 5 + Slider.heightFor(canvas) * 4 + Metrics.CHECKBOX * 2
                + Metrics.PAD * 11;
    }

    @Override
    protected int previewWidth(int width) {
        return width * 2 / 5;
    }

    @Override
    protected int previewHeight(int width) {
        return previewWidth(width);
    }

    @Override
    protected void request(LivePicture preview, long time) {
        this.tiles.want(this.skin, () -> sheet(this.skin));
        Avatar avatar = avatar();
        int frame = this.style.moves() && this.moving
                ? (int) (time / this.style.delay() % this.style.frames()) : 0;
        preview.want(new Seen(avatar, frame), () -> avatar.draw(PREVIEW_PIXELS, frame));
    }

    @Override
    protected void accept() {
        this.onAccept.accept(new Choice(avatar(), this.size, this.style.moves() && this.moving));
    }

    @Override
    public void dismissed() {
        super.dismissed();
        this.tiles.release();
    }

    /** One style: its picture and its name, and the whole tile is the button. */
    private final class Tile extends Element {
        private final AvatarStyle offered;

        private Tile(AvatarStyle offered) {
            this.offered = offered;
        }

        @Override
        public void draw(Paint paint) {
            Canvas canvas = paint.canvas();
            boolean chosen = AvatarWindow.this.style == this.offered;
            boolean hot = paint.hot(this);
            Surface.slot(canvas, this.x, this.y, this.width, this.height,
                    chosen ? Palette.GREEN_FILL : hot ? Palette.SLOT_HOVER : Palette.SLOT);
            LivePicture tiles = AvatarWindow.this.tiles;
            int box = Math.min(TILE_PIXELS / 2, this.width - Metrics.SLOT_INSET * 2);
            if (tiles.texture() != null) {
                canvas.blit(tiles.texture(), this.x + (this.width - box) / 2, this.y + (this.width - box) / 2,
                        box, box, this.offered.ordinal() % COLUMNS * TILE_PIXELS,
                        this.offered.ordinal() / COLUMNS * TILE_PIXELS, TILE_PIXELS, TILE_PIXELS,
                        tiles.width(), tiles.height());
            }
            String name = Marquee.cutSmall(canvas, label().getString(), this.width - Metrics.PAD_HAIR * 2);
            canvas.textSmall(Component.literal(name),
                    this.x + (this.width - canvas.smallTextWidth(name)) / 2,
                    this.y + this.height - canvas.smallLineHeight() - Metrics.PAD_HAIR,
                    hot ? Palette.INK_HOVERED : chosen ? Palette.INK : Palette.INK_MUTED);
        }

        private Component label() {
            return Component.translatable(this.offered.labelKey());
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
            choose(this.offered);
            return true;
        }
    }
}
