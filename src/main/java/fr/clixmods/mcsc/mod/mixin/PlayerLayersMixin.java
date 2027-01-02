/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.accessory.AccessoryLayer;
import fr.clixmods.mcsc.mod.companion.CompanionLayer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives the player renderer two layers more: the 3D accessories, and the companion.
 *
 * <p>The game adds its own layers - armour, cape, held items - at the end of this
 * constructor, through a protected method, and lets nobody else in. Fabric, NeoForge and
 * Forge each have an event for it and Quilt has none left, so one mixin on a constructor
 * whose arguments never moved is less code than three events and a mixin.
 *
 * <p>It extends the class the method is on, and calls it through {@code super}, so that the
 * name is an ordinary reference every loader's remapper follows, with nothing to shadow.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
//? if >=1.21.9 {
@Mixin(net.minecraft.client.renderer.entity.player.AvatarRenderer.class)
//?} else {
/*@Mixin(net.minecraft.client.renderer.entity.player.PlayerRenderer.class)
*///?}
public abstract class PlayerLayersMixin extends LivingEntityRenderer {
    private PlayerLayersMixin(EntityRendererProvider.Context context, EntityModel model, float shadow) {
        super(context, model, shadow);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void mcskincreator$addAccessories(EntityRendererProvider.Context context, boolean slim,
                                              CallbackInfo info) {
        super.addLayer(new AccessoryLayer((RenderLayerParent) this));
        super.addLayer(new CompanionLayer((RenderLayerParent) this, slim));
    }
}
