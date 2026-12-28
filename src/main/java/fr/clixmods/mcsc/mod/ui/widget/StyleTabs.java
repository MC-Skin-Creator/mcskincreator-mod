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
import fr.clixmods.mcsc.mod.ui.Canvas;
import net.minecraft.network.chat.Component;

/**
 * The styles of the catalogue as tabs, above the library and above the starter models.
 *
 * <p>One row where the four names fit, two rows of two equal ones where they do not,
 * which is how the site sets them in its own side panel. The number of rows is decided
 * by the width alone and is never more than two: this is a fixed block, not a strip that
 * wraps as it grows.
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

    /** Whether the names fit side by side in {@code width}, every tab as wide as the widest. */
    public static boolean fitOneRow(Canvas canvas, List<SkinStyle> styles, int width) {
        int widest = 0;
        for (PixelButton tab : tabs(canvas, styles, null, style -> { })) {
            widest = Math.max(widest, tab.width());
        }
        return styles.size() * (widest + Metrics.SEGMENT_GAP) - Metrics.SEGMENT_GAP <= width;
    }

    /** How tall the block is in {@code width}. */
    public static int height(Canvas canvas, List<SkinStyle> styles, int width) {
        if (fitOneRow(canvas, styles, width)) {
            return Metrics.TAB_HEIGHT;
        }
        int rows = (styles.size() + 1) / 2;
        return rows * Metrics.TAB_HEIGHT + (rows - 1) * Metrics.SEGMENT_GAP;
    }

    /** The tabs, placed from {@code left, top} and ending flush with {@code width}. */
    public static List<PixelButton> layout(Canvas canvas, List<SkinStyle> styles, SkinStyle chosen,
                                           Consumer<SkinStyle> onPick, int left, int top, int width) {
        List<PixelButton> tabs = tabs(canvas, styles, chosen, onPick);
        int columns = fitOneRow(canvas, styles, width) ? tabs.size() : 2;
        for (int index = 0; index < tabs.size(); index++) {
            int column = index % columns;
            // Shared out from the edges rather than from one rounded width, so the last
            // tab of a row ends exactly where the row does.
            int from = column * (width + Metrics.SEGMENT_GAP) / columns;
            int to = (column + 1) * (width + Metrics.SEGMENT_GAP) / columns - Metrics.SEGMENT_GAP;
            tabs.get(index).setBounds(left + from,
                    top + index / columns * (Metrics.TAB_HEIGHT + Metrics.SEGMENT_GAP),
                    to - from, Metrics.TAB_HEIGHT);
        }
        return tabs;
    }

    private static List<PixelButton> tabs(Canvas canvas, List<SkinStyle> styles, SkinStyle chosen,
                                          Consumer<SkinStyle> onPick) {
        List<PixelButton> tabs = new ArrayList<>(styles.size());
        for (SkinStyle style : styles) {
            PixelButton tab = new PixelButton(label(style), PixelButton.Style.TAB,
                    () -> onPick.accept(style));
            tab.withTooltip(Component.translatable(key(style) + ".tooltip"));
            tab.setActive(style == chosen);
            tabs.add(tab.fit(canvas));
        }
        return tabs;
    }
}
