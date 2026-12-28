/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//~ figure
package fr.clixmods.mcsc.mod.preview;

import java.awt.image.BufferedImage;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.export.Picture;
import fr.clixmods.mcsc.mod.ui.LivePicture;
import net.minecraft.resources.Identifier;

/** An export's preview drawn on the spot, into an image rather than a texture. */
final class DrawnNow implements LivePicture {
    private final Identifier id;
    private BufferedImage image;

    DrawnNow(String name) {
        this.id = MCSkinCreatorClient.id("preview/" + name);
    }

    @Override
    public void want(Object key, Supplier<Picture> draw) {
        if (this.image == null) {
            Picture picture = draw.get();
            this.image = new BufferedImage(picture.width(), picture.height(), BufferedImage.TYPE_INT_ARGB);
            this.image.setRGB(0, 0, picture.width(), picture.height(), picture.argb(), 0, picture.width());
        }
    }

    BufferedImage image() {
        return this.image;
    }

    @Override
    public Identifier texture() {
        return this.image == null ? null : this.id;
    }

    @Override
    public int width() {
        return this.image.getWidth();
    }

    @Override
    public int height() {
        return this.image.getHeight();
    }

    @Override
    public void release() {
        this.image = null;
    }
}
