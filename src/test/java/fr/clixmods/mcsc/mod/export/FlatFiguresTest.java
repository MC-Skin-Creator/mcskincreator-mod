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

import java.security.MessageDigest;
import java.util.Locale;

import fr.clixmods.mcsc.mod.export.AvatarStyle.Facing;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The flat avatars are the site's, pixel for pixel: every style, way round, arm and frame. */
class FlatFiguresTest {
    @ParameterizedTest
    @EnumSource(value = AvatarStyle.class, names = {"DROPS", "PIXEL", "CHEST", "MASCOT", "WALK",
        "CARTOON", "FACE", "BUST", "BODY", "CHIBI"})
    void drawsWhatTheSiteDraws(AvatarStyle style) {
        var expected = SiteExports.lines(style.name().toLowerCase(Locale.ROOT));
        int ways = Math.max(1, style.facings().size());
        assertEquals(ways * 4 * (style == AvatarStyle.CHEST ? 3 : 1), expected.size());

        for (String[] line : expected) {
            Facing facing = "-".equals(line[1]) ? null : Facing.valueOf(line[1].toUpperCase(Locale.ROOT));
            ChestItem item = "-".equals(line[2]) ? null : ChestItem.valueOf(line[2].toUpperCase(Locale.ROOT));
            SkinSheet skin = new SkinSheet(SiteExports.skin(), "slim".equals(line[3]))
                    .dressed("dressed".equals(line[4]));
            MessageDigest digest = SiteExports.digest();
            for (int frame = 0; frame < style.frames(); frame++) {
                Picture figure = FlatFigures.draw(skin, style, frame, facing, item);
                digest.update(new byte[] {(byte) figure.width(), (byte) figure.height()});
                byte[] rgba = figure.rgba();
                for (int pixel = 0; pixel < rgba.length; pixel += 4) {
                    if (rgba[pixel + 3] == 0) {
                        rgba[pixel] = rgba[pixel + 1] = rgba[pixel + 2] = 0;
                    }
                }
                digest.update(rgba);
            }
            assertEquals(line[5], SiteExports.hex(digest), String.join(" ", line));
        }
    }

    @Test
    void enlargingKeepsTheEyesTheSameWidth() {
        assertArrayEquals(new int[] {0, 0, 1, 1, 2, 2, 3, 4, 5, 5, 6, 6, 7, 7}, FlatFigures.spread(8, 14));
        assertArrayEquals(new int[] {1, 3, 6, 8, 10}, FlatFigures.spread(12, 5));
    }
}
