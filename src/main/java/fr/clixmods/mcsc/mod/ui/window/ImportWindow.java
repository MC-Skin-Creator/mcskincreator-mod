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
import fr.clixmods.mcsc.mod.skin.FrontSprite;
import fr.clixmods.mcsc.mod.skin.LayerPicture;
import fr.clixmods.mcsc.mod.skin.SkinImport;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.Prose;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.Thumbnail;
import net.minecraft.network.chat.Component;

/**
 * Importing a skin made elsewhere: finding the file, then saying what to do with it.
 *
 * <p>The file is dropped on the editor, or picked from the list of what is in the import
 * folder. The mod opens no file dialog: the two the game ships are not on the same
 * versions, and a dialog of the system opens behind a full-screen game.
 *
 * <p>Once a file is read the window shows it, with the arms it was taken to have, which the
 * player can correct since a skin file does not say. Then it is one of two things: a new
 * skin of its own, or one more layer on the stack.
 */
public class ImportWindow extends ModalWindow {
    /** Whole pixels per texel of the picture. */
    private static final int PICTURE_SCALE = 3;
    private static final int PICTURE_WIDTH = FrontSprite.WIDTH * PICTURE_SCALE + Metrics.SLOT_INSET * 2;
    private static final int PICTURE_HEIGHT = FrontSprite.HEIGHT * PICTURE_SCALE + Metrics.SLOT_INSET * 2;

    /** A file that was read, and the arms chosen for it. */
    public record Choice(String name, SkinImport.Texture texture, SkinModel model) {
    }

    /**
     * What the window has to show right now.
     *
     * @param files   the images waiting in the import folder
     * @param refusal why the last file was not taken, or null
     * @param choice  the file that was, or null while there is none
     */
    public record State(List<Path> files, Component refusal, Choice choice) {
    }

    public record Actions(Consumer<Path> pick, Runnable openFolder, Consumer<SkinModel> model,
                          Runnable back, Runnable asLayer, Runnable asSkin) {
    }

    private final Supplier<State> state;
    private final Supplier<LayerPicture> picture;
    private final Actions actions;

    /** @param picture the front view of the chosen file, which may be null */
    public ImportWindow(Supplier<State> state, Supplier<LayerPicture> picture, Actions actions,
                        ModalWindow returnsTo) {
        super("window.mcskincreator.import", returnsTo);
        this.state = state;
        this.picture = picture;
        this.actions = actions;
    }

    // ------------------------------------------------------------------ finding the file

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

    /** Everything above the files. */
    private static int introHeight(Canvas canvas, State shown, int width) {
        int height = proseHeight(canvas, Component.translatable("import.mcskincreator.body"), width)
                + proseHeight(canvas, filesHeading(shown), width);
        return shown.refusal() == null ? height : height + proseHeight(canvas, shown.refusal(), width);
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
                + proseHeight(canvas, Component.translatable("import.mcskincreator.arms_note"), width);
    }

    @Override
    protected void layoutBody(Canvas canvas, int left, int top, int width) {
        State shown = this.state.get();
        if (shown.choice() == null) {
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
            int cursorY = prose(canvas, Component.translatable("import.mcskincreator.body"),
                    left, top, width, Palette.INK_MUTED);
            if (shown.refusal() != null) {
                cursorY = prose(canvas, shown.refusal(), left, cursorY, width, Palette.INK_FAILURE);
            }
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
        prose(canvas, Component.translatable("import.mcskincreator.arms_note"), detailLeft,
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
