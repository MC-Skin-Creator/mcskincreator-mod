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
import java.util.Base64;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The skin to put back on the account, written down before the first other one is sent and
 * deleted once it is back: a game that stops halfway finds it again.
 *
 * @param account whose skin it is
 */
record OriginalSkin(UUID account, byte[] png, boolean slim) {
    static final String FILE_NAME = "skin-to-put-back.json";

    /** @return the skin, or null when the file is not there */
    static OriginalSkin read(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            return new OriginalSkin(UUID.fromString(json.get("account").getAsString()),
                    Base64.getDecoder().decode(json.get("png").getAsString()),
                    json.get("slim").getAsBoolean());
        } catch (RuntimeException malformed) {
            throw new IOException("not a skin to put back: " + file, malformed);
        }
    }

    void write(Path file) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty("account", this.account.toString());
        json.addProperty("png", Base64.getEncoder().encodeToString(this.png));
        json.addProperty("slim", this.slim);
        Files.createDirectories(file.getParent());
        Files.writeString(file, json.toString(), StandardCharsets.UTF_8);
    }
}
