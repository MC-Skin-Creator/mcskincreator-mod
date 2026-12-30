/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.joining;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.concurrent.CompletionException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;

import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.remote.McscApi;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/** A saved skin put together with the editor closed: whole, or not at all. */
class ComposedSkinTest {
    private static final String CATALOG = "{\"categories\":[{\"id\":\"skin\",\"region\":\"body\",\"label\":\"Skin\","
            + "\"atlas\":{\"url\":\"/api/v1/atlas/skin/h1\"},\"items\":[{\"id\":\"a\",\"name\":\"A\"}]}]}";

    @TempDir
    Path folder;

    private HttpServer server;
    private McscApi api;
    private int requests;

    @BeforeEach
    void start() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        byte[] atlas = new byte[McscApi.ATLAS_BUFFER_BYTES];
        Arrays.fill(atlas, (byte) 255);
        answer("/api/v1/catalog", CATALOG.getBytes(StandardCharsets.UTF_8));
        answer("/api/v1/atlas/skin/h1", atlas);
        this.server.start();
        this.api = new McscApi("http://127.0.0.1:" + this.server.getAddress().getPort() + "/api/v1", this.folder);
    }

    private void answer(String path, byte[] body) {
        this.server.createContext(path, exchange -> {
            this.requests++;
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }

    @AfterEach
    void stop() {
        this.api.close();
        this.server.stop(0);
    }

    @Test
    void anElementIsReadFromTheCatalogueAndThenFromDiskAlone() {
        SavedSkin skin = saved("{\"kind\":\"preset\",\"cat\":\"skin\",\"preset\":\"a\"}");

        assertEquals((byte) 255, ComposedSkin.of(skin, this.api).join().sheet()[0]);
        int asked = this.requests;
        this.server.stop(0);
        assertEquals((byte) 255, ComposedSkin.of(skin, this.api).join().sheet()[0]);
        assertEquals(asked, this.requests);
    }

    @Test
    void aDrawingNeedsNoCatalogue() {
        this.server.stop(0);

        ComposedSkin composed = ComposedSkin.of(saved(drawing(PaintLayer.BYTES)), this.api).join();

        assertEquals(SkinModel.SLIM, composed.model());
        assertEquals((byte) 7, composed.sheet()[0]);
    }

    @Test
    void aSkinShortOfALayerIsNotComposed() {
        assertInstanceOf(ComposedSkin.IncompleteException.class, failure(saved(drawing(PaintLayer.BYTES)
                + ",{\"kind\":\"preset\",\"cat\":\"skin\",\"preset\":\"gone\"}")));
    }

    @Test
    void theSiteOutOfReachIsNotTakenForMojang() {
        this.server.stop(0);

        assertInstanceOf(ComposedSkin.IncompleteException.class,
                failure(saved("{\"kind\":\"preset\",\"cat\":\"skin\",\"preset\":\"a\"}")));
    }

    @Test
    void whatIsNotASkinIsSaidToBeUnreadable() {
        for (String layers : new String[] {"", drawing(12), "{\"kind\":\"other\"}"}) {
            assertInstanceOf(ComposedSkin.UnreadableException.class, failure(saved(layers)), layers);
        }
    }

    private Throwable failure(SavedSkin skin) {
        Throwable thrown = assertThrows(CompletionException.class, () -> ComposedSkin.of(skin, this.api).join());
        return thrown.getCause();
    }

    private static String drawing(int bytes) {
        byte[] pixels = new byte[bytes];
        Arrays.fill(pixels, (byte) 7);
        for (int alpha = 3; alpha < bytes; alpha += 4) {
            pixels[alpha] = (byte) 255;
        }
        return "{\"kind\":\"paint\",\"name\":\"x\",\"paint\":\"" + Base64.getEncoder().encodeToString(pixels) + "\"}";
    }

    private static SavedSkin saved(String layers) {
        return new SavedSkin("id", "name", 1, JsonParser.parseString(
                "{\"v\":1,\"slim\":true,\"layers\":[" + layers + "]}").getAsJsonObject());
    }
}
