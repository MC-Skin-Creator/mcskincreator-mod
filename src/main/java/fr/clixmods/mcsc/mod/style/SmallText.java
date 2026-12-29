/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.style;

/**
 * How big the secondary text is, at each GUI scale.
 *
 * <p>The game's font is a bitmap, so a letter is only sharp when each of its pixels
 * covers a whole number of screen pixels. The small text is therefore not a fraction of
 * the font, it is a number of screen pixels per font pixel: about seven tenths of what
 * the full size takes at that scale, rounded, and <strong>never under two</strong>. At
 * one, a letter is eight screen pixels tall, which is what every name, category and
 * setting of this editor used to be drawn at on a 1080p screen, and what nobody could
 * read.
 *
 * <table border="1">
 *   <caption>Screen pixels to one font pixel</caption>
 *   <tr><th>GUI scale</th><th>full size</th><th>small</th></tr>
 *   <tr><td>1</td><td>1</td><td>1</td></tr>
 *   <tr><td>2</td><td>2</td><td>2</td></tr>
 *   <tr><td>3</td><td>3</td><td>2</td></tr>
 *   <tr><td>4</td><td>4</td><td>3</td></tr>
 *   <tr><td>5</td><td>5</td><td>4</td></tr>
 *   <tr><td>6</td><td>6</td><td>4</td></tr>
 * </table>
 *
 * <p>At a scale of two there is nothing between readable and full size, so the two are
 * the same there. A layout cannot count on the small text being small: it asks the
 * canvas how tall and how wide it came out, like it does for the rest.
 */
public final class SmallText {
    private static final double SHARE = 0.7;
    private static final int READABLE = 2;

    private SmallText() {
    }

    /** Screen pixels to one pixel of the font, at this GUI scale. */
    public static int pixels(int guiScale) {
        int scale = Math.max(1, guiScale);
        return Math.max(Math.min(READABLE, scale), (int) Math.round(scale * SHARE));
    }

    /** What a length at full size comes to at the small one, in whole interface pixels. */
    public static int shrink(int length, int guiScale) {
        int scale = Math.max(1, guiScale);
        return (length * pixels(scale) + scale - 1) / scale;
    }

    /** How much of the full size fits in {@code room} once it is drawn small. */
    public static int grow(int room, int guiScale) {
        int scale = Math.max(1, guiScale);
        return Math.max(0, room) * scale / pixels(scale);
    }
}
