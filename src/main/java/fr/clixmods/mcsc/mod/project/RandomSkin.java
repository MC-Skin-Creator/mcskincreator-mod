/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.project;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;

/**
 * Dresses a character at random, one garment after the other.
 *
 * <p>The plan, its odds and its tints are the site's, whose server draws them in
 * {@code RandomProjectService}. That route is not in the {@code /api/v1} contract, so
 * the mod draws from the catalogue it already holds instead. A change to the plan over
 * there has to be brought here by hand.
 */
public final class RandomSkin {
    /**
     * One line of the plan.
     *
     * @param odds       how often the garment is worn, 1 being always
     * @param categories where it is looked for: several are drawn from together, as one
     */
    record Garment(double odds, List<String> categories) {
        Garment(double odds, String... categories) {
            this(odds, List.of(categories));
        }
    }

    /** Bottom of the stack first. */
    static final List<Garment> PLAN = List.of(
            new Garment(1, "skin"), new Garment(1, "hair"), new Garment(1, "eyes"),
            new Garment(1, "mouth"), new Garment(0.4, "facedet"), new Garment(1, "top"),
            new Garment(0.45, "jacket"), new Garment(0.5, "arm"), new Garment(0.3, "back"),
            new Garment(1, "pant"), new Garment(0.35, "low"), new Garment(1, "shoe"),
            new Garment(0.5, "hat"), new Garment(0.35, "headacc"));

    private static final double HUE_ODDS = 0.45;
    private static final double BRIGHTNESS_ODDS = 0.25;
    /** The furthest a tint goes, in the units of the layer's own sliders. */
    private static final int MAX_HUE = 180;
    private static final int MAX_BRIGHTNESS = 10;

    private RandomSkin() {
    }

    /** Whether {@code catalog} has a garment that is always worn, so a draw is never empty. */
    public static boolean available(Catalog catalog) {
        return PLAN.stream().anyMatch(garment -> garment.odds() >= 1 && !choices(garment, catalog).isEmpty());
    }

    /**
     * Draws a whole stack, bottom first, without touching any project.
     *
     * <p>A garment the catalogue has nothing for is skipped and the draw goes on.
     *
     * @param catalog what to draw from: {@link Catalog#in} of the style chosen
     */
    public static List<ElementLayer> draw(Catalog catalog, String languageCode, RandomGenerator random) {
        List<ElementLayer> layers = new ArrayList<>();
        for (Garment garment : PLAN) {
            if (random.nextDouble() > garment.odds()) {
                continue;
            }
            List<Choice> choices = choices(garment, catalog);
            if (choices.isEmpty()) {
                continue;
            }
            Choice choice = choices.get(random.nextInt(choices.size()));
            ElementLayer layer = new ElementLayer(choice.category(), choice.item(), languageCode);
            if (random.nextDouble() < HUE_ODDS) {
                layer.setHue(between(random, MAX_HUE));
            }
            if (random.nextDouble() < BRIGHTNESS_ODDS) {
                layer.setBrightness(between(random, MAX_BRIGHTNESS));
            }
            layers.add(layer);
        }
        return List.copyOf(layers);
    }

    private record Choice(CatalogCategory category, CatalogItem item) {
    }

    private static List<Choice> choices(Garment garment, Catalog catalog) {
        List<Choice> choices = new ArrayList<>();
        for (String id : garment.categories()) {
            catalog.category(id).ifPresent(category ->
                    category.items().forEach(item -> choices.add(new Choice(category, item))));
        }
        return choices;
    }

    /** A whole number from {@code -limit} to {@code limit}. */
    private static int between(RandomGenerator random, int limit) {
        return (int) Math.round((random.nextDouble() * 2 - 1) * limit);
    }
}
