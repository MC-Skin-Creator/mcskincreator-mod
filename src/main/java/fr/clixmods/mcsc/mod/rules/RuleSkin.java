/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.rules;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.project.ElementLayer;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.remote.McscApi;
import fr.clixmods.mcsc.mod.server.SkinImage;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.ProjectJson;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/**
 * The sheet of a saved skin, composed ahead of time and away from the client thread.
 *
 * <p>The editor composes out of its own textures, which are gone once it closes. The pixels
 * come from the cache on disk here, and from the site only when that has none.
 */
record RuleSkin(byte[] sheet, SkinModel model, SkinImage image) {
    private RuleSkin(byte[] sheet, SkinModel model) {
        this(sheet, model, SkinImage.of(sheet));
    }

    /**
     * Composes {@code skin}. Not to be called on the client thread: it reads files.
     *
     * <p>A layer the catalogue no longer carries is left out, as when the editor opens that
     * skin. Pixels that could not be read are a failure: they may be there next time.
     */
    static CompletableFuture<RuleSkin> compose(SavedSkin skin, Supplier<CompletableFuture<Catalog>> catalog,
                                               McscApi api) {
        // Drawings carry their own pixels: a skin made of nothing else needs no catalogue.
        CompletableFuture<Catalog> needed = ProjectJson.categories(skin.data()).isEmpty()
                ? CompletableFuture.completedFuture(Catalog.EMPTY) : catalog.get();
        return needed.thenComposeAsync(known -> {
            SkinProject stack = new SkinProject();
            ProjectJson.read(skin.data(), stack, known, "");
            if (stack.isEmpty()) {
                return CompletableFuture.failedFuture(new IllegalStateException("no layer left in " + skin.id()));
            }
            Map<String, CompletableFuture<List<byte[]>>> atlases = new HashMap<>();
            for (Layer layer : stack.layers()) {
                if (layer.visible() && layer instanceof ElementLayer element) {
                    atlases.computeIfAbsent(element.categoryId(),
                            id -> api.atlas(known.category(id).orElseThrow()));
                }
            }
            return CompletableFuture.allOf(atlases.values().toArray(CompletableFuture[]::new))
                    .thenApply(here -> new RuleSkin(Composite.of(stack, (category, index) -> {
                        CompletableFuture<List<byte[]>> atlas = atlases.get(category);
                        List<byte[]> buffers = atlas == null ? List.of() : atlas.join();
                        return index >= 0 && index < buffers.size() ? buffers.get(index) : null;
                    }), stack.model()));
        });
    }
}
