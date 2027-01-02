/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.project;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.ThumbCrop;
import net.minecraft.network.chat.Component;

/**
 * A layer that stacks an element of the catalogue.
 *
 * <p>The element's own labels stay where they came from. {@code name} is resolved
 * from the catalogue's {@link fr.clixmods.mcsc.mod.catalog.CatalogText} once, when
 * the layer is made, because that is the only moment the player's language is
 * relevant and the stack has no business re-deciding it every frame.
 *
 * <p>The colours are per key, and the keys are the element's: a layer can recolour
 * what the catalogue says the element is made of and nothing else, because the server
 * recolours by a map of those same keys and would have nothing to apply another to.
 * The catalogue's own colour of each key is kept beside the chosen one, so a key put
 * back to where it started is left out of the project again.
 */
public final class ElementLayer extends Layer {
    private final String categoryId;
    private final String region;
    private final Component name;
    private final Component categoryName;
    /** The element itself, which is what recolouring reads its zone map from. */
    private final CatalogItem item;
    /** The colour each key is shown in now, in the catalogue's order. */
    private final Map<String, Integer> colors;
    /**
     * The part of the body this layer's picture shows.
     *
     * <p>Kept on the layer because the row that draws it has the layer and not the
     * category it came from. Without it the row drew the whole 16 by 32 front view into
     * a box fifteen pixels square, at the only whole scale that fits — which is one — so
     * what you saw was the middle fifteen rows of the body. For anything worn on the
     * head, that is fifteen rows of nothing, and the picture looked broken.
     */
    private final ThumbCrop thumbCrop;

    public ElementLayer(CatalogCategory category, CatalogItem item, String languageCode) {
        this.categoryId = category.id();
        this.region = category.region();
        this.name = Component.literal(item.name().forLanguage(languageCode));
        this.categoryName = category.label(text -> Component.literal(text.forLanguage(languageCode)));
        this.item = item;
        this.colors = new LinkedHashMap<>(item.colors());
        this.thumbCrop = category.thumbCrop(item);
    }

    private ElementLayer(ElementLayer source) {
        super(source);
        this.categoryId = source.categoryId;
        this.region = source.region;
        this.name = source.name;
        this.categoryName = source.categoryName;
        this.item = source.item;
        this.colors = new LinkedHashMap<>(source.colors);
        this.thumbCrop = source.thumbCrop;
    }

    @Override
    public ElementLayer copy() {
        return new ElementLayer(this);
    }

    public String categoryId() {
        return this.categoryId;
    }

    @Override
    public String region() {
        return this.region;
    }

    public String itemId() {
        return this.item.id();
    }

    @Override
    public Component name() {
        return this.name;
    }

    @Override
    public Component categoryName() {
        return this.categoryName;
    }

    @Override
    public ThumbCrop thumbCrop() {
        return this.thumbCrop;
    }

    /** The element's buffer in its category's atlas, for the model on show. */
    public int atlasIndex(boolean slim) {
        return this.item.atlasIndex(slim);
    }

    /** The catalogue's element this layer stacks. */
    public CatalogItem item() {
        return this.item;
    }

    /** The keys the element can be recoloured by, in the catalogue's order. */
    public List<String> colorKeys() {
        return List.copyOf(this.colors.keySet());
    }

    /** The colour {@code key} is shown in now, as {@code 0xRRGGBB}. */
    public int color(String key) {
        return known(this.colors, key);
    }

    /** The colour the element was drawn in for {@code key}. */
    public int defaultColor(String key) {
        return known(this.item.colors(), key);
    }

    private static int known(Map<String, Integer> colors, String key) {
        Integer rgb = colors.get(key);
        if (rgb == null) {
            throw new IllegalArgumentException("The element has no colour key " + key);
        }
        return rgb;
    }

    /**
     * Recolours one key.
     *
     * @return false, changing nothing, when the element has no such key — a stored
     *     project can name one the catalogue has since dropped
     */
    public boolean setColor(String key, int rgb) {
        if (!this.colors.containsKey(key)) {
            return false;
        }
        this.colors.put(key, rgb & 0xFFFFFF);
        return true;
    }

    /** Only the keys moved off the element's own colour: what the project carries. */
    public Map<String, Integer> changedColors() {
        Map<String, Integer> changed = new LinkedHashMap<>();
        this.colors.forEach((key, rgb) -> {
            if (!rgb.equals(this.item.colors().get(key))) {
                changed.put(key, rgb);
            }
        });
        return Collections.unmodifiableMap(changed);
    }

    /** Puts back everything the element came with: its colours, and no shift over them. */
    @Override
    public void resetAdjustments() {
        super.resetAdjustments();
        this.colors.putAll(this.item.colors());
    }
}
