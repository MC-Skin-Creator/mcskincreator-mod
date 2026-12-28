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
import static org.junit.jupiter.api.Assertions.assertNull;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.Fixtures;
import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.project.SkinProject;

/**
 * Drawing layers composed here and by the site, compared pixel by pixel.
 *
 * <p>{@code paint/project.json} is a project as the site writes one: four drawing layers,
 * see-through in places, one hidden, two shifted and faded. Beside it is what
 * {@code POST https://mcskincreator.app/api/v1/textures} answered for that very document,
 * and {@code POST /api/v1/thumbnails?x=2}. Kept rather than asked for, so the test needs no
 * network; to renew them, post the document again.
 */
class SiteParityTest {
    private static byte[] resource(String name) throws IOException {
        try (InputStream stream = SiteParityTest.class.getResourceAsStream("/paint/" + name)) {
            return stream.readAllBytes();
        }
    }

    private static SkinProject project() throws IOException {
        SkinProject project = new SkinProject();
        int dropped = ProjectJson.read(JsonParser.parseString(
                new String(resource("project.json"), StandardCharsets.UTF_8)).getAsJsonObject(),
                project, Catalog.EMPTY, "en_us");
        assertEquals(0, dropped);
        return project;
    }

    private static int[] argb(byte[] png) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    @Test
    void theSheetIsTheOneTheSiteComposes() throws IOException, SkinImportException {
        assertArrayEquals(SkinImport.read(resource("texture.png")).pixels(),
                Composite.of(project(), (categoryId, atlasIndex) -> null));
    }

    @Test
    void theFrontViewIsTheOneTheSiteDraws() throws IOException {
        assertArrayEquals(argb(resource("front-x2.png")),
                argb(FrontView.png(project(), (categoryId, atlasIndex) -> null, 2)));
    }

    @Test
    void aFrontViewMissingAnElementIsNotDrawnHere() throws IOException {
        SkinProject project = project();
        CatalogCategory hats = Fixtures.category("hats", "head", "cap");
        project.add(hats, hats.items().get(0), "en_us");

        assertNull(FrontView.png(project, (categoryId, atlasIndex) -> null, 2));
    }
}
