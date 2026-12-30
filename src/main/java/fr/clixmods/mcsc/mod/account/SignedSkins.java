/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.account;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.server.SignedSkin;
import fr.clixmods.mcsc.mod.server.SkinParts;
import fr.clixmods.mcsc.mod.server.SkinRequest;

/**
 * The skins of this account that Mojang has signed, by what they look like.
 *
 * <p>Each is the {@code textures} property of the public profile, taken down while the skin
 * was on the account. Anybody can read it there: nothing here is a secret, and nothing of
 * the session. It says who it belongs to, so those of another account are not offered.
 */
public final class SignedSkins {
    static final String FILE_NAME = "signed-skins.json";

    private static SignedSkins current;

    /** A signed skin, and the name a server knows it by. */
    public record Entry(SkinRequest name, SkinParts.Signed signed) {
    }

    private final Path file;
    private final Map<String, SkinParts.Signed> skins = new LinkedHashMap<>();

    private SignedSkins(Path file) {
        this.file = file;
        read();
    }

    public static synchronized SignedSkins get() {
        if (current == null) {
            current = at(Platform.configDir().resolve("mcskincreator").resolve(FILE_NAME));
        }
        return current;
    }

    static SignedSkins at(Path file) {
        return new SignedSkins(file);
    }

    /** @return the skin that looks like {@code look} on {@code account}, or null when it was never signed */
    public synchronized Entry of(UUID account, String look) {
        SkinParts.Signed signed = this.skins.get(look);
        SignedSkin skin = signed == null ? null : SignedSkin.read(signed.value());
        return skin == null || skin.texture() == null || !account.equals(skin.owner()) ? null
                : new Entry(new SkinRequest(skin.texture(), skin.model()), signed);
    }

    synchronized void put(String look, SkinParts.Signed signed) {
        this.skins.put(look, signed);
        write();
    }

    private void read() {
        if (!Files.isRegularFile(this.file)) {
            return;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(this.file, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                JsonObject skin = entry.getValue().getAsJsonObject();
                this.skins.put(entry.getKey(), new SkinParts.Signed(
                        skin.get("value").getAsString(), skin.get("signature").getAsString()));
            }
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the signed skins from {}", this.file, cause);
        }
    }

    private void write() {
        JsonObject json = new JsonObject();
        this.skins.forEach((look, signed) -> {
            JsonObject skin = new JsonObject();
            skin.addProperty("value", signed.value());
            skin.addProperty("signature", signed.signature());
            json.add(look, skin);
        });
        try {
            Files.createDirectories(this.file.getParent());
            Files.writeString(this.file, json.toString(), StandardCharsets.UTF_8);
        } catch (IOException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not write the signed skins to {}", this.file, cause);
        }
    }
}
