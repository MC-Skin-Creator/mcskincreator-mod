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
import fr.clixmods.mcsc.mod.companion.Companion;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/**
 * The render state of a figure the mod builds, with the two things the game's own has
 * no field for: arms held where the player model would not put them, and 3D accessories.
 *
 * <p>The state travels to the model untouched, and may be drawn long after it was made, so
 * the arms ride on it rather than in a static the next figure would overwrite.
 */
public final class PosedState extends AvatarRenderState {
    /** Null leaves the arms to the model, which is every pose but two. */
    public ArmBend arms;

    /** What it wears that is not in its skin. */
    public List<WornAccessory> accessories = List.of();

    /** What sits on its shoulder, every colour settled, or null. */
    public Companion companion;
}
