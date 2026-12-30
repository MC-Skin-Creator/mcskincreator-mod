/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.catalog;

import java.util.Locale;
import java.util.OptionalInt;

/**
 * A colour of the skin, as the catalogue and the project write it: {@code #rrggbb}.
 *
 * <p>Held as a plain {@code 0xRRGGBB} int. The server's validator refuses anything
 * else under a layer's {@code colors} — a name, a short {@code #rgb}, an alpha — so
 * this reads exactly that and writes exactly that.
 *
 * <p>Choosing one by eye goes through hue, saturation and brightness, which is how the
 * square and the strip of the colour window are laid out: see {@link PickedColor}.
 */
public final class Rgb {
    private Rgb() {
    }

    /** {@code #rrggbb}, the leading hash optional; anything else is empty. */
    public static OptionalInt parse(String text) {
        if (text == null) {
            return OptionalInt.empty();
        }
        String hex = text.trim();
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        }
        if (hex.length() != 6) {
            return OptionalInt.empty();
        }
        for (int index = 0; index < hex.length(); index++) {
            if (Character.digit(hex.charAt(index), 16) < 0) {
                return OptionalInt.empty();
            }
        }
        return OptionalInt.of(Integer.parseInt(hex, 16));
    }

    /** {@code #rrggbb}, lower case, which is the only form the server accepts. */
    public static String format(int rgb) {
        return String.format(Locale.ROOT, "#%06x", rgb & 0xFFFFFF);
    }

    /** The colour, opaque, for drawing. */
    public static int argb(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    /** @return hue in degrees below 360, saturation and brightness between 0 and 1 */
    public static double[] toHsv(int rgb) {
        double red = ((rgb >> 16) & 0xFF) / 255.0;
        double green = ((rgb >> 8) & 0xFF) / 255.0;
        double blue = (rgb & 0xFF) / 255.0;
        double max = Math.max(red, Math.max(green, blue));
        double delta = max - Math.min(red, Math.min(green, blue));

        double hue = 0;
        if (delta > 0) {
            if (max == red) {
                hue = 60 * ((green - blue) / delta);
            } else if (max == green) {
                hue = 60 * ((blue - red) / delta + 2);
            } else {
                hue = 60 * ((red - green) / delta + 4);
            }
        }
        return new double[] {hue < 0 ? hue + 360 : hue, max == 0 ? 0 : delta / max, max};
    }

    /** The inverse of {@link #toHsv}, clamping whatever it is handed. */
    public static int fromHsv(double hue, double saturation, double brightness) {
        double s = Math.max(0, Math.min(1, saturation));
        double v = Math.max(0, Math.min(1, brightness));
        return channel(v * (1 - s * away(hue, 0))) << 16
                | channel(v * (1 - s * away(hue, 120))) << 8
                | channel(v * (1 - s * away(hue, 240)));
    }

    /** How far a hue is from a primary: 0 up to 60 degrees off, 1 from 120. */
    private static double away(double hue, double primary) {
        double apart = Math.abs(((hue - primary) % 360 + 540) % 360 - 180);
        return Math.max(0, Math.min(1, apart / 60 - 1));
    }

    private static int channel(double value) {
        return (int) Math.round(Math.max(0, Math.min(1, value)) * 255);
    }
}
