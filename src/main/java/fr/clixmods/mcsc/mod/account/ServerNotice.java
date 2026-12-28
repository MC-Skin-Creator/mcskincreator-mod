/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.account;

import com.mojang.brigadier.tree.CommandNode;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.server.SkinRequest;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/**
 * Tells the server the player is on that their skin has changed, when that server has the
 * mod. The rest is the server's, see {@code server/SkinRefresh}.
 *
 * <p>Said once Mojang has accepted the skin, never before: the server reads it from there.
 * And said again on every server joined for as long as the game runs, because a proxy hands
 * each server behind it the profile it was given at the first login, old skin included. A
 * server that already shows the right skin does nothing.
 *
 * <p>What is sent is the texture's public name and the model - nothing of the session. A
 * server without the mod is sent nothing at all: the commands it lists on joining say so.
 */
public final class ServerNotice {
    /** The last skin Mojang took from this game. Null until there is one. */
    private static volatile SkinRequest applied;

    /** What the server being played on has been told. The client thread's alone. */
    private static SkinRequest told;

    private ServerNotice() {
    }

    /** Mojang has accepted a skin. {@code texture} is null when its answer did not name it. */
    static void accepted(Minecraft client, String texture, SkinModel model) {
        if (texture == null) {
            MCSkinCreatorClient.LOGGER.warn("Mojang did not name the applied skin: the server is not told of it");
            return;
        }
        applied = new SkinRequest(texture, model);
        client.execute(() -> tell(client));
    }

    /** The player has just entered a server, or been passed to another one by a proxy. */
    public static void joined() {
        told = null;
    }

    /** The server has just listed its commands: on joining, and whenever they change. */
    public static void tell(Minecraft client) {
        SkinRequest request = applied;
        ClientPacketListener connection = client.getConnection();
        if (request == null || request.equals(told) || connection == null || !listens(connection)) {
            return;
        }
        told = request;
        connection.sendCommand(request.command());
    }

    /** Whether the server has the mod, or anything else that answers the same command. */
    private static boolean listens(ClientPacketListener connection) {
        CommandNode<?> command = connection.getCommands().getRoot().getChild(SkinRequest.COMMAND);
        return command != null && command.getChild(SkinRequest.REFRESH) != null;
    }
}
