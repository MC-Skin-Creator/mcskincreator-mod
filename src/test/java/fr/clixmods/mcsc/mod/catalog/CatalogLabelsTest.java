/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The labels of what the catalogue names by key: a missing one shows the key itself in
 * the game, so the three languages have to carry the same ones.
 */
class CatalogLabelsTest {
    @ParameterizedTest
    @ValueSource(strings = {"color.mcskincreator.", "licence.mcskincreator."})
    void theThreeLanguagesLabelTheSameKeys(String prefix) throws IOException {
        Set<String> english = keys("en_us", prefix);

        assertFalse(english.isEmpty());
        assertEquals(english, keys("fr_fr", prefix));
        assertEquals(english, keys("es_es", prefix));
    }

    private static Set<String> keys(String language, String prefix) throws IOException {
        String path = "/assets/mcskincreator/lang/" + language + ".json";
        try (InputStream stream = CatalogLabelsTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            JsonObject labels = JsonParser.parseReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            Set<String> keys = new TreeSet<>(labels.keySet());
            keys.removeIf(key -> !key.startsWith(prefix));
            return keys;
        }
    }
}
