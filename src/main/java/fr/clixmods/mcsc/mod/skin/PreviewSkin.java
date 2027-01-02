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
    /** The same skin, for one that moves. The flat view keeps the texture at rest. */
    private final LiveSkin live = new LiveSkin("preview_live");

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
        this.live.set(null, List.of());
        NativeImage image = decode(payload);
        try {
            this.texture.upload(image);
        } catch (RuntimeException | Error failure) {
            image.close();
            throw failure;
        }
    }

    /**
     * Uploads an image the mod composed itself.
     *
     * <p>The caller owns what it hands over and gets it back closed, because the only
     * thing that ever does this is a blend made for one frame of a highlight.
     */
    public void show(NativeImage image) {
        this.live.set(null, List.of());
        try {
            this.texture.upload(image);
        } catch (RuntimeException | Error failure) {
            image.close();
            throw failure;
        }
    }

    /**
     * Makes the skin just shown move, until another one is.
     *
     * @param rest     its pixels, 64 by 64 RGBA
     * @param painters what moves it, none for a still one
     */
    public void animate(byte[] rest, List<LiveSkin.Painter> painters) {
        this.live.set(rest, painters);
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
        this.live.set(null, List.of());
        this.texture.refresh(rgba, FrontSprite.SKIN_SIZE, FrontSprite.SKIN_SIZE);
    }

    /** Back to the default skin: what starting over leaves on the model. */
    public void clear() {
        this.texture.close();
        this.live.close();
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
     *
     * @param playing false for the skin at rest, whatever moves it
     */
    public SkinLook look(boolean playing) {
        Identifier body = !this.texture.isUploaded() ? GameSkins.defaultTexture()
                : playing && this.live.moves() ? this.live.texture(System.currentTimeMillis())
                : this.texture.id();
        return new SkinLook(body, null, this.model, this.accessories);
    }

    @Override
    public void close() {
        this.texture.close();
        this.live.close();
    }
}
