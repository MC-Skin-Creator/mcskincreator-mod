/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.glow;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.scene.PosedState;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.FrontSprite;
import fr.clixmods.mcsc.mod.skin.ManagedTexture;
import fr.clixmods.mcsc.mod.skin.Png;
import fr.clixmods.mcsc.mod.skin.SkinPixels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;

/**
 * The glow over the skin of this client's player.
 *
 * <p>A skin sent to Mojang cannot glow, so the {@link GlowSheet} stays on this computer, in
 * one small file, and only this client draws it. It is made for one skin and no other: it is
 * put on when that skin is applied, and taken off when the account turns out to wear
 * something else.
 *
 * <p>Client thread only, like everything that uploads a texture.
 */
public final class PlayerGlow {
    private static final String FILE_NAME = "glow.json";
    private static final String WEARER = "player";
    /** A 64x64 PNG in base64: the colour that glows, and how much of it in the alpha. */
    private static final String FIELD = "glow";

    private static final ManagedTexture APPLIED = new ManagedTexture("glow");
    private static UUID wearer;
    private static String mask;
    private static boolean loaded;

    /** The edit in progress, on the character in the world, while the editor looks at them. */
    private static final ManagedTexture EDITED = new ManagedTexture("editing_glow");
    private static UUID editor;

    private PlayerGlow() {
    }

    /** The texture to lay over the skin of {@code id}, or null: nobody else's ever glows. */
    public static Identifier of(UUID id) {
        load();
        if (editor != null && editor.equals(id)) {
            return EDITED.isUploaded() ? EDITED.id() : null;
        }
        return wearer != null && wearer.equals(id) && APPLIED.isUploaded() ? APPLIED.id() : null;
    }

    /** What was applied, as a {@link GlowMask} to hand over with the skin; null for no glow. */
    public static String mask() {
        load();
        return mask;
    }

    /** {@link #of} for a render state: the mod's own figure carries it. */
    public static Identifier on(Object state) {
        if (state instanceof PosedState posed) {
            return posed.glow;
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
        return null;
    }

    /** {@link #of} for an entity of the world. An invisible player would be given away by it. */
    public static Identifier onEntity(int entity) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null || player.getId() != entity || player.isInvisible()
                ? null : of(player.getUUID());
    }

    /** @param sheet a {@link GlowSheet}, or null for a skin that does not glow */
    public static void wear(UUID id, byte[] sheet) {
        // What the file says is about to be replaced.
        loaded = true;
        wearer = id;
        mask = GlowMask.encode(sheet);
        show(APPLIED, sheet);
        write(file(), id, sheet);
    }

    /** Takes it off for good: the account wears a skin it was not made for. */
    public static void takeOff() {
        load();
        if (wearer != null) {
            wear(wearer, null);
        }
    }

    /** Shows this on {@code id}, in place of what was applied, until {@link #stopPreviewing()}. */
    public static void preview(UUID id, byte[] sheet) {
        show(EDITED, sheet);
        editor = id;
    }

    public static void stopPreviewing() {
        editor = null;
        EDITED.close();
    }

    /** Puts a sheet on a texture, or empties it. */
    public static void show(ManagedTexture texture, byte[] sheet) {
        if (sheet == null) {
            texture.close();
        } else {
            texture.refresh(sheet, FrontSprite.SKIN_SIZE, FrontSprite.SKIN_SIZE);
        }
    }

    /** A sheet as the one string a JSON field holds it in. */
    public static String encode(byte[] sheet) {
        return Base64.getEncoder().encodeToString(
                Png.encode(sheet, FrontSprite.SKIN_SIZE, FrontSprite.SKIN_SIZE));
    }

    /** @return the sheet, or null for anything that is not a 64x64 picture */
    public static byte[] decode(String field) throws IOException {
        byte[] png;
        try {
            png = Base64.getDecoder().decode(field);
        } catch (IllegalArgumentException notBase64) {
            return null;
        }
        // A sheet of pure noise still fits in this: anything longer is no sheet of ours.
        return Png.isPng(png) && png.length <= Composite.BYTES * 2 ? SkinPixels.rgba(png) : null;
    }

    private static Path file() {
        return Platform.configDir().resolve("mcskincreator").resolve(FILE_NAME);
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Path file = file();
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            UUID id = UUID.fromString(json.get(WEARER).getAsString());
            byte[] sheet = decode(json.get(FIELD).getAsString());
            show(APPLIED, sheet);
            mask = GlowMask.encode(sheet);
            wearer = id;
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the glow from {}", file, cause);
        }
    }

    private static void write(Path file, UUID id, byte[] sheet) {
        try {
            if (sheet == null) {
                Files.deleteIfExists(file);
                return;
            }
            JsonObject json = new JsonObject();
            json.addProperty(WEARER, id.toString());
            json.addProperty(FIELD, encode(sheet));
            Files.createDirectories(file.getParent());
            Files.writeString(file, json.toString(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not write the glow to {}", file, cause);
        }
    }
}
