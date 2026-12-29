/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogModel;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.project.CurrentProject;
import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.project.SkinLibrary;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.remote.McscApi;
import fr.clixmods.mcsc.mod.skin.CategorySprites;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.PackedSkin;
import fr.clixmods.mcsc.mod.skin.ProjectJson;
import net.minecraft.client.Minecraft;

/**
 * The skins a character of the studio can be given: the player's own, and the catalogue's
 * models.
 *
 * <p>Both are stacks of layers and both have to be composed before they can be worn, out of
 * the same atlases the editor uses, which are kept on disk once downloaded. All of it is
 * done off the client thread and only once per opening of the studio, a shelf at a time:
 * the models need far more of the catalogue than the player's skins do.
 */
public final class StudioWardrobe implements AutoCloseable {
    public enum Shelf {
        MINE, MODELS
    }

    /**
     * One skin, ready to be worn.
     *
     * @param index where its picture is in the shelf's sheet
     */
    public record Entry(String name, boolean slim, SkinStyle style, PackedSkin pixels, int index) {
    }

    /**
     * What a shelf has to show right now.
     *
     * @param pictures a front view of every entry, or null before they are drawn
     * @param missing  whether something could not be shown for want of the catalogue
     */
    public record Stock(List<Entry> entries, CategorySprites pictures, boolean loading, boolean missing) {
        private static final Stock WAITING = new Stock(List.of(), null, true, false);
    }

    /** A stack on its way to being composed. */
    private record Stack(String name, SkinStyle style, Set<String> categories, SkinProject project) {
    }

    private final Runnable onChange;
    private final Map<Shelf, Stock> stocks = new EnumMap<>(Shelf.class);
    private boolean closed;

    /** @param onChange called on the client thread whenever a shelf has more to show */
    public StudioWardrobe(Runnable onChange) {
        this.onChange = onChange;
    }

    /** What is on a shelf, which starts being filled the first time it is looked at. */
    public Stock stock(Shelf shelf) {
        Stock stock = this.stocks.get(shelf);
        if (stock == null) {
            this.stocks.put(shelf, Stock.WAITING);
            fill(shelf);
            return Stock.WAITING;
        }
        return stock;
    }

    private void fill(Shelf shelf) {
        String language = Minecraft.getInstance().options.languageCode;
        McscApi.shared().catalog().exceptionally(failure -> {
            MCSkinCreatorClient.LOGGER.warn("The studio could not read the catalogue", failure);
            return Catalog.EMPTY;
        }).thenComposeAsync(catalog -> {
            List<Stack> stacks = shelf == Shelf.MINE ? mine(catalog, language) : models(catalog, language);
            return pixels(stacks, catalog).thenApplyAsync(atlases -> compose(stacks, atlases, catalog.isEmpty()));
        }).whenComplete((composed, failure) -> Minecraft.getInstance().execute(() -> {
            if (this.closed) {
                return;
            }
            if (failure != null) {
                MCSkinCreatorClient.LOGGER.warn("The studio could not gather the skins", failure);
            }
            this.stocks.put(shelf, failure != null ? new Stock(List.of(), null, false, true)
                    : new Stock(composed.entries(), composed.pictures().upload("studio_wardrobe"),
                            false, composed.missing()));
            this.onChange.run();
        }));
    }

    // ------------------------------------------------------------------ what is on each shelf

    /** The skin in progress first, then every other of "My skins", the last changed first. */
    private static List<Stack> mine(Catalog catalog, String language) {
        List<SavedSkin> skins = new ArrayList<>();
        CurrentProject.State state = CurrentProject.get();
        SavedSkin current = state == null ? null : state.project();
        if (current != null) {
            skins.add(current);
        }
        try {
            for (SavedSkin skin : new SkinLibrary(Platform.configDir().resolve("mcskincreator").resolve("skins")).list()) {
                if (current == null || !skin.id().equals(current.id())) {
                    skins.add(skin);
                }
            }
        } catch (IOException cause) {
            MCSkinCreatorClient.LOGGER.warn("The studio could not list the saved skins", cause);
        }
        List<Stack> stacks = new ArrayList<>();
        for (SavedSkin skin : skins) {
            stacks.add(stack(skin.name(), SkinStyle.CLASSIC, project -> ProjectJson.read(skin.data(), project, catalog,
                    language), known(ProjectJson.categories(skin.data()), catalog)));
        }
        return stacks;
    }

    /**
     * Without the categories the catalogue has dropped, which the editor opens a skin without
     * as well. With no catalogue at all they stay, and the skin is one that cannot be shown.
     */
    private static Set<String> known(Set<String> categories, Catalog catalog) {
        if (!catalog.isEmpty()) {
            categories.removeIf(id -> catalog.category(id).isEmpty());
        }
        return categories;
    }

    private static List<Stack> models(Catalog catalog, String language) {
        List<Stack> stacks = new ArrayList<>();
        for (CatalogModel model : catalog.models()) {
            Set<String> categories = new LinkedHashSet<>();
            catalog.categoriesOf(model).forEach(category -> categories.add(category.id()));
            stacks.add(stack(model.name().forLanguage(language), model.style(),
                    project -> project.apply(model, catalog, language), categories));
        }
        return stacks;
    }

    private static Stack stack(String name, SkinStyle style, Consumer<SkinProject> fill, Set<String> categories) {
        SkinProject project = new SkinProject();
        fill.accept(project);
        return new Stack(name, style, categories, project);
    }

    /** The atlases these stacks draw from, by category. One that cannot be had is left out. */
    private static CompletableFuture<Map<String, List<PackedSkin>>> pixels(List<Stack> stacks, Catalog catalog) {
        Set<String> wanted = new LinkedHashSet<>();
        stacks.forEach(stack -> wanted.addAll(stack.categories()));
        Map<String, CompletableFuture<List<PackedSkin>>> asked = new HashMap<>();
        for (String id : wanted) {
            CatalogCategory category = catalog.category(id).orElse(null);
            if (category != null) {
                asked.put(id, McscApi.shared().atlas(category).thenApplyAsync(PackedSkin::of)
                        .exceptionally(failure -> {
                            MCSkinCreatorClient.LOGGER.warn("The studio could not read the atlas of {}", id, failure);
                            return null;
                        }));
            }
        }
        return CompletableFuture.allOf(asked.values().toArray(CompletableFuture[]::new)).thenApply(done -> {
            Map<String, List<PackedSkin>> atlases = new HashMap<>();
            asked.forEach((id, atlas) -> {
                if (atlas.join() != null) {
                    atlases.put(id, atlas.join());
                }
            });
            return atlases;
        });
    }

    private record Composed(List<Entry> entries, CategorySprites.Prepared pictures, boolean missing) {
    }

    /**
     * Composes what can be. A skin short of a category is left out rather than handed over
     * half dressed, and the window says that some are missing.
     */
    private static Composed compose(List<Stack> stacks, Map<String, List<PackedSkin>> atlases, boolean offline) {
        List<Entry> entries = new ArrayList<>();
        List<byte[]> buffers = new ArrayList<>();
        boolean missing = offline;
        for (Stack stack : stacks) {
            if (!atlases.keySet().containsAll(stack.categories())) {
                missing = true;
                continue;
            }
            if (stack.project().isEmpty()) {
                continue;
            }
            byte[] skin = Composite.of(stack.project(), (category, index) -> {
                List<PackedSkin> atlas = atlases.get(category);
                return atlas == null || index < 0 || index >= atlas.size() ? null : atlas.get(index).unpack();
            });
            entries.add(new Entry(stack.name(), stack.project().isSlim(), stack.style(), PackedSkin.of(skin),
                    entries.size()));
            buffers.add(skin);
        }
        return new Composed(List.copyOf(entries), CategorySprites.prepare(buffers), missing);
    }

    @Override
    public void close() {
        this.closed = true;
        for (Stock stock : this.stocks.values()) {
            if (stock.pictures() != null) {
                stock.pictures().close();
            }
        }
        this.stocks.clear();
    }
}
