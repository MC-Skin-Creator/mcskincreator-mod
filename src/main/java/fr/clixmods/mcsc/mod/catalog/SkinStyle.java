/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.catalog;

import java.util.Locale;

/**
 * How an element, a starter model or an outfit is drawn: the original, or its twin in
 * one of the styles the site derives from it.
 *
 * <p>The catalogue carries every style side by side, under different ids, and marks an
 * entry with {@code style} only when it is not the classic one. A style decides what is
 * <em>shown</em> and nothing else: a skin can hold elements of several, so everything
 * that opens or composes one reads the whole catalogue.
 */
public enum SkinStyle {
    CLASSIC("classic"),
    /** One flat colour per material. */
    BARE_BONES("bare-bones"),
    /** Each material fading from light to dark. */
    GRADIENT("gradient"),
    /** The gradient, with the folds and trims of the original. */
    GRADIENT_DETAILED("gradient-detailed"),
    /**
     * A style this version of the mod has never heard of. It gets no tab, and is not
     * mixed into another one's either: its entries are only there for the skins that
     * already name them.
     */
    UNKNOWN("");

    private final String id;

    SkinStyle(String id) {
        this.id = id;
    }

    /** The name the catalogue and the search give it. */
    public String id() {
        return this.id;
    }

    /** Reads the catalogue's {@code style}, which is absent on a classic entry. */
    static SkinStyle of(String value) {
        if (value.isBlank()) {
            return CLASSIC;
        }
        String wanted = value.toLowerCase(Locale.ROOT);
        for (SkinStyle style : values()) {
            if (style.id.equals(wanted)) {
                return style;
            }
        }
        return UNKNOWN;
    }
}
