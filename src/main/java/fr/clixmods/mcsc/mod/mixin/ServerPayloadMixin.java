/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//? if quilt && >=1.20.5 {
/*package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.sharing.ServerSharing;
import fr.clixmods.mcsc.mod.sharing.SharingPayload;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hands the server what a player's game sent on the mod's channel, on Quilt. Cancelled for
// it alone: the versions that go on to the server's thread would come back here a second time.
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPayloadMixin {
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void mcskincreator$receive(ServerboundCustomPayloadPacket packet, CallbackInfo info) {
        if (packet.payload() instanceof SharingPayload own) {
            if (own.type() == SharingPayload.WEAR) {
                ServerSharing.receive(((ServerGamePacketListenerImpl) (Object) this).player, own.data());
            }
            info.cancel();
        }
    }
}
*///?} elif quilt && >=1.20.2 {
/*package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.sharing.ServerSharing;
import fr.clixmods.mcsc.mod.sharing.SharingNetwork;
import fr.clixmods.mcsc.mod.sharing.SharingPayload;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hands the server what a player's game sent on the mod's channel, on Quilt. The method is on
// the class shared with the configuration phase, where there is no player yet.
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ServerPayloadMixin {
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void mcskincreator$receive(ServerboundCustomPayloadPacket packet, CallbackInfo info) {
        if (packet.payload() instanceof SharingPayload own) {
            if (own.id().equals(SharingNetwork.WEAR)
                    && (Object) this instanceof ServerGamePacketListenerImpl connection) {
                ServerSharing.receive(connection.player, own.data());
            }
            info.cancel();
        }
    }
}
*///?} elif quilt {
/*package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.sharing.ServerSharing;
import fr.clixmods.mcsc.mod.sharing.SharingNetwork;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hands the server what a player's game sent on the mod's channel, on Quilt.
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPayloadMixin {
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void mcskincreator$receive(ServerboundCustomPayloadPacket packet, CallbackInfo info) {
        if (packet.getIdentifier().equals(SharingNetwork.WEAR)) {
            ServerSharing.receive(((ServerGamePacketListenerImpl) (Object) this).player,
                    SharingNetwork.copy(packet.getData()));
            info.cancel();
        }
    }
}
*///?}
