/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import fr.clixmods.mcsc.mod.skin.LandscapePixels;

/** Every backdrop on offer has what it needs to be shown and named. */
class SceneBackdropTest {
    private static final String ASSETS = "/assets/mcskincreator/";
    /** What the nine pictures may weigh together: every jar of a release carries them. */
    private static final int MAX_WEIGHT = 1_000_000;

    private static List<SceneBackdrop> landscapes() {
        return Stream.of(SceneBackdrop.values()).filter(SceneBackdrop::isLandscape).toList();
    }

    @Test
    void theNineLandscapesOfTheSiteAreThere() {
        assertEquals(9, landscapes().size());
        assertFalse(SceneBackdrop.PANEL.isLandscape());
        assertFalse(SceneBackdrop.WORLD.isLandscape());
        assertTrue(landscapes().stream().noneMatch(SceneBackdrop::needsWorld));
    }

    @Test
    void everyLandscapeHasAPictureOfItsOwnThatJavaReads() throws IOException {
        Set<Integer> seen = new HashSet<>();
        int weight = 0;
        for (SceneBackdrop landscape : landscapes()) {
            try (InputStream stream = SceneBackdropTest.class.getResourceAsStream(
                    ASSETS + landscape.picturePath())) {
                assertNotNull(stream, landscape.picturePath());
                byte[] file = stream.readAllBytes();
                weight += file.length;
                LandscapePixels pixels = LandscapePixels.read(
                        new java.io.ByteArrayInputStream(file), 64, 36);
                assertTrue(seen.add(java.util.Arrays.hashCode(pixels.argb())),
                        landscape + " shows another one's picture");
            }
        }
        assertTrue(weight < MAX_WEIGHT, "the landscapes weigh " + weight + " bytes");
    }

    /** Else the scene would flash one landscape before showing another. */
    @Test
    void everySketchIsClosestToThePictureItStandsFor() throws IOException {
        Map<SceneBackdrop, int[]> pictures = new EnumMap<>(SceneBackdrop.class);
        for (SceneBackdrop landscape : landscapes()) {
            pictures.put(landscape, pixels(landscape.picturePath()));
        }
        for (SceneBackdrop landscape : landscapes()) {
            int[] sketch = pixels(landscape.sketchPath());
            assertSame(landscape, landscapes().stream()
                    .min(Comparator.comparingLong(other -> apart(sketch, pictures.get(other)))).orElseThrow());
        }
    }

    private static long apart(int[] one, int[] other) {
        long apart = 0;
        for (int pixel = 0; pixel < one.length; pixel++) {
            for (int shift = 0; shift < 24; shift += 8) {
                apart += Math.abs((one[pixel] >> shift & 0xFF) - (other[pixel] >> shift & 0xFF));
            }
        }
        return apart;
    }

    private static int[] pixels(String path) throws IOException {
        try (InputStream stream = SceneBackdropTest.class.getResourceAsStream(ASSETS + path)) {
            assertNotNull(stream, path);
            return LandscapePixels.read(stream, 32, 18).argb();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"en_us", "fr_fr", "es_es"})
    void everyBackdropIsNamedInEveryLanguage(String language) throws IOException {
        JsonObject lang;
        try (InputStream stream = SceneBackdropTest.class.getResourceAsStream(
                ASSETS + "lang/" + language + ".json")) {
            lang = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
        Set<String> names = new HashSet<>();
        for (SceneBackdrop backdrop : SceneBackdrop.values()) {
            assertTrue(lang.has(backdrop.labelKey()), language + " " + backdrop.labelKey());
            assertTrue(names.add(lang.get(backdrop.labelKey()).getAsString()), backdrop.labelKey());
        }
        assertTrue(lang.has("window.mcskincreator.backdrop_color"));
        assertTrue(lang.has("gui.mcskincreator.backdrop_color_default"));
    }

    @Test
    void anIdFindsItsBackdropAndAnUnknownOneNone() {
        for (SceneBackdrop backdrop : SceneBackdrop.values()) {
            assertSame(backdrop, SceneBackdrop.byId(backdrop.id()));
        }
        assertNull(SceneBackdrop.byId("moon"));
    }
}
