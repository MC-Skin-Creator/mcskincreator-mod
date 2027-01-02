/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//~ figure
package fr.clixmods.mcsc.mod.accessory;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
//?} else {
/*import net.minecraft.client.player.AbstractClientPlayer;
*///?}

/**
 * Draws the accessories on a player's head, as a layer of the game's own player renderer:
 * the head's turn, the world's light and a shader pack all reach them with nothing more to
 * do, in the world as in the editor's scene.
 */
//? if >=1.21.2 {
public final class AccessoryLayer
        extends RenderLayer<AvatarRenderState, HumanoidModel<AvatarRenderState>> {
    public AccessoryLayer(RenderLayerParent<AvatarRenderState, HumanoidModel<AvatarRenderState>> renderer) {
        super(renderer);
    }
//?} else {
/*public final class AccessoryLayer
        extends RenderLayer<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> {
    public AccessoryLayer(RenderLayerParent<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }
*///?}

    //? if >=1.21.9 {
    @Override
    public void submit(PoseStack stack, SubmitNodeCollector collector, int light,
                       AvatarRenderState state, float yRot, float xRot) {
        List<WornAccessory> worn = PlayerAccessories.on(state);
        if (worn.isEmpty()) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        stack.pushPose();
        getParentModel().head.translateAndRotate(stack);
        AccessoryModels.each(worn, (part, material) ->
                collector.submitModelPart(part, stack, material, light, overlay, null));
        stack.popPose();
    }
    //?} elif >=1.21.2 {
    /*@Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light,
                       AvatarRenderState state, float yRot, float xRot) {
        List<WornAccessory> worn = PlayerAccessories.on(state);
        if (worn.isEmpty()) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        stack.pushPose();
        getParentModel().head.translateAndRotate(stack);
        AccessoryModels.each(worn, (part, material) ->
                part.render(stack, buffers.getBuffer(material), light, overlay));
        stack.popPose();
    }
    *///?} else {
    /*@Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float headYaw, float headPitch) {
        List<WornAccessory> worn = PlayerAccessories.onEntity(player.getId());
        if (worn.isEmpty()) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        stack.pushPose();
        getParentModel().head.translateAndRotate(stack);
        AccessoryModels.each(worn, (part, material) ->
                part.render(stack, buffers.getBuffer(material), light, overlay));
        stack.popPose();
    }
    *///?}
}
