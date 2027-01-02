/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/**
 * The server that is running, dedicated or the one inside a game that is hosting: a
 * {@link SharingRoom} and the game's own list of players.
 */
public final class ServerSharing {
    private static final SharingRoom.Wire<ServerGamePacketListenerImpl> WIRE = new SharingRoom.Wire<>() {
        @Override
        public boolean reaches(ServerGamePacketListenerImpl connection) {
            return SharingNetwork.reaches(connection.player);
        }

        @Override
        public void greet(ServerGamePacketListenerImpl connection, byte[] message) {
            SharingNetwork.greet(connection.player, message);
        }

        @Override
        public void send(ServerGamePacketListenerImpl connection, byte[] message) {
            SharingNetwork.send(connection.player, message);
        }
    };

    private record Running(MinecraftServer server, SharingRoom<ServerGamePacketListenerImpl> room) {
    }

    private static volatile Running running;

    private ServerSharing() {
    }

    /** Once per tick, on the server's thread. */
    public static void tick(MinecraftServer server) {
        Running now = running;
        if (now == null || now.server() != server) {
            now = new Running(server, new SharingRoom<>(WIRE));
            running = now;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            now.room().present(player.connection, player.getUUID());
        }
        now.room().endTick();
    }

    /** What {@code player} sent, as it arrived, from any thread. */
    public static void receive(ServerPlayer player, byte[] data) {
        Running now = running;
        if (now != null && data.length <= SharingMessages.MAX_BYTES) {
            ServerGamePacketListenerImpl connection = player.connection;
            now.server().execute(() -> now.room().receive(connection, connection.player.getUUID(), data));
        }
    }
}
