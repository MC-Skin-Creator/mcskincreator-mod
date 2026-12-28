/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.account.ServerNotice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells {@link ServerNotice} when the player enters a server and when that server has
 * listed its commands, which is how the mod knows whether it is there. No loader has an
 * event for the second, and the ones for joining come before it.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void mcskincreator$joined(CallbackInfo info) {
        ServerNotice.joined();
    }

    @Inject(method = "handleCommands", at = @At("TAIL"))
    private void mcskincreator$commandsListed(CallbackInfo info) {
        ServerNotice.tell(Minecraft.getInstance());
    }
}
