/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.skin.SkinModel;

/**
 * What a profile's {@code textures} property says, once read: whose it is and what they
 * wear.
 *
 * <p>{@link #verified} is the only way a property reaches a player. It asks for Mojang's
 * signature and for the player's own UUID inside what is signed, so another player's
 * property, a hand-written one or one that was altered is refused, wherever it came from.
 *
 * @param owner   the account the property belongs to
 * @param texture the skin's texture, or null for one of the game's default skins
 * @param model   the arms it is worn with
 * @param cape    the cape's texture, or null without one
 */
public record SignedSkin(UUID owner, String texture, SkinModel model, String cape) {
    /** Whether Mojang signed a property. */
    @FunctionalInterface
    interface Signature {
        boolean valid();
    }

    /** A property that must not be put on a player, and why. */
    static final class RefusedException extends Exception {
        private static final long serialVersionUID = 1L;

        RefusedException(String why) {
            super(why);
        }
    }

    /**
     * Reads {@code value} for {@code player}.
     *
     * @throws RefusedException when Mojang did not sign it, or signed it for somebody else
     */
    static SignedSkin verified(String value, UUID player, Signature signature) throws RefusedException {
        if (!signature.valid()) {
            throw new RefusedException("not signed by Mojang");
        }
        SignedSkin skin = read(value);
        if (skin == null) {
            throw new RefusedException("unreadable");
        }
        if (!player.equals(skin.owner())) {
            throw new RefusedException("signed for another account");
        }
        return skin;
    }

    /** What {@code value} says, believed or not, or null when it cannot be read. */
    public static SignedSkin read(String value) {
        try {
            String json = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
            JsonObject payload = JsonParser.parseString(json).getAsJsonObject();
            UUID owner = uuid(payload.get("profileId").getAsString());
            JsonObject textures = payload.getAsJsonObject("textures");
            JsonObject skin = textures == null ? null : textures.getAsJsonObject("SKIN");
            JsonObject cape = textures == null ? null : textures.getAsJsonObject("CAPE");
            return new SignedSkin(owner, texture(skin), model(skin), texture(cape));
        } catch (IllegalArgumentException | IllegalStateException | ClassCastException
                | NullPointerException | JsonParseException malformed) {
            return null;
        }
    }

    /** Whether this is the skin a client said it had just applied. */
    public boolean answers(SkinRequest wanted) {
        return wanted.texture().equals(this.texture) && wanted.model() == this.model;
    }

    /** Whether a player would look the same wearing either: two properties are never equal. */
    boolean looksLike(SignedSkin other) {
        return other != null && Objects.equals(this.texture, other.texture)
                && this.model == other.model && Objects.equals(this.cape, other.cape);
    }

    private static String texture(JsonObject image) {
        if (image == null) {
            return null;
        }
        return SkinRequest.textureOf(image.get("url").getAsString())
                .orElseThrow(() -> new IllegalArgumentException("a texture kept somewhere else than at Mojang's"));
    }

    private static SkinModel model(JsonObject skin) {
        // Mojang names the slim model and says nothing of the classic one.
        JsonObject metadata = skin == null ? null : skin.getAsJsonObject("metadata");
        JsonElement model = metadata == null ? null : metadata.get("model");
        return model != null && "slim".equals(model.getAsString()) ? SkinModel.SLIM : SkinModel.WIDE;
    }

    /** Mojang writes a UUID without its dashes. */
    private static UUID uuid(String text) {
        String digits = text.replace("-", "");
        if (digits.length() != 32) {
            throw new IllegalArgumentException("not a UUID");
        }
        return new UUID(Long.parseUnsignedLong(digits.substring(0, 16), 16),
                Long.parseUnsignedLong(digits.substring(16), 16));
    }
}
