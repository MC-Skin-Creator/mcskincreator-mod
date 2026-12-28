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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import com.destroystokyo.paper.profile.ProfileProperty;
import org.junit.jupiter.api.Test;

/** What Mojang answers about an account, read. The mod's own tests cover the rest. */
class SessionServerTest {
    @Test
    void theSignedTexturesAreRead() throws IOException {
        ProfileProperty textures = SessionServer.textures("{\"id\":\"1\",\"name\":\"Someone\",\"properties\":["
                + "{\"name\":\"other\",\"value\":\"x\"},"
                + "{\"name\":\"textures\",\"value\":\"dmFsdWU=\",\"signature\":\"c2lnbmVk\"}]}");

        assertEquals("dmFsdWU=", textures.getValue());
        assertEquals("c2lnbmVk", textures.getSignature());
        assertTrue(textures.isSigned());
    }

    @Test
    void anUnsignedPropertySaysSo() throws IOException {
        assertFalse(SessionServer.textures("{\"properties\":[{\"name\":\"textures\",\"value\":\"dmFsdWU=\"}]}").isSigned());
    }

    @Test
    void aProfileWithoutTexturesHasNone() throws IOException {
        assertNull(SessionServer.textures("{\"properties\":[]}"));
    }

    @Test
    void whatIsNotAProfileIsAFailure() {
        for (String answer : new String[] {"", "[]", "{}", "<html>", "{\"properties\":[1]}"}) {
            assertThrows(IOException.class, () -> SessionServer.textures(answer), answer);
        }
    }
}
