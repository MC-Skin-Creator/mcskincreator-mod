/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreator;

/**
 * What the owner of a server decides, in {@code config/mcskincreator/server.json}. The file
 * is written with its defaults when there is none, so that it can be found.
 *
 * @param automaticSkins whether players may be shown with skins that follow the game. One
 *                       that says a player is hurt tells the others what the game does not.
 */
record ServerSettings(boolean automaticSkins) {
    static final String FILE_NAME = "server.json";
    private static final String AUTOMATIC_SKINS = "automaticSkins";

    static ServerSettings at(Path file) {
        if (!Files.isRegularFile(file)) {
            write(file);
            return new ServerSettings(true);
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonElement automatic = json.get(AUTOMATIC_SKINS);
            return new ServerSettings(automatic == null || automatic.getAsBoolean());
        } catch (IOException | RuntimeException cause) {
            // Somebody wrote in it, and most likely to refuse.
            MCSkinCreator.LOGGER.warn("Could not read {}: automatic skins are refused", file, cause);
            return new ServerSettings(false);
        }
    }

    private static void write(Path file) {
        JsonObject json = new JsonObject();
        json.addProperty(AUTOMATIC_SKINS, true);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, json.toString(), StandardCharsets.UTF_8);
        } catch (IOException cause) {
            MCSkinCreator.LOGGER.warn("Could not write {}", file, cause);
        }
    }
}
