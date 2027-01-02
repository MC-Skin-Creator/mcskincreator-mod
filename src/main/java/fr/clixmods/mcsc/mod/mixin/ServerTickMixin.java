/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//? if quilt {
/*package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.sharing.ServerSharing;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The end of a server's tick, on Quilt, where the other loaders have an event for it.
@Mixin(MinecraftServer.class)
public abstract class ServerTickMixin {
    @Inject(method = "tickServer", at = @At("TAIL"))
    private void mcskincreator$tick(CallbackInfo info) {
        ServerSharing.tick((MinecraftServer) (Object) this);
    }
}
*///?}
