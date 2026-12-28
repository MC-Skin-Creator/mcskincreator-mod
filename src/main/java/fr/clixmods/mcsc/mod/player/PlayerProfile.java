/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.player;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.skin.SkinModel;

/**
 * What a public profile of Mojang's session server says of a player.
 *
 * @param name  the player's name, as they write it
 * @param skin  the address of their skin over https, or empty for one of the game's default
 *              skins
 * @param model the arms the skin is worn with
 */
public record PlayerProfile(String name, Optional<String> skin, SkinModel model) {
    static final String TEXTURE_HOST = "textures.minecraft.net";

    /**
     * Reads a profile.
     *
     * <p>The {@code textures} property is itself base64-encoded JSON, and names the skin over
     * plain HTTP; it is read back over HTTPS, which the texture server answers too. An
     * address on any other host is refused: a player's pixels are read only from where
     * Mojang keeps them.
     *
     * @throws IllegalArgumentException when {@code json} is not a profile
     */
    public static PlayerProfile parse(String json) {
        try {
            JsonObject profile = JsonParser.parseString(json).getAsJsonObject();
            String name = string(profile, "name");
            JsonElement properties = profile.get("properties");
            if (properties != null && properties.isJsonArray()) {
                for (JsonElement property : properties.getAsJsonArray()) {
                    if (property.isJsonObject()
                            && "textures".equals(string(property.getAsJsonObject(), "name"))) {
                        return textured(name, string(property.getAsJsonObject(), "value"));
                    }
                }
            }
            return new PlayerProfile(name, Optional.empty(), SkinModel.WIDE);
        } catch (JsonParseException | IllegalStateException | ClassCastException malformed) {
            throw new IllegalArgumentException("not a profile", malformed);
        }
    }

    private static PlayerProfile textured(String name, String encoded) {
        String decoded = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
        JsonObject textures = JsonParser.parseString(decoded).getAsJsonObject().getAsJsonObject("textures");
        JsonObject skin = textures == null ? null : textures.getAsJsonObject("SKIN");
        if (skin == null) {
            return new PlayerProfile(name, Optional.empty(), SkinModel.WIDE);
        }
        URI address = URI.create(string(skin, "url"));
        if (!isTexture(address)) {
            throw new IllegalArgumentException("a skin kept somewhere else than on " + TEXTURE_HOST);
        }
        // Mojang names the slim model and says nothing of the classic one.
        JsonObject metadata = skin.getAsJsonObject("metadata");
        boolean slim = metadata != null && "slim".equals(string(metadata, "model"));
        return new PlayerProfile(name, Optional.of(secure(address)), slim ? SkinModel.SLIM : SkinModel.WIDE);
    }

    /** Whether an address is one of Mojang's texture server, which still writes them over http. */
    static boolean isTexture(URI address) {
        return TEXTURE_HOST.equalsIgnoreCase(address.getHost())
                && ("https".equalsIgnoreCase(address.getScheme()) || "http".equalsIgnoreCase(address.getScheme()));
    }

    /** The same texture over https. */
    static String secure(URI texture) {
        return "https://" + TEXTURE_HOST + texture.getRawPath();
    }

    private static String string(JsonObject json, String key) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }
}
