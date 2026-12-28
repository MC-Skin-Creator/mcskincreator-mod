/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.style.Metrics;
import net.minecraft.network.chat.Component;

/**
 * The styles of the catalogue as tabs, above the starter models.
 *
 * <p>One row of equal tabs. The library column is too narrow for the four names, and
 * offers the same choice in a dropdown.
 */
public final class StyleTabs {
    private StyleTabs() {
    }

    public static Component label(SkinStyle style) {
        return Component.translatable(key(style));
    }

    private static String key(SkinStyle style) {
        return "style.mcskincreator." + style.name().toLowerCase(Locale.ROOT);
    }

    /** The tabs, placed from {@code left, top} and ending flush with {@code width}. */
    public static List<PixelButton> layout(List<SkinStyle> styles, SkinStyle chosen,
                                           Consumer<SkinStyle> onPick, int left, int top, int width) {
        List<PixelButton> tabs = new ArrayList<>(styles.size());
        for (SkinStyle style : styles) {
            PixelButton tab = new PixelButton(label(style), PixelButton.Style.TAB,
                    () -> onPick.accept(style));
            tab.withTooltip(Component.translatable(key(style) + ".tooltip"));
            tab.setActive(style == chosen);
            // Shared out from the edges rather than from one rounded width, so the last
            // tab ends exactly where the row does.
            int from = tabs.size() * (width + Metrics.SEGMENT_GAP) / styles.size();
            int to = (tabs.size() + 1) * (width + Metrics.SEGMENT_GAP) / styles.size() - Metrics.SEGMENT_GAP;
            tab.setBounds(left + from, top, to - from, Metrics.TAB_HEIGHT);
            tabs.add(tab);
        }
        return tabs;
    }
}
