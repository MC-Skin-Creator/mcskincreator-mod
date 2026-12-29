/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import java.util.HashMap;
import java.util.Map;

import fr.clixmods.mcsc.mod.skin.FrontSprite;
import fr.clixmods.mcsc.mod.skin.GameSkins;
import fr.clixmods.mcsc.mod.skin.ManagedTexture;
import fr.clixmods.mcsc.mod.skin.SkinLook;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import fr.clixmods.mcsc.mod.skin.SkinPixels;

/**
 * The skins worn in the scene, by fingerprint: their pixels, and a texture for each one that
 * is being drawn. Two characters in the same skin share one.
 *
 * <p>Only the client thread calls in. {@link #close()} is called on leaving the world, and
 * lets go of every texture.
 */
final class StudioSkins implements AutoCloseable {
    private final Map<String, byte[]> pixels = new HashMap<>();
    private final Map<String, ManagedTexture> textures = new HashMap<>();

    /** Takes a 64 by 64 RGBA skin in, and answers the fingerprint it goes by from here on. */
    String add(byte[] rgba) {
        String fingerprint = SkinPixels.fingerprint(rgba);
        this.pixels.putIfAbsent(fingerprint, rgba);
        return fingerprint;
    }

    void addAll(Map<String, byte[]> skins) {
        this.pixels.putAll(skins);
    }

    /** The pixels of these skins, those that are here. */
    Map<String, byte[]> of(Iterable<String> fingerprints) {
        Map<String, byte[]> found = new HashMap<>();
        for (String fingerprint : fingerprints) {
            byte[] skin = this.pixels.get(fingerprint);
            if (skin != null) {
                found.put(fingerprint, skin);
            }
        }
        return found;
    }

    /** What to draw a character in: the default skin when its file has gone. */
    SkinLook look(String fingerprint, boolean slim) {
        SkinModel model = slim ? SkinModel.SLIM : SkinModel.WIDE;
        byte[] skin = this.pixels.get(fingerprint);
        if (skin == null) {
            return new SkinLook(GameSkins.defaultTexture(), null, model);
        }
        ManagedTexture texture = this.textures.get(fingerprint);
        if (texture == null) {
            texture = new ManagedTexture("studio");
            texture.upload(ManagedTexture.fromRgba(skin, FrontSprite.SKIN_SIZE, FrontSprite.SKIN_SIZE));
            this.textures.put(fingerprint, texture);
        }
        return new SkinLook(texture.id(), null, model);
    }

    @Override
    public void close() {
        this.textures.values().forEach(ManagedTexture::close);
        this.textures.clear();
        this.pixels.clear();
    }
}
