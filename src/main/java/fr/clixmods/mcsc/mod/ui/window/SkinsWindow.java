/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.skin.SkinThumbnails;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.SkinRow;
import net.minecraft.network.chat.Component;

/**
 * The player's library: the skins kept on this machine, and what can be done with them.
 *
 * <p>Every entry is a project, and every project is one entry: nothing in the editor
 * files a second copy behind the player's back. The list comes most recently changed
 * first, and the picture on each row is the one kept beside that skin. Nothing is recomposed
 * to draw this window.
 *
 * <p>Pointing at a row shows its skin on the figure, see {@link SideWindow}.
 *
 * <p>A row is opened by clicking it. Its actions sit on it, drawn at rest rather
 * than revealed on hover — what can be pressed is visible, and a removal that can be
 * reached without being seen is how a skin goes missing: rename, duplicate, and the
 * cross that removes it. Duplicating is how a version is put aside before it is edited
 * further.
 *
 * <p>One row is the project in progress — the skin on the editor right now, which
 * follows the editing. It says so in place of its date, and it has no cross: there is
 * always a project in progress, and removing the one being edited would pull the stack
 * out from under the editor.
 */
public class SkinsWindow extends SideWindow<SavedSkin> {
    private static final int ROW = SkinRow.HEIGHT;

    private static final DateTimeFormatter CHANGED = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * What the window has to show right now.
     *
     * @param failure what went wrong, empty while nothing has. It stays on screen for
     *                as long as the problem lasts, where a notification would have gone
     *                — this is where one looks to find out what is still wrong.
     */
    public record Library(List<SavedSkin> skins, boolean loading, Component failure) {
        public static final Library LOADING = new Library(List.of(), true, Component.empty());
    }

    private final Supplier<Library> library;
    private final Supplier<String> currentId;
    private final SkinThumbnails thumbnails;
    private final Consumer<SavedSkin> onOpen;
    private final Consumer<SavedSkin> onRename;
    private final Consumer<SavedSkin> onDuplicate;
    private final Consumer<SavedSkin> onDelete;
    private final Runnable onNew;
    private final Runnable onImport;
    private final Runnable onSaveFile;

    /** What each row, and the footer, can do. */
    public record Actions(Consumer<SavedSkin> open, Consumer<SavedSkin> rename,
                          Consumer<SavedSkin> duplicate, Consumer<SavedSkin> delete,
                          Runnable startNew, Runnable importSkin, Runnable saveFile) {
    }

    /**
     * @param currentId the identifier of the project in progress, or null while there
     *                  is none yet
     * @param onPoint   told the skin pointed at, null for none
     */
    public SkinsWindow(Supplier<Library> library, Supplier<String> currentId, SkinThumbnails thumbnails,
                       Actions actions, Consumer<SavedSkin> onPoint) {
        super("window.mcskincreator.skins", null, onPoint);
        this.library = library;
        this.currentId = currentId;
        this.thumbnails = thumbnails;
        this.onOpen = actions.open();
        this.onRename = actions.rename();
        this.onDuplicate = actions.duplicate();
        this.onDelete = actions.delete();
        this.onNew = actions.startNew();
        this.onImport = actions.importSkin();
        this.onSaveFile = actions.saveFile();
    }

    private List<SavedSkin> skins() {
        return this.library.get().skins();
    }

    @Override
    protected int contentHeight(Canvas canvas) {
        List<SavedSkin> skins = skins();
        if (skins.isEmpty()) {
            return canvas.lineHeight() + Metrics.PAD * 2;
        }
        return skins.size() * (ROW + Metrics.PAD_TIGHT);
    }

    @Override
    protected void layoutBody(Canvas canvas, int left, int top, int width) {
        int cursorY = top;
        String current = this.currentId.get();
        for (SavedSkin skin : skins()) {
            boolean inProgress = skin.id().equals(current);
            LibraryRow row = new LibraryRow(skin, inProgress, this.thumbnails, this.onOpen);
            row.setBounds(left, cursorY, width, ROW);
            addEntry(row, skin);

            // Under the name rather than beside it: the window is a column, and a name
            // sharing one line with the buttons had no room left in it.
            PixelButton rename = new PixelButton(Component.translatable("skins.mcskincreator.rename"),
                    PixelButton.Style.NORMAL, () -> this.onRename.accept(skin));
            rename.withTooltip(Component.translatable("skins.mcskincreator.rename.tooltip"));
            PixelButton duplicate = new PixelButton(Component.translatable("skins.mcskincreator.duplicate"),
                    PixelButton.Style.NORMAL, () -> this.onDuplicate.accept(skin));
            duplicate.withTooltip(Component.translatable("skins.mcskincreator.duplicate.tooltip"));
            int right = left + width - Metrics.SLOT_INSET - Metrics.PAD_HAIR;
            int room = Math.max(2, right - row.textX() - Metrics.PAD_HAIR);
            rename.fit(canvas);
            duplicate.fit(canvas);
            if (rename.width() + duplicate.width() > room) {
                rename.fitWithin(canvas, room / 2);
                duplicate.fitWithin(canvas, room / 2);
            }
            place(row, rename, row.textX(), row.actionsY(canvas));
            place(row, duplicate, rename.x() + rename.width() + Metrics.PAD_HAIR, row.actionsY(canvas));

            // The cross alone in the corner, away from the two that cost nothing. The
            // project in progress has none: there is always one, and it is the one on
            // the editor.
            if (!inProgress) {
                PixelButton delete = new PixelButton(Component.literal("x"), PixelButton.Style.NORMAL,
                        () -> this.onDelete.accept(skin));
                delete.withTooltip(Component.translatable("skins.mcskincreator.delete.tooltip"));
                delete.fit(canvas);
                place(row, delete, right - delete.width(), cursorY + Metrics.SLOT_INSET + Metrics.PAD_HAIR);
                row.setTextRight(delete.x());
            }

            cursorY += ROW + Metrics.PAD_TIGHT;
        }
    }

    private void place(LibraryRow row, PixelButton action, int x, int y) {
        action.setBounds(x, y, action.width(), Metrics.BUTTON_HEIGHT_COMPACT);
        row.actions.add(addBodyChild(action));
    }

    @Override
    protected void drawBody(Paint paint, int left, int top, int width) {
        Library state = this.library.get();
        if (!state.skins().isEmpty()) {
            // The rows are children, so the window draws them with everything else.
            return;
        }
        Component message = !state.failure().getString().isEmpty()
                ? state.failure()
                : Component.translatable(state.loading()
                        ? "skins.mcskincreator.loading"
                        : "skins.mcskincreator.empty");
        paint.canvas().textWrapped(message, left, top + Metrics.PAD, width,
                state.failure().getString().isEmpty() ? Palette.INK_MUTED : Palette.INK_FAILURE);
    }

    @Override
    protected List<PixelButton> footer(Canvas canvas, Runnable close) {
        return List.of(new PixelButton(Component.translatable("skins.mcskincreator.save_file"),
                PixelButton.Style.NORMAL, this.onSaveFile)
                .withTooltip(Component.translatable("skins.mcskincreator.save_file.tooltip")),
                new PixelButton(Component.translatable("skins.mcskincreator.import"),
                PixelButton.Style.NORMAL, this.onImport)
                .withTooltip(Component.translatable("skins.mcskincreator.import.tooltip")),
                new PixelButton(Component.translatable("skins.mcskincreator.new"),
                PixelButton.Style.PRIMARY, () -> {
                    this.onNew.run();
                    close.run();
                }));
    }

    /**
     * When the entry last changed, to the minute: two versions of the same skin
     * edited on the same day are exactly the ones this has to tell apart.
     *
     * <p>Written the one way that reads the same in every language, since this is a
     * date the mod prints itself rather than a sentence it can translate.
     */
    private static String changed(long at) {
        if (at <= 0) {
            return "";
        }
        return CHANGED.format(Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()));
    }

    /** One entry: its picture, its name, when it last changed, and the buttons under them. */
    private static final class LibraryRow extends SkinRow {
        /** The buttons sitting on the row, whose presses are theirs and not the row's. */
        private final List<PixelButton> actions = new ArrayList<>();
        /** Where the name has to stop, when the cross is on its line. */
        private int textRight = Integer.MAX_VALUE;

        private LibraryRow(SavedSkin skin, boolean inProgress, SkinThumbnails thumbnails,
                           Consumer<SavedSkin> onOpen) {
            super(skin, thumbnails, () -> onOpen.accept(skin));
            if (inProgress) {
                withSubtitle(Component.translatable("skins.mcskincreator.in_progress"), Palette.LIME);
                withTooltip(Component.translatable("skins.mcskincreator.in_progress.tooltip"));
            } else {
                withSubtitle(Component.literal(changed(skin.at())), Palette.INK_FAINT);
                withTooltip(Component.translatable("skins.mcskincreator.open.tooltip"));
            }
        }

        void setTextRight(int textRight) {
            this.textRight = textRight - Metrics.PAD_HAIR;
        }

        @Override
        protected int textRight() {
            return Math.min(super.textRight(), this.textRight);
        }

        /** The name, the date and the buttons, as one block centred in the row. */
        @Override
        protected int textY(Canvas canvas) {
            return this.y + (this.height - canvas.lineHeight() * 2 - Metrics.PAD_TIGHT * 2
                    - Metrics.BUTTON_HEIGHT_COMPACT) / 2;
        }

        int actionsY(Canvas canvas) {
            return textY(canvas) + canvas.lineHeight() * 2 + Metrics.PAD_TIGHT * 2;
        }

        @Override
        public boolean mouseDown(double mouseX, double mouseY, int button) {
            // The buttons sit on top of the row, and the row is offered the press first.
            return this.actions.stream().noneMatch(action -> action.contains(mouseX, mouseY))
                    && super.mouseDown(mouseX, mouseY, button);
        }
    }
}
