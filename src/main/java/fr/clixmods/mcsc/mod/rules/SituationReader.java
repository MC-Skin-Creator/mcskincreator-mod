/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.rules;

import java.util.List;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Reads a {@link Situation} from the running game: what the client already knows, and no more. */
final class SituationReader {
    private SituationReader() {
    }

    static Situation of(LocalPlayer player) {
        Level level = player.level();
        return new Situation(player.getHealth(), player.getMaxHealth(), player.getFoodData().getFoodLevel(),
                level.dimensionType().hasFixedTime() ? Situation.Sky.NONE : Situation.skyAt(time(level)),
                // The number behind the armour bar, so an elytra or a pumpkin is not armour.
                player.getArmorValue() > 0,
                List.of(item(player, EquipmentSlot.HEAD), item(player, EquipmentSlot.CHEST),
                        item(player, EquipmentSlot.LEGS), item(player, EquipmentSlot.FEET)),
                level.isRaining(), place(level), player.isUnderWater(), player.isOnFire());
    }

    /** From 26.1 a dimension has a clock of its own rather than sharing the world's time. */
    private static long time(Level level) {
        //? if >=26.1 {
        /*return level.getDefaultClockTime();
        *///?} else {
        return level.getDayTime();
        //?}
    }

    private static Situation.Place place(Level level) {
        if (level.dimension() == Level.NETHER) {
            return Situation.Place.NETHER;
        }
        return level.dimension() == Level.END ? Situation.Place.END : Situation.Place.ELSEWHERE;
    }

    private static String item(LocalPlayer player, EquipmentSlot slot) {
        ItemStack stack = player.getItemBySlot(slot);
        return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    /** Whether this version of the game has equipment made of {@code material}. */
    static boolean exists(Condition.Material material) {
        return material != Condition.Material.COPPER
                || BuiltInRegistries.ITEM.keySet().stream().anyMatch(id -> id.getPath().equals("copper_helmet"));
    }
}
