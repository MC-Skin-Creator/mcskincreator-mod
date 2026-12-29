/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.catalog.ThumbCrop;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.skin.FrontSprite;
import fr.clixmods.mcsc.mod.skin.LayerPicture;
import fr.clixmods.mcsc.mod.skin.SkinImport;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.Prose;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.TextInput;
import fr.clixmods.mcsc.mod.ui.widget.Thumbnail;
import net.minecraft.network.chat.Component;

/**
 * Importing a skin made elsewhere: finding it, then saying what to do with it.
 *
 * <p>It is either a player's, looked up by their name, their UUID or the address of an
 * image, or a file's. The file is dropped on the editor, or picked from the list of what is in the import
 * folder. The mod opens no file dialog: the two the game ships are not on the same
 * versions, and a dialog of the system opens behind a full-screen game.
 *
 * <p>Once a skin is read the window shows it, with the arms it was taken to have, which the
 * player can correct since a skin file does not say. A player's own profile does. Then it is one of two things: a new
 * skin of its own, or one more layer on the stack.
 */
public class ImportWindow extends ModalWindow {
    /** Whole pixels per texel of the picture. */
    private static final int PICTURE_SCALE = 3;
    private static final int PICTURE_WIDTH = FrontSprite.WIDTH * PICTURE_SCALE + Metrics.SLOT_INSET * 2;
    private static final int PICTURE_HEIGHT = FrontSprite.HEIGHT * PICTURE_SCALE + Metrics.SLOT_INSET * 2;

    /** The longest query: the address of an image, and then some. */
    private static final int MAX_QUERY_CHARS = 300;

    /**
     * A skin that was read, and the arms chosen for it.
     *
     * @param player whether it is a player's, found under {@code name}: its arms are then
     *               known rather than guessed, and its layer carries that name
     */
    public record Choice(String name, SkinImport.Texture texture, SkinModel model, boolean player) {
        /** The layer this skin becomes. */
        public PaintLayer layer() {
            return this.player
                    ? PaintLayer.ofPlayer(this.name, this.texture.pixels())
                    : PaintLayer.imported(this.texture.pixels());
        }
    }

    /**
     * What the window has to show right now.
     *
     * @param files     the images waiting in the import folder
     * @param searching whether a player's skin is being looked up
     * @param refusal   why the last skin was not taken, or null
     * @param choice    the one that was, or null while there is none
     */
    public record State(List<Path> files, boolean searching, Component refusal, Choice choice) {
        /** What the last thing asked for has come to, or null when there is nothing to say. */
        private Component notice() {
            return this.searching ? Component.translatable("import.mcskincreator.searching") : this.refusal;
        }
    }

    public record Actions(Consumer<String> find, Consumer<Path> pick, Runnable openFolder, Consumer<SkinModel> model,
                          Runnable back, Runnable asLayer, Runnable asSkin) {
    }

    private final Supplier<State> state;
    private final Supplier<LayerPicture> picture;
    private final Actions actions;
    private final TextInput query;

    /** @param picture the front view of the chosen skin, which may be null */
    public ImportWindow(Supplier<State> state, Supplier<LayerPicture> picture, Actions actions,
                        ModalWindow returnsTo) {
        super("window.mcskincreator.import", returnsTo);
        this.state = state;
        this.picture = picture;
        this.actions = actions;
        this.query = new TextInput(Component.translatable("import.mcskincreator.player_placeholder"),
                MAX_QUERY_CHARS, typed -> {
                }).onEnter(this::find);
        this.query.takeFocus();
    }

    // ------------------------------------------------------------------ finding the skin

    private void find() {
        if (!this.query.value().isBlank() && !this.state.get().searching()) {
            this.actions.find().accept(this.query.value());
        }
    }

    @Override
    public Element initialFocus() {
        return this.state.get().choice() == null ? this.query : null;
    }

    private static int rowHeight() {
        return Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD_HAIR;
    }

    private static int proseHeight(Canvas canvas, Component text, int width) {
        return Prose.wrap(canvas, text, width).size() * (canvas.lineHeight() + 1) + Metrics.PAD;
    }

    /** Draws a paragraph and returns where the next thing goes. */
    private static int prose(Canvas canvas, Component text, int left, int top, int width, int ink) {
        int cursorY = top;
        for (String row : Prose.wrap(canvas, text, width)) {
            canvas.text(Component.literal(row), left, cursorY, ink);
            cursorY += canvas.lineHeight() + 1;
        }
        return cursorY + Metrics.PAD;
    }

    /** The heading over the files, or what stands for them when there are none. */
    private static Component filesHeading(State shown) {
        return Component.translatable(shown.files().isEmpty()
                ? "import.mcskincreator.folder_empty"
                : "import.mcskincreator.folder_files");
    }

    /** The sentence over the field. */
    private static int playerHeight(Canvas canvas, int width) {
        return proseHeight(canvas, Component.translatable("import.mcskincreator.player_body"), width);
    }

    /** Everything above the files. */
    private static int introHeight(Canvas canvas, State shown, int width) {
        int height = playerHeight(canvas, width) + Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD
                + proseHeight(canvas, Component.translatable("import.mcskincreator.body"), width)
                + proseHeight(canvas, filesHeading(shown), width);
        return shown.notice() == null ? height : height + proseHeight(canvas, shown.notice(), width);
    }

    // ------------------------------------------------------------------ the window

    @Override
    protected int contentHeight(Canvas canvas) {
        State shown = this.state.get();
        if (shown.choice() == null) {
            return introHeight(canvas, shown, bodyWidth()) + shown.files().size() * rowHeight();
        }
        return Math.max(PICTURE_HEIGHT, detailHeight(canvas, shown.choice(), detailWidth(bodyWidth())));
    }

    private static int detailWidth(int width) {
        return width - PICTURE_WIDTH - Metrics.PAD;
    }

    /** What the file's size says of it. */
    private static Component sizeLine(Choice choice) {
        SkinImport.Texture texture = choice.texture();
        String key = "import.mcskincreator.size"
                + (texture.reduced() ? "_reduced" : "") + (texture.legacy() ? "_legacy" : "");
        return Component.translatable(key, texture.width(), texture.height());
    }

    private static int armsTop(Canvas canvas, Choice choice, int width) {
        return canvas.lineHeight() + Metrics.PAD + proseHeight(canvas, sizeLine(choice), width);
    }

    private static int detailHeight(Canvas canvas, Choice choice, int width) {
        return armsTop(canvas, choice, width) + canvas.lineHeight() + Metrics.PAD_TIGHT
                + Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD
                + proseHeight(canvas, armsNote(choice), width);
    }

    private static Component armsNote(Choice choice) {
        return Component.translatable(choice.player()
                ? "import.mcskincreator.arms_note_player"
                : "import.mcskincreator.arms_note");
    }

    @Override
    protected void layoutBody(Canvas canvas, int left, int top, int width) {
        State shown = this.state.get();
        if (shown.choice() == null) {
            PixelButton find = new PixelButton(Component.translatable("import.mcskincreator.find"),
                    PixelButton.Style.NORMAL, this::find);
            find.withTooltip(Component.translatable("import.mcskincreator.find.tooltip"));
            find.setEnabled(!shown.searching());
            find.fit(canvas);
            int fieldTop = top + playerHeight(canvas, width);
            int fieldWidth = width - find.width() - Metrics.PAD_HAIR;
            this.query.setBounds(left, fieldTop, fieldWidth, Metrics.BUTTON_HEIGHT_COMPACT);
            addBodyChild(this.query);
            find.setBounds(left + fieldWidth + Metrics.PAD_HAIR, fieldTop, find.width(),
                    Metrics.BUTTON_HEIGHT_COMPACT);
            addBodyChild(find);

            int cursorY = top + introHeight(canvas, shown, width);
            for (Path file : shown.files()) {
                PixelButton button = new PixelButton(Component.literal(file.getFileName().toString()),
                        PixelButton.Style.NORMAL, () -> this.actions.pick().accept(file));
                button.setBounds(left, cursorY, width, Metrics.BUTTON_HEIGHT_COMPACT);
                addBodyChild(button);
                cursorY += rowHeight();
            }
            return;
        }

        int detailLeft = left + PICTURE_WIDTH + Metrics.PAD;
        int cursorX = detailLeft;
        int cursorY = top + armsTop(canvas, shown.choice(), detailWidth(width))
                + canvas.lineHeight() + Metrics.PAD_TIGHT;
        for (SkinModel model : List.of(SkinModel.WIDE, SkinModel.SLIM)) {
            String key = model.slim() ? "model.mcskincreator.slim" : "model.mcskincreator.classic";
            PixelButton button = new PixelButton(Component.translatable(key), PixelButton.Style.TAB,
                    () -> this.actions.model().accept(model));
            button.withTooltip(Component.translatable(key + ".tooltip"));
            button.setActive(model == shown.choice().model());
            button.fit(canvas);
            button.setBounds(cursorX, cursorY, button.width(), Metrics.BUTTON_HEIGHT_COMPACT);
            addBodyChild(button);
            cursorX += button.width() + Metrics.PAD_HAIR;
        }
    }

    @Override
    protected void drawBody(Paint paint, int left, int top, int width) {
        Canvas canvas = paint.canvas();
        State shown = this.state.get();
        if (shown.choice() == null) {
            int cursorY = prose(canvas, Component.translatable("import.mcskincreator.player_body"),
                    left, top, width, Palette.INK_MUTED) + Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD;
            // Between the two ways in, so it is next to whichever was used.
            if (shown.notice() != null) {
                cursorY = prose(canvas, shown.notice(), left, cursorY, width,
                        shown.searching() ? Palette.INK : Palette.INK_FAILURE);
            }
            cursorY = prose(canvas, Component.translatable("import.mcskincreator.body"),
                    left, cursorY, width, Palette.INK_MUTED);
            prose(canvas, filesHeading(shown), left, cursorY, width, Palette.INK);
            return;
        }

        Surface.slot(canvas, left, top, PICTURE_WIDTH, PICTURE_HEIGHT);
        int inset = Metrics.SLOT_INSET;
        Surface.checker(canvas, left + inset, top + inset,
                PICTURE_WIDTH - inset * 2, PICTURE_HEIGHT - inset * 2);
        LayerPicture front = this.picture.get();
        if (front != null) {
            Thumbnail.draw(canvas, front.sprites(), front.index(), ThumbCrop.ALL, left + inset, top + inset,
                    PICTURE_WIDTH - inset * 2, PICTURE_HEIGHT - inset * 2);
        }

        Choice choice = shown.choice();
        int detailLeft = left + PICTURE_WIDTH + Metrics.PAD;
        int room = detailWidth(width);
        canvas.text(Component.literal(Marquee.cut(canvas, choice.name(), room)), detailLeft, top, Palette.INK);
        prose(canvas, sizeLine(choice), detailLeft, top + canvas.lineHeight() + Metrics.PAD, room,
                Palette.INK_MUTED);
        int armsY = top + armsTop(canvas, choice, room);
        canvas.text(Component.translatable("import.mcskincreator.arms"), detailLeft, armsY, Palette.INK);
        prose(canvas, armsNote(choice), detailLeft,
                armsY + canvas.lineHeight() + Metrics.PAD_TIGHT + Metrics.BUTTON_HEIGHT_COMPACT + Metrics.PAD,
                room, Palette.INK_MUTED);
    }

    @Override
    protected List<PixelButton> footer(Canvas canvas, Runnable close) {
        if (this.state.get().choice() == null) {
            return List.of(new PixelButton(Component.translatable("import.mcskincreator.open_folder"),
                    PixelButton.Style.NORMAL, this.actions.openFolder())
                    .withTooltip(Component.translatable("import.mcskincreator.open_folder.tooltip")));
        }
        return List.of(
                new PixelButton(Component.translatable("import.mcskincreator.back"),
                        PixelButton.Style.NORMAL, this.actions.back()),
                new PixelButton(Component.translatable("import.mcskincreator.as_layer"),
                        PixelButton.Style.NORMAL, this.actions.asLayer())
                        .withTooltip(Component.translatable("import.mcskincreator.as_layer.tooltip")),
                new PixelButton(Component.translatable("import.mcskincreator.as_skin"),
                        PixelButton.Style.PRIMARY, this.actions.asSkin())
                        .withTooltip(Component.translatable("import.mcskincreator.as_skin.tooltip")));
    }
}
