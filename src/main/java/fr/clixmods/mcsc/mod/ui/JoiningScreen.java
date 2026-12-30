/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.util.Locale;

import fr.clixmods.mcsc.mod.joining.Dressing;
//? if <1.20.2 {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The moment between choosing a server and connecting to it, while the skin chosen for it
 * goes to the account.
 *
 * <p>It stands just before the game's own connection screen and looks like it: the game's
 * ground, its text and its buttons, not the editor's. The wait is short, it says how long it
 * can last at most, and there are two ways out of it: join as one is, or do not join.
 */
final class JoiningScreen extends Screen {
    private static final int BUTTON_WIDTH = 200;
    private static final int BUTTON_HEIGHT = 20;
    private static final int GAP = 4;

    private final Screen parent;
    private final String server;
    private final Dressing dressing;
    private final Runnable connect;

    private StringWidget countdown;
    private boolean left;

    JoiningScreen(Screen parent, String server, Dressing dressing, Runnable connect) {
        super(Component.translatable("joining.mcskincreator.title"));
        this.parent = parent;
        this.server = server;
        this.dressing = dressing;
        this.connect = connect;
    }

    @Override
    protected void init() {
        int middle = this.height / 2;
        line(this.title, middle - 50);
        line(Component.literal(this.font.plainSubstrByWidth(this.server, this.width / 2)), middle - 36);
        this.countdown = line(remaining(), middle - 18);

        int x = (this.width - BUTTON_WIDTH) / 2;
        addRenderableWidget(Button.builder(Component.translatable("joining.mcskincreator.now"), pressed -> {
            this.dressing.giveUp();
            join();
        }).bounds(x, middle + 6, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, pressed -> onClose())
                .bounds(x, middle + 6 + BUTTON_HEIGHT + GAP, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private StringWidget line(Component text, int y) {
        StringWidget line = addRenderableWidget(new StringWidget(text, this.font));
        line.setPosition((this.width - line.getWidth()) / 2, y);
        return line;
    }

    private Component remaining() {
        return Component.translatable("joining.mcskincreator.remaining", this.dressing.secondsLeft());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.left) {
            return;
        }
        if (this.dressing.outcome() == null && this.dressing.overdue()) {
            this.dressing.giveUp();
        }
        Dressing.Outcome outcome = this.dressing.outcome();
        if (outcome == null) {
            centre(this.countdown, remaining());
            return;
        }
        if (!outcome.dressed()) {
            JoinGate.say(this.minecraft, outcome.name().toLowerCase(Locale.ROOT));
        }
        join();
    }

    private void centre(AbstractWidget line, Component text) {
        line.setMessage(text);
        line.setWidth(this.font.width(text));
        line.setX((this.width - line.getWidth()) / 2);
    }

    private void join() {
        if (!this.left) {
            this.left = true;
            this.connect.run();
        }
    }

    /** Escape and <em>Cancel</em>: not joining, back where the player came from. */
    @Override
    public void onClose() {
        this.left = true;
        this.dressing.giveUp();
        ScreenCompat.setScreen(this.minecraft, this.parent);
    }

    //? if <1.20.2 {
    /*// 1.20.1 leaves the backdrop to the screen.
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
    }
    *///?}
}
