/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.catalog.CatalogModel;
import fr.clixmods.mcsc.mod.catalog.CatalogText;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.catalog.ThumbCrop;
import fr.clixmods.mcsc.mod.skin.CategorySprites;
import fr.clixmods.mcsc.mod.skin.FrontSprite;
import fr.clixmods.mcsc.mod.skin.LayerPicture;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.StyleChooser;
import fr.clixmods.mcsc.mod.ui.widget.Thumbnail;
import net.minecraft.network.chat.Component;

/**
 * "New": where to start from. A plain body, a player's skin, or one of the catalogue's
 * models, in that order as on the site: the players are a few and the models run to dozens.
 *
 * <p>Pointing at a start shows it on the figure, see {@link SideWindow}, and choosing one
 * opens it as a new skin. Closing the window changes nothing.
 *
 * <p>The window asks for nothing itself. Whatever is not here yet - the catalogue, a
 * player's skin - is said where it would be, and the plain body needs neither.
 */
public class NewWindow extends SideWindow<NewWindow.Start> {
    /** Smaller than a model's tile: a player is known by their name as much as by their skin. */
    private static final SkinGrid PLAYER_GRID = new SkinGrid(Metrics.ui(80));
    private static final int BLANK_HEIGHT = FrontSprite.HEIGHT + Metrics.PAD_HAIR * 2 + Metrics.SLOT_INSET * 2;

    /** Something a new skin can be started from. */
    public sealed interface Start {
    }

    public record Blank() implements Start {
    }

    /**
     * A player of the list.
     *
     * @param key     what finds them again
     * @param choice  their skin, or null while it has not been read
     * @param refusal why it could not be read the last time, or null
     */
    public record Player(String key, String name, ImportWindow.Choice choice, Component refusal)
            implements Start {
    }

    public record Model(CatalogModel model) implements Start {
    }

    /**
     * The players, and what the last one asked for has come to.
     *
     * @param refusal why there was no skin to start from, or null
     */
    public record Players(List<Player> listed, boolean searching, Component refusal) {
        /** What there is to say next to the field, or null. */
        private Component notice() {
            if (this.searching) {
                return Component.translatable("import.mcskincreator.searching");
            }
            if (this.refusal != null) {
                return this.refusal;
            }
            return this.listed.stream().filter(player -> player.refusal() != null).findFirst()
                    .<Component>map(player -> Component.translatable("new.mcskincreator.player_failed",
                            player.name(), player.refusal()))
                    .orElse(null);
        }
    }

    /**
     * The models of the chosen style, as {@link ModelsWindow} shows them.
     *
     * @param message what stands for them while the catalogue is not here
     */
    public record Models(Supplier<List<CatalogModel>> listed, Function<CatalogText, Component> naming,
                         Supplier<CategorySprites> sprites, Supplier<List<SkinStyle>> styles,
                         Supplier<SkinStyle> style, Consumer<SkinStyle> onStyle,
                         Supplier<Component> message) {
    }

    /** What the window can do. */
    public record Actions(Runnable blank, Consumer<String> find, Consumer<Player> player,
                          Consumer<Player> removePlayer, Consumer<CatalogModel> model) {
    }

    private final Supplier<Players> players;
    private final Function<Player, LayerPicture> playerPicture;
    private final Supplier<LayerPicture> blankPicture;
    private final Models models;
    private final Actions actions;
    private final PlayerSearch search;

    /** @param onPoint told the start pointed at, null for none */
    public NewWindow(Supplier<Players> players, Function<Player, LayerPicture> playerPicture,
                     Supplier<LayerPicture> blankPicture, Models models, Actions actions,
                     Consumer<Start> onPoint, ModalWindow returnsTo) {
        super("window.mcskincreator.new", returnsTo, onPoint);
        this.players = players;
        this.playerPicture = playerPicture;
        this.blankPicture = blankPicture;
        this.models = models;
        this.actions = actions;
        this.search = new PlayerSearch(Component.translatable("new.mcskincreator.load"),
                Component.translatable("new.mcskincreator.load.tooltip"),
                () -> players.get().searching(), actions.find());
    }

    // ------------------------------------------------------------------ where things go

    /** The tops of everything in the body, worked out once for the three who ask. */
    private record Places(int blank, int playersHeading, int field, int underField, int playerGrid,
                          int modelsHeading, int chooser, int modelGrid, int bottom) {
    }

    private static int headingHeight(Canvas canvas) {
        return canvas.lineHeight() + Metrics.PAD_TIGHT;
    }

    private Places places(Canvas canvas, int top, int width) {
        Players shown = this.players.get();
        int blank = top + ImportWindow.proseHeight(canvas, notice(), width);
        int playersHeading = blank + BLANK_HEIGHT + Metrics.PAD * 2;
        int field = playersHeading + headingHeight(canvas);
        int underField = field + PlayerSearch.HEIGHT + Metrics.PAD;
        Component said = underField(shown);
        int playerGrid = underField + (said == null ? 0 : ImportWindow.proseHeight(canvas, said, width));
        int modelsHeading = playerGrid + PLAYER_GRID.height(canvas, width, shown.listed().size()) + Metrics.PAD;
        int chooser = modelsHeading + headingHeight(canvas);
        List<CatalogModel> listed = this.models.listed().get();
        int modelGrid = chooser + (hasStyles() ? Metrics.TAB_HEIGHT + Metrics.PAD : 0);
        Component message = this.models.message().get();
        int bottom = !listed.isEmpty() ? modelGrid + ModelsWindow.GRID.height(canvas, width, listed.size())
                : message != null ? modelGrid + ImportWindow.proseHeight(canvas, message, width)
                : hasStyles() ? modelGrid : modelsHeading;
        return new Places(blank, playersHeading, field, underField, playerGrid, modelsHeading, chooser,
                modelGrid, bottom);
    }

    private static Component notice() {
        return Component.translatable("new.mcskincreator.notice");
    }

    /** What is written under the field: what came of the last search, or what the list is for. */
    private static Component underField(Players shown) {
        Component notice = shown.notice();
        return notice == null && shown.listed().isEmpty()
                ? Component.translatable("new.mcskincreator.players_empty") : notice;
    }

    private boolean hasStyles() {
        return this.models.styles().get().size() > 1;
    }

    // ------------------------------------------------------------------ the window

    @Override
    protected int contentHeight(Canvas canvas) {
        return places(canvas, 0, bodyWidth()).bottom();
    }

    @Override
    protected void layoutBody(Canvas canvas, int left, int top, int width) {
        Places places = places(canvas, top, width);

        BlankRow blank = new BlankRow(this.blankPicture, this.actions.blank());
        blank.setBounds(left, places.blank(), width, BLANK_HEIGHT);
        addEntry(blank, new Blank());

        this.search.layout(canvas, left, places.field(), width).forEach(this::addBodyChild);
        List<Player> listed = this.players.get().listed();
        for (int index = 0; index < listed.size(); index++) {
            layoutPlayer(canvas, listed.get(index), index, left, places.playerGrid(), width);
        }

        if (hasStyles()) {
            Dropdown<SkinStyle> chooser = StyleChooser.of(this.models.styles().get(), this.models.style(),
                    this.models.onStyle(), bodyTop() + bodyHeight());
            chooser.setBounds(left, places.chooser(), width, Metrics.TAB_HEIGHT);
            addBodyChild(chooser);
        }
        List<CatalogModel> models = this.models.listed().get();
        for (int index = 0; index < models.size(); index++) {
            CatalogModel model = models.get(index);
            SkinGrid.Tile tile = ModelsWindow.tile(model, index, this.models.naming(), this.models.sprites(),
                    this.actions.model());
            ModelsWindow.GRID.place(canvas, tile, index, left, places.modelGrid(), width);
            addEntry(tile, new Model(model));
        }
    }

    private void layoutPlayer(Canvas canvas, Player player, int index, int left, int top, int width) {
        Component name = Component.literal(player.name());
        List<Component> tooltip = player.refusal() != null ? List.of(name, player.refusal())
                : player.choice() == null
                        ? List.of(name, Component.translatable("new.mcskincreator.player_reading"))
                        : List.of(name);
        SkinGrid.Tile tile = new SkinGrid.Tile(name, tooltip, () -> this.playerPicture.apply(player),
                () -> this.actions.player().accept(player));
        PLAYER_GRID.place(canvas, tile, index, left, top, width);

        PixelButton remove = new PixelButton(Component.literal("x"), PixelButton.Style.CROSS,
                () -> this.actions.removePlayer().accept(player))
                .withTooltip(Component.translatable("new.mcskincreator.remove.tooltip"));
        remove.setBounds(tile.x() + tile.width() - Metrics.CROSS, tile.y(), Metrics.CROSS, Metrics.CROSS);
        tile.setCorner(remove);
        addEntry(tile, player);
        addBodyChild(remove);
    }

    @Override
    protected void drawBody(Paint paint, int left, int top, int width) {
        Canvas canvas = paint.canvas();
        Places places = places(canvas, top, width);
        ImportWindow.prose(canvas, notice(), left, top, width, Palette.INK_MUTED);

        heading(canvas, "new.mcskincreator.players", left, places.playersHeading(), width);
        Players shown = this.players.get();
        Component said = underField(shown);
        if (said != null) {
            ImportWindow.prose(canvas, said, left, places.underField(), width,
                    shown.searching() ? Palette.INK
                            : shown.notice() == null ? Palette.INK_MUTED : Palette.INK_FAILURE);
        }

        Component message = this.models.listed().get().isEmpty() ? this.models.message().get() : null;
        if (message != null || hasStyles() || !this.models.listed().get().isEmpty()) {
            heading(canvas, "new.mcskincreator.models", left, places.modelsHeading(), width);
        }
        if (message != null) {
            ImportWindow.prose(canvas, message, left, places.modelGrid(), width, Palette.INK_MUTED);
        }
    }

    private static void heading(Canvas canvas, String key, int left, int top, int width) {
        Surface.rule(canvas, left, top - Metrics.PAD, width);
        canvas.text(Component.translatable(key), left, top, Palette.INK);
    }

    /** The plain body: one row rather than a portrait, since there is nothing on it to see. */
    private static final class BlankRow extends Element {
        private final Supplier<LayerPicture> picture;
        private final Runnable action;
        /** Whether the sentence did not fit, and is worth a tooltip. */
        private boolean cut;

        private BlankRow(Supplier<LayerPicture> picture, Runnable action) {
            this.picture = picture;
            this.action = action;
        }

        @Override
        public void draw(Paint paint) {
            Canvas canvas = paint.canvas();
            boolean hot = paint.hot(this);
            Surface.slot(canvas, this.x, this.y, this.width, this.height,
                    hot ? Palette.SLOT_HOVER : Palette.SLOT);
            int inset = Metrics.SLOT_INSET + Metrics.PAD_HAIR;
            LayerPicture front = this.picture.get();
            if (front != null) {
                Thumbnail.draw(canvas, front.sprites(), front.index(), ThumbCrop.ALL, this.x + inset,
                        this.y + inset, FrontSprite.WIDTH, FrontSprite.HEIGHT);
            }
            int textX = this.x + inset + FrontSprite.WIDTH + Metrics.PAD;
            int room = Math.max(0, this.x + this.width - inset - textX);
            int textY = this.y + (this.height - canvas.lineHeight() * 2 - Metrics.PAD_TIGHT) / 2;
            canvas.text(Component.literal(Marquee.cut(canvas,
                            Component.translatable("new.mcskincreator.blank").getString(), room)),
                    textX, textY, hot ? Palette.INK_HOVERED : Palette.INK);
            String note = Component.translatable("new.mcskincreator.blank.note").getString();
            this.cut = canvas.textWidth(note) > room;
            canvas.textFlat(Component.literal(Marquee.cut(canvas, note, room)), textX,
                    textY + canvas.lineHeight() + Metrics.PAD_TIGHT, Palette.INK_FAINT);
        }

        @Override
        public List<Component> tooltip() {
            return this.cut ? List.of(Component.translatable("new.mcskincreator.blank.note")) : List.of();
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
}
