/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.player;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;

/**
 * The players whose skin was started from, the latest first, in a file on this machine.
 *
 * <p>Only how to find each one again is kept, and the name they had: the skin is read anew,
 * so a player who changes theirs changes here too.
 */
public final class KnownPlayers {
    /** Each one is read again when the list opens, so the list is kept short. */
    public static final int MAX = 24;
    public static final String FILE_NAME = "players.json";

    /**
     * @param key  what finds them again, see {@link PlayerSkins.Found#key}
     * @param name what they are called in the list
     */
    public record Player(String key, String name) {
    }

    private final Path file;
    private final List<Player> players = new ArrayList<>();

    /** @param file where they are kept, or null to keep them for this opening alone */
    public KnownPlayers(Path file) {
        this.file = file;
        if (file != null && Files.isRegularFile(file)) {
            read();
        }
    }

    private void read() {
        try {
            for (JsonElement entry : JsonParser.parseString(Files.readString(this.file)).getAsJsonArray()) {
                JsonObject player = entry.getAsJsonObject();
                String key = player.get("key").getAsString();
                if (this.players.size() < MAX && !key.isBlank() && indexOf(key) < 0) {
                    this.players.add(new Player(key, player.get("name").getAsString()));
                }
            }
        } catch (IOException | RuntimeException cause) {
            // The ones read before the fault are kept.
            MCSkinCreatorClient.LOGGER.warn("Unreadable list of players in {}", this.file, cause);
        }
    }

    public List<Player> all() {
        return Collections.unmodifiableList(this.players);
    }

    private int indexOf(String key) {
        for (int index = 0; index < this.players.size(); index++) {
            if (this.players.get(index).key().equals(key)) {
                return index;
            }
        }
        return -1;
    }

    /** Puts a player first, whether or not they were in the list; the oldest makes way. */
    public void add(Player player) {
        int known = indexOf(player.key());
        if (known >= 0) {
            this.players.remove(known);
        }
        this.players.add(0, player);
        while (this.players.size() > MAX) {
            this.players.remove(this.players.size() - 1);
        }
        save();
    }

    /** Follows a player who has changed their name, where they are in the list. */
    public void rename(String key, String name) {
        int known = indexOf(key);
        if (known >= 0 && !this.players.get(known).name().equals(name)) {
            this.players.set(known, new Player(key, name));
            save();
        }
    }

    public void remove(String key) {
        if (this.players.removeIf(player -> player.key().equals(key))) {
            save();
        }
    }

    private void save() {
        if (this.file == null) {
            return;
        }
        JsonArray written = new JsonArray();
        for (Player player : this.players) {
            JsonObject entry = new JsonObject();
            entry.addProperty("key", player.key());
            entry.addProperty("name", player.name());
            written.add(entry);
        }
        try {
            Files.createDirectories(this.file.getParent());
            Files.writeString(this.file, written.toString());
        } catch (IOException cause) {
            MCSkinCreatorClient.LOGGER.warn("Writing the list of players to {} failed", this.file, cause);
        }
    }
}
