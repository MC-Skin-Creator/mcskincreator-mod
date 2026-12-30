/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import fr.clixmods.mcsc.engine.Composition;
import fr.clixmods.mcsc.engine.Preset;
import fr.clixmods.mcsc.engine.PresetLayer;
import fr.clixmods.mcsc.engine.PresetSource;
import fr.clixmods.mcsc.engine.random.Ensemble;
import fr.clixmods.mcsc.engine.random.RandomSkins;
import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.CatalogModel;
import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.project.ElementLayer;

/**
 * Dresses a character at random, out of the catalogue's models and outfits.
 *
 * <p>The draw is {@link RandomSkins}, in {@code mcsc-engine}: the very code the site's
 * server answers its own button with. What is here is what the library refuses to know,
 * the way {@link Composite} is for the stacking: where the mod keeps the catalogue and
 * its pixels, and what a layer of this editor is.
 *
 * <p>It judges the elements by their pixels, so making one takes the atlas of every
 * category in {@link #categories} and measures some thousand elements: a fraction of a
 * second, on a thread that draws no frame. A draw then takes a few milliseconds.
 */
public final class RandomSkin {
    private record Element(CatalogCategory category, CatalogItem item) {
    }

    /** Every element of the catalogue, by {@code category/element}. */
    private final Map<String, Element> elements = new HashMap<>();
    private final RandomSkins skins;

    /**
     * Measures the models and the outfits of {@code catalog}, in every style at once.
     *
     * @param pixels where the elements' buffers are; read here and by every draw, so it
     *               must not be a view of something another thread changes
     */
    public RandomSkin(Catalog catalog, Composite.Pixels pixels) {
        for (CatalogCategory category : catalog.categories()) {
            for (CatalogItem item : category.items()) {
                this.elements.putIfAbsent(key(category.id(), item.id()), new Element(category, item));
            }
        }
        this.skins = new RandomSkins(new PresetSource() {
            @Override
            public Optional<Preset> preset(String categoryId, String itemId) {
                return Optional.ofNullable(RandomSkin.this.elements.get(key(categoryId, itemId)))
                        .map(element -> Composite.preset(categoryId, element.item()));
            }

            @Override
            public Optional<int[]> pixels(Preset preset, boolean slim) {
                Element element = RandomSkin.this.elements.get(key(preset.cat(), preset.id()));
                byte[] buffer = element == null ? null
                        : pixels.of(preset.cat(), element.item().atlasIndex(slim));
                return buffer == null || buffer.length < Composite.BYTES
                        ? Optional.empty() : Optional.of(Composite.toInts(buffer));
            }
        }, ensembles(catalog.models()), ensembles(catalog.outfits()));
    }

    /** Whether {@code catalog} has faces and clothes to cross, before any pixel is here. */
    public static boolean available(Catalog catalog) {
        return !catalog.models().isEmpty() && !catalog.outfits().isEmpty();
    }

    /** The categories whose atlases have to be here before a {@link RandomSkin} is made. */
    public static Set<String> categories(Catalog catalog) {
        Set<String> ids = new LinkedHashSet<>();
        Stream.concat(catalog.models().stream(), catalog.outfits().stream())
                .flatMap(model -> model.pieces().stream())
                .forEach(piece -> ids.add(piece.categoryId()));
        // A stack can name a category the catalogue no longer fills, whose atlas never comes.
        ids.removeIf(id -> catalog.category(id).filter(category -> !category.items().isEmpty()).isEmpty());
        return ids;
    }

    /**
     * Draws a whole stack, bottom first, without touching any project.
     *
     * @param style what to draw in; eyes and mouths are shared by all of them
     * @return an empty list when that style has too little to draw from
     */
    public List<ElementLayer> draw(SkinStyle style, String languageCode, RandomGenerator random) {
        List<ElementLayer> layers = new ArrayList<>();
        for (PresetLayer drawn : this.skins.draw(random, style.id())) {
            Element element = this.elements.get(key(drawn.cat(), drawn.id()));
            if (element == null) {
                continue;
            }
            ElementLayer layer = new ElementLayer(element.category(), element.item(), languageCode);
            drawn.colors().forEach((key, hex) -> Rgb.parse(hex).ifPresent(rgb -> layer.setColor(key, rgb)));
            // The library's factors in the sliders' own units: Composite.adjustments backwards.
            Composition.Adjustments shift = drawn.adjustments();
            layer.setHue((int) Math.round(shift.hue()));
            layer.setSaturation((int) Math.round(shift.saturation() * 100));
            layer.setBrightness((int) Math.round(shift.lightness() * 100));
            layers.add(layer);
        }
        return List.copyOf(layers);
    }

    private static List<Ensemble> ensembles(List<CatalogModel> models) {
        return models.stream()
                .filter(model -> model.style() != SkinStyle.UNKNOWN)
                .map(model -> new Ensemble(model.id(), model.style().id(), isMob(model),
                        model.pieces().stream().map(RandomSkin::layer).toList()))
                .toList();
    }

    private static PresetLayer layer(CatalogModel.Piece piece) {
        Map<String, String> colors = new LinkedHashMap<>();
        piece.colors().forEach((key, rgb) -> colors.put(key, Rgb.format(rgb)));
        return new PresetLayer(piece.categoryId(), piece.itemId(), colors, true, 1, null);
    }

    /**
     * Whether a model is a mob of the game, whose hair and skin are lent to nobody.
     *
     * <p>The catalogue says it in the work a model is credited to: {@code mojang-creeper}
     * for a mob, {@code mojang-defaut} for the game's default skins, who are people. The
     * site reads it the same way.
     */
    private static boolean isMob(CatalogModel model) {
        return model.credit().startsWith("mojang-") && !model.credit().equals("mojang-defaut");
    }

    private static String key(String categoryId, String itemId) {
        return categoryId + "/" + itemId;
    }
}
