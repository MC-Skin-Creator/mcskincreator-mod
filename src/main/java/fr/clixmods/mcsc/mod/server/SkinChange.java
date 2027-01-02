/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.util.List;

import com.mojang.authlib.properties.Property;

import fr.clixmods.mcsc.mod.mixin.ChunkMapAccessor;
import fr.clixmods.mcsc.mod.mixin.PlayerAccessor;
import fr.clixmods.mcsc.mod.mixin.TrackedEntityAccessor;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Puts a new skin on a connected player, and shows it to the others.
 *
 * <p>A client learns a skin once, from the player list, and keeps it on the player it
 * draws. So the player leaves the list and comes back with the new profile, then leaves the
 * world and comes back into it for the players who see them: in one go, through the
 * game's own tracking, which sends again what they hold, wear and ride.
 *
 * <p><b>The player themself is sent nothing.</b> Their client keeps, on their own character,
 * the list entry it had on joining, and reads their game mode from it: replacing the entry
 * would leave them with one that never changes again, unless they were respawned, which
 * closes their screen and reloads the world. The mod already shows them their own skin.
 */
final class SkinChange {
    private SkinChange() {
    }

    /** Must run on the server's thread. */
    static void apply(ServerPlayer player, Property textures) {
        ((PlayerAccessor) player).mcskincreator$setGameProfile(
                Profiles.wearing(player.getGameProfile(), textures));

        ServerLevel level = level(player);
        List<ServerPlayer> others = level.getServer().getPlayerList().getPlayers().stream()
                .filter(other -> other != player).toList();
        var leave = new ClientboundPlayerInfoRemovePacket(List.of(player.getUUID()));
        var comeBack = ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(player));
        for (ServerPlayer other : others) {
            other.connection.send(leave);
            other.connection.send(comeBack);
        }

        Object tracked = ((ChunkMapAccessor) level.getChunkSource().chunkMap)
                .mcskincreator$getEntityMap().get(player.getId());
        if (tracked == null) {
            // Dead, or between two worlds: they are shown again from the new profile.
            return;
        }
        TrackedEntityAccessor tracker = (TrackedEntityAccessor) tracked;
        for (ServerPlayer other : others) {
            if (level(other) != level) {
                continue;
            }
            tracker.mcskincreator$removePlayer(other);
            tracker.mcskincreator$updatePlayer(other);
            if (other.getCamera() == player) {
                // A spectator looking through their eyes was looking through the one removed.
                other.connection.send(new ClientboundSetCameraPacket(player));
            }
        }
    }

    static ServerLevel level(ServerPlayer player) {
        //? if >=1.21.6 {
        return player.level();
        //?} else {
        /*return player.serverLevel();
        *///?}
    }
}
