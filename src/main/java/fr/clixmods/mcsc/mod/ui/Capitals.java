/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.util.Locale;

import net.minecraft.network.chat.Component;

/**
 * A heading in capitals, by the rules of the language it is written in.
 *
 * <p>Turkish has two letters i, with a dot and without, and each keeps its own in
 * capitals: "Görünümlerim" is "GÖRÜNÜMLERİM", and the capital I the other languages give
 * it is another letter. Every other language the mod speaks is happy with the neutral rules.
 */
public final class Capitals {
    /** What the game's own language files call themselves: "tur_TR", "fra_FR". */
    private static final String LANGUAGE = "language.code";

    private Capitals() {
    }

    public static String of(Component text) {
        return of(text.getString(), Component.translatable(LANGUAGE).getString());
    }

    static String of(String text, String languageCode) {
        return text.toUpperCase(languageCode.startsWith("tr") || languageCode.startsWith("tur")
                ? Locale.forLanguageTag("tr") : Locale.ROOT);
    }
}
