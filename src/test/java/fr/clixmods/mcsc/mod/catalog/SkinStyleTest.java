/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.catalog;

import static fr.clixmods.mcsc.mod.Fixtures.item;
import static fr.clixmods.mcsc.mod.Fixtures.readyMade;
import static fr.clixmods.mcsc.mod.Fixtures.styled;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.ProjectJson;

/** What a style shows of the catalogue, and what it must never take out of it. */
class SkinStyleTest {
    private static final String PAYLOAD = """
            {
              "categories": [
                {"id": "hat", "region": "head", "label": "Chapeaux", "atlas": {"url": "/a/hat"}, "items": [
                  {"id": "cap", "name": "Casquette", "slim": 1},
                  {"id": "cap-bb", "name": "Casquette", "style": "bare-bones"},
                  {"id": "cap-dg", "name": "Casquette", "style": "gradient"},
                  {"id": "cap-dd", "name": "Casquette", "style": "gradient-detailed"},
                  {"id": "cap-new", "name": "Casquette", "style": "watercolour"}
                ]},
                {"id": "eyes", "region": "head", "label": "Yeux", "items": [{"id": "round", "name": "Ronds"}]}
              ],
              "projects": [
                {"id": "scout", "name": "Scout", "layers": [{"cat": "hat", "preset": "cap"}]},
                {"id": "scout-bb", "name": "Scout", "style": "bare-bones",
                 "layers": [{"cat": "hat", "preset": "cap-bb"}, {"cat": "eyes", "preset": "round"}]}
              ],
              "outfits": [
                {"id": "kit", "name": "Kit", "layers": [{"cat": "hat", "preset": "cap"}]},
                {"id": "kit-dg", "name": "Kit", "style": "gradient", "layers": [{"cat": "hat", "preset": "cap-dg"}]}
              ]
            }
            """;

    private static List<String> items(Catalog catalog, String category) {
        return catalog.category(category).orElseThrow().items().stream().map(CatalogItem::id).toList();
    }

    private static List<String> ids(List<CatalogModel> models) {
        return models.stream().map(CatalogModel::id).toList();
    }

    @Test
    void an_entry_without_a_style_is_classic() throws CatalogFormatException {
        Catalog classic = CatalogParser.parse(PAYLOAD).in(SkinStyle.CLASSIC);

        assertEquals(List.of("cap"), items(classic, "hat"));
        assertEquals(List.of("scout"), ids(classic.models()));
        assertEquals(List.of("kit"), ids(classic.outfits()));
    }

    @Test
    void a_style_shows_its_own_elements_models_and_outfits() throws CatalogFormatException {
        Catalog catalog = CatalogParser.parse(PAYLOAD);

        assertEquals(List.of("cap-bb"), items(catalog.in(SkinStyle.BARE_BONES), "hat"));
        assertEquals(List.of("scout-bb"), ids(catalog.in(SkinStyle.BARE_BONES).models()));
        assertEquals(List.of(), ids(catalog.in(SkinStyle.BARE_BONES).outfits()));
        assertEquals(List.of("kit-dg"), ids(catalog.in(SkinStyle.GRADIENT).outfits()));
        assertEquals(List.of("cap-dd"), items(catalog.in(SkinStyle.GRADIENT_DETAILED), "hat"));
    }

    @Test
    void a_category_with_nothing_in_the_style_shows_its_classic_elements() throws CatalogFormatException {
        for (SkinStyle style : CatalogParser.parse(PAYLOAD).styles()) {
            assertEquals(List.of("round"), items(CatalogParser.parse(PAYLOAD).in(style), "eyes"));
        }
    }

    @Test
    void a_style_the_mod_does_not_know_has_no_tab_and_mixes_into_none() throws CatalogFormatException {
        Catalog catalog = CatalogParser.parse(PAYLOAD);

        assertEquals(List.of(SkinStyle.CLASSIC, SkinStyle.BARE_BONES, SkinStyle.GRADIENT,
                SkinStyle.GRADIENT_DETAILED), catalog.styles());
        for (SkinStyle style : catalog.styles()) {
            assertTrue(!items(catalog.in(style), "hat").contains("cap-new"));
        }
        assertTrue(items(catalog, "hat").contains("cap-new"), "a skin naming it still opens");
    }

    @Test
    void a_catalogue_of_one_style_offers_no_choice() {
        assertEquals(List.of(SkinStyle.CLASSIC), Catalog.EMPTY.styles());
    }

    /** The atlas holds every style, so an element keeps the rank it has among all of them. */
    @Test
    void an_element_keeps_its_rank_in_the_atlas() throws CatalogFormatException {
        Catalog catalog = CatalogParser.parse(PAYLOAD);

        assertEquals(2, catalog.in(SkinStyle.BARE_BONES).category("hat").orElseThrow().items().get(0).atlasIndex());
        assertEquals(4, catalog.in(SkinStyle.GRADIENT_DETAILED).category("hat").orElseThrow()
                .items().get(0).atlasIndex());
    }

    /** A skin made of two styles, written down, read back and composed. */
    @Test
    void a_saved_skin_of_any_style_opens_and_composes_the_same() throws CatalogFormatException {
        Catalog catalog = CatalogParser.parse(PAYLOAD);
        SkinProject project = new SkinProject();
        for (SkinStyle style : List.of(SkinStyle.CLASSIC, SkinStyle.GRADIENT, SkinStyle.BARE_BONES)) {
            CatalogCategory shown = catalog.in(style).category("hat").orElseThrow();
            project.add(shown, shown.items().get(0), "fr");
        }
        String document = ProjectJson.project(project);

        SkinProject reopened = new SkinProject();
        int dropped = ProjectJson.read(com.google.gson.JsonParser.parseString(document).getAsJsonObject(),
                reopened, catalog, "fr");

        assertEquals(0, dropped);
        assertEquals(document, ProjectJson.project(reopened));
        assertArrayEquals(Composite.of(project, SkinStyleTest::pixels),
                Composite.of(reopened, SkinStyleTest::pixels));
    }

    /** A buffer with one pixel of its own per rank, so a wrong rank shows. */
    private static byte[] pixels(String categoryId, int atlasIndex) {
        byte[] buffer = new byte[Composite.BYTES];
        buffer[atlasIndex * 4] = (byte) (atlasIndex + 1);
        buffer[atlasIndex * 4 + 3] = (byte) 0xFF;
        return buffer;
    }

    @Test
    void a_category_with_nothing_to_show_at_all_is_left_out() {
        Catalog catalog = new Catalog(List.of(new CatalogCategory("hat", "head", CatalogText.EMPTY, false,
                ThumbCrop.ALL, "", List.of(styled(item("cap"), SkinStyle.UNKNOWN)))), Map.of(),
                List.of(styled(readyMade("scout", CatalogModel.Kind.MODEL, false, "hat/cap"), SkinStyle.UNKNOWN)),
                List.of());

        assertTrue(catalog.in(SkinStyle.CLASSIC).isEmpty());
        assertEquals(List.of(SkinStyle.CLASSIC), catalog.styles());
    }
}
