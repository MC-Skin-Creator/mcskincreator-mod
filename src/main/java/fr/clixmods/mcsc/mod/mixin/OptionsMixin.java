/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.mixin;

import java.util.Arrays;

import fr.clixmods.mcsc.mod.studio.Studio;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the studio's key to the game's controls - on Quilt, and only there.
 *
 * <p>The other loaders have a call for this, see {@code Platform#registerKey}, and what Quilt
 * had went with QSL. The controls screen and the options file both read one array, which is
 * final. It is made longer just before the options are read, so that the key the player chose
 * comes back with the others: the same place the Fabric API does it.
 */
@Mixin(Options.class)
public abstract class OptionsMixin {
    @Mutable
    @Final
    @Shadow
    public KeyMapping[] keyMappings;

    @Inject(method = "load", at = @At("HEAD"))
    private void mcskincreator$addTheStudioKey(CallbackInfo info) {
        KeyMapping studio = Studio.key();
        if (!Arrays.asList(this.keyMappings).contains(studio)) {
            KeyMapping[] longer = Arrays.copyOf(this.keyMappings, this.keyMappings.length + 1);
            longer[longer.length - 1] = studio;
            this.keyMappings = longer;
        }
    }
}
