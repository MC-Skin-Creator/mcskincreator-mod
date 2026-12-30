/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.ui.JoinGate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
//? if >=1.20.5 {
import net.minecraft.client.multiplayer.TransferState;
//?}
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets {@link JoinGate} put the skin the player chose for a server on their account before
 * the game connects to it.
 *
 * <p>A server reads the skin as the player logs in, so there is one moment for it and it is
 * before the connection. No loader has an event there. {@code startConnecting} is the one
 * door every way in goes through - the server list, a direct connection, a quick play
 * launch and, from 1.20.5, a server sending the player to another - read in the bytecode of
 * its callers on every supported version. Hooking the multiplayer screen's buttons instead
 * would have covered the first two and needed three more hooks for the double click, the
 * launch and the transfer.
 *
 * <p>The call is cancelled only when there is something to wait for, and then made again
 * with the very same arguments. A server with no skin chosen goes straight through.
 */
@Mixin(ConnectScreen.class)
public abstract class ConnectScreenMixin {
    //? if >=1.20.5 {
    @Inject(method = "startConnecting", at = @At("HEAD"), cancellable = true)
    private static void mcskincreator$dressFirst(Screen parent, Minecraft client, ServerAddress address,
                                                 ServerData server, boolean quickPlay, TransferState transfer,
                                                 CallbackInfo info) {
        if (JoinGate.holds(client, parent, address, server, transfer != null, () ->
                ConnectScreen.startConnecting(parent, client, address, server, quickPlay, transfer))) {
            info.cancel();
        }
    }
    //?} else {
    /*@Inject(method = "startConnecting", at = @At("HEAD"), cancellable = true)
    private static void mcskincreator$dressFirst(Screen parent, Minecraft client, ServerAddress address,
                                                 ServerData server, boolean quickPlay, CallbackInfo info) {
        if (JoinGate.holds(client, parent, address, server, false, () ->
                ConnectScreen.startConnecting(parent, client, address, server, quickPlay))) {
            info.cancel();
        }
    }
    *///?}
}
