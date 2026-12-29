/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * What a character holds and wears, copied from what the player does.
 *
 * <p>There is no list of items to pick from: the player already has one, and it is their
 * inventory. The items are written the way the game writes them, so enchantments, dyes and
 * trims come along.
 */
final class StudioItems {
    static final List<EquipmentSlot> HANDS = List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);
    static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private StudioItems() {
    }

    /** {@code worn} with these slots taken from {@code player}; an empty one is left out. */
    static JsonObject copy(JsonObject worn, LivingEntity player, List<EquipmentSlot> slots,
                           RegistryAccess registries) {
        JsonObject copied = without(worn, slots);
        for (EquipmentSlot slot : slots) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                ItemStack.CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, registries), stack.copy())
                        .result().ifPresent(json -> copied.add(slot.getName(), json));
            }
        }
        return copied;
    }

    static JsonObject without(JsonObject worn, List<EquipmentSlot> slots) {
        JsonObject left = worn.deepCopy();
        slots.forEach(slot -> left.remove(slot.getName()));
        return left;
    }

    static boolean holdsAny(JsonObject worn, List<EquipmentSlot> slots) {
        return slots.stream().anyMatch(slot -> worn.has(slot.getName()));
    }

    /** What is in that slot, or nothing: an item this game does not know included. */
    static ItemStack read(JsonObject worn, EquipmentSlot slot, RegistryAccess registries) {
        JsonElement json = worn.get(slot.getName());
        if (json == null) {
            return ItemStack.EMPTY;
        }
        return ItemStack.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, registries), json)
                .result().orElse(ItemStack.EMPTY);
    }
}
