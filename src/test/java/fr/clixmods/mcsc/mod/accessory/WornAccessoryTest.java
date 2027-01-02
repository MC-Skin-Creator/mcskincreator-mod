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
        assertFalse(project.accessory("hat").visible());
        assertTrue(WornAccessory.visible(project.accessories()).isEmpty());
    }

    @Test
    @DisplayName("changing the hat keeps every other field, and an accessory of a later version")
    void keepsTheRest() {
        SkinProject project = new SkinProject();
        JsonObject extras = document("[{\"id\": \"wings-of-2030\", \"glow\": 2}, {\"id\": \"santa-hat\"}]");
        extras.addProperty("later", 1);
        project.setExtras(extras);

        project.setAccessory("hat", WornAccessory.of(Accessories.byId("elf-hat")));
        assertEquals("elf-hat", project.accessory("hat").id());
        assertEquals(2, project.extras().getAsJsonArray("accessories").size());
        assertTrue(project.extras().has("later"));
        assertTrue(extras.toString().contains("santa-hat"), "the extras handed over are never written into");

        project.setAccessory("hat", null);
        assertNull(project.accessory("hat"));
        assertEquals(1, project.extras().getAsJsonArray("accessories").size());
    }

    @Test
    @DisplayName("the field goes with the last accessory")
    void leavesNothingBehind() {
        SkinProject project = new SkinProject();
        project.setAccessory("hat", WornAccessory.of(Accessories.byId("santa-hat")));
        project.setAccessory("hat", null);
        assertFalse(project.extras().has("accessories"));
    }

    @Test
    @DisplayName("an undo gives the hat back")
    void undo() {
        SkinProject project = new SkinProject();
        History history = new History(project);
        project.setAccessory("hat", WornAccessory.of(Accessories.byId("santa-hat")));
        history.record();
        project.setAccessory("hat", project.accessory("hat").withColor("main", 0x00ff00));
        history.undo();
        assertEquals(0xc4282c, project.accessory("hat").colors().get("main"));
    }

    @Test
    @DisplayName("one in each place, and changing one leaves the others")
    void places() {
        SkinProject project = new SkinProject();
        for (String id : List.of("santa-hat", "cat-ears", "cape", "fox-tail")) {
            project.setAccessory(Accessories.byId(id).slot(), WornAccessory.of(Accessories.byId(id)));
        }
        project.setAccessory(Accessories.BACK, WornAccessory.of(Accessories.byId("bat-wings")));
        assertEquals(List.of("santa-hat", "cat-ears", "bat-wings", "fox-tail"),
                project.accessories().stream().map(WornAccessory::id).toList());
        assertTrue(WornAccessory.covers(project.accessories(), Accessories.BACK));
        project.setAccessory(Accessories.BACK, null);
        assertFalse(WornAccessory.covers(project.accessories(), Accessories.BACK));
    }

    @Test
    @DisplayName("the chosen order is kept, follows a replacement, and is undone")
    void order() {
        SkinProject project = new SkinProject();
        History history = new History(project);
        project.setAccessory(Accessories.HAT, WornAccessory.of(Accessories.byId("santa-hat")));
        project.setAccessory(Accessories.BACK, WornAccessory.of(Accessories.byId("cape")));
        assertTrue(project.wornOrder().isEmpty());
        history.record();
        project.setWornOrder(List.of("companion", "cape", "santa-hat"));
        project.setAccessory(Accessories.BACK, WornAccessory.of(Accessories.byId("bat-wings")));
        assertEquals(List.of("companion", "bat-wings", "santa-hat"), project.wornOrder());
        history.undo();
        assertFalse(project.extras().has("accessoryOrder"));
        project.setWornOrder(null);
        assertFalse(project.extras().has("accessoryOrder"));
    }

    @Test
    @DisplayName("one selection for the layers and for what is worn")
    void selection() {
        SkinProject project = new SkinProject();
        project.setAccessory(Accessories.TAIL, WornAccessory.of(Accessories.byId("fox-tail")));
        project.selectWorn("fox-tail");
        assertNull(project.selected());
        SkinProject.Snapshot kept = project.snapshot();
        project.select(null);
        assertNull(project.selectedWorn());
        project.restore(kept);
        assertEquals("fox-tail", project.selectedWorn());
    }

    @Test
    @DisplayName("every accessory has a picture of its own, with room around it")
    void pictures() {
        for (Accessories.Accessory accessory : Accessories.ALL) {
            byte[] picture = AccessoryPicture.rgba(accessory, accessory.colors());
            int filled = 0;
            for (int at = 3; at < picture.length; at += 4) {
                filled += picture[at] != 0 ? 1 : 0;
            }
            int whole = AccessoryPicture.SIZE * AccessoryPicture.SIZE;
            assertTrue(filled > whole / 20 && filled < whole * 9 / 10, accessory.id() + " " + filled);
            assertEquals(0, picture[3], accessory.id());
        }
    }
}
