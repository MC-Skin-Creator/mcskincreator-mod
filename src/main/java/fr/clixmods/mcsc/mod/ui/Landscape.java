/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import fr.clixmods.mcsc.mod.scene.SceneBackdrop;

/**
 * Whatever paints a landscape behind the figure.
 *
 * <p>An interface for the reason {@link Figure} is one: the game's keeps a texture on
 * the graphics card, and the preview tool has neither.
 */
public interface Landscape {
    /**
     * Fills the rectangle with a landscape, cropped rather than stretched.
     *
     * <p>May paint nothing while the picture is being read, so the caller lays the flat
     * ground down first.
     */
    void draw(Canvas canvas, SceneBackdrop landscape, int x, int y, int width, int height);

    /** Lets go of the picture. Safe to call every frame, and drawing again reads it again. */
    void release();
}
