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

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Base64;
import java.util.UUID;

import fr.clixmods.mcsc.mod.skin.SkinModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * What a property has to be before it goes on a player: signed, and for them.
 *
 * <p>Signed here with a key made for the run, the way Mojang signs: the base64 text itself,
 * in SHA1withRSA.
 */
class SignedSkinTest {
    private static final UUID PLAYER = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");
    private static final UUID OTHER = UUID.fromString("61699b2e-d327-4a01-9f1e-0ea8c3f06bc6");
    private static final String SKIN = "\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/ab12\"%s}";
    private static final String SLIM = ",\"metadata\":{\"model\":\"slim\"}";
    private static final String CAPE = ",\"CAPE\":{\"url\":\"http://textures.minecraft.net/texture/cafe\"}";

    private static KeyPair keys;

    @BeforeAll
    static void makeKeys() throws GeneralSecurityException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keys = generator.generateKeyPair();
    }

    private static String property(UUID owner, String textures) {
        String json = "{\"timestamp\":1,\"profileId\":\"" + owner.toString().replace("-", "")
                + "\",\"profileName\":\"Someone\",\"signatureRequired\":true,\"textures\":{" + textures + "}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] sign(String value) throws GeneralSecurityException {
        Signature signature = Signature.getInstance("SHA1withRSA");
        signature.initSign(keys.getPrivate());
        signature.update(value.getBytes(StandardCharsets.US_ASCII));
        return signature.sign();
    }

    private static SignedSkin.Signature check(String value, byte[] signed) {
        return () -> {
            try {
                Signature signature = Signature.getInstance("SHA1withRSA");
                signature.initVerify(keys.getPublic());
                signature.update(value.getBytes(StandardCharsets.US_ASCII));
                return signature.verify(signed);
            } catch (GeneralSecurityException failure) {
                return false;
            }
        };
    }

    @Test
    void aSignedPropertyOfThePlayerIsRead() throws Exception {
        String value = property(PLAYER, SKIN.formatted(SLIM) + CAPE);

        SignedSkin skin = SignedSkin.verified(value, PLAYER, check(value, sign(value)));

        assertEquals(new SignedSkin(PLAYER, "ab12", SkinModel.SLIM, "cafe"), skin);
    }

    @Test
    void anUnsignedPropertyIsRefused() {
        String value = property(PLAYER, SKIN.formatted(""));

        assertThrows(SignedSkin.RefusedException.class, () -> SignedSkin.verified(value, PLAYER, () -> false));
    }

    @Test
    void aPropertyChangedAfterItWasSignedIsRefused() throws Exception {
        byte[] signed = sign(property(PLAYER, SKIN.formatted("")));
        String altered = property(PLAYER, SKIN.formatted(SLIM));

        assertThrows(SignedSkin.RefusedException.class,
                () -> SignedSkin.verified(altered, PLAYER, check(altered, signed)));
    }

    @Test
    void anotherPlayersPropertyIsRefusedHoweverWellSigned() throws Exception {
        String value = property(OTHER, SKIN.formatted(""));
        byte[] signed = sign(value);

        assertThrows(SignedSkin.RefusedException.class,
                () -> SignedSkin.verified(value, PLAYER, check(value, signed)));
    }

    @Test
    void aTextureKeptElsewhereIsRefused() {
        String value = property(PLAYER, "\"SKIN\":{\"url\":\"http://example.com/texture/ab12\"}");

        assertThrows(SignedSkin.RefusedException.class, () -> SignedSkin.verified(value, PLAYER, () -> true));
    }

    @Test
    void whatIsNotAPropertyReadsAsNothing() {
        assertNull(SignedSkin.read("not base64!"));
        assertNull(SignedSkin.read(Base64.getEncoder().encodeToString("[]".getBytes(StandardCharsets.UTF_8))));
        assertNull(SignedSkin.read(Base64.getEncoder().encodeToString("{}".getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void aDefaultSkinIsASkin() {
        assertEquals(new SignedSkin(PLAYER, null, SkinModel.WIDE, null), SignedSkin.read(property(PLAYER, "")));
    }

    @Test
    void theModelIsPartOfWhatIsWaitedFor() {
        SignedSkin wide = new SignedSkin(PLAYER, "ab12", SkinModel.WIDE, null);
        SignedSkin slim = new SignedSkin(PLAYER, "ab12", SkinModel.SLIM, null);

        assertTrue(slim.answers(new SkinRequest("ab12", SkinModel.SLIM)));
        assertFalse(wide.answers(new SkinRequest("ab12", SkinModel.SLIM)));
        assertFalse(slim.answers(new SkinRequest("ab13", SkinModel.SLIM)));
        assertFalse(wide.looksLike(slim));
        assertFalse(wide.looksLike(null));
        assertTrue(wide.looksLike(new SignedSkin(PLAYER, "ab12", SkinModel.WIDE, null)));
    }
}
