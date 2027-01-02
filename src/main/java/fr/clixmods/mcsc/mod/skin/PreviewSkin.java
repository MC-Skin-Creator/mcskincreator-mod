/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import java.io.IOException;
import java.util.List;

import com.mojang.blaze3d.platform.NativeImage;
import fr.clixmods.mcsc.mod.accessory.WornAccessory;
import fr.clixmods.mcsc.mod.glow.PlayerGlow;
import net.minecraft.resources.Identifier;

/**
 * The skin shown on the model in the editor: one runtime texture, and the
 * {@link SkinLook} the figure is drawn in.
 *
 * <p>The figure reads exactly two things from it, the body texture and the model, which
 * is why the cape is left empty.
 */
public final class PreviewSkin implements AutoCloseable {
    private final ManagedTexture texture = new ManagedTexture("preview");
    private final ManagedTexture glow = new ManagedTexture("preview_glow");

    private SkinModel model = SkinModel.WIDE;
    private List<WornAccessory> accessories = List.of();

    /** Which of the two player models the preview is drawn on. */
    public SkinModel model() {
        return this.model;
    }

    public void model(SkinModel model) {
        this.model = model;
    }

    /** What the figure wears on top of its skin. */
    public void accessories(List<WornAccessory> accessories) {
        this.accessories = accessories;
    }

    /**
     * What of the picture just shown glows, or null for nothing. Every new picture takes the
     * glow off: it belongs to one composed stack, and would hide a stroke in progress, a
     * highlight or an element held over it.
     */
    public void glow(byte[] sheet) {
        PlayerGlow.show(this.glow, sheet);
    }

    public boolean isSlim() {
        return this.model == SkinModel.SLIM;
    }

    /**
     * Replaces the previewed pixels.
     *
     * <p>Accepts either of the two shapes the API answers with: a PNG, or a raw RGBA
     * buffer of the kind the atlases carry. Telling them apart on the payload rather
     * than on a header keeps the two paths - a composed texture from
     * {@code POST /textures} and an element's own buffer from an atlas - on the same
     * code.
     *
     * <p>Must run on the client thread: it uploads a texture.
     */
    public void show(byte[] payload) throws IOException {
        show(decode(payload));
    }

    /**
     * Uploads an image the mod composed itself.
     *
     * <p>The caller owns what it hands over and gets it back closed, because the only
     * thing that ever does this is a blend made for one frame of a highlight.
     */
    public void show(NativeImage image) {
        glow(null);
        try {
            this.texture.upload(image);
        } catch (RuntimeException | Error failure) {
            image.close();
            throw failure;
        }
    }

    /** Reads either shape the API answers with: a PNG, or a raw RGBA buffer. */
    public static NativeImage decode(byte[] payload) throws IOException {
        if (payload.length == FrontSprite.SKIN_SIZE * FrontSprite.SKIN_SIZE * 4) {
            return ManagedTexture.fromRgba(payload, FrontSprite.SKIN_SIZE, FrontSprite.SKIN_SIZE);
        }
        return NativeImage.read(payload);
    }


    /**
     * Replaces the previewed pixels in place, for a picture that changes every frame.
     *
     * <p>The layer highlight pulses, so the sheet on the model is rebuilt on every
     * frame it is up. Going through {@link #show} would register and free a texture each
     * time; this writes into the one already there.
     *
     * <p>Must run on the client thread: it touches a texture.
     *
     * @param rgba a whole 64 by 64 straight-alpha RGBA sheet
     */
    public void refresh(byte[] rgba) {
        glow(null);
        this.texture.refresh(rgba, FrontSprite.SKIN_SIZE, FrontSprite.SKIN_SIZE);
    }

    /** Back to the default skin: what starting over leaves on the model. */
    public void clear() {
        this.texture.close();
        this.glow.close();
    }

    /** Whether anything has been composed yet, and so whether the sheet can be shown. */
    public boolean hasTexture() {
        return this.texture.isUploaded();
    }

    /** The composed sheet itself, for the view that shows the 64x64 rather than the player. */
    public Identifier texture() {
        return this.texture.id();
    }

    /**
     * What the figure wears. Falls back to the default skin until something has
     * been composed, so the model is on screen from the moment the editor opens rather
     * than appearing once the first request lands.
     */
    public SkinLook look() {
        Identifier body = this.texture.isUploaded() ? this.texture.id() : GameSkins.defaultTexture();
        return new SkinLook(body, null, this.model, this.accessories,
                this.glow.isUploaded() ? this.glow.id() : null);
    }

    @Override
    public void close() {
        this.texture.close();
        this.glow.close();
    }
}
