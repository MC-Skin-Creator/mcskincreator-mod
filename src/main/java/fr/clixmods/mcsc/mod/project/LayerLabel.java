/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.project;

import net.minecraft.network.chat.Component;

/**
 * What a drawing layer is called, in the four fields the site keeps it in.
 *
 * <p>A layer the application named follows the player's language: it carries the site's
 * translation key ({@code layer.imported}, or {@code layer.paint} and its number), and
 * the text is only what it read when it was made. A layer somebody named carries the
 * text alone. Kept whole rather than flattened to a string, so a project of the site
 * goes through the mod and comes back with its names still following the language.
 *
 * @param text   the label as written: the name itself, when there is no key
 * @param key    the site's translation key, or empty for a name somebody typed
 * @param number the number a numbered key is shown with, 0 for none
 * @param copies how many duplications it is from the original, 0 for the original
 */
public record LayerLabel(String text, String key, int number, int copies) {
    public LayerLabel {
        number = Math.max(0, number);
        copies = Math.max(0, copies);
    }

    /** The site's key for a layer an image was read into. */
    public static final String IMPORTED = "layer.imported";
    /** The site's key for a layer started empty, "Drawing 3". */
    public static final String DRAWING = "layer.paint";

    /** A label that follows the player's language. {@code key} is one of the two above. */
    public static LayerLabel translated(String key, int number) {
        return new LayerLabel(translation(key, number).getString(), key, number, 0);
    }

    /** The label of a copy: "Imported skin (copy)", then "Imported skin (copy 2)". */
    public LayerLabel copied() {
        return new LayerLabel(this.text, this.key, this.number, this.copies + 1);
    }

    /** The name to show. A key the mod does not know shows the text it came with. */
    public Component component() {
        Component translated = translation(this.key, this.number);
        Component base = translated == null ? Component.literal(this.text) : translated;
        return switch (this.copies) {
            case 0 -> base;
            case 1 -> Component.translatable("layer.mcskincreator.copy", base);
            default -> Component.translatable("layer.mcskincreator.copy_number", base, this.copies);
        };
    }

    private static Component translation(String key, int number) {
        return switch (key) {
            case IMPORTED -> Component.translatable("layer.mcskincreator.imported");
            case DRAWING -> Component.translatable("layer.mcskincreator.drawing", number);
            default -> null;
        };
    }
}
