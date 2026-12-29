/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.preview;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.scene.SceneBackdrop;
import fr.clixmods.mcsc.mod.skin.LandscapePixels;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Landscape;
import net.minecraft.resources.Identifier;

/**
 * The landscape of the preview: the same picture through the same resampling, read on
 * the spot. At twice the interface's size, the scale of most windows it is drawn for.
 */
final class PreviewLandscape implements Landscape {
    private static final int SCALE = 2;
    private static final Identifier TEXTURE = MCSkinCreatorClient.id("preview/landscape");

    @Override
    public void draw(Canvas canvas, SceneBackdrop landscape, int x, int y, int width, int height) {
        LandscapePixels pixels;
        try (InputStream stream = GameAssets.open("assets/mcskincreator/" + landscape.picturePath())) {
            pixels = LandscapePixels.read(stream, width * SCALE, height * SCALE);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
        BufferedImage image = new BufferedImage(pixels.width(), pixels.height(), BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, pixels.width(), pixels.height(), pixels.argb(), 0, pixels.width());
        ((ImageCanvas) canvas).supply(TEXTURE, image);
        canvas.blit(TEXTURE, x, y, width, height, 0, 0,
                pixels.width(), pixels.height(), pixels.width(), pixels.height());
    }

    @Override
    public void release() {
    }
}
