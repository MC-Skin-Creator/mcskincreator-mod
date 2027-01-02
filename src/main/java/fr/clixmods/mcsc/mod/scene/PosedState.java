/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//~ figure
package fr.clixmods.mcsc.mod.scene;

import java.util.List;

import fr.clixmods.mcsc.mod.accessory.WornAccessory;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

/**
 * The render state of a figure the mod builds, with the three things the game's own
 * has no field for: arms held where the player model would not put them, 3D accessories, and
 * what of its skin glows.
 *
 * <p>The state travels to the model untouched, and may be drawn long after it was made, so
 * the arms ride on it rather than in a static the next figure would overwrite.
 */
public final class PosedState extends AvatarRenderState {
    /** Null leaves the arms to the model, which is every pose but two. */
    public ArmBend arms;

    /** What it wears that is not in its skin. */
    public List<WornAccessory> accessories = List.of();

    /** What of its skin stays lit in the dark, as a texture to lay over it; or null. */
    public Identifier glow;
}
