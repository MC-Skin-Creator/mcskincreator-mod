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
import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
//? if fabric {
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
//?} elif neoforge {
/*import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
*///?} elif forge && >=1.21.6 {
/*import net.minecraftforge.client.event.ScreenEvent;
*///?} elif forge {
/*import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
*///?}

/**
 * Adds the "Skin Creator" entry to the title screen and to the pause menu, and the skins
 * per server to the list of servers.
 *
 * <p>This and the entry point are the only places that know which loader runs the
 * mod: each loader has its own event for "a screen just laid out its widgets", and
 * its own way of adding one to it. Quilt has none - QSL, which had one, stopped
 * following game versions at 1.21.1 - so on Quilt the event is
 * {@link fr.clixmods.mcsc.mod.mixin.ScreenMixin}, which calls {@link #afterInit}.
 * Past that, {@link SkinPanel} and {@link ServerSkinButton} do the same thing on all four.
 */
public final class MenuButtons {
    private MenuButtons() {
    }

    public static void register() {
        //? if fabric {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (concerns(screen)) {
                addTo(client, screen, ScreenCompat.widgets(screen), scaledWidth, scaledHeight);
            }
        });
        //?} elif quilt {
        /*// Nothing to register: the mixin calls afterInit on every screen.
        *///?} elif neoforge {
        /*NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) -> {
            Screen screen = event.getScreen();
            if (concerns(screen)) {
                addTo(Minecraft.getInstance(), screen, widgets(event.getListenersList(), event::addListener),
                        screen.width, screen.height);
            }
        });
        *///?} elif >=1.21.6 {
        /*// Forge's EventBus 7 gives each event its own bus rather than one bus for all.
        ScreenEvent.Init.Post.BUS.addListener(event -> {
            Screen screen = event.getScreen();
            if (concerns(screen)) {
                addTo(Minecraft.getInstance(), screen, widgets(event.getListenersList(), event::addListener),
                        screen.width, screen.height);
            }
        });
        *///?} else {
        /*// Forge before EventBus 7: one bus for every event, as on NeoForge.
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) -> {
            Screen screen = event.getScreen();
            if (concerns(screen)) {
                addTo(Minecraft.getInstance(), screen, widgets(event.getListenersList(), event::addListener),
                        screen.width, screen.height);
            }
        });
        *///?}
    }

    /**
     * Called by {@link fr.clixmods.mcsc.mod.mixin.ScreenMixin} once {@code screen} has
     * laid out its widgets, where Fabric, NeoForge and Forge fire their event. {@code add}
     * puts a widget on the screen. Compiled everywhere because the mixin is, and only
     * ever called on Quilt, the one loader that applies it.
     */
    public static void afterInit(Screen screen, Consumer<AbstractWidget> add) {
        if (concerns(screen)) {
            addTo(Minecraft.getInstance(), screen, widgets(screen.children(), add),
                    screen.width, screen.height);
        }
    }

    /** The screens the mod adds something to: the two menus, and the list of servers. */
    private static boolean concerns(Screen screen) {
        return screen instanceof TitleScreen || screen instanceof PauseScreen
                || screen instanceof JoinMultiplayerScreen;
    }

    private static void addTo(Minecraft client, Screen screen, List<AbstractWidget> widgets, int width, int height) {
        if (screen instanceof JoinMultiplayerScreen) {
            ServerSkinButton.addTo(client, screen, widgets, width);
        } else {
            SkinPanel.addTo(client, screen, widgets, width, height);
        }
    }

    /**
     * The screen's widgets as the list {@link SkinPanel} reads and adds to.
     *
     * <p>Fabric hands over a live list whose {@code add} puts a widget on the screen.
     * NeoForge and Forge hand over a read-only view and a separate {@code addListener}, and on
     * Quilt the mixin has the screen's own lists, so this copies the widgets already
     * there and routes {@code add} to {@code put}: the copy's constructor does not go
     * through {@code add}, which is what keeps those widgets from being added twice.
     */
    private static List<AbstractWidget> widgets(Iterable<? extends GuiEventListener> listeners,
                                                Consumer<AbstractWidget> put) {
        List<AbstractWidget> existing = new ArrayList<>();
        for (GuiEventListener listener : listeners) {
            if (listener instanceof AbstractWidget widget) {
                existing.add(widget);
            }
        }
        return new ArrayList<>(existing) {
            @Override
            public boolean add(AbstractWidget widget) {
                put.accept(widget);
                return super.add(widget);
            }
        };
    }
}
