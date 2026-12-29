/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.export.Picture;
import net.minecraft.resources.Identifier;

/**
 * A picture that a window asks for and that is drawn somewhere else.
 *
 * <p>An export's preview takes a few tens of milliseconds, which is several frames of the
 * game. So a window says what it wants to show on every frame, and shows the last one that
 * is ready. An interface because the preview tool in the tests has no texture to upload.
 */
public interface LivePicture {
    /**
     * Asks for a picture, unless it is the one shown or being drawn already.
     *
     * @param key  what the picture is of: equal keys are the same picture
     * @param draw draws it, on another thread
     */
    void want(Object key, Supplier<Picture> draw);

    /** The last picture ready, or null while the first is being drawn. */
    Identifier texture();

    int width();

    int height();

    /** Frees the texture. Asking again brings it back. */
    void release();
}
