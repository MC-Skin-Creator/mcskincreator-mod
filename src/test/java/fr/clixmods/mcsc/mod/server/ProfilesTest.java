/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The profile a player is given, on every version's own idea of a profile. */
class ProfilesTest {
    private static final UUID PLAYER = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");

    @Test
    void theNewTexturesReplaceTheOldOnesInACopy() {
        GameProfile bare = new GameProfile(PLAYER, "Someone");
        GameProfile before = Profiles.wearing(bare, new Property(Profiles.TEXTURES, "old", "signed"));

        GameProfile after = Profiles.wearing(before, new Property(Profiles.TEXTURES, "new", "signed too"));

        assertNull(Profiles.textures(bare));
        assertEquals("old", Profiles.value(Profiles.textures(before)));
        assertEquals("new", Profiles.value(Profiles.textures(after)));
        assertEquals("Someone", Profiles.name(after));
    }

    /**
     * A dedicated server has none of the game's client classes: naming one here is a server
     * that does not start.
     */
    @ParameterizedTest
    @ValueSource(strings = {"MCSkinCreator", "server/SkinRequest", "server/SignedSkin", "server/LookupPlan",
            "server/Profiles", "server/SkinChange", "server/SkinRefresh", "server/LookExchange", "server/SharedLooks",
            "server/SkinImage", "server/WornLook", "server/ServerSettings", "Platform", "skin/SkinModel", "mixin/ChunkMapAccessor",
            "mixin/PlayerAccessor", "mixin/TrackedEntityAccessor", "mixin/CommandsMixin"})
    void whatAServerLoadsNamesNothingOfTheClient(String name) throws IOException {
        try (InputStream file = ProfilesTest.class.getResourceAsStream("/fr/clixmods/mcsc/mod/" + name + ".class")) {
            assertNotNull(file, name);
            String constants = new String(file.readAllBytes(), StandardCharsets.ISO_8859_1);
            assertFalse(constants.contains("net/minecraft/client/"), name);
            assertFalse(constants.contains("com/mojang/blaze3d/"), name);
        }
    }
}
