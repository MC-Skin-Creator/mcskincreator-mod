/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.motion;

/**
 * The effects themselves: the site's {@code engine/motion.ts}, line for line.
 *
 * <p>Both draw the same bytes, and {@code MotionPaintTest} replays the site's own pictures to
 * prove it. So nothing here may be written differently for taste: plain arithmetic on
 * doubles gives the same last bit in both languages, {@code Math.sin} and its like do not
 * promise it, and the hash is 32-bit integers because JavaScript's {@code Math.imul} is too.
 * An effect is changed on the site first, then here, with the file of pictures.
 */
final class MotionPaint {
    /** From the ember to the heart of the fire: the heat each colour starts at, then the colour. */
    private static final double[][] FIRE = {
        {0.30, 122, 24, 10}, {0.46, 196, 50, 12}, {0.64, 240, 112, 20}, {0.86, 255, 178, 44}, {1.10, 255, 234, 138}
    };
    private static final int[][] STAR = {{255, 255, 255}, {255, 236, 160}, {170, 208, 255}};
    /** How far the stars fall in one cycle, in texels. */
    private static final int STAR_FALL = 48;

    private MotionPaint() {
    }

    /**
     * Lays the effect over a layer. Only the texels the layer draws are touched, and never
     * their opacity: the silhouette is the layer's.
     *
     * @param source a whole sheet, one channel per entry, which is left as it was
     * @param out    where to write; may not be {@code source}
     */
    static void paint(int[] source, Motion motion, double phase, boolean slim, int[] out) {
        System.arraycopy(source, 0, out, 0, source.length);
        BodyTexels body = BodyTexels.of(slim);
        int count = body.count();
        double k = motion.strength();

        // The flames are born at the foot of the layer, whatever it is: a hat burns from
        // its brim, trousers from the ankle.
        double low = Double.POSITIVE_INFINITY;
        double high = Double.NEGATIVE_INFINITY;
        if (motion.effect() == Motion.Effect.FLAMES) {
            for (int index = 0; index < count; index++) {
                if (source[body.offset[index] + 3] != 0) {
                    low = Math.min(low, body.y[index]);
                    high = Math.max(high, body.y[index]);
                }
            }
        }
        double span = high > low ? high - low : 1;
        double beat = wave(phase);
        int fall = (int) Math.floor(phase * STAR_FALL);

        for (int index = 0; index < count; index++) {
            int at = body.offset[index];
            if (source[at + 3] == 0) {
                continue;
            }
            double x = body.x[index];
            double y = body.y[index];
            double z = body.z[index];
            double r = source[at];
            double g = source[at + 1];
            double b = source[at + 2];
            double lum = (r * 0.299 + g * 0.587 + b * 0.114) / 255;
            double toR = r;
            double toG = g;
            double toB = b;
            double t = 0;

            switch (motion.effect()) {
                case FLAMES -> {
                    double big = noise(x / 3, y / 4 - phase * 8, z / 3, 8, 1);
                    double small = noise(x / 1.5, y / 2 - phase * 24, z / 1.5, 12, 2);
                    // White-hot at the foot, mere tongues at the top, where the layer shows through.
                    double heat = (big * 0.62 + small * 0.38 - 0.5) * 2.4 + (1 - (y - low) / span) * 0.9 + (k - 0.5) * 0.7;
                    for (double[] color : FIRE) {
                        if (heat >= color[0]) {
                            toR = color[1];
                            toG = color[2];
                            toB = color[3];
                            t = 1;
                        }
                    }
                }
                case RAINBOW -> {
                    double hue = frac((y + (x + z) * 0.5) / 24 + phase) * 6;
                    int sector = (int) Math.floor(hue);
                    double f = hue - sector;
                    double red = switch (sector) {
                        case 0, 5 -> 1;
                        case 1 -> 1 - f;
                        case 4 -> f;
                        default -> 0;
                    };
                    double green = switch (sector) {
                        case 0 -> f;
                        case 1, 2 -> 1;
                        case 3 -> 1 - f;
                        default -> 0;
                    };
                    double blue = switch (sector) {
                        case 2 -> f;
                        case 3, 4 -> 1;
                        case 5 -> 1 - f;
                        default -> 0;
                    };
                    // Full colours, which keep the folds of the layer by its light.
                    double light = 0.55 + lum * 0.45;
                    double wash = 0.12 + lum * 0.18;
                    toR = 255 * light * (red + (1 - red) * wash);
                    toG = 255 * light * (green + (1 - green) * wash);
                    toB = 255 * light * (blue + (1 - blue) * wash);
                    t = k;
                }
                case STARS -> {
                    // The night first, then what shines in it.
                    double dark = 0.45 + lum * 0.75;
                    toR = 26 * dark;
                    toG = 24 * dark;
                    toB = 74 * dark;
                    t = 0.35 + k * 0.6;
                    int cx = (int) Math.floor(x);
                    int cy = Math.floorMod((int) Math.floor(y) + fall, STAR_FALL);
                    int cz = (int) Math.floor(z);
                    int before = (cy + STAR_FALL - 1) % STAR_FALL;
                    double many = 0.03 + k * 0.05;
                    double gleam = 0;
                    double kind = 0;
                    if (hash(cx, cy, cz, 3) < many) {
                        gleam = 0.65 + 0.35 * wave(frac(phase * 6 + hash(cx, cy, cz, 4)));
                        kind = hash(cx, cy, cz, 5);
                    } else if (hash(cx, before, cz, 3) < many * 0.45) {
                        // The trail it leaves.
                        gleam = 0.35;
                        kind = hash(cx, before, cz, 5);
                    }
                    if (gleam != 0) {
                        int[] star = STAR[(int) Math.floor(kind * 3)];
                        // The night is already mixed in: the star covers it.
                        toR = lerp(lerp(r, toR, t), star[0], gleam);
                        toG = lerp(lerp(g, toG, t), star[1], gleam);
                        toB = lerp(lerp(b, toB, t), star[2], gleam);
                        t = 1;
                    }
                }
                case SHINE -> {
                    // A slanted glint coming down the body, and a thin one right behind it.
                    double u = frac((y + (x + z) * 0.6) / 44 + phase) * 44;
                    double glint = Math.max(clamp(1.35 - Math.abs(u - 20) / 3), clamp(1.2 - Math.abs(u - 26)) * 0.6);
                    toR = 255;
                    toG = 252;
                    toB = 236;
                    t = glint * k;
                }
                case PULSE -> {
                    // It breathes between its own colour, a little dimmed, and a bright one.
                    double up = beat * k;
                    double down = (1 - beat) * k * 0.45;
                    double gain = 1 - down + up * 0.7;
                    toR = Math.min(255, r * gain + (255 - r) * up * 0.2);
                    toG = Math.min(255, g * gain + (255 - g) * up * 0.2);
                    toB = Math.min(255, b * gain + (255 - b) * up * 0.2);
                    t = 1;
                }
            }
            if (t == 0) {
                continue;
            }
            out[at] = channel(lerp(r, toR, t));
            out[at + 1] = channel(lerp(g, toG, t));
            out[at + 2] = channel(lerp(b, toB, t));
        }
    }

    /** A number in [0, 1[ that belongs to a cell of space. */
    private static double hash(int x, int y, int z, int seed) {
        int h = x * 374761393 ^ y * 668265263 ^ z * 1274126177 ^ seed * 144269;
        h = (h ^ h >>> 13) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFFFFL) / 4294967296.0;
    }

    /** Smooth noise; in y it repeats every {@code period} cells, which is what closes the loop. */
    private static double noise(double x, double y, double z, int period, int seed) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        int iz = (int) Math.floor(z);
        double fx = ease(x - ix);
        double fy = ease(y - iy);
        double fz = ease(z - iz);
        int y0 = Math.floorMod(iy, period);
        int y1 = (y0 + 1) % period;
        return lerp(
                lerp(row(ix, y0, iz, fx, seed), row(ix, y1, iz, fx, seed), fy),
                lerp(row(ix, y0, iz + 1, fx, seed), row(ix, y1, iz + 1, fx, seed), fy), fz);
    }

    private static double row(int x, int y, int z, double f, int seed) {
        return lerp(hash(x, y, z, seed), hash(x + 1, y, z, seed), f);
    }

    private static double ease(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    private static double clamp(double v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    /** From 0 to 1 and back, rounded at both ends. */
    private static double wave(double phase) {
        return ease(phase < 0.5 ? phase * 2 : 2 - phase * 2);
    }

    /** {@code Math.round} is not this: the site rounds halves up by hand, and so does this. */
    private static int channel(double v) {
        return (int) Math.floor(v + 0.5);
    }
}
