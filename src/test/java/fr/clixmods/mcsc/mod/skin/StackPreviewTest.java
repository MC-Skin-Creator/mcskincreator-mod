/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.Fixtures;
import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogModel;
import fr.clixmods.mcsc.mod.project.History;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SkinProject;
import net.minecraft.network.chat.Component;

/** A skin shown because it is pointed at, and the project that must not notice. */
class StackPreviewTest {
    private final Catalog catalog = Fixtures.catalog(
            Fixtures.single("skin", "base", "pale", "dark"),
            Fixtures.category("hat", "head", "crown"));
    private final CatalogModel king = Fixtures.readyMade("king", CatalogModel.Kind.MODEL, true,
            "skin/dark", "hat/crown");
    private final CatalogModel plain = Fixtures.readyMade("plain", CatalogModel.Kind.MODEL, false, "skin/pale");

    private final Set<String> here = new HashSet<>(Set.of("skin", "hat"));
    private int read;
    private final StackPreview preview = new StackPreview((category, index) -> {
        this.read++;
        return flat("skin".equals(category) ? 40 : 200);
    }, this.here::contains);

    private static byte[] flat(int grey) {
        byte[] buffer = new byte[Composite.BYTES];
        Arrays.fill(buffer, (byte) grey);
        for (int alpha = 3; alpha < buffer.length; alpha += 4) {
            buffer[alpha] = (byte) 255;
        }
        return buffer;
    }

    private void point(CatalogModel model) {
        this.preview.point(model, Component.literal(model.id()), stack -> stack.apply(model, this.catalog, "en"));
    }

    @Test
    void aModelPointedAtIsShownWithItsArmsAndItsStack() {
        point(this.king);

        assertTrue(this.preview.update(false));
        assertTrue(this.preview.showing());
        assertEquals("king", this.preview.title().getString());
        assertEquals(SkinModel.SLIM, this.preview.stack().model());
        assertEquals(2, this.preview.stack().layers().size());
        assertNull(this.preview.stack().selected());
        assertArrayEquals(flat(200), this.preview.sheet());
    }

    @Test
    void nothingOfTheProjectMoves() {
        SkinProject project = new SkinProject();
        History history = new History(project);
        project.startFresh(this.catalog, "en");
        Layer worn = project.layers().get(0);
        project.select(worn);
        String before = ProjectJson.project(project);
        int revision = project.revision();
        JsonObject saved = JsonParser.parseString(before).getAsJsonObject();

        point(this.king);
        this.preview.update(false);
        this.preview.point("saved", Component.literal("saved"),
                stack -> ProjectJson.read(saved, stack, this.catalog, "en"));
        this.preview.update(false);
        this.preview.stack().layers().get(0).setHue(90);
        this.preview.leave();
        this.preview.update(false);

        assertEquals(before, ProjectJson.project(project));
        assertEquals(revision, project.revision(), "a moved revision is what writes the project down");
        assertEquals(worn, project.selected());
        assertFalse(history.canUndo());
        assertEquals(before, saved.toString(), "nor is the saved skin written to");
    }

    @Test
    void leavingGivesTheProjectBackOnce() {
        point(this.king);
        this.preview.update(false);

        this.preview.leave();
        assertTrue(this.preview.update(false));
        assertFalse(this.preview.showing());
        assertNull(this.preview.sheet());
        assertNull(this.preview.title());
        assertFalse(this.preview.update(false));
    }

    /** The pointer rests on a tile for seconds, and crosses several between two ticks. */
    @Test
    void aSkinIsComposedOnceHoweverLongItIsPointedAt() {
        point(this.plain);
        point(this.king);
        this.preview.update(false);
        int once = this.read;
        assertEquals(2, once, "the skin crossed on the way was composed too");

        for (int tick = 0; tick < 100; tick++) {
            assertFalse(this.preview.update(false));
        }
        this.preview.leave();
        point(this.king);
        assertFalse(this.preview.update(false), "the gap between two ticks is not a change");
        assertEquals(once, this.read);
    }

    @Test
    void aSkinWaitsForAllItsPixels() {
        this.here.remove("hat");
        point(this.king);
        assertFalse(this.preview.update(false));
        assertFalse(this.preview.showing());

        this.here.add("hat");
        assertTrue(this.preview.update(true));
        assertTrue(this.preview.showing());
    }

    /** An imported skin is a drawing: no category has to arrive for it. */
    @Test
    void anImportedSkinIsShownAtOnce() {
        this.preview.point("imported", Component.literal("imported"),
                stack -> stack.startFrom(PaintLayer.imported(flat(120)), SkinModel.SLIM));

        assertTrue(this.preview.update(false));
        assertTrue(this.preview.showing());
        assertArrayEquals(flat(120), this.preview.sheet());
    }

    /** Moving from a skin that is here to one that is not puts the project back meanwhile. */
    @Test
    void waitingForAnotherSkinDoesNotLeaveTheLastOne() {
        point(this.plain);
        this.preview.update(false);
        this.here.remove("hat");
        point(this.king);

        assertTrue(this.preview.update(false));
        assertFalse(this.preview.showing());
    }

    /** The project is composed again when pixels land, over whatever was on the figure. */
    @Test
    void aSkinDrawnOverIsAskedForAgain() {
        point(this.king);
        this.preview.update(false);
        assertTrue(this.preview.update(true));
    }

    @Test
    void aModelTheCatalogueHasLostEveryPieceOfShowsNothing() {
        point(Fixtures.readyMade("gone", CatalogModel.Kind.MODEL, false, "skin/lost"));
        assertFalse(this.preview.update(false));
        assertFalse(this.preview.showing());
    }

    @Test
    void theCategoriesOfAStoredProjectAreReadWithoutOpeningIt() {
        SkinProject project = new SkinProject();
        project.apply(this.king, this.catalog, "en");
        JsonObject stored = JsonParser.parseString(ProjectJson.project(project)).getAsJsonObject();

        assertEquals(Set.of("skin", "hat"), ProjectJson.categories(stored));
        assertEquals(Set.of(), ProjectJson.categories(new JsonObject()));
    }
}
