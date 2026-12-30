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
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.rules.SkinRule;
import fr.clixmods.mcsc.mod.rules.SkinRules;
import fr.clixmods.mcsc.mod.skin.SkinThumbnails;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.Prose;
import fr.clixmods.mcsc.mod.ui.widget.Checkbox;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.SkinRow;
import net.minecraft.network.chat.Component;

/**
 * The player's rules: which skin is worn when, from the first asked to the last.
 *
 * <p>What nobody would guess is written over the list rather than left to a tooltip: the
 * change is seen by the player alone, unless they asked for more, see {@link Others}. Pointing at a rule shows its skin on the figure, see
 * {@link SideWindow}, and <em>Try</em> wears it in the world for a moment without waiting
 * for the night to fall.
 */
public class AutomaticSkinsWindow extends SideWindow<SavedSkin> {
    /** What can be done with the rules. */
    public record Actions(Runnable add, Consumer<SkinRule> edit, Consumer<SkinRule> tryOn, Runnable changed) {
    }

    /** The part about the other players, or null where no skin can be signed for them. */
    public interface Others {
        boolean shown();

        void show(boolean shown);

        /** How far their skins are, or null when there is nothing to say. */
        Component status();

        /** What the button does about it, or null for no button. */
        Component action();

        void act();
    }

    private final SkinRules rules;
    private final Others others;
    private final Supplier<SkinsWindow.Library> library;
    private final SkinThumbnails thumbnails;
    private final Supplier<SkinRule> worn;
    private final Predicate<String> failed;
    private final boolean inWorld;
    private final Actions actions;

    /**
     * @param worn    the rule worn at the moment, or null
     * @param failed  whether a skin, by its identifier, could not be made
     * @param inWorld whether there is a character to try a rule on
     */
    public AutomaticSkinsWindow(SkinRules rules, Others others, Supplier<SkinsWindow.Library> library, SkinThumbnails thumbnails,
                                Supplier<SkinRule> worn, Predicate<String> failed, boolean inWorld,
                                Actions actions, Consumer<SavedSkin> onPoint, ModalWindow returnsTo) {
        super("window.mcskincreator.automatic", returnsTo, onPoint);
        this.rules = rules;
        this.others = others;
        this.library = library;
        this.thumbnails = thumbnails;
        this.worn = worn;
        this.failed = failed;
        this.inWorld = inWorld;
        this.actions = actions;
    }

    private SavedSkin skin(SkinRule rule) {
        return this.library.get().skins().stream()
                .filter(skin -> skin.id().equals(rule.skinId())).findFirst().orElse(null);
    }

    // ------------------------------------------------------------------ the switch

    @Override
    protected int bandHeight(Canvas canvas, int width) {
        return (Metrics.CHECKBOX + Metrics.PAD) * (this.others == null ? 1 : 2);
    }

    @Override
    protected void layoutBand(Canvas canvas, int left, int top, int width) {
        Checkbox enabled = new Checkbox(Component.translatable("automatic.mcskincreator.enabled"),
                this.rules::enabled, on -> {
                    this.rules.setEnabled(on);
                    this.actions.changed().run();
                }).fit(canvas);
        enabled.setBounds(left, top, Math.min(width, enabled.width()), Metrics.CHECKBOX);
        addChild(enabled);
        if (this.others != null) {
            Checkbox shown = new Checkbox(Component.translatable("automatic.mcskincreator.shown"),
                    this.others::shown, this.others::show).fit(canvas);
            shown.setBounds(left, top + Metrics.CHECKBOX + Metrics.PAD, Math.min(width, shown.width()),
                    Metrics.CHECKBOX);
            addChild(shown);
        }
    }

    // ------------------------------------------------------------------ the list

    /** Who sees the change, how far that is, and how the list is read. */
    private List<Component> introduction() {
        List<Component> lines = new ArrayList<>();
        boolean shown = this.others != null && this.others.shown();
        lines.add(Component.translatable(shown ? "automatic.mcskincreator.who_others" : "automatic.mcskincreator.who"));
        if (shown && this.others.status() != null) {
            lines.add(this.others.status());
        }
        lines.add(Component.translatable("automatic.mcskincreator.order"));
        return lines;
    }

    private int introductionHeight(Canvas canvas, int width) {
        int height = 0;
        for (Component text : introduction()) {
            height += Prose.wrap(canvas, text, width).size() * (canvas.lineHeight() + 1)
                    + Metrics.PAD;
        }
        return height;
    }

    @Override
    protected int contentHeight(Canvas canvas) {
        int width = bodyWidth();
        int list = this.rules.rules().isEmpty()
                ? Prose.wrap(canvas, Component.translatable("automatic.mcskincreator.empty"), width).size()
                        * (canvas.lineHeight() + 1)
                : this.rules.rules().size() * (SkinRow.HEIGHT + Metrics.PAD_TIGHT);
        return introductionHeight(canvas, width) + list;
    }

    @Override
    protected void layoutBody(Canvas canvas, int left, int top, int width) {
        int cursorY = top + introductionHeight(canvas, width);
        boolean first = true;
        for (SkinRule rule : this.rules.rules()) {
            layoutRule(canvas, rule, first, left, cursorY, width);
            cursorY += SkinRow.HEIGHT + Metrics.PAD_TIGHT;
            first = false;
        }
    }

    private void layoutRule(Canvas canvas, SkinRule rule, boolean first, int left, int top, int width) {
        SavedSkin skin = skin(rule);
        boolean gone = skin == null && !this.library.get().loading();
        RuleRow row = new RuleRow(rule, skin, gone, () -> this.actions.edit().accept(rule));
        row.setBounds(left, top, width, SkinRow.HEIGHT);
        if (skin == null) {
            addBodyChild(row);
        } else {
            addEntry(row, skin);
        }

        PixelButton attempt = new PixelButton(Component.translatable("automatic.mcskincreator.try"),
                PixelButton.Style.NORMAL, () -> this.actions.tryOn().accept(rule));
        attempt.withTooltip(Component.translatable(this.inWorld
                ? "automatic.mcskincreator.try.tooltip" : "automatic.mcskincreator.try.no_world"));
        attempt.setEnabled(this.inWorld && skin != null);
        attempt.fit(canvas);
        row.place(attempt, row.textX(), row.actionsY(canvas));
        if (!first) {
            PixelButton up = new PixelButton(Component.translatable("automatic.mcskincreator.up"),
                    PixelButton.Style.NORMAL, () -> {
                        this.rules.moveUp(rule.id());
                        this.actions.changed().run();
                    });
            up.withTooltip(Component.translatable("automatic.mcskincreator.up.tooltip"));
            up.fit(canvas);
            row.place(up, attempt.x() + attempt.width() + Metrics.PAD_HAIR, row.actionsY(canvas));
        }

        PixelButton remove = new PixelButton(Component.literal("x"), PixelButton.Style.NORMAL, () -> {
            this.rules.remove(rule.id());
            this.actions.changed().run();
        });
        remove.withTooltip(Component.translatable("automatic.mcskincreator.remove.tooltip"));
        remove.fit(canvas);
        int right = left + width - Metrics.SLOT_INSET - Metrics.PAD_HAIR;
        row.place(remove, right - remove.width(), top + Metrics.SLOT_INSET + Metrics.PAD_HAIR);
        row.textRight = remove.x() - Metrics.PAD_HAIR;
    }

    @Override
    protected void drawBody(Paint paint, int left, int top, int width) {
        Canvas canvas = paint.canvas();
        int cursorY = top;
        List<Component> introduction = introduction();
        for (Component text : introduction) {
            int ink = text == introduction.get(introduction.size() - 1) ? Palette.INK_MUTED : Palette.INK;
            for (String line : Prose.wrap(canvas, text, width)) {
                canvas.text(Component.literal(line), left, cursorY, ink);
                cursorY += canvas.lineHeight() + 1;
            }
            cursorY += Metrics.PAD;
        }
        if (this.rules.rules().isEmpty()) {
            canvas.textWrapped(Component.translatable("automatic.mcskincreator.empty"), left, cursorY, width,
                    Palette.INK_FAINT);
        }
    }

    @Override
    protected List<PixelButton> footer(Canvas canvas, Runnable close) {
        List<PixelButton> buttons = new ArrayList<>();
        if (this.others != null && this.others.shown() && this.others.action() != null) {
            buttons.add(new PixelButton(this.others.action(), PixelButton.Style.NORMAL, this.others::act));
        }
        buttons.add(new PixelButton(Component.translatable("automatic.mcskincreator.add"),
                PixelButton.Style.PRIMARY, this.actions.add()));
        return buttons;
    }

    /** One rule: its skin, when it is worn, and its buttons under them. */
    private final class RuleRow extends SkinRow {
        private final SkinRule rule;
        private final boolean gone;
        private final List<PixelButton> buttons = new ArrayList<>();
        /** Where the name has to stop, before the cross on its line. */
        private int textRight = Integer.MAX_VALUE;

        private RuleRow(SkinRule rule, SavedSkin skin, boolean gone, Runnable onPress) {
            super(skin != null ? skin : new SavedSkin(rule.skinId(), gone
                    ? Component.translatable("automatic.mcskincreator.gone").getString() : "", 0, new JsonObject()),
                    AutomaticSkinsWindow.this.thumbnails, onPress);
            this.rule = rule;
            this.gone = gone;
            withTooltip(Component.translatable("automatic.mcskincreator.edit.tooltip"));
        }

        private void place(PixelButton button, int x, int y) {
            button.setBounds(x, y, button.width(), Metrics.BUTTON_HEIGHT_COMPACT);
            this.buttons.add(addBodyChild(button));
        }

        /** Asked every frame: on a server the game goes on behind the window. */
        @Override
        public void draw(Paint paint) {
            SkinRule now = AutomaticSkinsWindow.this.worn.get();
            boolean isWorn = now != null && now.id().equals(this.rule.id());
            Component when = ConditionText.of(this.rule.condition());
            setChosen(isWorn);
            if (this.gone || AutomaticSkinsWindow.this.failed.test(this.rule.skinId())) {
                withSubtitle(when, Palette.INK_FAILURE);
            } else {
                withSubtitle(when, isWorn ? Palette.LIME : Palette.INK_MUTED);
            }
            super.draw(paint);
        }

        @Override
        public List<Component> tooltip() {
            if (!this.gone && AutomaticSkinsWindow.this.failed.test(this.rule.skinId())) {
                return List.of(Component.translatable("automatic.mcskincreator.failed.tooltip"));
            }
            return super.tooltip();
        }

        @Override
        protected int textRight() {
            return Math.min(super.textRight(), this.textRight);
        }

        @Override
        protected int textY(Canvas canvas) {
            return this.y + (this.height - canvas.lineHeight() * 2 - Metrics.PAD_TIGHT * 2
                    - Metrics.BUTTON_HEIGHT_COMPACT) / 2;
        }

        private int actionsY(Canvas canvas) {
            return textY(canvas) + canvas.lineHeight() * 2 + Metrics.PAD_TIGHT * 2;
        }

        @Override
        public boolean mouseDown(double mouseX, double mouseY, int button) {
            // The buttons sit on top of the row, and the row is offered the press first.
            return this.buttons.stream().noneMatch(placed -> placed.contains(mouseX, mouseY))
                    && super.mouseDown(mouseX, mouseY, button);
        }
    }
}
