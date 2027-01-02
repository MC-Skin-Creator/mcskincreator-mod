/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.panel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.companion.Companion;
import fr.clixmods.mcsc.mod.companion.CompanionModels;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.widget.ColorSwatch;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.window.ColorWindow;
import net.minecraft.network.chat.Component;

/**
 * The line of the layers panel that picks the companion: which one, on which shoulder, and its
 * colours. Beside the 3D hat and for the same reason: it is no layer.
 *
 * <p>The eyes are the one colour without a swatch: the column has room for three.
 */
public final class CompanionRow {
    private static final List<String> SWATCHES = List.of("main", "belly", "accent");

    private final SkinProject project;
    private final History history;
    private final Runnable relayout;
    private Supplier<Map<String, Integer>> colors = Map::of;
    private Consumer<String> onColor = key -> { };

    CompanionRow(SkinProject project, History history, Runnable relayout) {
        this.project = project;
        this.history = history;
        this.relayout = relayout;
    }

    /** Where the colours it is drawn in are read, those of the skin included. */
    public void colors(Supplier<Map<String, Integer>> colors) {
        this.colors = colors;
    }

    /** Told of the colour key whose swatch was pressed. */
    public void onColor(Consumer<String> onColor) {
        this.onColor = onColor;
    }

    List<Element> layout(int left, int top, int right, int screenBottom) {
        List<Element> out = new ArrayList<>();
        Companion worn = worn();
        int size = Metrics.BUTTON_HEIGHT_COMPACT;
        int step = size + Metrics.SEGMENT_GAP;
        int taken = worn == null ? 0 : (SWATCHES.size() + 1) * step;

        List<CompanionModels.Model> choices = new ArrayList<>();
        choices.add(null);
        choices.addAll(CompanionModels.ALL);
        Dropdown<CompanionModels.Model> which = new Dropdown<>(choices,
                choice -> ColorWindow.companionName(choice == null ? null : choice.id()),
                () -> worn() == null ? null : CompanionModels.byId(worn().id()),
                choice -> {
                    Companion now = this.project.companion();
                    change(choice == null ? null : now == null ? Companion.of(choice) : now.as(choice));
                },
                choice -> true);
        which.withTooltip(Component.translatable("companion.mcskincreator.tooltip"));
        which.setBounds(left, top, right - left - taken, size);
        which.inScreen(screenBottom);
        out.add(which);
        if (worn == null) {
            return out;
        }

        PixelButton side = new PixelButton(Component.translatable(worn.left()
                ? "companion.mcskincreator.left" : "companion.mcskincreator.right"),
                PixelButton.Style.TAB, () -> change(this.project.companion().onOtherSide()));
        side.withTooltip(Component.translatable(worn.left()
                ? "companion.mcskincreator.left.tooltip" : "companion.mcskincreator.right.tooltip"));
        side.setBounds(right - taken + Metrics.SEGMENT_GAP, top, size, size);
        out.add(side);

        for (int index = 0; index < SWATCHES.size(); index++) {
            String key = SWATCHES.get(index);
            ColorSwatch swatch = new ColorSwatch(ColorWindow.keyName(key),
                    () -> this.colors.get().getOrDefault(key, 0), () -> this.onColor.accept(key));
            swatch.setBounds(right - (SWATCHES.size() - index) * step + Metrics.SEGMENT_GAP, top, size, size);
            out.add(swatch);
        }
        return out;
    }

    /** The one that can be seen: a companion hidden on the site is none here, like a hidden hat. */
    private Companion worn() {
        Companion companion = this.project.companion();
        return companion == null || !companion.visible() ? null : companion;
    }

    private void change(Companion to) {
        this.history.record();
        this.project.setCompanion(to);
        this.relayout.run();
    }
}
