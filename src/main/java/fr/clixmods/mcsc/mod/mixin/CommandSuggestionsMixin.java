/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.looks.SkinExchange;
import fr.clixmods.mcsc.mod.sharing.ClientSharing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hands {@link SkinExchange} and {@link ClientSharing} the answers to their own questions,
 * which come as completions of a command. The public way to ask for some keeps one question
 * at a time and drops the one before, so asking every second would take away the completions of a player who is typing.
 *
 * <p>The handler has the same signature on every target. It is first entered on the network's
 * thread, which it leaves by throwing: that pass is let through.
 */
@Mixin(ClientPacketListener.class)
public abstract class CommandSuggestionsMixin {
    @Inject(method = "handleCommandSuggestions", at = @At("HEAD"), cancellable = true)
    private void mcskincreator$takeTheAnswer(ClientboundCommandSuggestionsPacket packet, CallbackInfo info) {
        if (!Minecraft.getInstance().isSameThread()) {
            return;
        }
        //? if >=1.20.5 {
        boolean taken = SkinExchange.answered(packet.id(), packet.toSuggestions())
                || ClientSharing.answered(packet.id(), packet.toSuggestions());
        //?} else {
        /*boolean taken = SkinExchange.answered(packet.getId(), packet.getSuggestions())
                || ClientSharing.answered(packet.getId(), packet.getSuggestions());
        *///?}
        if (taken) {
            info.cancel();
        }
    }
}
