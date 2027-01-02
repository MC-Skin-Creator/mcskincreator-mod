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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.scene.PosedState;
import fr.clixmods.mcsc.mod.sharing.ClientSharing;
import fr.clixmods.mcsc.mod.sharing.LookFields;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

/**
 * What the players wear on top of their skin.
 *
 * <p>The skin goes to Mojang and comes back on its own. An accessory has nowhere to go: it
 * lives on this computer, in one small file. It is put on when a skin is applied, so a skin
 * applied without one takes the last one off. On a server that has the mod the other players
 * are told of it, and what they wear comes the same way: see {@link ClientSharing}.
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

    /** What to draw on a render state: the mod's own figure carries it. */
    public static List<WornAccessory> on(Object state) {
        if (state instanceof PosedState posed) {
            return posed.accessories;
        }
        //? if >=1.21.9 {
        if (state instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState avatar) {
            return onEntity(avatar.id);
        }
        //?} elif >=1.21.2 {
        /*if (state instanceof net.minecraft.client.renderer.entity.state.PlayerRenderState avatar) {
            return onEntity(avatar.id);
        }
        *///?}
        return List.of();
    }

    /**
     * What to draw on an entity of the world. Nothing on an invisible player, whom a
     * floating hat would give away, nor over a helmet or a pumpkin, which is there instead.
     */
    public static List<WornAccessory> onEntity(int entity) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || !(client.level.getEntity(entity) instanceof Player player)) {
            return List.of();
        }
        List<WornAccessory> worn = player == client.player ? own()
                : ClientSharing.look(player.getUUID()).get(LookFields.ACCESSORIES);
        return worn.isEmpty() || player.isInvisible()
                || !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? List.of() : worn;
    }

    /**
     * What the player of this client wears in the world. By their account and not by their
     * entity, whose identifier is another on a server that does not check accounts.
     */
    private static List<WornAccessory> own() {
        return editor != null ? edited : of(Minecraft.getInstance().getUser().getProfileId());
    }

    /** What to tell the other players of a server, or null for nothing. Never the edit in progress. */
    public static JsonElement shared() {
        load();
        UUID owner = wearer;
        return owner != null && owner.equals(Minecraft.getInstance().getUser().getProfileId())
                ? WornAccessory.share(applied) : null;
    }

    /** Puts these on for good, in place of whatever was worn, and remembers it. */
    public static void wear(UUID id, List<WornAccessory> worn) {
        load();
        applied = WornAccessory.visible(worn);
        wearer = id;
        write(file(), id, applied);
        ClientSharing.changed();
    }

    /** Shows these on {@code id} until {@link #stopPreviewing()}. */
    public static void preview(UUID id, List<WornAccessory> worn) {
        edited = WornAccessory.visible(worn);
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
        for (WornAccessory one : worn) {
            json = WornAccessory.put(json, Accessories.byId(one.id()).slot(), one);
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
