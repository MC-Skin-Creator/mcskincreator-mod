/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.studio.Studio;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells the {@link Studio} that a tick of the client has ended - on Quilt, and only there.
 *
 * <p>The other loaders have an event for this, see {@code Platform#onClientTick}. Quilt's was
 * in QSL, which stopped following game versions at 1.21.1, and the alternative is asking a
 * Quilt player to install the Fabric API. So this is listed in
 * {@code mcskincreator.quilt.mixins.json}, like {@link ScreenMixin}. It hooks where the Fabric
 * API's own event does, and {@code tick} has the same signature on every version.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("RETURN"))
    private void mcskincreator$tickTheStudio(CallbackInfo info) {
        Studio.tick((Minecraft) (Object) this);
    }
}
