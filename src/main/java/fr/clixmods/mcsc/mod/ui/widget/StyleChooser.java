/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import net.minecraft.network.chat.Component;

/**
 * The styles of the catalogue, above the library and above the starter models.
 *
 * <p>A dropdown at every size: the four names do not fit side by side in either column,
 * and a row of tabs here collapses rather than wraps. Named, because neither column's
 * other controls say that this one is about the style.
 */
public final class StyleChooser {
    private StyleChooser() {
    }

    public static Component label(SkinStyle style) {
        return Component.translatable("style.mcskincreator." + style.name().toLowerCase(Locale.ROOT));
    }

    /** @param bottom where the open list has to stop */
    public static Dropdown<SkinStyle> of(List<SkinStyle> styles, Supplier<SkinStyle> style,
                                         Consumer<SkinStyle> onStyle, int bottom) {
        Dropdown<SkinStyle> chooser = new Dropdown<>(styles, StyleChooser::label, style, onStyle,
                candidate -> true);
        chooser.withLabel(Component.translatable("gui.mcskincreator.style"));
        chooser.inScreen(bottom);
        return chooser;
    }
}
