/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.TextInput;
import net.minecraft.network.chat.Component;

/**
 * The field a player is looked up in, by name, UUID or the address of an image, and the
 * button beside it. Enter does the same as the button.
 */
final class PlayerSearch {
    static final int HEIGHT = Metrics.BUTTON_HEIGHT_COMPACT;

    /** The longest query: the address of an image, and then some. */
    private static final int MAX_QUERY_CHARS = 300;

    private final TextInput query;
    private final Component label;
    private final Component tooltip;
    private final BooleanSupplier searching;
    private final Consumer<String> onFind;

    /** @param searching whether somebody is being looked up already, and nobody else can be */
    PlayerSearch(Component label, Component tooltip, BooleanSupplier searching, Consumer<String> onFind) {
        this.label = label;
        this.tooltip = tooltip;
        this.searching = searching;
        this.onFind = onFind;
        this.query = new TextInput(Component.translatable("import.mcskincreator.player_placeholder"),
                MAX_QUERY_CHARS, typed -> {
                }).onEnter(this::find);
    }

    TextInput field() {
        return this.query;
    }

    private void find() {
        if (!this.query.value().isBlank() && !this.searching.getAsBoolean()) {
            this.onFind.accept(this.query.value());
        }
    }

    /** The field and its button, placed on one line of {@code width}. */
    List<Element> layout(Canvas canvas, int left, int top, int width) {
        PixelButton find = new PixelButton(this.label, PixelButton.Style.NORMAL, this::find)
                .withTooltip(this.tooltip);
        find.setEnabled(!this.searching.getAsBoolean());
        find.fit(canvas);
        int fieldWidth = width - find.width() - Metrics.PAD_HAIR;
        this.query.setBounds(left, top, fieldWidth, HEIGHT);
        find.setBounds(left + fieldWidth + Metrics.PAD_HAIR, top, find.width(), HEIGHT);
        return List.of(this.query, find);
    }
}
