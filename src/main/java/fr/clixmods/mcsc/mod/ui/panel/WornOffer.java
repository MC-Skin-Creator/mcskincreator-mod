/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.panel;

import java.util.function.BooleanSupplier;

import net.minecraft.network.chat.Component;

/**
 * Something the player can add to what the character has on top of its skin. Everything of
 * the kind is in the one dropdown above the layers, family after family; a feature adds its
 * own through {@link LayersPanel#offerWorn}, as it adds its rows through
 * {@link LayersPanel#addWorn}.
 *
 * @param family what it is listed with: hats, ears, companions
 * @param add    puts one on and hands it to {@link LayersPanel#placeWorn}; the panel has
 *               recorded the undo already
 * @param room   whether the project can hold one more
 */
public record WornOffer(Component family, Component name, Runnable add, BooleanSupplier room) {
}
