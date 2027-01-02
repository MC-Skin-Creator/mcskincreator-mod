/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Who is shown which entity, on the server: private, and the only way to have one player
 * sent again without unloading everything around them. See {@code server/SkinChange}.
 */
@Mixin(ChunkMap.class)
public interface ChunkMapAccessor {
    /** The values are {@link TrackedEntityAccessor}: their class is private to the game. */
    @Accessor("entityMap")
    Int2ObjectMap<?> mcskincreator$getEntityMap();
}
