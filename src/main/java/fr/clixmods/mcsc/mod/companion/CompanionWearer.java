/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.companion;

import fr.clixmods.mcsc.mod.accessory.PlayerAccessories;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What the companion has to make room for on the character it sits on.
 *
 * @param entity    whom its movements are remembered for
 * @param hat       something wide on the head
 * @param armoured  a chestplate, whose sleeves are thicker than a skin's
 * @param elytra    folded on the back, or open
 * @param airborne  in the middle of a jump or a fall
 * @param leftFree  no parrot on that shoulder
 */
record CompanionWearer(int entity, Companion companion, boolean hat, boolean armoured, boolean elytra,
                       boolean airborne, boolean leftFree, boolean rightFree) {
    /** The mod's own figure, on the screen. */
    private static final int FIGURE = -1;

    static CompanionWearer figure(Companion companion, boolean hat) {
        return companion == null || !companion.visible() ? null
                : new CompanionWearer(FIGURE, companion, hat, false, false, false, true, true);
    }

    /** @return null for an entity with no companion, or one that must not be given away by it */
    static CompanionWearer entity(int entity) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || !(client.level.getEntity(entity) instanceof AbstractClientPlayer player)) {
            return null;
        }
        Companion companion = PlayerCompanion.of(player.getUUID());
        if (companion == null || player.isInvisible() || player.isSpectator()) {
            return null;
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        boolean elytra = chest.is(Items.ELYTRA);
        boolean hat = !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                || !PlayerAccessories.of(player.getUUID()).isEmpty();
        boolean airborne = !player.onGround() && !player.getAbilities().flying && !player.isInWater()
                && !player.onClimbable() && !player.isPassenger();
        boolean leftFree = true;
        boolean rightFree = true;
        //? if <1.21.2 {
        /*leftFree = player.getShoulderEntityLeft().isEmpty();
        rightFree = player.getShoulderEntityRight().isEmpty();
        *///?}
        return new CompanionWearer(entity, companion, hat, !chest.isEmpty() && !elytra, elytra,
                airborne, leftFree, rightFree);
    }

    /** From 1.21.2 the parrots are in the render state. */
    CompanionWearer beside(boolean leftParrot, boolean rightParrot) {
        return new CompanionWearer(this.entity, this.companion, this.hat, this.armoured, this.elytra,
                this.airborne, this.leftFree && !leftParrot, this.rightFree && !rightParrot);
    }
}
