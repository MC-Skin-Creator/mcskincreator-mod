/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * What the player of this client wears on top of their skin.
 *
 * <p>The skin goes to Mojang and comes back on its own. An accessory has nowhere to go: it
 * lives on this computer, in one small file, and only this client draws it. It is put on
 * when a skin is applied, so a skin applied without one takes the last one off.
 */
public final class PlayerAccessories {
    private static final String FILE_NAME = "accessories.json";
    private static final String WEARER = "player";

    /** Whose accessories these are, and the switch for the lot. */
    private static volatile UUID wearer;
    private static volatile List<WornAccessory> applied = List.of();
    private static boolean loaded;

    /** The edit in progress, on the character in the world, while the editor looks at them. */
    private static volatile UUID editor;
    private static volatile List<WornAccessory> edited = List.of();

    private PlayerAccessories() {
    }

    /** What to draw on {@code id}: nothing for anybody but the player of this client. */
    public static List<WornAccessory> of(UUID id) {
        load();
        UUID editing = editor;
        if (editing != null && editing.equals(id)) {
            return edited;
        }
        UUID owner = wearer;
        return owner != null && owner.equals(id) ? applied : List.of();
    }

    /**
     * What to draw on a player of the world. Nothing when invisible, which a
     * floating hat would give away; no hat over a helmet or a pumpkin, and nothing on a back
     * that already carries something. Ears stand out of a helmet, and a tail out of anything.
     */
    static List<WornAccessory> on(AbstractClientPlayer player) {
        List<WornAccessory> worn = wornBy(player);
        if (worn.isEmpty() || player.isInvisible()) {
            return List.of();
        }
        boolean hat = player.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean back = !carrying(player);
        return hat && back ? worn : worn.stream().filter(one -> {
            String slot = Accessories.byId(one.id()).slot();
            return (hat || !Accessories.HAT.equals(slot)) && (back || !Accessories.BACK.equals(slot));
        }).toList();
    }

    /** Whether a cape or wings of the mod are on that back, in place of the game's cape. */
    public static boolean onBack(AbstractClientPlayer player) {
        List<WornAccessory> worn = wornBy(player);
        return !worn.isEmpty() && WornAccessory.covers(worn, Accessories.BACK) && !carrying(player);
    }

    /** What a player wears, seen or not: only this client's has anything so far. */
    private static List<WornAccessory> wornBy(AbstractClientPlayer player) {
        return player == Minecraft.getInstance().player ? of(player.getUUID()) : List.of();
    }

    /** Whether something is worn on the torso that what hangs from it has to clear. */
    static boolean armoured(AbstractClientPlayer player) {
        return !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
    }

    /**
     * Whether the chest slot holds what is carried on the back: an elytra, or the backpack of
     * another mod. Told by name: no tag says it, and other mods' elytra are named so too.
     */
    private static boolean carrying(AbstractClientPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.isEmpty()) {
            return false;
        }
        String name = BuiltInRegistries.ITEM.getKey(chest.getItem()).getPath();
        return name.contains("elytra") || name.contains("backpack");
    }

    /** Puts these on for good, in place of whatever was worn, and remembers it. */
    public static void wear(UUID id, List<WornAccessory> worn) {
        load();
        applied = WornAccessory.shown(worn);
        wearer = id;
        write(file(), id, applied);
    }

    /** Shows these on {@code id} until {@link #stopPreviewing()}. */
    public static void preview(UUID id, List<WornAccessory> worn) {
        edited = WornAccessory.shown(worn);
        editor = id;
    }

    public static void stopPreviewing() {
        editor = null;
        edited = List.of();
    }

    private static Path file() {
        return Platform.configDir().resolve("mcskincreator").resolve(FILE_NAME);
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        JsonObject json = read(file());
        if (json != null) {
            try {
                UUID id = UUID.fromString(json.get(WEARER).getAsString());
                applied = WornAccessory.read(json);
                wearer = id;
            } catch (RuntimeException cause) {
                MCSkinCreatorClient.LOGGER.warn("Unreadable accessories in {}", file(), cause);
            }
        }
    }

    /** @return what the file holds, or null when there is none or it cannot be read */
    private static JsonObject read(Path file) {
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | JsonParseException | IllegalStateException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the accessories from {}", file, cause);
            return null;
        }
    }

    private static void write(Path file, UUID id, List<WornAccessory> worn) {
        JsonObject json = new JsonObject();
        for (int index = worn.size() - 1; index >= 0; index--) {
            json = WornAccessory.put(json, worn.get(index), null);
        }
        json.addProperty(WEARER, id.toString());
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, json.toString(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not write the accessories to {}", file, cause);
        }
    }
}
