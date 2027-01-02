/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import net.minecraft.client.multiplayer.ClientPacketListener;

/** The client's end of the wire: see {@link SharingNetwork}. */
public final class ClientSharingNetwork {
    private ClientSharingNetwork() {
    }

    /** NeoForge and Forge register both ends at once, in {@link SharingNetwork}. */
    public static void register() {
        //? if fabric && >=1.20.5 {
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(SharingPayload.LOOK,
                (payload, context) -> ClientSharing.receive(payload.data()));
        //?} elif fabric {
        /*net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(SharingNetwork.LOOK,
                (client, handler, buffer, sender) -> ClientSharing.receive(SharingNetwork.copy(buffer)));
        *///?}
    }

    //? if quilt && >=1.20.2 {
    /*// Tells the server which channel this game listens to, as the other loaders do by
    // themselves: theirs ask before they greet.
    public static void announce(ClientPacketListener connection) {
        connection.send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(
                SharingPayload.register(SharingNetwork.channels(SharingNetwork.LOOK))));
    }
    *///?} elif quilt {
    /*public static void announce(ClientPacketListener connection) {
        connection.send(new net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket(
                new net.minecraft.resources.Identifier("register"),
                SharingNetwork.buffer(SharingNetwork.channels(SharingNetwork.LOOK))));
    }
    *///?}

    /** Only ever called once the server has greeted this client. */
    static void send(ClientPacketListener connection, byte[] message) {
        //? if fabric && <1.20.5 {
        /*net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(SharingNetwork.WEAR,
                SharingNetwork.buffer(message));
        *///?} elif forge && >=1.20.5 {
        /*connection.send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(
                net.minecraftforge.network.ForgePayload.create(SharingNetwork.WEAR, SharingNetwork.buffer(message))));
        *///?} elif forge && >=1.20.2 {
        /*SharingNetwork.wear.send(SharingNetwork.buffer(message), connection.getConnection());
        *///?} elif neoforge {
        /*// NeoForge throws at what the server did not say it listens to.
        if (net.neoforged.neoforge.network.registration.NetworkRegistry.hasChannel(connection, SharingNetwork.WEAR)) {
            connection.send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(
                    SharingPayload.wear(message)));
        }
        *///?} elif >=1.20.2 {
        connection.send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(
                SharingPayload.wear(message)));
        //?} else {
        /*connection.send(new net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket(
                SharingNetwork.WEAR, SharingNetwork.buffer(message)));
        *///?}
    }
}
