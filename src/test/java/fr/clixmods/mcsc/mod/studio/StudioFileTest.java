/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.clixmods.mcsc.mod.scene.ScenePose;
import fr.clixmods.mcsc.mod.skin.SkinPixels;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A scene written down and read back, and what becomes of a file somebody damaged. */
class StudioFileTest {
    @TempDir
    Path folder;

    private static byte[] skin(int shade) {
        byte[] pixels = new byte[64 * 64 * 4];
        for (int offset = 0; offset < pixels.length; offset += 4) {
            pixels[offset] = (byte) shade;
            pixels[offset + 1] = (byte) (offset / 64);
            pixels[offset + 3] = (byte) 255;
        }
        return pixels;
    }

    private static StudioActor posed(String skin) {
        JsonObject held = new JsonObject();
        held.add("mainhand", JsonParser.parseString("{\"id\":\"minecraft:diamond_sword\",\"count\":1}"));
        return new StudioActor("one", "Knight", new StudioActor.Spot("minecraft:overworld", 10.25, 70.5, -8, -45),
                new StudioActor.Stance(ScenePose.T_POSE, true, 1.2F, 20, -15, 0.5F),
                new StudioActor.Look(skin, true, held));
    }

    @Test
    void aSceneComesBackAsItWas() throws IOException {
        StudioFile file = new StudioFile(this.folder);
        byte[] pixels = skin(40);
        String fingerprint = SkinPixels.fingerprint(pixels);
        List<StudioActor> actors = List.of(posed(fingerprint), StudioSceneTest.actor("two", "minecraft:the_end"));
        file.write("world-test", actors, Map.of(fingerprint, pixels));

        StudioFile.Kept kept = file.read("world-test");
        assertEquals(actors, kept.actors());
        assertArrayEquals(pixels, kept.skins().get(fingerprint));
        // The second one's skin was never here: they come back all the same.
        assertEquals(1, kept.skins().size());
        assertTrue(file.read("world-other").actors().isEmpty());
    }

    @Test
    void anEmptiedSceneLeavesNoFile() throws IOException {
        StudioFile file = new StudioFile(this.folder);
        file.write("world-test", List.of(posed("b".repeat(64))), Map.of());
        assertTrue(Files.exists(this.folder.resolve("world-test.json")));
        file.write("world-test", List.of(), Map.of());
        assertFalse(Files.exists(this.folder.resolve("world-test.json")));
    }

    @Test
    void aCharacterThatMakesNoSenseIsLeftOut() throws IOException {
        JsonObject document = StudioFile.document(List.of(posed("c".repeat(64)), posed("../../escape"),
                posed("d".repeat(64)), posed("e".repeat(64))));
        document.getAsJsonArray("actors").get(2).getAsJsonObject().addProperty("pose", "flying");
        document.getAsJsonArray("actors").get(3).getAsJsonObject().remove("x");
        Files.writeString(this.folder.resolve("world-test.json"), document.toString());
        assertEquals(List.of(posed("c".repeat(64))), new StudioFile(this.folder).read("world-test").actors());
    }

    @Test
    void aFileThatIsNoSceneIsAnEmptyOne() throws IOException {
        for (String content : List.of("", "[]", "{\"actors\":{}}", "{not json", "{\"actors\":[1,null,{}]}")) {
            Files.writeString(this.folder.resolve("world-test.json"), content);
            assertTrue(new StudioFile(this.folder).read("world-test").actors().isEmpty(), content);
        }
    }

    @Test
    void twoPlacesNeverShareAFile() {
        assertNotEquals(StudioPlace.name("server", "play.example.net"), StudioPlace.name("server", "play-example.net"));
        assertTrue(StudioPlace.name("server", "[::1]:25565/../../x").matches("server-[a-z0-9-]+"));
        assertTrue(StudioPlace.name("world", "世界").matches("world-[a-z0-9-]*"));
        assertTrue(StudioPlace.name("world", "a".repeat(300)).length() < 64);
    }
}
