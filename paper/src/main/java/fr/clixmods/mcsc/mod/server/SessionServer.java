/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

import com.destroystokyo.paper.profile.ProfileProperty;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * The signed profile of an account, asked of Mojang directly.
 *
 * <p>Paper has a call for this, {@code PlayerProfile.update()}, and it cannot be used: it
 * answers from the server's cache, which holds the skin the player joined with.
 */
final class SessionServer {
    private static final String PROFILE = "https://sessionserver.mojang.com/session/minecraft/profile/";
    static final String TEXTURES = "textures";

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    private SessionServer() {
    }

    /** The {@code textures} property, or null for an account Mojang does not know. Blocks. */
    static ProfileProperty textures(UUID id) throws IOException {
        HttpRequest request = HttpRequest
                .newBuilder(URI.create(PROFILE + id.toString().replace("-", "") + "?unsigned=false"))
                .timeout(TIMEOUT)
                .header("User-Agent", "mcskincreator-plugin")
                .GET()
                .build();
        HttpResponse<String> response;
        try {
            response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException stopping) {
            Thread.currentThread().interrupt();
            return null;
        }
        if (response.statusCode() == 204 || response.statusCode() == 404) {
            return null;
        }
        if (response.statusCode() != 200) {
            throw new IOException("the session server answered HTTP " + response.statusCode());
        }
        return textures(response.body());
    }

    /** The same property, out of what Mojang answered. */
    static ProfileProperty textures(String profile) throws IOException {
        try {
            for (JsonElement entry : JsonParser.parseString(profile).getAsJsonObject().getAsJsonArray("properties")) {
                JsonObject property = entry.getAsJsonObject();
                if (TEXTURES.equals(property.get("name").getAsString())) {
                    JsonElement signature = property.get("signature");
                    return new ProfileProperty(TEXTURES, property.get("value").getAsString(),
                            signature == null ? null : signature.getAsString());
                }
            }
            return null;
        } catch (JsonParseException | IllegalStateException | ClassCastException | NullPointerException malformed) {
            throw new IOException("the session server's answer is not a profile", malformed);
        }
    }
}
