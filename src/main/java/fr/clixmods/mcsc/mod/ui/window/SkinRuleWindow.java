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
import java.util.function.Predicate;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.rules.Condition;
import fr.clixmods.mcsc.mod.rules.SkinRule;
import fr.clixmods.mcsc.mod.skin.ProjectJson;
import fr.clixmods.mcsc.mod.skin.SkinThumbnails;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.SkinRow;
import fr.clixmods.mcsc.mod.ui.widget.Slider;
import net.minecraft.network.chat.Component;

/**
 * One rule: when, in the menus at the top, and which skin, in the list under them.
 *
 * <p>Nothing is kept until <em>Save</em>, which waits for a skin to be chosen: closing the
 * window leaves the rules as they were.
 */
public class SkinRuleWindow extends SideWindow<SavedSkin> {
    private final SkinRule edited;
    private final Supplier<SkinsWindow.Library> library;
    private final SkinThumbnails thumbnails;
    private final Predicate<Condition.Material> exists;
    private final Runnable relayout;
    private final Consumer<SkinRule> onSave;

    private Condition condition;
    private String skinId;

    /**
     * @param edited the rule to change, or null for a new one
     * @param exists whether the game has equipment made of a material
     */
    public SkinRuleWindow(SkinRule edited, Supplier<SkinsWindow.Library> library, SkinThumbnails thumbnails,
                          Predicate<Condition.Material> exists, Runnable relayout, Consumer<SkinRule> onSave,
                          Consumer<SavedSkin> onPoint, ModalWindow returnsTo) {
        super(edited == null ? "window.mcskincreator.rule_new" : "window.mcskincreator.rule", returnsTo, onPoint);
        this.edited = edited;
        this.library = library;
        this.thumbnails = thumbnails;
        this.exists = exists;
        this.relayout = relayout;
        this.onSave = onSave;
        this.condition = edited == null ? Condition.of(Condition.Kind.NIGHT) : edited.condition();
        this.skinId = edited == null ? null : edited.skinId();
    }

    private void change(Condition condition) {
        this.condition = condition;
        this.relayout.run();
    }

    // ------------------------------------------------------------------ when

    @Override
    protected int bandHeight(Canvas canvas, int width) {
        int details = this.condition.kind().hasAmount() ? Metrics.SLIDER_BAR + Metrics.PAD_HAIR
                : this.condition.kind() == Condition.Kind.WEARING ? Metrics.TAB_HEIGHT + Metrics.PAD_HAIR : 0;
        return Metrics.TAB_HEIGHT + details + Metrics.PAD;
    }

    @Override
    protected void layoutBand(Canvas canvas, int left, int top, int width) {
        menu(List.of(Condition.Kind.values()), ConditionText::kind, this.condition.kind(),
                kind -> change(new Condition(kind, this.condition.amount(), this.condition.piece(),
                        this.condition.material())), left, top, width);

        int detailTop = top + Metrics.TAB_HEIGHT + Metrics.PAD_HAIR;
        if (this.condition.kind().hasAmount()) {
            String label = "automatic.mcskincreator.when." + this.condition.kind().id() + ".amount";
            // Read back from the window: the condition is replaced at each step of a drag.
            Slider amount = new Slider(Component.translatable(label),
                    Condition.LEAST, Condition.MOST, () -> this.condition.amount(),
                    value -> this.condition = this.condition.withAmount(value),
                    value -> Component.literal(String.valueOf(value)), () -> { }, () -> { });
            amount.setBounds(left, detailTop, width, Metrics.SLIDER_BAR);
            addChild(amount);
        } else if (this.condition.kind() == Condition.Kind.WEARING) {
            int half = (width - Metrics.PAD_HAIR) / 2;
            menu(List.of(Condition.Piece.values()), ConditionText::piece, this.condition.piece(),
                    piece -> change(this.condition.withPiece(piece)), left, detailTop, half);
            menu(List.of(Condition.Material.values()).stream().filter(this.exists).toList(),
                    ConditionText::material, this.condition.material(),
                    material -> change(this.condition.withMaterial(material)),
                    left + width - half, detailTop, half);
        }
    }

    private <T> void menu(List<T> options, java.util.function.Function<T, Component> naming, T chosen,
                          Consumer<T> onChoose, int left, int top, int width) {
        Dropdown<T> menu = new Dropdown<>(options, naming, () -> chosen, onChoose, any -> true)
                .inScreen(screenHeight());
        menu.setBounds(left, top, width, Metrics.TAB_HEIGHT);
        addChild(menu);
    }

    // ------------------------------------------------------------------ which skin

    /** The skins that can be worn: a project with nothing on it yet is not one. */
    private List<SavedSkin> skins() {
        return this.library.get().skins().stream()
                .filter(skin -> ProjectJson.layerCount(skin.data()) > 0).toList();
    }

    private static int headingHeight(Canvas canvas) {
        return canvas.lineHeight() + Metrics.PAD_TIGHT;
    }

    @Override
    protected int contentHeight(Canvas canvas) {
        return headingHeight(canvas)
                + Math.max(canvas.lineHeight() * 2, skins().size() * (SkinRow.HEIGHT + Metrics.PAD_TIGHT));
    }

    @Override
    protected void layoutBody(Canvas canvas, int left, int top, int width) {
        int cursorY = top + headingHeight(canvas);
        for (SavedSkin skin : skins()) {
            boolean chosen = skin.id().equals(this.skinId);
            SkinRow row = new SkinRow(skin, this.thumbnails, () -> {
                this.skinId = skin.id();
                this.relayout.run();
            });
            row.setChosen(chosen);
            if (chosen) {
                row.withSubtitle(Component.translatable("automatic.mcskincreator.chosen"), Palette.LIME);
            }
            row.withTooltip(Component.translatable("automatic.mcskincreator.choose.tooltip"));
            row.setBounds(left, cursorY, width, SkinRow.HEIGHT);
            addEntry(row, skin);
            cursorY += SkinRow.HEIGHT + Metrics.PAD_TIGHT;
        }
    }

    @Override
    protected void drawBody(Paint paint, int left, int top, int width) {
        Canvas canvas = paint.canvas();
        canvas.text(Component.translatable("automatic.mcskincreator.wear"), left, top, Palette.INK);
        if (skins().isEmpty()) {
            SkinsWindow.Library state = this.library.get();
            boolean failed = !state.failure().getString().isEmpty();
            canvas.textWrapped(failed ? state.failure() : Component.translatable(state.loading()
                            ? "skins.mcskincreator.loading" : "skins.mcskincreator.empty"),
                    left, top + headingHeight(canvas), width, failed ? Palette.INK_FAILURE : Palette.INK_FAINT);
        }
    }

    @Override
    protected List<PixelButton> footer(Canvas canvas, Runnable close) {
        PixelButton save = new PixelButton(Component.translatable("automatic.mcskincreator.save"),
                PixelButton.Style.PRIMARY, () -> {
                    this.onSave.accept(this.edited == null
                            ? SkinRule.create(this.condition, this.skinId)
                            : new SkinRule(this.edited.id(), this.condition, this.skinId));
                    close.run();
                });
        save.setEnabled(skins().stream().anyMatch(skin -> skin.id().equals(this.skinId)));
        return List.of(save);
    }
}
