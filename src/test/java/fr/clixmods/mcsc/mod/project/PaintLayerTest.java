/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.project;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.Fixtures;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.ThumbCrop;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/** A layer that carries its own pixels, in the stack and through its history. */
class PaintLayerTest {
    private final SkinProject project = new SkinProject();
    private final History history = new History(this.project);

    private static PaintLayer layer() {
        return PaintLayer.imported(new byte[PaintLayer.BYTES]);
    }

    @Test
    void itGoesOnTopAndIsSelected() {
        PaintLayer first = layer();
        PaintLayer second = layer();

        assertTrue(this.project.addOnTop(first));
        assertTrue(this.project.addOnTop(second));

        assertEquals(List.of(first, second), this.project.layers());
        assertSame(second, this.project.selected());
    }

    @Test
    void aPlayersSkinCarriesTheirName() {
        assertEquals("Notch", PaintLayer.ofPlayer("Notch", new byte[PaintLayer.BYTES]).name().getString());
    }

    @Test
    void aFullStackTakesNoMore() {
        for (int count = 0; count < SkinProject.MAX_LAYERS; count++) {
            assertTrue(this.project.addOnTop(layer()));
        }

        assertTrue(this.project.isFull());
        assertFalse(this.project.addOnTop(layer()));
        assertEquals(SkinProject.MAX_LAYERS, this.project.layers().size());
    }

    @Test
    void choosingAnotherSkinLeavesTheDrawingAlone() {
        CatalogCategory skins = Fixtures.single("skin", "base", "light", "dark");
        this.project.add(skins, skins.items().get(0), "en_us");
        PaintLayer drawing = layer();
        this.project.addOnTop(drawing);

        this.project.add(skins, skins.items().get(1), "en_us");

        assertEquals(2, this.project.layers().size());
        assertSame(drawing, this.project.layers().get(1));
    }

    @Test
    void undoingAChangeOfPixelsBringsTheOldOnesBack() {
        PaintLayer drawing = layer();
        byte[] before = drawing.pixels();
        byte[] after = new byte[PaintLayer.BYTES];
        this.project.addOnTop(drawing);

        this.history.record();
        drawing.setPixels(after);
        this.history.undo();
        assertSame(before, ((PaintLayer) this.project.layers().get(0)).pixels());

        this.history.redo();
        assertSame(after, ((PaintLayer) this.project.layers().get(0)).pixels());
    }

    @Test
    void aDuplicateIsNamedAsOneAndGoesItsOwnWay() {
        PaintLayer drawing = layer();
        drawing.setOpacity(40);
        drawing.setHue(20);
        this.project.addOnTop(drawing);

        PaintLayer copy = (PaintLayer) this.project.duplicate(drawing);
        copy.setPixels(new byte[PaintLayer.BYTES]);
        copy.setOpacity(80);

        assertEquals(1, copy.label().copies());
        assertEquals(0, drawing.label().copies());
        assertEquals(20, copy.hue());
        assertEquals(40, drawing.opacity());
        assertFalse(copy.pixels() == drawing.pixels());
    }

    @Test
    void itsPictureIsCroppedToTheRegionItIsFiledUnder() {
        LayerLabel label = new LayerLabel("Mine", "", 0, 0);

        assertEquals(ThumbCrop.ALL, layer().thumbCrop());
        assertEquals(ThumbCrop.LEGS, new PaintLayer(label, "legs", new byte[PaintLayer.BYTES]).thumbCrop());
        assertEquals("Mine", new PaintLayer(label, "legs", new byte[PaintLayer.BYTES]).name().getString());
    }

    @Test
    void aBufferOfAnotherSizeIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> PaintLayer.imported(new byte[64 * 32 * 4]));
        assertThrows(IllegalArgumentException.class, () -> layer().setPixels(new byte[0]));
    }

    @Test
    void startingFromAnImportedSkinReplacesTheStackAndItsModel() {
        this.project.addOnTop(layer());
        PaintLayer imported = layer();

        this.project.startFrom(imported, SkinModel.SLIM);

        assertEquals(List.of(imported), this.project.layers());
        assertTrue(this.project.isSlim());
    }
}
