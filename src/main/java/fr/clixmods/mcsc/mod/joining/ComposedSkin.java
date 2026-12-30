/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.joining;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.project.ElementLayer;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.remote.McscApi;
import fr.clixmods.mcsc.mod.skin.Composite;
import fr.clixmods.mcsc.mod.skin.ProjectJson;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/**
 * The sheet of a saved skin, composed away from the editor and from the render thread.
 *
 * <p>The editor keeps the pixels a skin is made of in its own textures, and it is closed
 * when a server is joined. They are read here from what the mod keeps on disk, and
 * downloaded when it has none: a skin that was looked at in the editor takes no network at
 * all.
 *
 * @param sheet 64x64 RGBA, as the composer answers
 */
record ComposedSkin(byte[] sheet, SkinModel model) {
    /** The entry is not a skin at all: it holds no layer that can be read. */
    static final class UnreadableException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    /** Part of the skin is missing, from the catalogue or for want of a network. */
    static final class IncompleteException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        IncompleteException(String what) {
            super(what);
        }

        IncompleteException(Throwable cause) {
            super(cause);
        }
    }

    /**
     * Composes {@code skin}. Not to be called on the render thread: it reads files.
     *
     * <p>Fails rather than answer a skin short of a layer. In the editor a missing layer is
     * said and seen; here nobody is looking, and the account would wear the hole.
     */
    static CompletableFuture<ComposedSkin> of(SavedSkin skin, McscApi api) {
        if (ProjectJson.categories(skin.data()).isEmpty()) {
            // Drawings only: they carry their own pixels and need no catalogue.
            return with(skin, Catalog.EMPTY, api);
        }
        // The catalogue on disk goes with the pixels on disk. Only when the two are not
        // enough is the server asked, which is the slow way.
        return api.keptCatalog()
                .thenCompose(kept -> with(skin, kept, api))
                .exceptionallyCompose(failure -> unreadable(failure)
                        ? CompletableFuture.failedFuture(new UnreadableException())
                        : api.catalog().thenCompose(fresh -> with(skin, fresh, api))
                                // The site not answering is a skin short of its pixels, and
                                // is not to be taken for Mojang not answering.
                                .exceptionallyCompose(again -> CompletableFuture.failedFuture(
                                        unreadable(again) ? new UnreadableException()
                                                : new IncompleteException(again))));
    }

    private static boolean unreadable(Throwable failure) {
        return failure instanceof UnreadableException || failure.getCause() instanceof UnreadableException;
    }

    private static CompletableFuture<ComposedSkin> with(SavedSkin skin, Catalog catalog, McscApi api) {
        SkinProject stack = new SkinProject();
        int dropped;
        try {
            dropped = ProjectJson.read(skin.data(), stack, catalog, "");
        } catch (RuntimeException malformed) {
            return CompletableFuture.failedFuture(new UnreadableException());
        }
        if (dropped > 0 && catalog.isEmpty()) {
            // A drawing whose pixels are damaged: nothing that arrives later mends it.
            return CompletableFuture.failedFuture(new UnreadableException());
        }
        if (dropped > 0) {
            return CompletableFuture.failedFuture(new IncompleteException(dropped + " layers are not in the catalogue"));
        }
        if (stack.isEmpty()) {
            return CompletableFuture.failedFuture(new UnreadableException());
        }

        Map<String, CompletableFuture<List<byte[]>>> atlases = new LinkedHashMap<>();
        for (Layer layer : stack.layers()) {
            if (layer.visible() && layer instanceof ElementLayer element) {
                atlases.computeIfAbsent(element.categoryId(),
                        id -> api.atlas(catalog.category(id).orElseThrow()));
            }
        }
        return CompletableFuture.allOf(atlases.values().toArray(CompletableFuture[]::new))
                .thenApply(here -> compose(stack, (categoryId, index) -> {
                    CompletableFuture<List<byte[]>> atlas = atlases.get(categoryId);
                    List<byte[]> buffers = atlas == null ? List.of() : atlas.join();
                    return index >= 0 && index < buffers.size() ? buffers.get(index) : null;
                }));
    }

    private static ComposedSkin compose(SkinProject stack, Composite.Pixels pixels) {
        for (Layer layer : stack.layers()) {
            if (layer.visible() && Composite.buffer(layer, stack.isSlim(), pixels) == null) {
                throw new CompletionException(new IncompleteException("no pixels for a layer"));
            }
        }
        return new ComposedSkin(Composite.of(stack, pixels), stack.model());
    }
}
