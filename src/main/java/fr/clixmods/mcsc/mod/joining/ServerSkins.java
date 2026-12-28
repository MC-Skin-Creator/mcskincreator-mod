/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.joining;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;

/**
 * Which saved skin the player wants on which server.
 *
 * <p>One small file of the config folder. It names skins of the player's library by their
 * identifier and holds none of their pixels, so a skin edited after it was chosen is worn
 * as it is now. A server is known by its address and not by its name in the list: the
 * name is the player's to change, and an address typed in <em>Direct Connection</em> has
 * none.
 *
 * <p>Nothing is in here that the player did not choose. A server with no choice, while no
 * skin was chosen for {@linkplain #elsewhere() the others}, is a server the mod does
 * nothing for.
 */
public final class ServerSkins {
    static final String FILE_NAME = "server-skins.json";
    private static final int VERSION = 1;
    private static final int DEFAULT_PORT = 25565;

    private static ServerSkins current;

    /**
     * A server with a skin of its own.
     *
     * @param name what the player's list called it when the skin was chosen, for the day it
     *             is no longer in that list
     */
    public record Choice(String address, String name, String skinId) {
    }

    private final Path file;
    private final Map<String, Choice> choices = new LinkedHashMap<>();
    /** The skin for every server without one of its own, or null. */
    private String elsewhere;

    private ServerSkins(Path file) {
        this.file = file;
        read();
    }

    public static synchronized ServerSkins get() {
        if (current == null) {
            current = at(Platform.configDir().resolve("mcskincreator").resolve(FILE_NAME));
        }
        return current;
    }

    /** The choices kept in {@code file}, which need not exist. */
    public static ServerSkins at(Path file) {
        return new ServerSkins(file);
    }

    /**
     * The one way an address is written here: lower case, with its port only when it is not
     * the usual one, and without the dot a full domain name may end in.
     */
    public static String address(String host, int port) {
        String name = host.trim().toLowerCase(Locale.ROOT);
        while (name.endsWith(".")) {
            name = name.substring(0, name.length() - 1);
        }
        return port == DEFAULT_PORT ? name : name + ":" + port;
    }

    /**
     * The skin to wear on joining {@code address}, or empty to touch nothing.
     *
     * @param transferred whether a server sent the player there. They did not leave for
     *                    another server, so the skin meant for the others is not brought
     *                    out in the middle of a visit: only a choice made for that very
     *                    address counts.
     */
    public synchronized Optional<String> onJoining(String address, boolean transferred) {
        Choice choice = this.choices.get(address);
        if (choice != null) {
            return Optional.of(choice.skinId());
        }
        return transferred ? Optional.empty() : Optional.ofNullable(this.elsewhere);
    }

    /** The skin chosen for this server itself, or null. */
    public synchronized String of(String address) {
        Choice choice = this.choices.get(address);
        return choice == null ? null : choice.skinId();
    }

    /** The skin chosen for the servers that have none of their own, or null. */
    public synchronized String elsewhere() {
        return this.elsewhere;
    }

    /** Every server with a skin of its own, the first chosen first. */
    public synchronized List<Choice> choices() {
        return List.copyOf(this.choices.values());
    }

    /** Chooses {@code skinId} for a server, or nothing any more with null. */
    public synchronized void choose(String address, String name, String skinId) {
        if (skinId == null) {
            this.choices.remove(address);
        } else {
            this.choices.put(address, new Choice(address, name, skinId));
        }
        write();
    }

    /** Chooses the skin of the servers that have none of their own, or none with null. */
    public synchronized void chooseElsewhere(String skinId) {
        this.elsewhere = skinId;
        write();
    }

    /** A skin that is gone is no longer chosen anywhere. */
    public synchronized void forget(String skinId) {
        boolean changed = this.choices.values().removeIf(choice -> choice.skinId().equals(skinId));
        if (skinId.equals(this.elsewhere)) {
            this.elsewhere = null;
            changed = true;
        }
        if (changed) {
            write();
        }
    }

    /** Forgets every skin that is not one of {@code known}, the identifiers of the library. */
    public synchronized void keepOnly(Set<String> known) {
        List<String> gone = new ArrayList<>();
        this.choices.values().forEach(choice -> gone.add(choice.skinId()));
        if (this.elsewhere != null) {
            gone.add(this.elsewhere);
        }
        gone.removeIf(known::contains);
        gone.forEach(this::forget);
    }

    private void read() {
        if (!Files.isRegularFile(this.file)) {
            return;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(this.file, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            this.elsewhere = string(json, "elsewhere");
            JsonElement servers = json.get("servers");
            if (servers == null || !servers.isJsonArray()) {
                return;
            }
            for (JsonElement server : servers.getAsJsonArray()) {
                JsonObject entry = server.getAsJsonObject();
                String address = string(entry, "address");
                String skin = string(entry, "skin");
                String name = string(entry, "name");
                if (address != null && skin != null) {
                    this.choices.put(address, new Choice(address, name == null ? address : name, skin));
                }
            }
        } catch (IOException | RuntimeException cause) {
            // Nothing chosen is the safe reading of a broken file: nothing is sent.
            this.choices.clear();
            this.elsewhere = null;
            MCSkinCreatorClient.LOGGER.warn("Could not read the skins chosen per server from {}", this.file, cause);
        }
    }

    private void write() {
        JsonObject json = new JsonObject();
        json.addProperty("v", VERSION);
        if (this.elsewhere != null) {
            json.addProperty("elsewhere", this.elsewhere);
        }
        JsonArray servers = new JsonArray();
        for (Choice choice : this.choices.values()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("address", choice.address());
            entry.addProperty("name", choice.name());
            entry.addProperty("skin", choice.skinId());
            servers.add(entry);
        }
        json.add("servers", servers);
        try {
            Files.createDirectories(this.file.getParent());
            // Beside itself and then moved, so a game that stops halfway leaves the choices
            // there were rather than half of them.
            Path partial = this.file.resolveSibling(this.file.getFileName() + ".tmp");
            Files.writeString(partial, json.toString(), StandardCharsets.UTF_8);
            try {
                Files.move(partial, this.file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(partial, this.file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not write the skins chosen per server to {}", this.file, cause);
        }
    }

    private static String string(JsonObject json, String key) {
        JsonElement value = json.get(key);
        return value != null && value.isJsonPrimitive() && !value.getAsString().isBlank()
                ? value.getAsString() : null;
    }
}
