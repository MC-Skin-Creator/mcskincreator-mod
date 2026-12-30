/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.util.Optional;

/** What a player is to be drawn with: an image, by its name, and the arms it was made for. */
public record WornLook(String image, boolean slim) {
    /** As it is written in a message: one word. */
    public String word() {
        return (this.slim ? "s" : "c") + this.image;
    }

    public static Optional<WornLook> parse(String word) {
        if (word.isEmpty() || word.charAt(0) != 's' && word.charAt(0) != 'c' || !SkinImage.isName(word.substring(1))) {
            return Optional.empty();
        }
        return Optional.of(new WornLook(word.substring(1), word.charAt(0) == 's'));
    }
}
