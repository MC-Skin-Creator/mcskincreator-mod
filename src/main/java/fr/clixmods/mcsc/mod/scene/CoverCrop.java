/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.scene;

/**
 * The part of a picture that fills a box without being stretched: the largest centred
 * rectangle of the box's own proportions, which is what the site's
 * {@code background-size: cover} shows.
 *
 * @param x      left edge of the part, in the picture's pixels
 * @param y      top edge of the part
 * @param width  its width, at least 1
 * @param height its height, at least 1
 */
public record CoverCrop(int x, int y, int width, int height) {
    public static CoverCrop of(int pictureWidth, int pictureHeight, int boxWidth, int boxHeight) {
        if (pictureWidth <= 0 || pictureHeight <= 0 || boxWidth <= 0 || boxHeight <= 0) {
            throw new IllegalArgumentException("no crop of " + pictureWidth + "x" + pictureHeight
                    + " for " + boxWidth + "x" + boxHeight);
        }
        double scale = Math.max((double) boxWidth / pictureWidth, (double) boxHeight / pictureHeight);
        int width = clamp(Math.round(boxWidth / scale), pictureWidth);
        int height = clamp(Math.round(boxHeight / scale), pictureHeight);
        return new CoverCrop((pictureWidth - width) / 2, (pictureHeight - height) / 2, width, height);
    }

    private static int clamp(long size, int limit) {
        return (int) Math.max(1, Math.min(limit, size));
    }
}
