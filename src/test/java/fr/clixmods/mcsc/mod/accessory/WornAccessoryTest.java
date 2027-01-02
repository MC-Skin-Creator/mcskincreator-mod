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

    private static WornAccessory one(String id) {
        return WornAccessory.of(Accessories.byId(id));
    }

    private static List<String> keys(SkinProject project) {
        return project.accessories().stream().map(WornAccessory::key).toList();
    }

    @Test
    @DisplayName("passes over what it does not know")
    void passesOver() {
        assertEquals(List.of("elf-hat", "santa-hat"), WornAccessory.read(document("[3, null, {}, {\"id\": \"crown\"},"
                        + "{\"id\": \"elf-hat\", \"colors\": {\"main\": \"red\", \"bell\": 3}},"
                        + "{\"id\": \"santa-hat\"}]"))
                .stream().map(WornAccessory::id).toList());
        assertTrue(WornAccessory.read(document("\"santa-hat\"")).isEmpty());
        assertTrue(WornAccessory.read(new JsonObject()).isEmpty());
    }

    @Test
    @DisplayName("tells the copies of an accessory apart, whatever the document says")
    void copies() {
        assertEquals(List.of("cape", "cape-2", "blue"), WornAccessory.read(document(
                "[{\"id\": \"cape\"}, {\"id\": \"cape\", \"key\": \"cape\"}, {\"id\": \"cape\", \"key\": \"blue\"}]"))
                .stream().map(WornAccessory::key).toList());
        assertEquals("cape-2", one("cape").among(List.of(one("cape"))).key());
    }

    @Test
    @DisplayName("one is seen in each place: the topmost that is not hidden")
    void shown() {
        List<WornAccessory> worn = List.of(one("santa-hat").withVisible(false), one("elf-hat"),
                one("bat-wings"), one("cape"));
        assertEquals(List.of("elf-hat", "bat-wings"), WornAccessory.shown(worn).stream().map(WornAccessory::id).toList());
    }

    @Test
    @DisplayName("a hidden one stays in the project and is not worn")
    void hidden() {
        SkinProject project = new SkinProject();
        project.setExtras(document("[{\"id\": \"santa-hat\", \"visible\": false}]"));
        assertFalse(project.accessory("santa-hat").visible());
        assertTrue(WornAccessory.shown(project.accessories()).isEmpty());
    }

    @Test
    @DisplayName("a change keeps every other field, and an accessory of a later version")
    void keepsTheRest() {
        SkinProject project = new SkinProject();
        JsonObject extras = document("[{\"id\": \"wings-of-2030\", \"glow\": 2}, {\"id\": \"santa-hat\"}]");
        extras.addProperty("later", 1);
        project.setExtras(extras);

        project.putAccessory(one("santa-hat").withColor("main", 0x0000ff), null);
        project.putAccessory(one("elf-hat"), "santa-hat");
        assertEquals(List.of("elf-hat", "santa-hat"), keys(project));
        assertEquals(0x0000ff, project.accessory("santa-hat").colors().get("main"));
        assertEquals(3, project.extras().getAsJsonArray("accessories").size());
        assertTrue(project.extras().toString().contains("\"glow\":2"));
        assertTrue(project.extras().has("later"));
        assertFalse(extras.toString().contains("elf-hat"), "the extras handed over are never written into");

        project.removeAccessory("santa-hat");
        project.removeAccessory("elf-hat");
        assertNull(project.accessory("santa-hat"));
        assertEquals(1, project.extras().getAsJsonArray("accessories").size());
    }

    @Test
    @DisplayName("the field goes with the last accessory, and a key is written only when it says something")
    void leavesNothingBehind() {
        SkinProject project = new SkinProject();
        project.putAccessory(one("cape"), null);
        assertFalse(project.extras().toString().contains("key"));
        project.putAccessory(one("cape").among(project.accessories()), "cape");
        assertEquals(List.of("cape-2", "cape"), keys(project));
        assertTrue(project.extras().toString().contains("\"key\":\"cape-2\""));
        project.removeAccessory("cape");
        project.removeAccessory("cape-2");
        assertFalse(project.extras().has("accessories"));
    }

    @Test
    @DisplayName("an undo gives the hat back")
    void undo() {
        SkinProject project = new SkinProject();
        History history = new History(project);
        project.putAccessory(one("santa-hat"), null);
        history.record();
        project.putAccessory(project.accessory("santa-hat").withColor("main", 0x00ff00), null);
        history.undo();
        assertEquals(0xc4282c, project.accessory("santa-hat").colors().get("main"));
    }

    @Test
    @DisplayName("the chosen order is followed, kept in the document, and undone")
    void order() {
        SkinProject project = new SkinProject();
        History history = new History(project);
        project.putAccessory(one("cape"), null);
        project.putAccessory(one("santa-hat"), null);
        assertTrue(project.wornOrder().isEmpty());
        history.record();
        project.sortAccessories(List.of("companion", "cape", "santa-hat"));
        assertEquals(List.of("cape", "santa-hat"), keys(project));
        project.setWornOrder(List.of("santa-hat", "companion", "cape"));
        assertEquals(List.of("santa-hat", "cape"), keys(project), "an order written by hand wins");
        history.undo();
        assertEquals(List.of("santa-hat", "cape"), keys(project));
        assertFalse(project.extras().has("accessoryOrder"));
    }

    @Test
    @DisplayName("one selection for the layers and for what is worn")
    void selection() {
        SkinProject project = new SkinProject();
        project.putAccessory(one("fox-tail"), null);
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
