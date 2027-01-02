/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** One entity and the players it is shown to, in a class private to the game. */
@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public interface TrackedEntityAccessor {
    /** Takes the entity out of {@code viewer}'s world, if it is in it. */
    @Invoker("removePlayer")
    void mcskincreator$removePlayer(ServerPlayer viewer);

    /** Puts the entity in {@code viewer}'s world, if they are close enough to see it. */
    @Invoker("updatePlayer")
    void mcskincreator$updatePlayer(ServerPlayer viewer);
}
