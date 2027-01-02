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

import fr.clixmods.mcsc.mod.scene.PosedState;
import fr.clixmods.mcsc.mod.scene.WorldPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Pose;
//? if <1.21.2 {
/*import net.minecraft.client.player.AbstractClientPlayer;
*///?}

/**
 * What a character wears this frame, and how it moves.
 *
 * @param behind how far back what hangs from the torso is carried, in texels: the thickness
 *               of a chestplate
 */
public record Outfit(List<WornAccessory> worn, Drive drive, float behind) {
    private static final Outfit NONE = new Outfit(List.of(), Drive.STILL, 0);

    /** How far a chestplate stands off the torso. */
    private static final float ARMOUR = 1;

    /** Of the one player who wears any: the player of this client. */
    private static final Momentum MOMENTUM = new Momentum();

    /** A figure the mod builds carries its own, and nothing but its pose moves it. */
    public static Outfit of(PosedState figure) {
        return new Outfit(WornAccessory.visible(figure.accessories), drive(figure, 0, 0), 0);
    }

    //? if >=1.21.2 {
    public static Outfit of(AvatarRenderState state) {
        if (state instanceof PosedState figure) {
            return of(figure);
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.getId() != state.id) {
            return NONE;
        }
        return of(player, state);
    }
    //?} else {
    /*public static Outfit of(AbstractClientPlayer wearer, float limbSwing, float limbSwingAmount,
                            float partialTick, float ageInTicks) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != wearer || player == null) {
            return NONE;
        }
        AvatarRenderState state = new AvatarRenderState();
        if (WorldPose.applies(player.getUUID())) {
            WorldPose.apply(state);
        } else {
            state.walkAnimationPos = limbSwing;
            state.walkAnimationSpeed = limbSwingAmount;
            state.ageInTicks = ageInTicks;
            state.swimAmount = player.getSwimAmount(partialTick);
            state.isFallFlying = player.isFallFlying();
            state.pose = player.getPose();
        }
        return of(player, state);
    }
    *///?}

    private static Outfit of(LocalPlayer player, AvatarRenderState state) {
        List<WornAccessory> worn = PlayerAccessories.on(player);
        if (worn.isEmpty()) {
            return NONE;
        }
        MOMENTUM.follow(player);
        boolean posed = WorldPose.applies(player.getUUID());
        return new Outfit(worn, drive(state, posed ? 0 : MOMENTUM.lift(), posed ? 0 : MOMENTUM.turn()),
                PlayerAccessories.armoured(player) ? ARMOUR : 0);
    }

    private static Drive drive(AvatarRenderState state, double lift, double turn) {
        double flat = state.isFallFlying || state.hasPose(Pose.SLEEPING) ? 1 : state.swimAmount;
        return Drive.of(state.ageInTicks, state.walkAnimationPos, state.walkAnimationSpeed, lift, turn, flat);
    }
}
