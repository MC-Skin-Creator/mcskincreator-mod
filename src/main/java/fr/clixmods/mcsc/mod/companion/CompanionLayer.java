/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//~ figure
package fr.clixmods.mcsc.mod.companion;

import com.mojang.blaze3d.vertex.PoseStack;

//? if >=1.21.2 {
import fr.clixmods.mcsc.mod.accessory.WornAccessory;
import fr.clixmods.mcsc.mod.scene.PosedState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Pose;
//?} else {
/*import net.minecraft.client.player.AbstractClientPlayer;
*///?}
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}

/**
 * Draws the companion on a player's shoulder, as a layer of the game's own player renderer,
 * in the world as in the editor's scene. It follows the bent model and not the pose asked for,
 * so it stays on the shoulder whatever bent it.
 */
//? if >=1.21.2 {
public final class CompanionLayer
        extends RenderLayer<AvatarRenderState, HumanoidModel<AvatarRenderState>> {
    private final boolean slim;

    public CompanionLayer(RenderLayerParent<AvatarRenderState, HumanoidModel<AvatarRenderState>> renderer,
                          boolean slim) {
        super(renderer);
        this.slim = slim;
    }

    private static CompanionWearer wearer(AvatarRenderState state) {
        if (state instanceof PosedState posed) {
            return CompanionWearer.figure(posed.companion, !WornAccessory.visible(posed.accessories).isEmpty());
        }
        CompanionWearer wearer = CompanionWearer.entity(state.id);
        return wearer == null ? null
                : wearer.beside(state.parrotOnLeftShoulder != null, state.parrotOnRightShoulder != null);
    }

    private static CompanionRender.Doing doing(AvatarRenderState state) {
        return new CompanionRender.Doing(state.ageInTicks, state.walkAnimationSpeed,
                state.hasPose(Pose.SLEEPING), state.swimAmount > 0.5F, state.isFallFlying);
    }
//?} else {
/*public final class CompanionLayer
        extends RenderLayer<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> {
    private final boolean slim;

    public CompanionLayer(RenderLayerParent<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> renderer,
                          boolean slim) {
        super(renderer);
        this.slim = slim;
    }
*///?}

    //? if >=1.21.9 {
    @Override
    public void submit(PoseStack stack, SubmitNodeCollector collector, int light,
                       AvatarRenderState state, float yRot, float xRot) {
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        CompanionRender.each(wearer(state), doing(state), getParentModel(), this.slim, stack, (part, material) ->
                collector.submitModelPart(part, stack, material, light, overlay, null));
    }
    //?} elif >=1.21.2 {
    /*@Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light,
                       AvatarRenderState state, float yRot, float xRot) {
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        CompanionRender.each(wearer(state), doing(state), getParentModel(), this.slim, stack, (part, material) ->
                part.render(stack, buffers.getBuffer(material), light, overlay));
    }
    *///?} else {
    /*@Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float headYaw, float headPitch) {
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        CompanionRender.each(CompanionWearer.entity(player.getId()),
                new CompanionRender.Doing(ageInTicks, limbSwingAmount, player.isSleeping(),
                        player.getSwimAmount(partialTick) > 0.5F, player.isFallFlying()),
                getParentModel(), this.slim, stack, (part, material) ->
                        part.render(stack, buffers.getBuffer(material), light, overlay));
    }
    *///?}
}
