/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.util.ArrayList;
import java.util.List;

import fr.clixmods.mcsc.mod.joining.ServerSkins;
import fr.clixmods.mcsc.mod.ui.window.ServerSkinWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

/**
 * The way from the game's list of servers to the skins chosen for them.
 *
 * <p>In the top right corner, beside the title: the two rows of buttons at the foot of that
 * screen are the game's, are full, and changed place over the versions. The button reads
 * which server is selected when it is pressed, and opens on it.
 */
final class ServerSkinButton {
    private static final int WIDTH = 130;
    private static final int HEIGHT = 20;
    private static final int MARGIN = 6;

    private ServerSkinButton() {
    }

    static void addTo(Minecraft client, Screen screen, List<AbstractWidget> widgets, int screenWidth) {
        Component label = Component.translatable("menu.mcskincreator.server_skin");
        int room = (screenWidth - client.font.width(screen.getTitle())) / 2 - MARGIN * 2;
        boolean iconOnly = room < WIDTH;
        int width = iconOnly ? HEIGHT : WIDTH;
        // A screen that only moves its widgets on a resize still holds the one added before.
        for (AbstractWidget widget : widgets) {
            if (widget.getMessage().equals(label)) {
                widget.setPosition(screenWidth - MARGIN - widget.getWidth(), MARGIN);
                return;
            }
        }
        Button button = SkinPanel.iconButton(label, pressed -> ScreenCompat.setScreen(client,
                SkinCreatorScreen.onServers(screen, servers(client), selected(screen))),
                screenWidth - MARGIN - width, MARGIN, width, iconOnly);
        button.setTooltip(Tooltip.create(Component.translatable("menu.mcskincreator.server_skin.tooltip")));
        widgets.add(button);
    }

    private static List<ServerSkinWindow.Server> servers(Minecraft client) {
        ServerList list = new ServerList(client);
        list.load();
        List<ServerSkinWindow.Server> servers = new ArrayList<>();
        for (int index = 0; index < list.size(); index++) {
            servers.add(server(list.get(index)));
        }
        return servers;
    }

    /** The server selected in the list, or null for none and for a game on the local network. */
    private static ServerSkinWindow.Server selected(Screen screen) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof ServerSelectionList list
                    && list.getSelected() instanceof ServerSelectionList.OnlineServerEntry entry) {
                return server(entry.getServerData());
            }
        }
        return null;
    }

    private static ServerSkinWindow.Server server(ServerData data) {
        ServerAddress address = ServerAddress.parseString(data.ip);
        return new ServerSkinWindow.Server(ServerSkins.address(address.getHost(), address.getPort()),
                data.name.isBlank() ? data.ip : data.name);
    }
}
