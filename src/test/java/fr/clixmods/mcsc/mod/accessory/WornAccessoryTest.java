/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.SkinProject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WornAccessoryTest {
    private static JsonObject document(String accessories) {
        return JsonParser.parseString("{\"accessories\": " + accessories + "}").getAsJsonObject();
    }

    @Test
    @DisplayName("reads what the site writes")
    void reads() {
        List<WornAccessory> worn = WornAccessory.read(document(
                "[{\"id\": \"santa-hat\", \"visible\": true, \"colors\": {\"main\": \"#123456\"}}]"));
        assertEquals(1, worn.size());
        assertEquals(0x123456, worn.get(0).colors().get("main"));
        assertEquals(0xf2f2ee, worn.get(0).colors().get("fur"), "a key left out keeps its own colour");
    }

    @Test
    @DisplayName("passes over what it does not know, and a second one in the same slot")
    void passesOver() {
        assertEquals(List.of("elf-hat"), WornAccessory.read(document("[3, null, {}, {\"id\": \"crown\"},"
                        + "{\"id\": \"elf-hat\", \"colors\": {\"main\": \"red\", \"bell\": 3}}, {\"id\": \"santa-hat\"}]"))
                .stream().map(WornAccessory::id).toList());
        assertTrue(WornAccessory.read(document("\"santa-hat\"")).isEmpty());
        assertTrue(WornAccessory.read(new JsonObject()).isEmpty());
    }

    @Test
    @DisplayName("a hidden one stays in the project and is not worn")
    void hidden() {
        SkinProject project = new SkinProject();
        project.setExtras(document("[{\"id\": \"santa-hat\", \"visible\": false}]"));
        assertEquals(1, project.accessories().size());
        assertNull(project.hat());
        assertTrue(WornAccessory.visible(project.accessories()).isEmpty());
    }

    @Test
    @DisplayName("changing the hat keeps every other field, and an accessory of a later version")
    void keepsTheRest() {
        SkinProject project = new SkinProject();
        JsonObject extras = document("[{\"id\": \"wings-of-2030\", \"glow\": 2}, {\"id\": \"santa-hat\"}]");
        extras.addProperty("later", 1);
        project.setExtras(extras);

        project.setHat(WornAccessory.of(Accessories.byId("elf-hat")));
        assertEquals("elf-hat", project.hat().id());
        assertEquals(2, project.extras().getAsJsonArray("accessories").size());
        assertTrue(project.extras().has("later"));
        assertTrue(extras.toString().contains("santa-hat"), "the extras handed over are never written into");

        project.setHat(null);
        assertNull(project.hat());
        assertEquals(1, project.extras().getAsJsonArray("accessories").size());
    }

    @Test
    @DisplayName("the field goes with the last accessory")
    void leavesNothingBehind() {
        SkinProject project = new SkinProject();
        project.setHat(WornAccessory.of(Accessories.byId("santa-hat")));
        project.setHat(null);
        assertFalse(project.extras().has("accessories"));
    }

    @Test
    @DisplayName("an undo gives the hat back")
    void undo() {
        SkinProject project = new SkinProject();
        History history = new History(project);
        project.setHat(WornAccessory.of(Accessories.byId("santa-hat")));
        history.record();
        project.setHat(project.hat().withColor("main", 0x00ff00));
        history.undo();
        assertEquals(0xc4282c, project.hat().colors().get("main"));
    }
}
