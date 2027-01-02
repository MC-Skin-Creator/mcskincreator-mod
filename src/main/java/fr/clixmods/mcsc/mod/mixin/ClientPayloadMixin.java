/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//? if quilt && >=1.20.2 {
/*package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.sharing.ClientSharing;
import fr.clixmods.mcsc.mod.sharing.SharingPayload;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hands the mod what a server sent on its channel, on Quilt. The descriptor is spelled out
// because the class has a second method of that name, for the payload alone.
@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class ClientPayloadMixin {
    @Inject(method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/ClientboundCustomPayloadPacket;)V",
            at = @At("HEAD"), cancellable = true)
    private void mcskincreator$receive(ClientboundCustomPayloadPacket packet, CallbackInfo info) {
        if (packet.payload() instanceof SharingPayload own) {
            ClientSharing.receive(own.data());
            info.cancel();
        }
    }
}
*///?} elif quilt {
/*package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.sharing.ClientSharing;
import fr.clixmods.mcsc.mod.sharing.SharingNetwork;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hands the mod what a server sent on its channel, on Quilt.
@Mixin(ClientPacketListener.class)
public abstract class ClientPayloadMixin {
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void mcskincreator$receive(ClientboundCustomPayloadPacket packet, CallbackInfo info) {
        if (packet.getIdentifier().equals(SharingNetwork.LOOK)) {
            // A copy made for the asking, and so ours to give back.
            FriendlyByteBuf buffer = packet.getData();
            ClientSharing.receive(SharingNetwork.copy(buffer));
            buffer.release();
            info.cancel();
        }
    }
}
*///?}
