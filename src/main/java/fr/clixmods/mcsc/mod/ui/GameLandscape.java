/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.concurrent.CompletableFuture;

import com.mojang.blaze3d.platform.NativeImage;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.scene.CoverCrop;
import fr.clixmods.mcsc.mod.scene.SceneBackdrop;
import fr.clixmods.mcsc.mod.skin.ImagePixels;
import fr.clixmods.mcsc.mod.skin.LandscapePixels;
import fr.clixmods.mcsc.mod.skin.ManagedTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * The landscape behind the figure, as a texture made for the scene's exact size.
 *
 * <p>Only the chosen picture is ever read, away from the render thread, and one reading
 * runs at a time: while the window is being dragged the scene changes size every frame,
 * and the picture already there, cropped to the new size, stands in until the next one.
 * The same goes for a change of landscape, which is why there is no flash of the flat
 * ground between two of them.
 *
 * <p>Everything but the reading runs on the client thread.
 */
public final class GameLandscape implements Landscape {
    /** Past this many pixels a side the picture has nothing left to give, only weight. */
    private static final int MAX_SIDE = 2560;

    /** One picture at one size. */
    private record Request(SceneBackdrop landscape, int width, int height) {
    }

    private final ManagedTexture texture = new ManagedTexture("landscape");
    /** What the texture holds, or null when it holds nothing. */
    private Request shown;
    /** What is being read, or null. A reading let go of is one that is no longer here. */
    private Request reading;
    /** A landscape that could not be read, so it is not tried again on every frame. */
    private SceneBackdrop unreadable;

    @Override
    public void draw(Canvas canvas, SceneBackdrop landscape, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0 || landscape == this.unreadable) {
            return;
        }
        Request wanted = request(landscape, width, height);
        if (this.reading == null && !wanted.equals(this.shown)) {
            read(wanted);
        }
        if (this.shown != null) {
            CoverCrop crop = CoverCrop.of(this.texture.width(), this.texture.height(), width, height);
            canvas.blit(this.texture.id(), x, y, width, height, crop.x(), crop.y(),
                    crop.width(), crop.height(), this.texture.width(), this.texture.height());
        }
    }

    /** The rectangle in the window's own pixels, which is what the texture is made of. */
    private static Request request(SceneBackdrop landscape, int width, int height) {
        double scale = (double) Minecraft.getInstance().getWindow().getGuiScale();
        scale = Math.min(scale, (double) MAX_SIDE / Math.max(width, height));
        return new Request(landscape, Math.max(1, (int) Math.round(width * scale)),
                Math.max(1, (int) Math.round(height * scale)));
    }

    private void read(Request request) {
        this.reading = request;
        Minecraft client = Minecraft.getInstance();
        ResourceManager resources = client.getResourceManager();
        CompletableFuture.supplyAsync(() -> image(resources, request))
                .whenCompleteAsync((image, failure) -> finish(request, image, failure), client);
    }

    private static NativeImage image(ResourceManager resources, Request request) {
        LandscapePixels pixels;
        try (InputStream stream = resources.getResourceOrThrow(
                MCSkinCreatorClient.id(request.landscape().picturePath())).open()) {
            pixels = LandscapePixels.read(stream, request.width(), request.height());
        } catch (IOException cause) {
            throw new UncheckedIOException(cause);
        }
        NativeImage image = new NativeImage(pixels.width(), pixels.height(), false);
        for (int y = 0; y < pixels.height(); y++) {
            for (int x = 0; x < pixels.width(); x++) {
                ImagePixels.set(image, x, y, pixels.argb()[y * pixels.width() + x]);
            }
        }
        return image;
    }

    private void finish(Request request, NativeImage image, Throwable failure) {
        // By identity: the same picture may have been let go of and asked for again.
        if (this.reading != request) {
            if (image != null) {
                image.close();
            }
            return;
        }
        this.reading = null;
        if (failure != null) {
            // The scene keeps its flat ground; the log says why.
            MCSkinCreatorClient.LOGGER.warn("Could not read the landscape {}", request.landscape(), failure);
            release();
            this.unreadable = request.landscape();
            return;
        }
        this.texture.upload(image);
        this.shown = request;
    }

    @Override
    public void release() {
        this.texture.close();
        this.shown = null;
        this.reading = null;
        this.unreadable = null;
    }
}
