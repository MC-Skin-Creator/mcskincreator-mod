/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.util.UUID;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.InsecurePublicKeyException;
//? if >=26.3 {
/*import com.mojang.authlib.minecraft.SessionService;
*///?} else {
import com.mojang.authlib.minecraft.MinecraftSessionService;
//?}
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;

import net.minecraft.server.MinecraftServer;

/**
 * Reading and rebuilding a player's profile, and nothing else of the game: the calls that
 * Mojang's authentication library has spelled differently over the versions.
 */
final class Profiles {
    static final String TEXTURES = "textures";

    private Profiles() {
    }

    /**
     * Asks Mojang for the signed {@code textures} property of an account. Blocks: never on
     * the server's thread. Null when Mojang does not know the account or does not answer,
     * which the library logs.
     */
    static Property fetch(MinecraftServer server, UUID id, String name) {
        //? if >=1.20.2 {
        var found = sessions(server).fetchProfile(id, true);
        return found == null ? null : textures(found.profile());
        //?} else {
        /*return textures(sessions(server).fillProfileProperties(new GameProfile(id, name), true));
        *///?}
    }

    /** Whether Mojang signed {@code property}, by the keys the server checks every login with. */
    static boolean signed(MinecraftServer server, Property property) {
        try {
            sessions(server).getSecurePropertyValue(property);
            return true;
        } catch (InsecurePublicKeyException unsigned) {
            return false;
        }
    }

    static Property textures(GameProfile profile) {
        return properties(profile).get(TEXTURES).stream().findFirst().orElse(null);
    }

    static String value(Property property) {
        //? if >=1.20.2 {
        return property.value();
        //?} else {
        /*return property.getValue();
        *///?}
    }

    /**
     * The same profile, wearing {@code textures}. A new one on every version, even where the
     * old one could be written to: the network threads read it while they send it.
     */
    static GameProfile wearing(GameProfile profile, Property textures) {
        Multimap<String, Property> properties = ArrayListMultimap.create(properties(profile));
        properties.removeAll(TEXTURES);
        if (textures != null) {
            properties.put(TEXTURES, textures);
        }
        //? if >=1.21.9 {
        return new GameProfile(profile.id(), profile.name(), new PropertyMap(properties));
        //?} else {
        /*GameProfile dressed = new GameProfile(profile.getId(), profile.getName());
        dressed.getProperties().putAll(properties);
        return dressed;
        *///?}
    }

    static String name(GameProfile profile) {
        //? if >=1.21.9 {
        return profile.name();
        //?} else {
        /*return profile.getName();
        *///?}
    }

    private static PropertyMap properties(GameProfile profile) {
        //? if >=1.21.9 {
        return profile.properties();
        //?} else {
        /*return profile.getProperties();
        *///?}
    }

    //? if >=26.3 {
    /*private static SessionService sessions(MinecraftServer server) {
        return server.services().sessionService();
    }
    *///?} elif >=1.21.9 {
    private static MinecraftSessionService sessions(MinecraftServer server) {
        return server.services().sessionService();
    }
    //?} else {
    /*private static MinecraftSessionService sessions(MinecraftServer server) {
        return server.getSessionService();
    }
    *///?}
}
