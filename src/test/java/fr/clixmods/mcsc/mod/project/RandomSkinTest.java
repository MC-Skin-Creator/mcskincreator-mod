/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.project;

import static fr.clixmods.mcsc.mod.Fixtures.catalog;
import static fr.clixmods.mcsc.mod.Fixtures.category;
import static fr.clixmods.mcsc.mod.Fixtures.item;
import static fr.clixmods.mcsc.mod.Fixtures.single;
import static fr.clixmods.mcsc.mod.Fixtures.styled;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/** What a random skin is made of. Every draw here is seeded, so none of it can flicker. */
class RandomSkinTest {
    private static final long SEED = 20261228L;
    private static final int DRAWS = 4000;

    /** The plan's categories, two elements in each. */
    private static Catalog wardrobe() {
        List<CatalogCategory> categories = new ArrayList<>();
        for (RandomSkin.Garment garment : RandomSkin.PLAN) {
            for (String id : garment.categories()) {
                categories.add(id.equals("skin")
                        ? single(id, "base", id + "-a", id + "-b")
                        : category(id, "torso", id + "-a", id + "-b"));
            }
        }
        return catalog(categories.toArray(CatalogCategory[]::new));
    }

    private static List<ElementLayer> draw(Catalog catalog, long seed) {
        return RandomSkin.draw(catalog, "en_us", new Random(seed));
    }

    private static List<String> describe(List<? extends Layer> layers) {
        return layers.stream()
                .map(layer -> ((ElementLayer) layer).itemId() + " " + layer.hue() + " " + layer.brightness()).toList();
    }

    @Test
    void the_same_seed_draws_the_same_skin() {
        assertEquals(describe(draw(wardrobe(), SEED)), describe(draw(wardrobe(), SEED)));
        assertFalse(describe(draw(wardrobe(), SEED)).equals(describe(draw(wardrobe(), SEED + 1))));
    }

    @Test
    void the_garments_are_stacked_in_the_order_of_the_plan() {
        List<String> plan = RandomSkin.PLAN.stream().map(garment -> garment.categories().get(0)).toList();
        for (long seed = 0; seed < 50; seed++) {
            List<String> drawn = draw(wardrobe(), seed).stream().map(ElementLayer::categoryId).toList();
            assertEquals(plan.stream().filter(drawn::contains).toList(), drawn);
        }
    }

    @Test
    void each_garment_is_worn_as_often_as_the_plan_says() {
        Map<String, Integer> worn = new HashMap<>();
        Random random = new Random(SEED);
        for (int index = 0; index < DRAWS; index++) {
            RandomSkin.draw(wardrobe(), "en_us", random)
                    .forEach(layer -> worn.merge(layer.categoryId(), 1, Integer::sum));
        }
        for (RandomSkin.Garment garment : RandomSkin.PLAN) {
            String id = garment.categories().get(0);
            double share = worn.getOrDefault(id, 0) / (double) DRAWS;
            assertEquals(garment.odds(), share, garment.odds() == 1 ? 0 : 0.03, id);
        }
    }

    @Test
    void some_garments_are_tinted_and_none_past_the_bounds() {
        int hues = 0;
        int brightnesses = 0;
        int layers = 0;
        Random random = new Random(SEED);
        for (int index = 0; index < DRAWS; index++) {
            for (Layer layer : RandomSkin.draw(wardrobe(), "en_us", random)) {
                layers++;
                hues += layer.hue() != 0 ? 1 : 0;
                brightnesses += layer.brightness() != 0 ? 1 : 0;
                assertTrue(Math.abs(layer.brightness()) <= 10);
                assertEquals(100, layer.saturation());
                assertEquals(100, layer.opacity());
            }
        }
        assertEquals(0.45, hues / (double) layers, 0.02);
        // One brightness in twenty rounds to nothing.
        assertEquals(0.25 * 0.95, brightnesses / (double) layers, 0.02);
    }

    @Test
    void an_empty_or_missing_category_is_skipped() {
        Catalog sparse = catalog(single("skin", "base", "pale"), category("hair", "head"),
                category("top", "torso", "shirt"));
        for (long seed = 0; seed < 50; seed++) {
            assertEquals(List.of("pale", "shirt"),
                    draw(sparse, seed).stream().map(ElementLayer::itemId).toList());
        }
    }

    @Test
    void a_catalogue_without_the_plan_has_nothing_to_draw() {
        assertTrue(RandomSkin.available(wardrobe()));
        assertFalse(RandomSkin.available(Catalog.EMPTY));
        assertFalse(RandomSkin.available(catalog(category("cape", "torso", "red"))));
        assertFalse(RandomSkin.available(catalog(category("skin", "base"))));
        assertTrue(draw(Catalog.EMPTY, SEED).isEmpty());
    }

    /** Eyes have no twin in the other styles, so theirs are the classic ones. */
    @Test
    void the_draw_stays_in_the_style_it_is_given() {
        CatalogCategory top = category("top", "torso");
        CatalogCategory both = new CatalogCategory(top.id(), top.region(), top.name(), false, top.thumbCrop(), "",
                List.of(item("shirt"), styled(item("shirt-gradient"), SkinStyle.GRADIENT)));
        Catalog whole = catalog(both, category("eyes", "head", "round"));

        for (long seed = 0; seed < 50; seed++) {
            assertEquals(List.of("round", "shirt-gradient"), draw(whole.in(SkinStyle.GRADIENT), seed)
                    .stream().map(ElementLayer::itemId).toList());
            assertEquals(List.of("round", "shirt"), draw(whole.in(SkinStyle.CLASSIC), seed)
                    .stream().map(ElementLayer::itemId).toList());
        }
    }

    @Test
    void every_element_can_come_out() {
        Set<String> seen = new HashSet<>();
        for (long seed = 0; seed < 200; seed++) {
            draw(wardrobe(), seed).forEach(layer -> seen.add(layer.itemId()));
        }
        Set<String> all = new HashSet<>();
        wardrobe().categories().forEach(category -> category.items().stream().map(CatalogItem::id).forEach(all::add));
        assertEquals(all, seen);
    }

    @Test
    void a_draw_replaces_the_stack_and_one_undo_brings_it_back() {
        Catalog wardrobe = wardrobe();
        SkinProject project = new SkinProject();
        project.startFresh(wardrobe, "en_us");
        project.setModel(SkinModel.SLIM);
        History history = new History(project);
        List<String> before = describe(project.layers());
        List<ElementLayer> drawn = draw(wardrobe, SEED);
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
