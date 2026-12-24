/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
//? if >=26.4 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
*///?} else {
import net.minecraft.client.renderer.texture.DynamicTexture;
//?}
import net.minecraft.resources.Identifier;

/**
 * An image on the graphics card, registered with the game's texture manager under a name.
 *
 * <p>Up to 26.3 the game has a class for this, {@code DynamicTexture}, which owns its
 * image and which the texture manager closes when it lets go of the name. 26.4 has none:
 * the manager asks a provider for its textures and closes nothing a provider was handed
 * from outside, so there the texture and the image are closed here.
 *
 * <p>Everything here must run on the client thread, the only one allowed to touch the
 * texture manager.
 */
public final class GameTexture implements AutoCloseable {
    private final Identifier id;
    private final NativeImage pixels;
    //? if >=26.4 {
    /*private final TextureResources texture;
    *///?} else {
    private final DynamicTexture texture;
    //?}

    /**
     * Uploads {@code image}, which this texture owns from here on, and registers it.
     *
     * @param label what the game calls the texture in its debug views, from 1.21.5
     */
    public GameTexture(Identifier id, String label, NativeImage image) {
        this.id = id;
        this.pixels = image;
        //? if >=26.4 {
        /*this.texture = TextureResources.from2dImage(() -> label, image);
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(this.texture));
        *///?} elif >=1.21.5 {
        this.texture = new DynamicTexture(() -> label, image);
        Minecraft.getInstance().getTextureManager().register(id, this.texture);
        //?} else {
        /*this.texture = new DynamicTexture(image);
        Minecraft.getInstance().getTextureManager().register(id, this.texture);
        *///?}
    }

    /** The image the texture was made from: write into it, then {@link #upload()}. */
    public NativeImage pixels() {
        return this.pixels;
    }

    /** Sends the image's pixels to the graphics card again. */
    public void upload() {
        //? if >=26.4 {
        /*this.pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), this.texture.texture());
        *///?} else {
        this.texture.upload();
        //?}
    }

    @Override
    public void close() {
        // Up to 26.3 the texture manager closes what it releases, the image with it.
        Minecraft.getInstance().getTextureManager().release(this.id);
        //? if >=26.4 {
        /*this.texture.close();
        this.pixels.close();
        *///?}
    }
}
