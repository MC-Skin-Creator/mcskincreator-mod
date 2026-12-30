/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.account;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.clixmods.mcsc.mod.server.SkinParts;
import fr.clixmods.mcsc.mod.server.SkinRequest;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/** What is kept of the skins Mojang signed, and of the one to put back. */
class SignedSkinsTest {
    private static final UUID PLAYER = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");
    private static final UUID OTHER = UUID.fromString("61699b2e-d327-4a01-9f1e-0ea8c3f06bc6");

    @TempDir
    Path folder;

    private static SkinParts.Signed signed() {
        String json = "{\"profileId\":\"" + PLAYER.toString().replace("-", "")
                + "\",\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/ab12\"}}}";
        return new SkinParts.Signed(Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8)), "c2ln");
    }

    @Test
    void aSignedSkinIsFoundAgainForItsAccountAlone() {
        Path file = this.folder.resolve("config").resolve(SignedSkins.FILE_NAME);
        SignedSkins.at(file).put("look", signed());

        SignedSkins again = SignedSkins.at(file);
        assertEquals(new SignedSkins.Entry(new SkinRequest("ab12", SkinModel.WIDE), signed()), again.of(PLAYER, "look"));
        assertNull(again.of(OTHER, "look"));
        assertNull(again.of(PLAYER, "another look"));
    }

    @Test
    void theArmsArePartOfTheLook() {
        byte[] skin = new byte[64 * 64 * 4];
        assertNotEquals(SkinPreparation.look(skin, SkinModel.WIDE), SkinPreparation.look(skin, SkinModel.SLIM));
    }

    @Test
    void theSignedPropertyIsReadFromAProfile() {
        assertEquals(new SkinParts.Signed("dmFsdWU=", "c2ln"), SkinPreparation.signed(
                "{\"id\":\"x\",\"properties\":[{\"name\":\"textures\",\"value\":\"dmFsdWU=\",\"signature\":\"c2ln\"}]}"));
        assertNull(SkinPreparation.signed("{\"properties\":[{\"name\":\"textures\",\"value\":\"dmFsdWU=\"}]}"));
        assertNull(SkinPreparation.signed("not a profile"));
    }

    @Test
    void theSkinToPutBackSurvivesTheGame() throws IOException {
        Path file = this.folder.resolve("config").resolve(OriginalSkin.FILE_NAME);
        assertNull(OriginalSkin.read(file));
        new OriginalSkin(PLAYER, new byte[] {1, 2, 3}, true).write(file);

        OriginalSkin again = OriginalSkin.read(file);
        assertEquals(PLAYER, again.account());
        assertArrayEquals(new byte[] {1, 2, 3}, again.png());
        assertTrue(again.slim());

        Files.writeString(file, "{");
        assertThrows(IOException.class, () -> OriginalSkin.read(file), "never taken for nothing to put back");
    }
}
