/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.ui.InterfaceSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/**
 * What the other players of this server wear on top of their skin, and telling them what this
 * one does - on a server that has the mod, and nowhere else.
 *
 * <p>Everything here belongs to one connection. On another one, or on none, nobody wears
 * anything and nothing is sent. Client thread only, but for {@link #receive}.
 */
public final class ClientSharing {
    /** More players than a server holds: one that names more is not telling the truth. */
    private static final int MAX_PLAYERS = 4096;

    /** The connection whose server greeted this client. */
    private static ClientPacketListener greeted;
    private static final Map<UUID, SharedLook> LOOKS = new HashMap<>();

    private ClientSharing() {
    }

    /** Whether the server this player is on has the mod, and so shows them to the others. */
    public static boolean available() {
        return greeted != null && greeted == Minecraft.getInstance().getConnection();
    }

    /** What {@code player} wears, and nothing when this player would rather not see it. */
    public static SharedLook look(UUID player) {
        return !LOOKS.isEmpty() && available() && InterfaceSettings.get().showsOthers()
                ? LOOKS.getOrDefault(player, SharedLook.EMPTY) : SharedLook.EMPTY;
    }

    /** To call when what this player wears has changed for good. */
    public static void changed() {
        if (!available()) {
            return;
        }
        JsonObject look = OwnLook.document();
        byte[] message = SharingMessages.own(look);
        if (message.length > SharingMessages.MAX_BYTES) {
            MCSkinCreatorClient.LOGGER.warn("What you wear is too large to show to other players: {} bytes",
                    look.toString().getBytes(StandardCharsets.UTF_8).length);
            return;
        }
        ClientSharingNetwork.send(greeted, message);
    }

    /** What the server sent, as it arrived, from any thread. */
    public static void receive(byte[] data) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            SharingMessages.FromServer message = SharingMessages.fromServer(data);
            ClientPacketListener connection = client.getConnection();
            if (message == null || connection == null) {
                return;
            }
            if (message.player() == null) {
                greeted = connection;
                LOOKS.clear();
                changed();
            } else if (greeted != connection) {
                return;
            } else if (message.look().isEmpty()) {
                LOOKS.remove(message.player());
            } else if (LOOKS.size() < MAX_PLAYERS || LOOKS.containsKey(message.player())) {
                LOOKS.put(message.player(), message.look());
            }
        });
    }
}
