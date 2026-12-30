/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.account.AccountSkin;
import fr.clixmods.mcsc.mod.account.SkinPreparation;
import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.rules.RuleWardrobe;
import fr.clixmods.mcsc.mod.rules.SkinRule;
import fr.clixmods.mcsc.mod.rules.SkinRules;
import fr.clixmods.mcsc.mod.skin.SkinThumbnails;
import fr.clixmods.mcsc.mod.ui.window.AutomaticSkinsWindow;
import fr.clixmods.mcsc.mod.ui.window.ConfirmWindow;
import fr.clixmods.mcsc.mod.ui.window.ModalWindow;
import fr.clixmods.mcsc.mod.ui.window.SkinRuleWindow;
import fr.clixmods.mcsc.mod.ui.window.SkinsWindow;
import fr.clixmods.mcsc.mod.ui.window.TextWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** The windows of the skins that change by themselves, for the editor to open from "My skins". */
final class AutomaticSkins {
    /**
     * What they need of the screen they are on.
     *
     * @param point  shows a saved skin on the figure, or the project again with null
     * @param window the window open now
     * @param chosen told the skin a rule was given
     */
    record Host(Supplier<SkinsWindow.Library> library, SkinThumbnails thumbnails, Consumer<SavedSkin> point,
                Supplier<ModalWindow> window, Consumer<ModalWindow> open, Runnable relayout,
                Consumer<String> chosen) {
    }

    private final Minecraft client;
    private final Host host;

    AutomaticSkins(Minecraft client, Host host) {
        this.client = client;
        this.host = host;
    }

    void open() {
        this.host.open().accept(new AutomaticSkinsWindow(SkinRules.get(),
                AccountSkin.available(this.client) ? this.others : null, this.host.library(), this.host.thumbnails(), RuleWardrobe::wornRule, RuleWardrobe::failed, this.client.player != null,
                new AutomaticSkinsWindow.Actions(() -> edit(null), this::edit, this::tryOn, this::changed),
                this.host.point(), this.host.window().get()));
    }

    // ------------------------------------------------------------------ the other players

    /** What the window last showed of it, to lay it out again when that changes. */
    private String seen = "";

    private final AutomaticSkinsWindow.Others others = new AutomaticSkinsWindow.Others() {
        @Override
        public boolean shown() {
            return SkinRules.get().shown();
        }

        @Override
        public void show(boolean shown) {
            if (shown) {
                askToShow();
            } else {
                SkinRules.get().setShown(false);
                SkinPreparation.stop();
                changed();
            }
        }

        @Override
        public Component status() {
            SkinPreparation.State state = SkinPreparation.state();
            return switch (state.stage()) {
                case PREPARING -> Component.translatable("automatic.mcskincreator.preparing",
                        Math.min(state.done() + 1, state.total()), state.total());
                case PUTTING_BACK -> Component.translatable("automatic.mcskincreator.putting_back");
                case IDLE -> idle(state);
            };
        }

        private Component idle(SkinPreparation.State state) {
            if (SkinPreparation.unfinished()) {
                return Component.translatable("automatic.mcskincreator.not_put_back");
            }
            int missing = RuleWardrobe.unsigned().size();
            if (state.problem() != SkinPreparation.Problem.NONE && missing > 0) {
                return Component.translatable("automatic.mcskincreator.problem."
                        + state.problem().name().toLowerCase(Locale.ROOT));
            }
            return missing == 0 ? null : Component.translatable("automatic.mcskincreator.missing", missing);
        }

        @Override
        public Component action() {
            if (SkinPreparation.state().stage() == SkinPreparation.Stage.PREPARING) {
                return Component.translatable("automatic.mcskincreator.stop");
            }
            if (SkinPreparation.running()) {
                return null;
            }
            if (SkinPreparation.unfinished()) {
                return Component.translatable("automatic.mcskincreator.put_back");
            }
            return RuleWardrobe.unsigned().isEmpty() ? null : Component.translatable("automatic.mcskincreator.prepare");
        }

        @Override
        public void act() {
            if (SkinPreparation.running()) {
                SkinPreparation.stop();
            } else if (SkinPreparation.unfinished()) {
                SkinPreparation.putBack(AutomaticSkins.this.client);
            } else {
                askToShow();
            }
        }
    };

    /** Says what having the skins signed does to the account, before it is done. */
    private void askToShow() {
        int missing = RuleWardrobe.unsigned().size();
        List<TextWindow.Line> lines = new ArrayList<>();
        lines.add(TextWindow.Line.of("show_others.mcskincreator.what"));
        lines.add(TextWindow.Line.of("show_others.mcskincreator.tells"));
        if (missing > 0) {
            // A minute between two skins, and one more for the player's own.
            lines.add(new TextWindow.Line(
                    Component.translatable("show_others.mcskincreator.account", missing, missing + 1), true));
        }
        this.host.open().accept(new ConfirmWindow("window.mcskincreator.show_others", lines,
                () -> Component.translatable(missing > 0
                        ? "show_others.mcskincreator.confirm_account" : "show_others.mcskincreator.confirm"),
                () -> true, () -> {
                    SkinRules.get().setShown(true);
                    if (missing > 0) {
                        SkinPreparation.start(this.client, RuleWardrobe.unsigned());
                    }
                    changed();
                }, this.host.window().get()));
    }

    /** A game that stopped while the skins were being signed left the account with one of them. */
    void offerToPutBack() {
        if (SkinPreparation.unfinished() && AccountSkin.available(this.client)) {
            this.host.open().accept(new ConfirmWindow("window.mcskincreator.put_back",
                    List.of(TextWindow.Line.of("automatic.mcskincreator.not_put_back")),
                    () -> Component.translatable("automatic.mcskincreator.put_back"), () -> true,
                    () -> SkinPreparation.putBack(this.client), null));
        }
    }

    /** Lays the window out again as the preparation goes on. */
    void tick(ModalWindow window) {
        if (!(window instanceof AutomaticSkinsWindow) || !this.others.shown()) {
            return;
        }
        Component status = this.others.status();
        Component action = this.others.action();
        String now = (status == null ? "" : status.getString()) + "|" + (action == null ? "" : action.getString());
        if (!now.equals(this.seen)) {
            this.seen = now;
            this.host.relayout().run();
        }
    }

    // ------------------------------------------------------------------ the rules

    private void edit(SkinRule rule) {
        this.host.open().accept(new SkinRuleWindow(rule, this.host.library(), this.host.thumbnails(),
                RuleWardrobe::exists, this.host.relayout(), saved -> {
                    SkinRules.get().put(saved);
                    this.host.chosen().accept(saved.skinId());
                    changed();
                }, this.host.point(), this.host.window().get()));
    }

    /** The skins are made as soon as the rules change, so they are there before they are needed. */
    private void changed() {
        RuleWardrobe.refresh();
        this.host.relayout().run();
    }

    /** Back to the game, where the character is: the editor would hide them, and pauses the world. */
    private void tryOn(SkinRule rule) {
        ScreenCompat.setScreen(this.client, null);
        RuleWardrobe.tryOn(rule);
    }
}
