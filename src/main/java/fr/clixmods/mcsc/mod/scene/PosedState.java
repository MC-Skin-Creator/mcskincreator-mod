/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//~ figure
package fr.clixmods.mcsc.mod.scene;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/**
 * The render state of a figure the mod builds, with the one thing the game's own has no
 * field for: arms held where the player model would not put them.
 *
 * <p>The state travels to the model untouched, and may be drawn long after it was made, so
 * the arms ride on it rather than in a static the next figure would overwrite.
 */
public final class PosedState extends AvatarRenderState {
    /** Null leaves the arms to the model, which is every pose but two. */
    public ArmBend arms;
}
