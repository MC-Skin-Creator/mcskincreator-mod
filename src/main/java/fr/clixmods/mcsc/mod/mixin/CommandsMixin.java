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
//? if >=26.4 {
/*import net.minecraft.commands.CommandBuildContext;
*///?}
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
//? if <26.4 {
import org.spongepowered.asm.mixin.Final;
//?}
import org.spongepowered.asm.mixin.Mixin;
//? if <26.4 {
import org.spongepowered.asm.mixin.Shadow;
//?}
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the mod's command to the game's, on Quilt alone.
 *
 * <p>Fabric, NeoForge and Forge have an event for it, and the mod uses it; Quilt's was in
 * QSL, which stopped following game versions at 1.21.1. So this class is listed in
 * {@code mcskincreator.quilt.mixins.json} and nowhere else, like {@link ScreenMixin}.
 *
 * <p>The game registers its own commands in this class's constructor, and from 26.4 in a
 * static method that is handed the dispatcher, which the class no longer keeps.
 */
@Mixin(Commands.class)
public abstract class CommandsMixin {
    //? if >=26.4 {
    /*@Inject(method = "registerVanillaCommands", at = @At("TAIL"))
    private static void mcskincreator$addTheCommand(CommandDispatcher<CommandSourceStack> dispatcher,
                                                    Commands.CommandSelection selection, CommandBuildContext context,
                                                    CallbackInfo info) {
        SkinRefresh.register(dispatcher);
    }
    *///?} else {
    @Shadow
    @Final
    private CommandDispatcher<CommandSourceStack> dispatcher;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void mcskincreator$addTheCommand(CallbackInfo info) {
        SkinRefresh.register(this.dispatcher);
    }
    //?}
}
