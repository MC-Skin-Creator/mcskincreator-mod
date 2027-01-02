/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//? if >=1.21.2 {
package fr.clixmods.mcsc.mod.mixin;

import fr.clixmods.mcsc.mod.scene.ArmBend;
import fr.clixmods.mcsc.mod.scene.WorldPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Holds the arms where the wave and the T-pose want them, on every target with render
 * states. Before them PlayerModelMixin bends the whole model, these two poses included.
 *
 * <p>No field of a render state leads there. The model reads its arms from a walk, a
 * swing, a swim and a list of item poses: throwing a trident lifts an arm but cannot wave
 * it, and nothing spreads both. The model's parts cannot be set from outside either, since
 * the game bends them again just before drawing, from the state alone.
 *
 * <p>It is on the humanoid model rather than the player's because armour is a humanoid
 * model of its own, bent from the same state: on the player's, a chestplate's sleeves
 * would hang while the arms are up. Every other humanoid costs two type checks.
 *
 * <p>The descriptor is spelled out because javac adds a bridge of the same name.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL"))
    private void mcskincreator$holdTheArms(HumanoidRenderState state, CallbackInfo info) {
        ArmBend arms = WorldPose.armsOf(state);
        if (arms == null) {
            return;
        }
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        model.rightArm.xRot = arms.rightX();
        model.rightArm.yRot = 0;
        model.rightArm.zRot = arms.rightZ();
        model.leftArm.xRot = arms.leftX();
        model.leftArm.yRot = 0;
        model.leftArm.zRot = arms.leftZ();
    }
}
//?}
