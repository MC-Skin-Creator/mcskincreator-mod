/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The profile a player joined with, which the game never changes. The server hands it to
 * everyone who comes to see them, so this is where a new skin goes.
 */
@Mixin(Player.class)
public interface PlayerAccessor {
    @Mutable
    @Accessor("gameProfile")
    void mcskincreator$setGameProfile(GameProfile profile);
}
