/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;

/** The world or the server the player is in, as the name of the file its scene is kept under. */
final class StudioPlace {
    /** Letters of the readable part, which only helps whoever looks into the folder. */
    private static final int MAX_READABLE = 40;

    private StudioPlace() {
    }

    static String of(Minecraft client) {
        IntegratedServer own = client.getSingleplayerServer();
        if (own != null) {
            // The save's folder, which two worlds of the same name do not share.
            return name("world", own.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize()
                    .getFileName().toString());
        }
        ServerData server = client.getCurrentServer();
        if (server != null && !server.ip.isBlank()) {
            return name("server", server.ip.toLowerCase(Locale.ROOT));
        }
        return name("server", client.getConnection() == null ? ""
                : String.valueOf(client.getConnection().getConnection().getRemoteAddress()));
    }

    /**
     * A file name out of any address or folder: what can be read of it, then a few letters of
     * its hash, since two addresses can read the same once cleaned.
     */
    static String name(String kind, String place) {
        String readable = place.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (readable.length() > MAX_READABLE) {
            readable = readable.substring(0, MAX_READABLE);
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(place.getBytes(StandardCharsets.UTF_8));
            return kind + "-" + readable + "-" + HexFormat.of().formatHex(digest, 0, 4);
        } catch (NoSuchAlgorithmException impossible) {
            // Every Java runtime is required to carry SHA-256.
            throw new IllegalStateException(impossible);
        }
    }
}
