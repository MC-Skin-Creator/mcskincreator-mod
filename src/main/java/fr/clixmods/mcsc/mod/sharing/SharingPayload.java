/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//? if !forge && >=1.20.5 {
package fr.clixmods.mcsc.mod.sharing;

import fr.clixmods.mcsc.mod.MCSkinCreator;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

// A message as the game carries it: bytes under a channel's name, and nothing of the mod's
// before or after them, so that every loader reads what another one wrote. Forge has a payload
// of its own, and 1.20.1 has none at all.
public record SharingPayload(CustomPacketPayload.Type<SharingPayload> type, byte[] data) implements CustomPacketPayload {
    public static final Type<SharingPayload> WEAR = new Type<>(MCSkinCreator.id("wear"));
    public static final Type<SharingPayload> LOOK = new Type<>(MCSkinCreator.id("look"));

    // The channel every loader announces its own channels on. Quilt Loader has nobody to do
    // it for the mod, so there the mod does.
    public static final Type<SharingPayload> REGISTER = CustomPacketPayload.createType("register");

    static SharingPayload wear(byte[] data) {
        return new SharingPayload(WEAR, data);
    }

    static SharingPayload look(byte[] data) {
        return new SharingPayload(LOOK, data);
    }

    static SharingPayload register(byte[] channels) {
        return new SharingPayload(REGISTER, channels);
    }

    public static StreamCodec<FriendlyByteBuf, SharingPayload> codec(Type<SharingPayload> type) {
        return StreamCodec.of((buffer, payload) -> buffer.writeBytes(payload.data()),
                buffer -> new SharingPayload(type, SharingNetwork.take(buffer)));
    }

    // The codec of one of the mod's two channels, or null for anybody else's.
    public static StreamCodec<FriendlyByteBuf, SharingPayload> codecOf(Identifier id) {
        if (WEAR.id().equals(id)) {
            return codec(WEAR);
        }
        return LOOK.id().equals(id) ? codec(LOOK) : null;
    }
}
//?} elif quilt && >=1.20.2 {
/*package fr.clixmods.mcsc.mod.sharing;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

// The same before 1.20.5, when a payload wrote itself and had a name rather than a type.
public record SharingPayload(Identifier id, byte[] data) implements CustomPacketPayload {
    static SharingPayload wear(byte[] data) {
        return new SharingPayload(SharingNetwork.WEAR, data);
    }

    static SharingPayload look(byte[] data) {
        return new SharingPayload(SharingNetwork.LOOK, data);
    }

    static SharingPayload register(byte[] channels) {
        return new SharingPayload(new Identifier("register"), channels);
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeBytes(this.data);
    }
}
*///?}
