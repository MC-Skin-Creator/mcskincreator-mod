/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//~ figure
package fr.clixmods.mcsc.mod.glow;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else {
/*import net.minecraft.client.renderer.RenderType;
*///?}
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
//?} else {
/*import net.minecraft.client.player.AbstractClientPlayer;
*///?}

/**
 * Draws the glowing texels over a player's skin: the player's own model a second time, at
 * full light, the way the game does a spider's or an enderman's eyes.
 */
//? if >=1.21.2 {
public final class GlowLayer
        extends RenderLayer<AvatarRenderState, HumanoidModel<AvatarRenderState>> {
    public GlowLayer(RenderLayerParent<AvatarRenderState, HumanoidModel<AvatarRenderState>> renderer) {
        super(renderer);
    }
//?} else {
/*public final class GlowLayer
        extends RenderLayer<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> {
    public GlowLayer(RenderLayerParent<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }
*///?}

    /** Block light and sky light at their most, for the targets whose shader still looks. */
    public static final int FULL_BRIGHT = 15728880;

    /**
     * How the glow is drawn. The game's eyes, which no light reaches at all - except before
     * 1.21.2, where they are added to what is under them: a glowing texel in daylight would
     * come out twice as bright, and the sheet's alpha would count for nothing. There it is
     * the warden's, which blends; it only keeps the shade of each side of a limb.
     */
    public static RenderType material(Identifier texture) {
        //? if >=1.21.11 {
        return RenderTypes.eyes(texture);
        //?} elif >=1.21.2 {
        /*return RenderType.eyes(texture);
        *///?} else {
        /*return RenderType.entityTranslucentEmissive(texture);
        *///?}
    }

    // The glow is submitted after the skin it lies on, as the game orders its eyes.
    //? if >=26.3 {
    /*@Override
    public void submit(PoseStack stack, SubmitNodeCollector collector, int light,
                       AvatarRenderState state, float yRot, float xRot) {
        Identifier glow = PlayerGlow.on(state);
        if (glow != null) {
            collector.order(1).submitModel(getParentModel(), state, stack, material(glow), FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, state.outlineColor);
        }
    }
    *///?} elif >=1.21.9 {
    @Override
    public void submit(PoseStack stack, SubmitNodeCollector collector, int light,
                       AvatarRenderState state, float yRot, float xRot) {
        Identifier glow = PlayerGlow.on(state);
        if (glow != null) {
            collector.order(1).submitModel(getParentModel(), state, stack, material(glow), FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, state.outlineColor, null);
        }
    }
    //?} elif >=1.21.2 {
    /*@Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light,
                       AvatarRenderState state, float yRot, float xRot) {
        Identifier glow = PlayerGlow.on(state);
        if (glow != null) {
            getParentModel().renderToBuffer(stack, buffers.getBuffer(material(glow)), FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY);
        }
    }
    *///?} elif >=1.21 {
    /*@Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float headYaw, float headPitch) {
        Identifier glow = PlayerGlow.onEntity(player.getId());
        if (glow != null) {
            getParentModel().renderToBuffer(stack, buffers.getBuffer(material(glow)), FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY);
        }
    }
    *///?} else {
    /*@Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float headYaw, float headPitch) {
        Identifier glow = PlayerGlow.onEntity(player.getId());
        if (glow != null) {
            getParentModel().renderToBuffer(stack, buffers.getBuffer(material(glow)), FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
    *///?}
}
