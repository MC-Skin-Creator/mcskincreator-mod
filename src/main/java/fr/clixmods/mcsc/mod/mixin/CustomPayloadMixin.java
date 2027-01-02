/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//? if quilt && >=1.20.5 {
/*package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.sharing.SharingPayload;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Teaches the game the mod's two channels, on Quilt, where nothing else does.
//
// The game keeps a closed list of the payloads it can read and drops the bytes of any other.
// The list is asked through one method, for reading as for writing, which is where the Fabric
// API goes as well: when a player has both, its own channels are looked up first and ours
// reach the game's method, and this.
@Mixin(targets = "net.minecraft.network.protocol.common.custom.CustomPacketPayload$1")
public abstract class CustomPayloadMixin {
    @Inject(method = "findCodec", at = @At("HEAD"), cancellable = true)
    private void mcskincreator$findCodec(Identifier id,
                                         CallbackInfoReturnable<StreamCodec<FriendlyByteBuf, SharingPayload>> info) {
        StreamCodec<FriendlyByteBuf, SharingPayload> codec = SharingPayload.codecOf(id);
        if (codec != null) {
            info.setReturnValue(codec);
        }
    }

    // The announcement is written whole, name included: with the Fabric API beside the mod
    // that name already has a codec, for a class of its own.
    @Inject(method = "encode(Lnet/minecraft/network/FriendlyByteBuf;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V",
            at = @At("HEAD"), cancellable = true)
    private void mcskincreator$announce(FriendlyByteBuf buffer, CustomPacketPayload payload, CallbackInfo info) {
        if (payload instanceof SharingPayload own && own.type() == SharingPayload.REGISTER) {
            buffer.writeUtf(own.type().id().toString());
            buffer.writeBytes(own.data());
            info.cancel();
        }
    }
}
*///?} elif quilt && >=1.20.2 {
/*package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.sharing.SharingNetwork;
import fr.clixmods.mcsc.mod.sharing.SharingPayload;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Teaches the game to read the mod's two channels, on Quilt, where nothing else does: it
// keeps a closed list of the payloads it knows and drops the bytes of any other. Before
// 1.20.5 each of the two packets has its own list, behind the same method.
@Mixin({ClientboundCustomPayloadPacket.class, ServerboundCustomPayloadPacket.class})
public abstract class CustomPayloadMixin {
    @Inject(method = "readPayload", at = @At("HEAD"), cancellable = true)
    private static void mcskincreator$readPayload(Identifier id, FriendlyByteBuf buffer,
                                                  CallbackInfoReturnable<CustomPacketPayload> info) {
        if (id.equals(SharingNetwork.WEAR) || id.equals(SharingNetwork.LOOK)) {
            byte[] data = SharingNetwork.copy(buffer);
            buffer.skipBytes(buffer.readableBytes());
            info.setReturnValue(new SharingPayload(id, data));
        }
    }
}
*///?}
