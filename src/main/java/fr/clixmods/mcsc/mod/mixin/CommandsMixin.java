/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.mixin;

import com.mojang.brigadier.CommandDispatcher;
import fr.clixmods.mcsc.mod.server.SkinRefresh;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the mod's command to the game's, on Quilt alone.
 *
 * <p>Fabric, NeoForge and Forge have an event for it, and the mod uses it; Quilt's was in
 * QSL, which stopped following game versions at 1.21.1. So this class is listed in
 * {@code mcskincreator.quilt.mixins.json} and nowhere else, like {@link ScreenMixin}. The
 * game builds its commands in this constructor, whose arguments changed in 26.4: the
 * handler takes none of them.
 */
@Mixin(Commands.class)
public abstract class CommandsMixin {
    @Shadow
    @Final
    private CommandDispatcher<CommandSourceStack> dispatcher;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void mcskincreator$addTheCommand(CallbackInfo info) {
        SkinRefresh.register(this.dispatcher);
    }
}
