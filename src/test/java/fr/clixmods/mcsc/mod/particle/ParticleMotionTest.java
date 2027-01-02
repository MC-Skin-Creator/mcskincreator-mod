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
import static org.junit.jupiter.api.Assertions.assertNull;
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
            Particles particles = Particles.read(moment);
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
            Particles trail = Particles.of(effect).withShape(ParticleEffects.Shape.TRAIL);
            assertTrue(ParticleMotion.at(trail, 3, 0, 14).isEmpty());
            assertTrue(!ParticleMotion.at(trail, 3, 1, 14).isEmpty());
        }
    }

    @Test
    void thereAreFewerWithTheSettingAndWithTheDistance() {
        Particles snow = Particles.of(ParticleEffects.byId("snow"));
        assertEquals(18, ParticleMotion.count(snow, 0, 5));
        assertEquals(9, ParticleMotion.count(snow, 1, 5));
        assertEquals(0, ParticleMotion.count(snow, 2, 5));
        assertEquals(9, ParticleMotion.count(snow, 0, 20));
        assertEquals(0, ParticleMotion.count(snow, 0, 40));
    }

    @Test
    void aProjectKeepsWhatTheModDoesNotKnow() {
        JsonObject unknown = JsonParser.parseString(
                "{\"other\":1,\"particles\":{\"id\":\"bubbles\",\"color\":\"#ffffff\"}}").getAsJsonObject();
        assertNull(Particles.read(unknown));
        assertNull(Particles.read(new JsonObject()));

        JsonObject known = JsonParser.parseString(
                "{\"particles\":{\"id\":\"snow\",\"visible\":false,\"color\":\"#112233\",\"density\":3,"
                        + "\"shape\":\"feet\",\"wind\":4}}").getAsJsonObject();
        Particles read = Particles.read(known);
        assertEquals(new Particles("snow", false, 0x112233, 3, ParticleEffects.Shape.FEET), read);
        assertEquals(known, Particles.put(known, read));
        assertEquals(new JsonObject(), Particles.put(known, null));

        JsonObject odd = JsonParser.parseString(
                "{\"particles\":{\"id\":\"snow\",\"color\":7,\"density\":40,\"shape\":[]}}").getAsJsonObject();
        assertEquals(Particles.of(ParticleEffects.byId("snow")), Particles.read(odd));
    }

    @Test
    void anotherEffectKeepsThePlaceThePlayerChose() {
        Particles snow = Particles.of(ParticleEffects.byId("snow")).withDensity(3);
        ParticleEffects.Effect embers = ParticleEffects.byId("embers");
        assertEquals(ParticleEffects.Shape.FEET, snow.with(embers).shape());
        assertEquals(3, snow.with(embers).density());
        assertEquals(ParticleEffects.Shape.TRAIL,
                snow.withShape(ParticleEffects.Shape.TRAIL).with(embers).shape());
    }
}
