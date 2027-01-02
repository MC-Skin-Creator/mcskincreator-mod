/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import fr.clixmods.mcsc.mod.skin.SkinModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The message a client sends: what it looks like, and all that is refused in its place. */
class SkinRequestTest {
    private static final String HASH = "292009a4925b58f02c77dadc3ecef07ea4c7472f64e0fdc32ce5522489362680";

    @Test
    void theCommandReadsBackAsItWasSent() {
        for (SkinModel model : SkinModel.values()) {
            SkinRequest request = new SkinRequest(HASH, model);
            String[] words = request.command().split(" ");

            assertEquals(4, words.length);
            assertEquals(SkinRequest.COMMAND, words[0]);
            assertEquals(SkinRequest.REFRESH, words[1]);
            assertEquals(Optional.of(request), SkinRequest.parse(words[2], words[3]));
        }
    }

    @Test
    void theLongestCommandFitsWhatTheGameSends() {
        // 256 characters up to 1.20.4, more since.
        assertTrue(new SkinRequest(HASH, SkinModel.WIDE).command().length() <= 256);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "../../profile", "ABCDEF", "xyz", "12 34", "http://example.com",
            "292009a4925b58f02c77dadc3ecef07ea4c7472f64e0fdc32ce55224893626800"})
    void aTextureThatIsNotOneIsRefused(String texture) {
        assertEquals(Optional.empty(), SkinRequest.parse(texture, "classic"));
        assertThrows(IllegalArgumentException.class, () -> new SkinRequest(texture, SkinModel.WIDE));
    }

    @Test
    void anUnknownModelIsRefused() {
        assertEquals(Optional.empty(), SkinRequest.parse(HASH, "SLIM"));
        assertEquals(Optional.empty(), SkinRequest.parse(HASH, ""));
    }

    @Test
    void theTextureIsReadFromMojangsAddressesAlone() {
        assertEquals(Optional.of(HASH), SkinRequest.textureOf("http://textures.minecraft.net/texture/" + HASH));
        assertEquals(Optional.of("1f"), SkinRequest.textureOf("https://textures.minecraft.net/texture/1f"));
        assertEquals(Optional.empty(), SkinRequest.textureOf("http://example.com/texture/" + HASH));
        assertEquals(Optional.empty(), SkinRequest.textureOf("http://textures.minecraft.net/other/" + HASH));
        assertEquals(Optional.empty(), SkinRequest.textureOf("http://textures.minecraft.net/texture/" + HASH + "/x"));
        assertEquals(Optional.empty(), SkinRequest.textureOf("not an address"));
    }
}
