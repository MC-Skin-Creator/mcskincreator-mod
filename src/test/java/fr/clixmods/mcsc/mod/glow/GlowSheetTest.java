/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.glow;

import static fr.clixmods.mcsc.mod.Fixtures.category;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.CatalogText;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.Png;

/** Which texels stay lit: the cases of the site's own test, {@code engine/glow.spec.ts}. */
class GlowSheetTest {
    private static final String CATEGORY = "eyes";

    private final SkinProject project = new SkinProject();
    private final Map<Integer, byte[]> atlas = new HashMap<>();
    private final Composite.Pixels pixels = (categoryId, atlasIndex) -> this.atlas.get(atlasIndex);

    /** A layer of its own colour over texels {@code from} to {@code to} of the first row. */
    private Layer row(int from, int to, int alpha) {
        int index = this.atlas.size();
        byte[] buffer = new byte[Composite.BYTES];
        for (int x = from; x < to; x++) {
            buffer[x * 4] = (byte) (200 - index);
            buffer[x * 4 + 1] = 40;
            buffer[x * 4 + 2] = 30;
            buffer[x * 4 + 3] = (byte) alpha;
        }
        this.atlas.put(index, buffer);
        String id = "row" + index;
        return this.project.add(category(CATEGORY, "head", id),
                new CatalogItem(id, new CatalogText(id, id, id), index, CatalogItem.NONE, null, ""), "en_us");
    }

    private Layer row(int from, int to) {
        return row(from, to, 255);
    }

    private byte[] sheet() {
        return GlowSheet.of(this.project, this.pixels, Composite.of(this.project, this.pixels));
    }

    /** The glow of the first four texels. */
    private int[] glow() {
        byte[] sheet = sheet();
        int[] glow = new int[4];
        for (int x = 0; x < glow.length; x++) {
            glow[x] = sheet[x * 4 + 3] & 0xFF;
        }
        return glow;
    }

    @Test
    void only_the_texels_of_the_layer_glow_at_its_intensity() {
        row(0, 4);
        Layer eyes = row(1, 3);
        eyes.setGlow(100);
        assertArrayEquals(new int[] {0, 255, 255, 0}, glow());

        eyes.setGlow(50);
        assertArrayEquals(new int[] {0, 128, 128, 0}, glow());
    }

    @Test
    void a_layer_above_hides_the_glow_as_much_as_it_shows() {
        row(0, 4).setGlow(100);
        Layer hair = row(1, 2);
        assertArrayEquals(new int[] {255, 0, 255, 255}, glow());

        hair.setOpacity(50);
        assertArrayEquals(new int[] {255, 128, 255, 255}, glow());

        hair.setVisible(false);
        assertArrayEquals(new int[] {255, 255, 255, 255}, glow());
    }

    @Test
    void the_opacity_of_the_layer_and_of_its_texels_count() {
        row(0, 2, 51).setGlow(100);
        assertEquals(51, glow()[0]);
    }

    @Test
    void the_sheet_wears_the_colours_of_the_skin() {
        row(0, 4).setGlow(100);
        byte[] composed = Composite.of(this.project, this.pixels);
        byte[] sheet = sheet();
        for (int channel = 0; channel < 3; channel++) {
            assertEquals(composed[channel], sheet[channel]);
        }
    }

    @Test
    void there_is_no_sheet_when_nothing_that_shows_glows() {
        assertNull(sheet());
        Layer eyes = row(0, 2);
        assertNull(sheet());
        eyes.setGlow(100);
        row(0, 4);
        assertNull(sheet(), "covered whole");
        eyes.setVisible(false);
        assertNull(sheet());
        assertNull(GlowSheet.of(this.project, this.pixels, null));
    }

    @Test
    void a_sheet_is_kept_as_a_picture_in_one_string() {
        row(0, 4).setGlow(100);
        assertTrue(Png.isPng(Base64.getDecoder().decode(PlayerGlow.encode(sheet()))));
    }
}
