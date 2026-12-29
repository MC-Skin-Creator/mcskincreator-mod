/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.util.concurrent.Executor;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.export.Picture;
import fr.clixmods.mcsc.mod.skin.ManagedTexture;
import net.minecraft.resources.Identifier;

/**
 * A {@link LivePicture} drawn on a worker and uploaded on the client thread.
 *
 * <p>One at a time, and only the latest wish is kept while one is being drawn: a slider
 * dragged across asks for sixty pictures a second, and the ones in between are of no use
 * to anyone. Every method runs on the client thread; only the drawing does not.
 */
final class DrawnPicture implements LivePicture {
    private final ManagedTexture texture;
    private final Executor worker;
    private final Executor client;

    private Object shown;
    private Object drawing;
    private Object wanted;
    private Supplier<Picture> next;
    /** Rises when the texture is let go, so a picture still being drawn is not uploaded. */
    private int generation;

    DrawnPicture(String purpose, Executor worker, Executor client) {
        this.texture = new ManagedTexture(purpose);
        this.worker = worker;
        this.client = client;
    }

    @Override
    public void want(Object key, Supplier<Picture> draw) {
        if (this.drawing != null) {
            this.wanted = key;
            this.next = draw;
        } else if (!key.equals(this.shown)) {
            start(key, draw);
        }
    }

    private void start(Object key, Supplier<Picture> draw) {
        this.drawing = key;
        int started = this.generation;
        this.worker.execute(() -> {
            Picture drawn = null;
            byte[] rgba = null;
            try {
                drawn = draw.get();
                rgba = drawn.rgba();
            } catch (RuntimeException failure) {
                MCSkinCreatorClient.LOGGER.warn("Drawing an export's preview failed", failure);
            }
            Picture picture = drawn;
            byte[] pixels = rgba;
            this.client.execute(() -> finish(key, picture, pixels, started));
        });
    }

    private void finish(Object key, Picture picture, byte[] rgba, int started) {
        if (started != this.generation) {
            return;
        }
        this.drawing = null;
        // A picture that failed counts as shown, or it would be tried again every frame.
        this.shown = key;
        if (picture != null) {
            this.texture.refresh(rgba, picture.width(), picture.height());
        }
        if (this.next != null) {
            Object latest = this.wanted;
            Supplier<Picture> draw = this.next;
            this.wanted = null;
            this.next = null;
            want(latest, draw);
        }
    }

    @Override
    public Identifier texture() {
        return this.texture.isUploaded() ? this.texture.id() : null;
    }

    @Override
    public int width() {
        return this.texture.width();
    }

    @Override
    public int height() {
        return this.texture.height();
    }

    @Override
    public void release() {
        this.texture.close();
        this.generation++;
        this.shown = null;
        this.drawing = null;
        this.wanted = null;
        this.next = null;
    }
}
