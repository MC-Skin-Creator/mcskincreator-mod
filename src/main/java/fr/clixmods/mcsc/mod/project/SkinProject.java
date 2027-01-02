/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.project;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.accessory.WornAccessory;
import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.CatalogModel;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/**
 * The project being edited: an ordered stack of layers and the model they are cut
 * for.
 *
 * <p>The list runs bottom to top, the order the sheet is composed in. The layers
 * panel shows it upside down — topmost layer at the top of the screen — which is a
 * display concern and stays in the panel.
 *
 * <p>Nothing here draws, and nothing here writes to the screen. The state changes
 * and the display follows on the next frame, through {@link #revision()}: a mutation
 * that forgot to bump the revision would leave the preview one edit behind with no
 * error anywhere, so every mutation goes through {@link #touch()}.
 */
public final class SkinProject {
    /** The server refuses a project past 300 layers, so the mod never builds one. */
    public static final int MAX_LAYERS = 300;

    /** The skin a new project starts from: plain, shade A. */
    public static final String DEFAULT_SKIN = "skin-uni";

    /** The document's field for the order of what is worn outside the skin. */
    private static final String ORDER = "accessoryOrder";

    private final List<Layer> layers = new ArrayList<>();
    private SkinModel model = SkinModel.WIDE;
    private Layer selected;
    private String selectedWorn;
    private int revision;
    /** What the project's document said that the mod has no use for. Never written into. */
    private JsonObject extras = new JsonObject();

    /** Bottom to top. */
    public List<Layer> layers() {
        return Collections.unmodifiableList(this.layers);
    }

    public SkinModel model() {
        return this.model;
    }

    public boolean isSlim() {
        return this.model == SkinModel.SLIM;
    }

    public void setModel(SkinModel model) {
        this.model = model;
        touch();
    }

    /** The document's fields the mod does not know, kept so that they go back out with it. */
    public JsonObject extras() {
        return this.extras;
    }

    public void setExtras(JsonObject extras) {
        this.extras = extras;
    }

    /**
     * The 3D accessories worn on top of the skin. They stay in the document's own field
     * among the extras, where one this version does not know is carried along untouched.
     */
    public List<WornAccessory> accessories() {
        List<String> order = wornOrder();
        List<WornAccessory> worn = WornAccessory.read(this.extras);
        return order.isEmpty() ? worn : worn.stream()
                .sorted(Comparator.comparingInt(one -> WornAccessory.rank(order, one.key()))).toList();
    }

    /** The accessory that has this key, seen or hidden, or null. */
    public WornAccessory accessory(String key) {
        return accessories().stream().filter(one -> one.key().equals(key)).findFirst().orElse(null);
    }

    /** Changes the accessory that has the same key, or adds it just above another, or on top. */
    public void putAccessory(WornAccessory worn, String above) {
        this.extras = WornAccessory.put(this.extras, worn, above);
        touch();
    }

    public void removeAccessory(String key) {
        this.extras = WornAccessory.remove(this.extras, key);
        touch();
    }

    /** Puts the accessories in the order of the screen, which says which one is seen. */
    public void sortAccessories(List<String> order) {
        this.extras = WornAccessory.sort(this.extras, order);
        touch();
    }

    public Layer selected() {
        return this.selected;
    }

    public void select(Layer layer) {
        choose(layer);
    }

    private void choose(Layer layer) {
        this.selected = layer;
        this.selectedWorn = null;
    }

    /** What is selected outside the layers, by its identifier, or null: one selection for both. */
    public String selectedWorn() {
        return this.selectedWorn;
    }

    /** Selects what is worn outside the skin: a 3D accessory, and whatever else has a row there. */
    public void selectWorn(String id) {
        choose(null);
        this.selectedWorn = id;
    }

    /** The order chosen for what is worn outside the skin, by identifiers, topmost first. */
    public List<String> wornOrder() {
        List<String> order = new ArrayList<>();
        if (this.extras.get(ORDER) instanceof JsonArray array) {
            for (JsonElement id : array) {
                if (id.isJsonPrimitive() && !order.contains(id.getAsString())) {
                    order.add(id.getAsString());
                }
            }
        }
        return order;
    }

    /** @param order null for none of its own, which is how the document says "as they come" */
    public void setWornOrder(List<String> order) {
        JsonObject copy = this.extras.deepCopy();
        copy.remove(ORDER);
        if (order != null) {
            JsonArray array = new JsonArray();
            order.forEach(array::add);
            copy.add(ORDER, array);
        }
        this.extras = copy;
        touch();
    }

    public boolean isEmpty() {
        return this.layers.isEmpty();
    }

    /**
     * The whole stack topmost first, which is the order the panel lists it in.
     *
     * <p>No grouping by region: the order shown is the order the sheet is composed in,
     * so a hat listed under the hair is a hat drawn under the hair.
     */
    public List<Layer> displayOrder() {
        List<Layer> shown = new ArrayList<>(this.layers);
        Collections.reverse(shown);
        return shown;
    }

    /**
     * Stacks an element just above the selected layer, or on top when none is selected,
     * and selects it: several in a row, an outfit's pieces, stack in their own order.
     *
     * <p>A category marked single holds one layer at a time: choosing a skin replaces
     * the skin already there and stays at the bottom of the stack, rather than
     * burying the body under a second one.
     *
     * @return the layer that ended up in the stack, or null when it was full
     */
    public ElementLayer add(CatalogCategory category, CatalogItem item, String languageCode) {
        ElementLayer layer = new ElementLayer(category, item, languageCode);
        if (!category.single()) {
            return addAboveSelected(layer) ? layer : null;
        }
        this.layers.removeIf(existing -> existing instanceof ElementLayer element
                && element.categoryId().equals(category.id()));
        this.layers.add(0, layer);
        choose(layer);
        touch();
        return layer;
    }

    /**
     * Puts a layer on top of the stack as it is, whatever its category, and selects it.
     *
     * @return false, changing nothing, when the stack is full
     */
    public boolean addOnTop(Layer layer) {
        if (isFull()) {
            return false;
        }
        this.layers.add(layer);
        choose(layer);
        touch();
        return true;
    }

    /**
     * Puts a layer just above the selected one, or on top when none is, and selects it.
     *
     * @return false, changing nothing, when the stack is full
     */
    public boolean addAboveSelected(Layer layer) {
        if (isFull()) {
            return false;
        }
        int below = this.layers.indexOf(this.selected);
        this.layers.add(below < 0 ? this.layers.size() : below + 1, layer);
        choose(layer);
        touch();
        return true;
    }

    /** Whether the stack holds as many layers as a project may. */
    public boolean isFull() {
        return this.layers.size() >= MAX_LAYERS;
    }

    /** Starts over from one layer and nothing else, on the player model given. */
    public void startFrom(Layer layer, SkinModel model) {
        clear();
        this.model = model;
        addOnTop(layer);
    }

    /**
     * Applies one of the catalogue's ready-made stacks.
     *
     * <p>The two kinds do deliberately different things, as they do on the site. A
     * <strong>model</strong> is a finished character: it replaces the stack and brings
     * its own player model with it, because it was drawn for one of the two and its
     * arms are that width. An <strong>outfit</strong> is clothes: it stacks on the
     * body already there, above the selected layer, leaving the skin, the hair and the
     * face alone — which is why the catalogue gives no outfit a {@code single} category.
     *
     * <p>Either way this is <em>one</em> change: the caller records a single history
     * entry around it, so a model that stacked eleven elements is taken back off by
     * one undo rather than eleven.
     *
     * @param catalog the catalogue the pieces are named in; a piece naming an element
     *                it no longer has is skipped rather than refused, the way the
     *                site's own reader skips it
     * @return how many pieces actually made it onto the stack
     */
    public int apply(CatalogModel model, Catalog catalog, String languageCode) {
        if (model.kind() == CatalogModel.Kind.MODEL) {
            clear();
            this.model = model.slim() ? SkinModel.SLIM : SkinModel.WIDE;
        }

        int stacked = 0;
        for (CatalogModel.Piece piece : model.pieces()) {
            CatalogCategory category = catalog.category(piece.categoryId()).orElse(null);
            if (category == null) {
                continue;
            }
            CatalogItem item = category.items().stream()
                    .filter(candidate -> candidate.id().equals(piece.itemId()))
                    .findFirst()
                    .orElse(null);
            if (item != null && model.kind() == CatalogModel.Kind.MODEL) {
                // A model keeps its own order, even past a skin that went to the bottom.
                choose(null);
            }
            ElementLayer layer = item == null ? null : add(category, item, languageCode);
            if (layer != null) {
                piece.colors().forEach(layer::setColor);
                stacked++;
            }
        }
        touch();
        return stacked;
    }

    /** Replaces the whole stack, bottom first, and keeps the player model. */
    public void replaceLayers(List<? extends Layer> stack) {
        this.layers.clear();
        this.layers.addAll(stack);
        choose(stack.isEmpty() ? null : stack.get(stack.size() - 1));
        touch();
    }

    /**
     * Starts again from a bare body: the plain skin the catalogue calls
     * {@value #DEFAULT_SKIN}, on the wide model.
     *
     * <p>A new project is never an empty stack, because an empty stack is not a skin
     * anyone could wear. The element is named, which is fragile, so a catalogue that
     * has dropped it falls back to the first element of the first single category —
     * the skin category — rather than to nothing.
     */
    public void startFresh(Catalog catalog, String languageCode) {
        clear();
        this.model = SkinModel.WIDE;
        CatalogCategory fallback = null;
        for (CatalogCategory category : catalog.categories()) {
            if (!category.single() || category.items().isEmpty()) {
                continue;
            }
            if (fallback == null) {
                fallback = category;
            }
            for (CatalogItem item : category.items()) {
                if (item.id().equals(DEFAULT_SKIN)) {
                    add(category, item, languageCode);
                    choose(null);
                    return;
                }
            }
        }
        if (fallback != null) {
            add(fallback, fallback.items().get(0), languageCode);
            choose(null);
        }
        touch();
    }

    public void remove(Layer layer) {
        if (this.layers.remove(layer)) {
            if (this.selected == layer) {
                choose(null);
            }
            touch();
        }
    }

    /** Duplicates a layer straight above the one it was copied from. */
    public Layer duplicate(Layer layer) {
        int index = this.layers.indexOf(layer);
        if (index < 0 || isFull()) {
            return null;
        }
        Layer copy = layer.duplicate();
        this.layers.add(index + 1, copy);
        choose(copy);
        touch();
        return copy;
    }

    /**
     * Swaps a layer with its immediate neighbour, whatever that neighbour is.
     *
     * <p>The stack is free: a hat can go under the hair, a pair of trousers over a
     * coat. A layer still carries its region, because the project written for the
     * site does, but it orders nothing. {@code direction} is +1 towards the top of
     * the sheet, which is upwards on screen.
     */
    public boolean move(Layer layer, int direction) {
        int index = this.layers.indexOf(layer);
        int target = index + direction;
        if (index < 0 || target < 0 || target >= this.layers.size()) {
            return false;
        }
        Collections.swap(this.layers, index, target);
        touch();
        return true;
    }

    public void clear() {
        this.layers.clear();
        choose(null);
        this.extras = new JsonObject();
        touch();
    }

    /**
     * Bumped by every mutation. Anything cached off the project — the composed
     * sheet, the preview texture — compares against it rather than recomputing
     * every frame.
     */
    public int revision() {
        return this.revision;
    }

    /** Call after changing a layer from outside, so the preview catches up. */
    public void touch() {
        this.revision++;
    }

    /** A detached copy of everything the history has to be able to put back. */
    public Snapshot snapshot() {
        List<Layer> copies = new ArrayList<>(this.layers.size());
        int selectedIndex = -1;
        for (int i = 0; i < this.layers.size(); i++) {
            copies.add(this.layers.get(i).copy());
            if (this.layers.get(i) == this.selected) {
                selectedIndex = i;
            }
        }
        return new Snapshot(copies, this.model, selectedIndex, this.selectedWorn, this.extras);
    }

    public void restore(Snapshot snapshot) {
        this.layers.clear();
        for (Layer layer : snapshot.layers()) {
            this.layers.add(layer.copy());
        }
        this.model = snapshot.model();
        this.extras = snapshot.extras();
        this.selected = snapshot.selectedIndex() >= 0 && snapshot.selectedIndex() < this.layers.size()
                ? this.layers.get(snapshot.selectedIndex())
                : null;
        this.selectedWorn = this.selected == null ? snapshot.selectedWorn() : null;
        touch();
    }

    /** The topmost visible layer, which is what the preview falls back to. */
    public Layer topVisible() {
        for (int index = this.layers.size() - 1; index >= 0; index--) {
            if (this.layers.get(index).visible()) {
                return this.layers.get(index);
            }
        }
        return null;
    }

    /** An immutable copy of the whole project. */
    public record Snapshot(List<Layer> layers, SkinModel model, int selectedIndex, String selectedWorn,
                           JsonObject extras) {
    }
}
