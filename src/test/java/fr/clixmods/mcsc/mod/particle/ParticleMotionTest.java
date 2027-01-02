/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.particle;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** The particles against the site's own, and what a project says of them. */
class ParticleMotionTest {
    private static JsonObject site() throws IOException {
        try (InputStreamReader reader = new InputStreamReader(
                ParticleMotionTest.class.getResourceAsStream("/site-particles.json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    void theEffectsAreTheSites() throws IOException {
        JsonArray effects = site().getAsJsonArray("effects");
        assertEquals(effects.size(), ParticleEffects.ALL.size());
        Map<String, String> languages = Map.of("name", "fr_fr", "en", "en_us", "es", "es_es");
        for (int index = 0; index < effects.size(); index++) {
            JsonObject expected = effects.get(index).getAsJsonObject();
            ParticleEffects.Effect effect = ParticleEffects.ALL.get(index);
            assertEquals(expected.get("id").getAsString(), effect.id());
            assertEquals(expected.get("color").getAsString(), String.format("#%06x", effect.color()));
            assertEquals(expected.get("shape").getAsString(), effect.shape().id());
            assertArrayEquals(HexFormat.of().parseHex(expected.get("texture").getAsString()),
                    ParticleEffects.rgba(effect, 0x3C78B4), effect.id());
            for (Map.Entry<String, String> language : languages.entrySet()) {
                assertEquals(expected.get(language.getKey()).getAsString(),
                        name(language.getValue(), "particles.mcskincreator." + effect.id()));
            }
        }
    }

    private static String name(String language, String key) throws IOException {
        try (InputStreamReader reader = new InputStreamReader(ParticleMotionTest.class.getResourceAsStream(
                "/assets/mcskincreator/lang/" + language + ".json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject().get(key).getAsString();
        }
    }

    @Test
    void theyMoveAsOnTheSite() throws IOException {
        for (JsonElement element : site().getAsJsonArray("moments")) {
            JsonObject moment = element.getAsJsonObject();
            Particles particles = Particles.read(moment).get(0);
            String what = moment.get("particles") + " at " + moment.get("time");
            List<ParticleMotion.Point> points = ParticleMotion.at(particles, moment.get("time").getAsDouble(),
                    moment.get("speed").getAsDouble(), ParticleMotion.count(particles));
            JsonArray expected = moment.getAsJsonArray("points");
            for (int index = 0; index < expected.size(); index++) {
                JsonArray point = expected.get(index).getAsJsonArray();
                ParticleMotion.Point actual = points.get(index);
                double[] values = {actual.x(), actual.y(), actual.z(), actual.size(), actual.angle(), actual.art()};
                for (int axis = 0; axis < values.length; axis++) {
                    assertEquals(point.get(axis).getAsDouble(), values[axis], 0.001, what);
                }
            }
        }
    }

    @Test
    void nothingIsLeftBehindSomebodyWhoStands() {
        for (ParticleEffects.Effect effect : ParticleEffects.ALL) {
            Particles trail = Particles.of(effect, List.of()).withShape(ParticleEffects.Shape.TRAIL);
            assertTrue(ParticleMotion.at(trail, 3, 0, 14).isEmpty());
            assertTrue(!ParticleMotion.at(trail, 3, 1, 14).isEmpty());
        }
    }

    @Test
    void thereAreFewerWithTheSettingAndWithTheDistance() {
        assertEquals(18, ParticleMotion.inWorld(18, 0, 5));
        assertEquals(9, ParticleMotion.inWorld(18, 1, 5));
        assertEquals(0, ParticleMotion.inWorld(18, 2, 5));
        assertEquals(9, ParticleMotion.inWorld(18, 0, 20));
        assertEquals(0, ParticleMotion.inWorld(18, 0, 40));
    }

    @Test
    void severalEffectsShareACeilingAndCopiesDoNotCoverEachOther() {
        Particles snow = Particles.of(ParticleEffects.byId("snow"), List.of());
        Particles copy = Particles.of(ParticleEffects.byId("snow"), List.of(snow));
        assertEquals("particles-2", copy.key());
        assertArrayEquals(new int[] {18, 18}, ParticleMotion.shares(List.of(snow, copy)));
        int[] shares = ParticleMotion.shares(java.util.Collections.nCopies(Particles.MAX, snow.withDensity(3)));
        assertArrayEquals(new int[] {6, 6, 6, 6, 6, 6, 6, 6}, shares);
        assertTrue(ParticleMotion.at(snow, 5, 0, 18).stream().noneMatch(ParticleMotion.at(copy, 5, 0, 18)::contains));
    }

    @Test
    void aProjectKeepsWhatTheModDoesNotKnow() {
        JsonObject known = JsonParser.parseString("""
                {"other": 1, "particles": [
                  {"key": "particles-2", "id": "snow", "visible": false, "color": "#112233", "density": 3,
                   "shape": "feet", "wind": 4},
                  {"key": "particles", "id": "bubbles", "color": "#ffffff"}]}""").getAsJsonObject();
        List<Particles> read = Particles.read(known);
        assertEquals(List.of(new Particles("particles-2", "snow", false, 0x112233, 3, ParticleEffects.Shape.FEET)), read);
        assertEquals(known, Particles.put(known, read));
        JsonArray left = Particles.put(known, List.of()).getAsJsonArray(Particles.FIELD);
        assertEquals(1, left.size());
        assertEquals("bubbles", left.get(0).getAsJsonObject().get("id").getAsString());
        assertEquals(new JsonObject(), Particles.put(new JsonObject(), List.of()));

        JsonObject odd = JsonParser.parseString("""
                {"particles": [3, {"id": "snow", "key": "cape", "color": 7, "density": 40, "shape": []},
                  {"id": "snow"}]}""").getAsJsonObject();
        Particles first = Particles.of(ParticleEffects.byId("snow"), List.of());
        assertEquals(List.of(first, Particles.of(ParticleEffects.byId("snow"), List.of(first))), Particles.read(odd));
        assertTrue(Particles.read(JsonParser.parseString("{\"particles\": {\"id\": \"snow\"}}").getAsJsonObject()).isEmpty());
    }

    @Test
    void anotherEffectKeepsThePlaceThePlayerChose() {
        Particles snow = Particles.of(ParticleEffects.byId("snow"), List.of()).withDensity(3);
        ParticleEffects.Effect embers = ParticleEffects.byId("embers");
        assertEquals(ParticleEffects.Shape.FEET, snow.with(embers).shape());
        assertEquals(3, snow.with(embers).density());
        assertEquals(ParticleEffects.Shape.TRAIL,
                snow.withShape(ParticleEffects.Shape.TRAIL).with(embers).shape());
    }
}
