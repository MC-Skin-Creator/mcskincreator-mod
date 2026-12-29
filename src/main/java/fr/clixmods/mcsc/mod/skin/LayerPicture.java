/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

/**
 * Where the picture of a layer is: a sheet of front views, and its rank in that sheet.
 * An element's is in its category's sheet, a drawing's in {@link PaintSprites}.
 */
public record LayerPicture(CategorySprites sprites, int index) {
}
