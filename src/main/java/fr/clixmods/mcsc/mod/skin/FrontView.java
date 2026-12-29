/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import fr.clixmods.mcsc.engine.Composition;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.SkinProject;

/**
 * A project's character seen from the front, as the PNG {@code POST /api/v1/thumbnails}
 * answers with: the same calls of the library, in the same order.
 *
 * <p>Drawn here so that a skin read from a file has its picture in "My skins" without its
 * pixels leaving the machine.
 */
public final class FrontView {
    private FrontView() {
    }

    /**
     * Safe on any thread, as long as {@code project} and {@code pixels} are not changing.
     *
     * @return the picture, or null when a visible layer's pixels are not here
     */
    public static byte[] png(SkinProject project, Composite.Pixels pixels, int scale) {
        for (Layer layer : project.layers()) {
            if (layer.visible() && Composite.buffer(layer, project.isSlim(), pixels) == null) {
                return null;
            }
        }
        int[] front = Composition.frontSprite(
                Composite.toInts(Composite.of(project, pixels)), project.isSlim());
        int[] whole = Composition.SPRITE_CROP.get("all");
        return Png.encode(Composite.toBytes(Composition.scale(front, FrontSprite.WIDTH, whole, scale)),
                FrontSprite.WIDTH * scale, FrontSprite.HEIGHT * scale);
    }
}
