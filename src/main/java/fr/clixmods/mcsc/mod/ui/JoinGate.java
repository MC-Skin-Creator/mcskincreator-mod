/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.util.Optional;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.account.AccountSkin;
import fr.clixmods.mcsc.mod.joining.Dressing;
import fr.clixmods.mcsc.mod.joining.ServerSkins;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

/**
 * Whether joining a server has to wait for the skin the player chose for it.
 *
 * <p>Called by {@link fr.clixmods.mcsc.mod.mixin.ConnectScreenMixin} as the game is about to
 * connect. The rule under all of it: a skin is never worth a connection. Anything that goes
 * wrong lets the player in with the skin they have, and says so.
 */
public final class JoinGate {
    /** Set for the length of one call: the connection made again once the wait is over. */
    private static boolean open;

    private JoinGate() {
    }

    /**
     * @param transferred whether a server is sending the player to another one
     * @param connect     makes the same connection again
     * @return true when the connection is held back, and will be made by {@code connect}
     */
    public static boolean holds(Minecraft client, Screen parent, ServerAddress address, ServerData server,
                                boolean transferred, Runnable connect) {
        if (open || ScreenCompat.current(client) instanceof ConnectScreen) {
            return false;
        }
        try {
            Optional<String> skin = ServerSkins.get().onJoining(
                    ServerSkins.address(address.getHost(), address.getPort()), transferred);
            if (skin.isEmpty()) {
                return false;
            }
            if (!AccountSkin.available(client)) {
                say(client, "no_session");
                return false;
            }
            // On a transfer the game still names the server the player came from.
            String name = transferred || server == null || server.name.isBlank()
                    ? address.getHost() : server.name;
            ScreenCompat.setScreen(client, new JoiningScreen(parent, name,
                    Dressing.start(client, skin.get()), () -> connect(connect)));
            return true;
        } catch (RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Choosing the skin for this server failed", cause);
            return false;
        }
    }

    private static void connect(Runnable connect) {
        open = true;
        try {
            connect.run();
        } finally {
            open = false;
        }
    }

    /** Says why the player joins with the skin they had. */
    static void say(Minecraft client, String reason) {
        ScreenCompat.notify(client, Component.translatable("joining.mcskincreator.failed"),
                Component.translatable("joining.mcskincreator.failed." + reason));
    }
}
