/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import static fr.clixmods.mcsc.mod.Fixtures.catalog;
import static fr.clixmods.mcsc.mod.Fixtures.category;
import static fr.clixmods.mcsc.mod.Fixtures.credited;
import static fr.clixmods.mcsc.mod.Fixtures.styled;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.engine.Colors;
import fr.clixmods.mcsc.engine.Model;
import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.CatalogModel;
import fr.clixmods.mcsc.mod.catalog.CatalogText;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.catalog.ThumbCrop;
import fr.clixmods.mcsc.mod.project.ElementLayer;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.SkinProject;

/**
 * What reaches the editor of a skin drawn at random. How a skin is drawn is
 * {@code mcsc-engine}'s to test, and how good it looks the site's, on its own catalogue.
 */
class RandomSkinTest {
    private static final int DRAWS = 200;
    private static final Set<String> SHARED = Set.of("eyes", "mouth");

    /**
     * A small catalogue with its atlases, drawn as plain boxes: the draw tells a face from
     * a beast and an outfit from a cap by looking at the pixels, so there have to be some.
     * An element is called after whom it was made for, {@code hair-ann}, and everything
     * but the eyes and the mouths has a twin in the gradient style.
     */
    private static final class Closet {
        private final Map<String, List<CatalogItem>> items = new LinkedHashMap<>();
        private final Map<String, List<byte[]>> atlases = new HashMap<>();
        private final List<CatalogModel> models = new ArrayList<>();
        private final List<CatalogModel> outfits = new ArrayList<>();

        /** Two people and four outfits, one of which has no colour key at all. */
        static Closet full() {
            Closet closet = new Closet();
            closet.person("ann", 0xE0AC86, 0x5C3A22, "");
            closet.person("bob", 0x8D5A3A, 0x1D1714, "mojang-defaut");
            closet.outfit("red", 0xA3452C, 0x3F7FC0, false, "main");
            closet.outfit("green", 0x2F7D3A, 0x6B4A2F, false, null);
            closet.outfit("knight", 0x7D63A8, 0x8F96A5, true, "main");
            closet.outfit("mage", 0x8E1F33, 0x26232B, true, null);
            return closet;
        }

        Catalog catalog() {
            List<CatalogCategory> categories = new ArrayList<>();
            this.items.forEach((id, list) -> categories.add(new CatalogCategory(id, "torso",
                    new CatalogText(id, id, id), id.equals("skin"), ThumbCrop.ALL, "", list)));
            return new Catalog(categories, Map.of(), this.models, this.outfits);
        }

        RandomSkin measured() {
            return new RandomSkin(catalog(), (category, index) -> this.atlases.get(category).get(index));
        }

        void person(String who, int tone, int hair, String credit) {
            String[] body = Model.PART_IDS.toArray(String[]::new);
            add(this.models, CatalogModel.Kind.MODEL, who, credit, List.of(
                    element("skin", who, "tone", tone, rows(tone, false, 0, 12, body)),
                    element("eyes", who, "iris", 0xFFFFFF, face(0xFFFFFF, 1, 4, 6, 1)),
                    element("mouth", who, "lips", 0x8A4A3A, face(0x8A4A3A, 3, 6, 2, 1)),
                    element("hair", who, "hair", hair, face(hair, 0, 0, 8, 2))));
        }

        void outfit(String id, int top, int trousers, boolean ornate, String key, CatalogModel.Piece... more) {
            List<CatalogModel.Piece> pieces = new ArrayList<>(List.of(
                    element("pant", id, key, trousers, rows(trousers, ornate, 0, 10, "legR", "legL")),
                    element("shoe", id, key, 0x33302E, rows(0x33302E, false, 10, 2, "legR", "legL")),
                    element("top", id, key, top, rows(top, ornate, 0, 12, "body", "armR", "armL"))));
            pieces.addAll(List.of(more));
            add(this.outfits, CatalogModel.Kind.OUTFIT, id, "", pieces);
        }

        /** The stack, and its twin, whose id and whose elements' carry the style's suffix. */
        private void add(List<CatalogModel> to, CatalogModel.Kind kind, String id, String credit,
                         List<CatalogModel.Piece> pieces) {
            to.add(credited(new CatalogModel(id, new CatalogText(id, id, id), kind, false, pieces), credit));
            to.add(styled(credited(new CatalogModel(id + "-dg", new CatalogText(id, id, id), kind, false,
                    pieces.stream().map(Closet::twin).toList()), credit), SkinStyle.GRADIENT));
        }

        private static CatalogModel.Piece twin(CatalogModel.Piece piece) {
            return SHARED.contains(piece.categoryId()) ? piece
                    : new CatalogModel.Piece(piece.categoryId(), piece.itemId() + "-dg", piece.colors());
        }

        CatalogModel.Piece element(String category, String owner, String key, int rgb, byte[] pixels) {
            String id = category + "-" + owner;
            Map<String, Integer> colors = key == null ? Map.of() : Map.of(key, rgb);
            List<CatalogItem> list = this.items.computeIfAbsent(category, any -> new ArrayList<>());
            List<byte[]> atlas = this.atlases.computeIfAbsent(category, any -> new ArrayList<>());
            list.add(new CatalogItem(id, new CatalogText(id, id, id), atlas.size(), CatalogItem.NONE, null, "", colors));
            atlas.add(pixels);
            if (!SHARED.contains(category)) {
                list.add(styled(new CatalogItem(id + "-dg", new CatalogText(id, id, id), atlas.size(),
                        CatalogItem.NONE, null, "", colors), SkinStyle.GRADIENT));
                atlas.add(pixels);
            }
            return new CatalogModel.Piece(category, id);
        }
    }

    /** Some rows of some parts, on their four sides; ornate, the shade changes at every pixel. */
    private static byte[] rows(int rgb, boolean ornate, int from, int count, String... parts) {
        byte[] buffer = new byte[Composite.BYTES];
        for (String part : parts) {
            for (String face : List.of("front", "right", "left", "back")) {
                Model.Rect rect = Model.faceRect(part, face, "base", false);
                fill(buffer, rect, rgb, ornate, 0, from, rect.w(), Math.min(count, rect.h() - from));
            }
        }
        return buffer;
    }

    /** A box on the front of the head. */
    private static byte[] face(int rgb, int x, int y, int width, int height) {
        byte[] buffer = new byte[Composite.BYTES];
        fill(buffer, Model.faceRect("head", "front", "base", false), rgb, false, x, y, width, height);
        return buffer;
    }

    private static void fill(byte[] buffer, Model.Rect rect, int rgb, boolean ornate,
                             int left, int top, int width, int height) {
        for (int y = top; y < top + height; y++) {
            for (int x = left; x < left + width; x++) {
                double shift = !ornate ? 0 : (x + y) % 2 == 0 ? 0.06 : -0.06;
                int[] shade = Colors.hsl(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255, 0, 1, shift);
                int at = ((rect.y() + y) * Model.SIZE + rect.x() + x) * 4;
                for (int channel = 0; channel < 4; channel++) {
                    buffer[at + channel] = (byte) shade[channel];
                }
            }
        }
    }

    private static List<List<ElementLayer>> draws(Closet closet, SkinStyle style) {
        RandomSkin random = closet.measured();
        List<List<ElementLayer>> draws = new ArrayList<>(DRAWS);
        for (long seed = 0; seed < DRAWS; seed++) {
            draws.add(random.draw(style, "en_us", new Random(seed)));
        }
        return draws;
    }

    private static boolean wears(List<ElementLayer> draw, String itemId) {
        return draw.stream().anyMatch(layer -> layer.itemId().equals(itemId));
    }

    private static List<String> describe(List<? extends Layer> layers) {
        return layers.stream().map(layer -> ((ElementLayer) layer).itemId() + " " + ((ElementLayer) layer).changedColors()
                + " " + layer.hue() + " " + layer.saturation() + " " + layer.brightness()).toList();
    }

    @Test
    void a_draw_is_a_dressed_character_with_a_face() {
        for (List<ElementLayer> draw : draws(Closet.full(), SkinStyle.CLASSIC)) {
            List<String> categories = draw.stream().map(ElementLayer::categoryId).toList();
            assertEquals("skin", categories.get(0));
            assertTrue(categories.containsAll(List.of("eyes", "mouth", "hair", "top", "pant", "shoe")),
                    categories::toString);
        }
    }

    @Test
    void the_same_seed_draws_the_same_skin() {
        RandomSkin random = Closet.full().measured();
        List<String> first = describe(random.draw(SkinStyle.CLASSIC, "en_us", new Random(1)));
        assertEquals(first, describe(random.draw(SkinStyle.CLASSIC, "en_us", new Random(1))));
        assertFalse(first.equals(describe(random.draw(SkinStyle.CLASSIC, "en_us", new Random(2)))));
    }

    /** An element is painted through its colour key when it has one, and by its sliders otherwise. */
    @Test
    void the_colours_of_a_draw_reach_the_layers() {
        int keyed = 0;
        int turned = 0;
        for (List<ElementLayer> draw : draws(Closet.full(), SkinStyle.CLASSIC)) {
            for (ElementLayer layer : draw) {
                if (layer.colorKeys().isEmpty()) {
                    turned += layer.isUnadjusted() ? 0 : 1;
                    // A factor of the library's taken for a percentage would be one or two.
                    assertTrue(layer.saturation() == 0 || layer.saturation() > 2, "saturation " + layer.saturation());
                } else {
                    keyed += layer.changedColors().isEmpty() ? 0 : 1;
                }
                assertEquals(100, layer.opacity());
                assertTrue(layer.visible());
            }
        }
        assertTrue(keyed > 0, "no colour key was moved");
        assertTrue(turned > 0, "no slider was moved");
    }

    @Test
    void a_piece_keeps_the_colour_its_outfit_gives_it() {
        Closet closet = new Closet();
        closet.person("ann", 0xE0AC86, 0x5C3A22, "");
        CatalogModel.Piece cape = closet.element("back", "cape", "lining", 0x8E1F33,
                rows(0x8E1F33, false, 0, 12, "body"));
        CatalogModel.Piece green = new CatalogModel.Piece(cape.categoryId(), cape.itemId(), Map.of("lining", 0x2F7D3A));
        closet.outfit("red", 0xA3452C, 0x3F7FC0, false, "main", green);
        closet.outfit("knight", 0x7D63A8, 0x8F96A5, true, "main", green);

        int worn = 0;
        for (List<ElementLayer> draw : draws(closet, SkinStyle.CLASSIC)) {
            for (ElementLayer layer : draw) {
                if (layer.itemId().equals("back-cape")) {
                    assertEquals(0x2F7D3A, layer.color("lining"));
                    worn++;
                }
            }
        }
        assertTrue(worn > 0);
    }

    @Test
    void a_draw_stays_in_the_style_it_is_asked_for() {
        for (List<ElementLayer> draw : draws(Closet.full(), SkinStyle.GRADIENT)) {
            assertTrue(draw.stream().allMatch(layer -> layer.item().style() == SkinStyle.GRADIENT
                    || SHARED.contains(layer.categoryId())), () -> describe(draw).toString());
        }
        for (List<ElementLayer> draw : draws(Closet.full(), SkinStyle.CLASSIC)) {
            assertTrue(draw.stream().allMatch(layer -> layer.item().style() == SkinStyle.CLASSIC),
                    () -> describe(draw).toString());
        }
    }

    /** A zombie has hair and a person's colours; only its credit says it is not somebody. */
    @Test
    void a_mob_keeps_its_hair_to_itself_and_a_default_skin_lends_it() {
        Closet closet = Closet.full();
        closet.person("zed", 0xD8A07A, 0x3B2518, "mojang-zombie");

        int mobs = 0;
        int lent = 0;
        for (List<ElementLayer> draw : draws(closet, SkinStyle.CLASSIC)) {
            assertEquals(wears(draw, "skin-zed"), wears(draw, "hair-zed"), () -> describe(draw).toString());
            mobs += wears(draw, "skin-zed") ? 1 : 0;
            lent += wears(draw, "skin-ann") && wears(draw, "hair-bob") ? 1 : 0;
        }
        assertTrue(mobs > 0);
        assertTrue(lent > 0);
    }

    @Test
    void the_pixels_it_waits_for_are_those_of_the_models_and_the_outfits() {
        Closet closet = Closet.full();
        closet.element("cape", "alone", "main", 0x8E1F33, rows(0x8E1F33, false, 0, 12, "body"));
        closet.outfit("old", 0xA3452C, 0x3F7FC0, false, "main", new CatalogModel.Piece("dropped", "scarf"));

        assertEquals(Set.of("skin", "eyes", "mouth", "hair", "pant", "shoe", "top"),
                RandomSkin.categories(closet.catalog()));
    }

    @Test
    void there_is_nothing_to_draw_without_models_outfits_or_pixels() {
        Catalog whole = Closet.full().catalog();
        assertTrue(RandomSkin.available(whole));
        assertFalse(RandomSkin.available(Catalog.EMPTY));
        assertFalse(RandomSkin.available(catalog(category("top", "torso", "shirt"))));

        assertTrue(new RandomSkin(Catalog.EMPTY, (category, index) -> null)
                .draw(SkinStyle.CLASSIC, "en_us", new Random(1)).isEmpty());
        assertTrue(new RandomSkin(whole, (category, index) -> null)
                .draw(SkinStyle.CLASSIC, "en_us", new Random(1)).isEmpty());
    }

    @Test
    void a_draw_replaces_the_stack_and_one_undo_brings_it_back() {
        Closet closet = Closet.full();
        SkinProject project = new SkinProject();
        project.startFresh(closet.catalog(), "en_us");
        project.setModel(SkinModel.SLIM);
        History history = new History(project);
        List<String> before = describe(project.layers());
        List<ElementLayer> drawn = closet.measured().draw(SkinStyle.CLASSIC, "en_us", new Random(3));
        int revision = project.revision();

        history.record();
        project.replaceLayers(drawn);

        assertEquals(drawn, project.layers());
        assertEquals(drawn.get(drawn.size() - 1), project.selected());
        assertTrue(project.isSlim(), "the player model is the player's choice, not the draw's");
        assertTrue(project.revision() > revision);

        history.undo();
        assertEquals(before, describe(project.layers()));
    }
}
