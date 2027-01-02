/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.util.function.Consumer;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.rules.RuleWardrobe;
import fr.clixmods.mcsc.mod.rules.SkinRule;
import fr.clixmods.mcsc.mod.rules.SkinRules;
import fr.clixmods.mcsc.mod.skin.SkinThumbnails;
import fr.clixmods.mcsc.mod.ui.window.AutomaticSkinsWindow;
import fr.clixmods.mcsc.mod.ui.window.ModalWindow;
import fr.clixmods.mcsc.mod.ui.window.SkinRuleWindow;
import fr.clixmods.mcsc.mod.ui.window.SkinsWindow;
import net.minecraft.client.Minecraft;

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
        this.host.open().accept(new AutomaticSkinsWindow(SkinRules.get(), this.host.library(),
                this.host.thumbnails(), RuleWardrobe::wornRule, RuleWardrobe::failed, this.client.player != null,
                new AutomaticSkinsWindow.Actions(() -> edit(null), this::edit, this::tryOn, this::changed),
                this.host.point(), this.host.window().get()));
    }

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
