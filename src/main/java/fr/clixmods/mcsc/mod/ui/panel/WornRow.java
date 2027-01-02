/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.panel;

import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * A thing worn outside the skin, as the compartment above the layers shows it: the same row
 * as a layer, and its colours in the same settings. The compartment knows nothing of what it
 * is; a feature adds its own through {@link LayersPanel#addWorn}, and the selection, the
 * order, its undo and its saving come with it.
 *
 * @param id       unique among the rows, two copies of one thing included, and {@code [a-z0-9-]}:
 *                 the project keeps it in {@code accessoryOrder}
 * @param picture  a square texture showing the thing alone, asked for each frame
 * @param toggle   hides or shows it; the panel has recorded the undo already, as for the rest
 * @param duplicate adds one more and hands it to {@link LayersPanel#placeWorn}; null when full
 * @param colors   its colour keys and what they are worth now; empty for none
 * @param onColor  told of the key whose swatch was pressed
 * @param reset    puts back the colours it came with
 */
public record WornRow(String id, Component name, Component subtitle, boolean visible,
                      Supplier<Identifier> picture, Runnable toggle, Runnable remove, Runnable duplicate,
                      Map<String, Integer> colors, Consumer<String> onColor, Runnable reset) {
}
