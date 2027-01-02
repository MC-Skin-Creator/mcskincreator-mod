/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//~ figure
package fr.clixmods.mcsc.mod.particle;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.clixmods.mcsc.mod.scene.PosedState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Pose;
//?} else {
/*import net.minecraft.client.player.AbstractClientPlayer;
*///?}

/**
 * Draws the particles around a player, as a layer of the game's own player renderer: it runs
 * when the player is drawn and at no other time, and a shader pack reaches it like the rest.
 */
//? if >=1.21.2 {
public final class ParticleLayer
        extends RenderLayer<AvatarRenderState, HumanoidModel<AvatarRenderState>> {
    public ParticleLayer(RenderLayerParent<AvatarRenderState, HumanoidModel<AvatarRenderState>> renderer) {
        super(renderer);
    }
//?} else {
/*public final class ParticleLayer
        extends RenderLayer<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> {
    public ParticleLayer(RenderLayerParent<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }
*///?}

    //? if >=1.21.9 {
    @Override
    public void submit(PoseStack stack, SubmitNodeCollector collector, int light,
                       AvatarRenderState state, float yRot, float xRot) {
        ParticleCloud cloud = cloud(stack, state);
        if (cloud != null) {
            collector.submitCustomGeometry(stack, cloud.material(), (pose, buffer) -> cloud.draw(buffer, light));
        }
    }
    //?} elif >=1.21.2 {
    /*@Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light,
                       AvatarRenderState state, float yRot, float xRot) {
        ParticleCloud cloud = cloud(stack, state);
        if (cloud != null) {
            cloud.draw(buffers.getBuffer(cloud.material()), light);
        }
    }
    *///?} else {
    /*@Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float headYaw, float headPitch) {
        ParticleCloud cloud = ParticleCloud.of(stack, PlayerParticles.onEntity(player.getId()),
                ageInTicks, limbSwingAmount, false);
        if (cloud != null) {
            cloud.draw(buffers.getBuffer(cloud.material()), light);
        }
    }
    *///?}

    //? if >=1.21.2 {
    private static ParticleCloud cloud(PoseStack stack, AvatarRenderState state) {
        return state.pose == Pose.SLEEPING ? null : ParticleCloud.of(stack, PlayerParticles.on(state),
                state.ageInTicks, state.walkAnimationSpeed, state instanceof PosedState);
    }
    //?}
}
