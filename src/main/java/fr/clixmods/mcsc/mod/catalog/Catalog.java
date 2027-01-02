/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.catalog;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The library the server serves, reduced to what the screen browses: regions and the
 * categories inside them, plus the ready-made stacks it offers alongside.
 *
 * <p>Order is the catalogue's own: it is the order the site shows, and the mod has no
 * better one to offer.
 *
 * @param works   the table of origins the catalogue publishes, by key. An element points
 *                at one of these rather than carrying it, because the same skin is cut
 *                into dozens of elements and is credited once.
 * @param models  whole characters, which replace the stack
 * @param outfits sets of clothes, which stack on whoever is wearing them
 */
public record Catalog(List<CatalogCategory> categories, Map<String, CatalogWork> works,
                      List<CatalogModel> models, List<CatalogModel> outfits) {
    public static final Catalog EMPTY = new Catalog(List.of(), Map.of(), List.of(), List.of());

    public Catalog {
        categories = List.copyOf(categories);
        works = Map.copyOf(works);
        models = List.copyOf(models);
        outfits = List.copyOf(outfits);
    }

    /**
     * The styles there is something to show in, in the order their tabs take.
     *
     * <p>Classic alone for a catalogue that serves no other, and then there is nothing
     * to choose between.
     */
    public List<SkinStyle> styles() {
        Set<SkinStyle> found = EnumSet.of(SkinStyle.CLASSIC);
        this.categories.forEach(category -> category.items().forEach(item -> found.add(item.style())));
        this.models.forEach(model -> found.add(model.style()));
        this.outfits.forEach(outfit -> found.add(outfit.style()));
        found.remove(SkinStyle.UNKNOWN);
        return List.copyOf(found);
    }

    /**
     * What one style shows of the library, for a screen to browse.
     *
     * <p>Only for browsing. A saved skin can name an element of any style, so whatever
     * reads a skin back, composes it or credits it goes through the whole catalogue.
     */
    public Catalog in(SkinStyle style) {
        return new Catalog(
                this.categories.stream().map(category -> category.in(style))
                        .filter(category -> !category.items().isEmpty()).toList(),
                this.works,
                this.models.stream().filter(model -> model.style() == style).toList(),
                this.outfits.stream().filter(outfit -> outfit.style() == style).toList());
    }

    /**
     * Whether the library has anything to browse.
     *
     * <p>Judged on the categories alone: ready-made stacks are made of elements, so a
     * catalogue with no category has nothing to offer whatever else it carries.
     */
    public boolean isEmpty() {
        return this.categories.isEmpty();
    }

    /**
     * The categories a ready-made stack needs pixels from, in catalogue order.
     *
     * <p>A model spans several categories, and its picture cannot be drawn until every
     * one of them has arrived — so the window asks for exactly these and no more.
     */
    public List<CatalogCategory> categoriesOf(CatalogModel model) {
        LinkedHashSet<String> wanted = new LinkedHashSet<>();
        for (CatalogModel.Piece piece : model.pieces()) {
            wanted.add(piece.categoryId());
        }
        List<CatalogCategory> found = new ArrayList<>(wanted.size());
        for (String id : wanted) {
            category(id).ifPresent(found::add);
        }
        return List.copyOf(found);
    }

    /** The regions, in catalogue order and without repeats. */
    public List<String> regions() {
        LinkedHashSet<String> regions = new LinkedHashSet<>();
        for (CatalogCategory category : this.categories) {
            regions.add(category.region());
        }
        return List.copyOf(regions);
    }

    public List<CatalogCategory> categoriesIn(String region) {
        List<CatalogCategory> found = new ArrayList<>();
        for (CatalogCategory category : this.categories) {
            if (category.region().equals(region)) {
                found.add(category);
            }
        }
        return List.copyOf(found);
    }

    /**
     * Where an element came from, as far as the catalogue alone can say.
     *
     * <p>Empty covers the two cases the interface says differently: an element that
     * names no work at all, and one naming a work the table does not hold — the second
     * is a broken link and the kind of thing the site has a test for.
     */
    public CatalogWork workOf(CatalogItem item) {
        if (item == null || item.credit().isBlank()) {
            return CatalogWork.NONE;
        }
        return this.works.getOrDefault(item.credit(), CatalogWork.NONE);
    }

    public Optional<CatalogCategory> category(String id) {
        return this.categories.stream().filter(category -> category.id().equals(id)).findFirst();
    }
}
