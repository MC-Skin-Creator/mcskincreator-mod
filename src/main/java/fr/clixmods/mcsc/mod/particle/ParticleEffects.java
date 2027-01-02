/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.particle;

import java.util.List;
import java.util.Locale;

/**
 * The particles a character can have around them, one effect at a time: the website's own
 * ({@code engine/particles.ts}), number for number. ParticleMotionTest holds the two together.
 */
public final class ParticleEffects {
    /** The side of a drawing, in pixels. */
    public static final int ART = 8;

    /** Where the particles are. */
    public enum Shape {
        AROUND, FEET, TRAIL;

        /** What a project's document calls it. */
        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** @return null for a shape this version does not know */
        static Shape byId(String id) {
            for (Shape shape : values()) {
                if (shape.id().equals(id)) {
                    return shape;
                }
            }
            return null;
        }
    }

    /** What they do between appearing and vanishing. */
    public enum Motion {
        FALL, RISE, FLOAT
    }

    /**
     * @param color the one it is in when picked
     * @param shape the one it has when picked
     * @param life  seconds from appearing to vanishing
     * @param size  side of the drawing, in pixels of the skin
     * @param sway  how far it swings sideways, in the same pixels
     * @param tilt  how far it leans while swinging, in radians
     * @param glows whether it is lit in the dark
     * @param art   two drawings: {@code #} the colour, {@code +} lighter, {@code o} almost
     *              white, {@code -} darker
     */
    public record Effect(String id, int color, Shape shape, Motion motion, double life, double size,
                         double sway, double tilt, boolean glows, String[][] art) {
    }

    public static final List<Effect> ALL = List.of(
            new Effect("snow", 0xDCEFFF, Shape.AROUND, Motion.FALL, 4.2, 3.0, 1.6, 0.5, false, new String[][] {{
                    "...+....",
                    ".+.#.+..",
                    "..#-#...",
                    "+#-#-#+.",
                    "..#-#...",
                    ".+.#.+..",
                    "...+....",
                    "........"
            }, {
                    "........",
                    "........",
                    "...#....",
                    "..#o#...",
                    "...#....",
                    "........",
                    "........",
                    "........"
            }}),
            new Effect("hearts", 0xF0446A, Shape.AROUND, Motion.RISE, 3.0, 3.6, 0.9, 0.25, false, new String[][] {{
                    "........",
                    ".##.##..",
                    "#o+###-.",
                    "#+####-.",
                    ".####-..",
                    "..##-...",
                    "...-....",
                    "........"
            }, {
                    "........",
                    "........",
                    ".#.#....",
                    "#+##-...",
                    ".##-....",
                    "..-.....",
                    "........",
                    "........"
            }}),
            new Effect("embers", 0xFF7A1F, Shape.FEET, Motion.RISE, 2.2, 3.0, 1.2, 0.0, true, new String[][] {{
                    "........",
                    "...#....",
                    "..#+....",
                    "..+o#...",
                    "..#o#...",
                    "...-....",
                    "........",
                    "........"
            }, {
                    "........",
                    "........",
                    "...#....",
                    "..+o#...",
                    "...-....",
                    "........",
                    "........",
                    "........"
            }}),
            new Effect("stars", 0xFFD23E, Shape.AROUND, Motion.FLOAT, 2.4, 3.8, 0.4, 0.0, true, new String[][] {{
                    "...#....",
                    "...#....",
                    "..-+-...",
                    "##+o+##.",
                    "..-+-...",
                    "...#....",
                    "...#....",
                    "........"
            }, {
                    "........",
                    "........",
                    "...#....",
                    "..#o#...",
                    "...#....",
                    "........",
                    "........",
                    "........"
            }}),
            new Effect("leaves", 0xD9772B, Shape.AROUND, Motion.FALL, 4.8, 2.9, 2.6, 1.0, false, new String[][] {{
                    "......##",
                    "...+##-#",
                    "..+##-#.",
                    ".+##-##.",
                    ".##-##..",
                    ".#-##...",
                    ".-##....",
                    "-......."
            }, {
                    "........",
                    "....##..",
                    "..+#-#..",
                    "..#-##..",
                    "..-##...",
                    ".-......",
                    "........",
                    "........"
            }}));

    private ParticleEffects() {
    }

    /** @return null for an effect this version does not know */
    public static Effect byId(String id) {
        for (Effect effect : ALL) {
            if (effect.id().equals(id)) {
                return effect;
            }
        }
        return null;
    }

    /** The two drawings side by side in {@code color}, straight-alpha RGBA. */
    static byte[] rgba(Effect effect, int color) {
        byte[] out = new byte[ART * 2 * ART * 4];
        for (int drawing = 0; drawing < 2; drawing++) {
            for (int y = 0; y < ART; y++) {
                for (int x = 0; x < ART; x++) {
                    double tone = switch (effect.art()[drawing][y].charAt(x)) {
                        case '#' -> 0;
                        case '+' -> 0.35;
                        case 'o' -> 0.8;
                        case '-' -> -0.28;
                        default -> Double.NaN;
                    };
                    if (Double.isNaN(tone)) {
                        continue;
                    }
                    int at = (y * ART * 2 + drawing * ART + x) * 4;
                    out[at] = shade(color >> 16 & 0xFF, tone);
                    out[at + 1] = shade(color >> 8 & 0xFF, tone);
                    out[at + 2] = shade(color & 0xFF, tone);
                    out[at + 3] = (byte) 0xFF;
                }
            }
        }
        return out;
    }

    private static byte shade(int channel, double tone) {
        long shaded = Math.round(tone >= 0 ? channel + (255 - channel) * tone : channel * (1 + tone));
        return (byte) Math.max(0, Math.min(255, shaded));
    }
}
