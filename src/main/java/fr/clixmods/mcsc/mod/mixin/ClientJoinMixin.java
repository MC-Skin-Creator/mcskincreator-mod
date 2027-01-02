/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//? if quilt {
/*package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.sharing.ClientSharingNetwork;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Announces the mod's channel to a server just joined, on Quilt, where the other loaders
// announce a mod's channels by themselves.
@Mixin(ClientPacketListener.class)
public abstract class ClientJoinMixin {
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void mcskincreator$announce(CallbackInfo info) {
        ClientSharingNetwork.announce((ClientPacketListener) (Object) this);
    }
}
*///?}
