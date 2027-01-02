/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import fr.clixmods.mcsc.mod.export.SkinSheet.Face;
import fr.clixmods.mcsc.mod.export.SkinSheet.Part;
import org.junit.jupiter.api.Test;

/** The character drawn by the mod: the right texel, from the right side, lit once. */
class FigureRendererTest {
    private static final double[] HEAD = {-4, 24, -4, 4, 32, 4};

    /** The head alone, filling a square picture, seen from {@code yaw} and {@code pitch}. */
    private static Picture head(SkinSheet skin, double yaw, double pitch, int samples) {
        return FigureRenderer.draw(skin, Map.of(Part.HEAD, Transform.NONE),
                Avatar.camera(HEAD, yaw, pitch, 1, false), 160, 160, samples);
    }

    private static int lit(int argb, double shade) {
        double light = 0.35 + shade * 0.65;
        return 0xFF000000 | (int) Math.round((argb >>> 16 & 0xFF) * light) << 16
                | (int) Math.round((argb >>> 8 & 0xFF) * light) << 8
                | (int) Math.round((argb & 0xFF) * light);
    }

    @Test
    void showsEachFaceTheRightWayRound() {
        SkinSheet skin = new SkinSheet(SiteExports.skin(), false).dressed(false);
        Object[][] views = {
            {Face.FRONT, 0.0, 0.0, 0.87}, {Face.BACK, Math.PI, 0.0, 0.78},
            {Face.LEFT, Math.PI / 2, 0.0, 0.7}, {Face.RIGHT, -Math.PI / 2, 0.0, 0.7},
        };
        for (Object[] view : views) {
            Picture picture = head(skin, (double) view[1], (double) view[2], 1);
            var rect = skin.rect(Part.HEAD, (Face) view[0], false);
            for (int v = 0; v < 8; v++) {
                for (int u = 0; u < 8; u++) {
                    int texel = skin.argb(rect.x() + u, rect.y() + v);
                    if (texel >>> 24 >= 128) {
                        assertEquals(lit(texel, (double) view[3]), picture.at(u * 20 + 10, v * 20 + 10),
                                view[0] + " texel " + u + "," + v);
                    }
                }
            }
        }
    }

    @Test
    void slimArmsAreNarrower() {
        for (boolean slim : new boolean[] {false, true}) {
            Picture picture = FigureRenderer.draw(SiteExports.plain(slim),
                    Map.of(Part.ARM_R, Transform.NONE, Part.ARM_L, Transform.NONE),
                    Avatar.camera(new double[] {-8, 12, 2, 8, 28, 2}, 0, 0, 1, false), 160, 160, 1);
            // The arms' front is flat on the picture there, ten pixels to a texel.
            assertEquals(slim ? 0 : 0xFF, picture.at(5, 100) >>> 24);
            assertEquals(0xFF, picture.at(15, 100) >>> 24);
            assertEquals(slim ? 0 : 0xFF, picture.at(154, 100) >>> 24);
        }
    }

    @Test
    void theOuterLayerGoesOverTheSkinAndCanBeLeftOut() {
        SkinSheet dressed = new SkinSheet(SiteExports.skin(), false);
        Picture with = head(dressed, 0, 0, 1);
        Picture without = head(dressed.dressed(false), 0, 0, 1);
        int changed = 0;
        for (int index = 0; index < with.argb().length; index++) {
            changed += with.argb()[index] == without.argb()[index] ? 0 : 1;
        }
        assertEquals(true, changed > with.argb().length / 2);
    }

    @Test
    void smoothEdgesFadeOutInsteadOfDarkening() {
        SkinSheet skin = SiteExports.plain(false);
        Picture picture = head(skin, 0.5, 0.3, 3);
        int partial = 0;
        for (int argb : picture.argb()) {
            int alpha = argb >>> 24;
            if (alpha != 0 && alpha != 0xFF) {
                partial++;
                // The green of every face is 200, lit to 155 at the darkest.
                assertEquals(true, (argb >>> 8 & 0xFF) >= 140, Integer.toHexString(argb));
            }
        }
        assertEquals(true, partial > 50);
    }

    @Test
    void framesTheAvatarsAsTheSiteDoes() {
        for (String[] line : SiteExports.lines("camera")) {
            AvatarStyle style = AvatarStyle.valueOf(line[1].toUpperCase(java.util.Locale.ROOT));
            FigureCamera camera = Avatar.camera(style.solid().box(), 0.6, 0.3, 0.8, style.seated());
            double[] expected = {Double.parseDouble(line[2]), Double.parseDouble(line[3]),
                Double.parseDouble(line[4])};
            assertArrayEquals(expected, camera.target(), 1e-4, line[1]);
            assertEquals(Double.parseDouble(line[5]), camera.distance(), 1e-4, line[1]);
        }
    }
}
