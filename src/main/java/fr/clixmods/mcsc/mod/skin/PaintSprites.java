/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The pictures of whole 64x64 buffers that come from no atlas: drawing layers, and a
 * file about to be imported.
 *
 * <p>One small sheet per buffer, found again by the buffer itself: a drawing's pixels are
 * replaced and never written into, so the same array is the same picture — through an undo
 * and across a duplicate too.
 *
 * <p>Owned by whoever shows them: {@link #retain} lets go of the ones no longer shown and
 * {@link #close()} of all of them. Everything here must run on the client thread.
 */
public final class PaintSprites implements AutoCloseable {
    private final Map<byte[], CategorySprites> sheets = new IdentityHashMap<>();
    private boolean slim;

    /** The picture of {@code pixels}, drawn the first time it is asked for. */
    public LayerPicture of(byte[] pixels, boolean slim) {
        if (this.slim != slim) {
            // The arms are read from other columns, so every picture is another one.
            close();
            this.slim = slim;
        }
        return new LayerPicture(this.sheets.computeIfAbsent(pixels,
                drawn -> CategorySprites.prepare(List.of(drawn), slim).upload("paint")), 0);
    }

    /** Releases every picture but those of {@code shown}, compared by identity. */
    public void retain(List<byte[]> shown) {
        Set<byte[]> kept = Collections.newSetFromMap(new IdentityHashMap<>());
        kept.addAll(shown);
        Iterator<Map.Entry<byte[], CategorySprites>> entries = this.sheets.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<byte[], CategorySprites> entry = entries.next();
            if (!kept.contains(entry.getKey())) {
                entry.getValue().close();
                entries.remove();
            }
        }
    }

    @Override
    public void close() {
        this.sheets.values().forEach(CategorySprites::close);
        this.sheets.clear();
    }
}
