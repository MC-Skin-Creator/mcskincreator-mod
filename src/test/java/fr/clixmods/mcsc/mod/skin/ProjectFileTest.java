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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import fr.clixmods.mcsc.mod.Fixtures;
import fr.clixmods.mcsc.mod.catalog.Catalog;
import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogItem;
import fr.clixmods.mcsc.mod.catalog.CatalogParser;
import fr.clixmods.mcsc.mod.catalog.CatalogText;
import fr.clixmods.mcsc.mod.catalog.ThumbCrop;
import fr.clixmods.mcsc.mod.project.ElementLayer;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SkinProject;

/**
 * A project file, out and back in, and everything a file can get wrong.
 *
 * <p>{@code project/site.json} was written by the site's own {@code serialize()}, the way
 * its "Save as .json" writes it: a slim model with an element recoloured, one shifted and
 * faded, one duplicated, one hidden, and two drawings, the second under a typed name.
 */
class ProjectFileTest {
    private static final String CAP = "{\"kind\": \"preset\", \"cat\": \"hats\", \"preset\": \"cap\"}";
    private final Catalog hats = Fixtures.catalog(Fixtures.category("hats", "head", "cap"));

    private static byte[] site() throws IOException {
        try (InputStream stream = ProjectFileTest.class.getResourceAsStream("/project/site.json")) {
            return stream.readAllBytes();
        }
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] project(String layers) {
        return bytes("{\"v\": 1, \"slim\": false, \"layers\": [" + layers + "]}");
    }

    private static ProjectFileException refused(byte[] file) {
        return assertThrows(ProjectFileException.class, () -> ProjectFile.read(file));
    }

    /** A catalogue that carries every element {@code document} names, in the colours given there. */
    private static Catalog catalogOf(JsonObject document) {
        Map<String, List<CatalogItem>> items = new LinkedHashMap<>();
        Map<String, String> regions = new LinkedHashMap<>();
        for (JsonElement element : document.getAsJsonArray("layers")) {
            JsonObject layer = element.getAsJsonObject();
            if (!layer.get("kind").getAsString().equals("preset")) {
                continue;
            }
            String category = layer.get("cat").getAsString();
            String id = layer.get("preset").getAsString();
            Map<String, Integer> colors = CatalogParser.colors(layer.get("colors"));
            // The one key the file moved: the catalogue has it in another colour.
            colors.computeIfPresent("lips", (key, rgb) -> 0xA05040);
            regions.put(category, layer.get("region").getAsString());
            List<CatalogItem> list = items.computeIfAbsent(category, key -> new ArrayList<>());
            if (list.stream().noneMatch(item -> item.id().equals(id))) {
                String name = layer.get("name").getAsString();
                list.add(new CatalogItem(id, new CatalogText(name, name, name), 0, CatalogItem.NONE, null, "",
                        colors));
            }
        }
        List<CatalogCategory> categories = new ArrayList<>();
        items.forEach((id, list) -> categories.add(new CatalogCategory(id, regions.get(id),
                new CatalogText(id, id, id), false, ThumbCrop.ALL, "", list)));
        return Fixtures.catalog(categories.toArray(CatalogCategory[]::new));
    }

    /** A document without the handles of a session, and without the fields that say nothing. */
    private static JsonObject essence(JsonObject document) {
        JsonObject essence = document.deepCopy();
        essence.remove("sel");
        essence.remove("seq");
        for (JsonElement element : essence.getAsJsonArray("layers")) {
            JsonObject layer = element.getAsJsonObject();
            layer.remove("id");
            for (String field : List.of("cat", "preset", "nameKey")) {
                if (layer.has(field) && layer.get(field).isJsonNull()) {
                    layer.remove(field);
                }
            }
            for (String field : List.of("nameNum", "dup")) {
                if (layer.has(field) && layer.get(field).getAsInt() == 0) {
                    layer.remove(field);
                }
            }
            if (layer.has("colors") && layer.getAsJsonObject("colors").entrySet().isEmpty()) {
                layer.remove("colors");
            }
            if (!layer.has("visible")) {
                layer.addProperty("visible", true);
            }
            layer.addProperty("opacity", layer.has("opacity") ? layer.get("opacity").getAsDouble() : 1.0);
            JsonObject adj = layer.getAsJsonObject("adj");
            JsonObject whole = new JsonObject();
            whole.addProperty("hue", adj == null ? 0.0 : adj.get("hue").getAsDouble());
            whole.addProperty("sat", adj == null ? 1.0 : adj.get("sat").getAsDouble());
            whole.addProperty("lum", adj == null ? 0.0 : adj.get("lum").getAsDouble());
            layer.add("adj", whole);
        }
        return essence;
    }

    // ------------------------------------------------------------------ both ways

    @Test
    void aFileOfTheSiteIsOpenedWhole() throws IOException, ProjectFileException {
        JsonObject document = ProjectFile.read(site());
        SkinProject project = new SkinProject();

        assertEquals(0, ProjectJson.read(document, project, catalogOf(document), "fr_fr"));

        List<Layer> layers = project.layers();
        assertTrue(project.isSlim());
        assertEquals(17, layers.size());
        assertFalse(layers.get(0).visible());
        assertEquals(0x1F7AD1, ((ElementLayer) layers.get(2)).color("lips"));
        assertEquals("\u00c9cailles \u00ab \u00e0 moi \u00bb", layers.get(5).name().getString());
        assertEquals(50, ((PaintLayer) layers.get(4)).opacity());
        assertEquals(65, layers.get(6).opacity());
        assertEquals(-35, layers.get(6).hue());
        assertEquals(140, layers.get(6).saturation());
        assertEquals(12, layers.get(6).brightness());
    }

    /** Edited, so written from the stack and not handed back as it came. */
    @Test
    void aFileOfTheSiteLosesNothingOnItsWayThrough() throws IOException, ProjectFileException {
        JsonObject document = ProjectFile.read(site());
        Catalog catalog = catalogOf(document);
        SkinProject project = new SkinProject();
        ProjectJson.read(document, project, catalog, "fr_fr");

        JsonObject stored = JsonParser.parseString(ProjectJson.project(project)).getAsJsonObject();
        JsonObject written = ProjectFile.read(bytes(ProjectJson.file(stored, catalog)));

        assertEquals(essence(document), essence(written));
    }

    @Test
    void whatTheModDoesNotKnowGoesBackOut() throws ProjectFileException {
        String layer = """
                {"kind": "preset", "cat": "hats", "preset": "cap", "region": "head", "name": "cap", "dup": 2,
                 "blend": {"mode": "multiply"}, "note": null, "colors": {"feather": "#ff0000"},
                 "adj": {"hue": 0, "sat": 1, "lum": 0, "contrast": 0.5}}""";
        JsonObject document = ProjectFile.read(bytes(
                "{\"v\": 1, \"slim\": false, \"author\": \"someone\", \"layers\": [" + layer + "]}"));
        SkinProject project = new SkinProject();
        ProjectJson.read(document, project, this.hats, "en_us");
        // Through a history snapshot and a copy, as an edited skin goes.
        project.duplicate(project.layers().get(0));
        project.restore(project.snapshot());

        JsonObject written = JsonParser.parseString(ProjectJson.project(project)).getAsJsonObject();

        assertEquals("someone", written.get("author").getAsString());
        for (JsonElement entry : written.getAsJsonArray("layers")) {
            JsonObject expected = document.getAsJsonArray("layers").get(0).getAsJsonObject();
            assertEquals(expected.keySet(), entry.getAsJsonObject().keySet());
            for (String field : List.of("dup", "blend", "note", "colors")) {
                assertEquals(expected.get(field), entry.getAsJsonObject().get(field), field);
            }
            assertEquals(0.5, entry.getAsJsonObject().getAsJsonObject("adj").get("contrast").getAsDouble());
        }

        project.startFresh(this.hats, "en_us");
        assertFalse(ProjectJson.project(project).contains("someone"), "a new project starts from nothing");
    }

    @Test
    void aFileListsEveryColourOfItsElementsAndKeepsTheMissingOnes() throws IOException, ProjectFileException {
        JsonObject document = ProjectFile.read(site());
        Catalog catalog = catalogOf(document);
        JsonObject stored = JsonParser.parseString("""
                {"v": 1, "slim": true, "layers": [
                  {"kind": "preset", "cat": "mouth", "preset": "mouth-brune", "colors": {"lips": "#112233"}},
                  {"kind": "preset", "cat": "mouth", "preset": "gone", "colors": {"lips": "#445566"}}]}""")
                .getAsJsonObject();

        JsonArray layers = ProjectFile.read(bytes(ProjectJson.file(stored, catalog))).getAsJsonArray("layers");

        assertEquals(JsonParser.parseString("{\"lips\": \"#112233\", \"lips2\": \"#da9773\"}"),
                layers.get(0).getAsJsonObject().get("colors"));
        assertEquals(stored.getAsJsonArray("layers").get(1), layers.get(1));
    }

    @Test
    void theOtherWaysToWriteAColourAreRead() throws ProjectFileException {
        CatalogItem cap = new CatalogItem("cap", new CatalogText("Cap", "Cap", "Cap"), 0, CatalogItem.NONE,
                null, "", Map.of("a", 0, "b", 0));
        Catalog catalog = Fixtures.catalog(new CatalogCategory("hats", "head", new CatalogText("H", "H", "H"),
                false, ThumbCrop.ALL, "", List.of(cap)));
        SkinProject project = new SkinProject();

        ProjectJson.read(ProjectFile.read(project("""
                {"kind": "preset", "cat": "hats", "preset": "cap",
                 "colors": {"a": "#1aF", "b": "#11223380"}}""")), project, catalog, "en_us");

        ElementLayer layer = (ElementLayer) project.layers().get(0);
        assertEquals(0x11AAFF, layer.color("a"));
        assertEquals(0x112233, layer.color("b"));
    }

    @Test
    void theWholeRangeOfTheSiteIsKept() throws ProjectFileException {
        SkinProject project = new SkinProject();
        ProjectJson.read(ProjectFile.read(project(CAP.replace("}",
                ", \"adj\": {\"hue\": -180, \"sat\": 2, \"lum\": -0.8}}"))), project, this.hats, "en_us");

        assertEquals(-80, project.layers().get(0).brightness());
    }

    @Test
    void anElementTheCatalogueLostIsNoFaultOfTheFile() throws ProjectFileException {
        JsonObject document = ProjectFile.read(project(CAP + "," + CAP.replace("cap", "gone")));

        assertTrue(ProjectFile.needsCatalog(document));
        assertEquals(1, ProjectJson.read(document, new SkinProject(), this.hats, "en_us"));
        assertEquals(2, ProjectJson.layerCount(document));
    }

    // ------------------------------------------------------------------ refusals

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "{", "{\"layers\": [", "not json", "{'layers': []}", "{\"layers\": []} x",
            "\u0000\u0001", "{\"layers\": [NaN]}"})
    void whatIsNotJsonIsRefused(String text) {
        assertEquals(ProjectFileException.Reason.UNREADABLE, refused(bytes(text)).reason());
    }

    @Test
    void aFileCutShortIsRefused() throws IOException {
        byte[] whole = site();

        assertEquals(ProjectFileException.Reason.UNREADABLE,
                refused(java.util.Arrays.copyOf(whole, whole.length / 2)).reason());
    }

    @Test
    void aFileNestedTooDeepIsRefusedRatherThanCrashing() {
        String arrays = "[".repeat(2_000_000) + "]".repeat(2_000_000);
        String objects = "{\"a\":".repeat(500_000) + "1" + "}".repeat(500_000);

        assertEquals(ProjectFileException.Reason.UNREADABLE, refused(bytes(arrays)).reason());
        assertEquals(ProjectFileException.Reason.UNREADABLE, refused(bytes(objects)).reason());
        assertEquals(ProjectFileException.Reason.UNREADABLE,
                refused(bytes("{\"layers\": [], \"x\": " + "[".repeat(40) + "]".repeat(40) + "}")).reason());
    }

    @Test
    void aFileTooHeavyIsRefused(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("heavy.json");
        Files.write(file, new byte[ProjectFile.MAX_BYTES + 1]);

        assertEquals(ProjectFileException.Reason.TOO_HEAVY,
                assertThrows(ProjectFileException.class, () -> ProjectFile.read(file)).reason());
    }

    @Test
    void aFolderOrAMissingFileIsRefused(@TempDir Path folder) {
        for (Path path : List.of(folder, folder.resolve("missing.json"))) {
            assertEquals(ProjectFileException.Reason.UNREADABLE,
                    assertThrows(ProjectFileException.class, () -> ProjectFile.read(path)).reason());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"[]", "12", "null", "{}", "{\"layers\": {}}", "{\"slim\": 1, \"layers\": [{}]}"})
    void anotherJsonIsRefused(String text) {
        assertEquals(ProjectFileException.Reason.NOT_A_PROJECT, refused(bytes(text)).reason());
    }

    @ParameterizedTest
    @ValueSource(strings = {"2", "\"1\"", "null", "1e999999999"})
    void anotherVersionIsRefused(String version) {
        assertEquals(ProjectFileException.Reason.VERSION,
                refused(bytes("{\"v\": " + version + ", \"layers\": [" + CAP + "]}")).reason());
    }

    @Test
    void aProjectWithNoLayerIsRefused() {
        assertEquals(ProjectFileException.Reason.EMPTY, refused(project("")).reason());
    }

    @Test
    void theLayersAreCounted() throws ProjectFileException {
        String full = String.join(",", java.util.Collections.nCopies(SkinProject.MAX_LAYERS, CAP));

        assertEquals(300, ProjectJson.layerCount(ProjectFile.read(project(full))));
        ProjectFileException refused = refused(project(full + "," + CAP));
        assertEquals(ProjectFileException.Reason.TOO_MANY_LAYERS, refused.reason());
        assertEquals(301, refused.number());
    }

    /** The heaviest project there can be, as this mod writes it, still opens. */
    @Test
    void aFullStackOfDrawingsFits() throws ProjectFileException {
        SkinProject project = new SkinProject();
        for (int index = 0; index < SkinProject.MAX_LAYERS; index++) {
            project.addOnTop(PaintLayer.imported(new byte[PaintLayer.BYTES]));
        }
        String file = ProjectJson.file(JsonParser.parseString(ProjectJson.project(project)).getAsJsonObject(),
                Catalog.EMPTY);

        assertEquals(300, ProjectJson.layerCount(ProjectFile.read(bytes(file))));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "kind    | 'kind': 'outfit'",
        "kind    | 'kind': 3",
        "id      | 'id': 12",
        "name    | 'name': 12",
        "nameKey | 'nameKey': {}",
        "nameNum | 'nameNum': 'three'",
        "dup     | 'dup': -1",
        "region  | 'region': 'tail'",
        "visible | 'visible': 'yes'",
        "opacity | 'opacity': 1.5",
        "opacity | 'opacity': 1e999",
        "opacity | 'opacity': null",
        "adj     | 'adj': []",
        "adj     | 'adj': {'hue': 181}",
        "adj     | 'adj': {'sat': -0.1}",
        "adj     | 'adj': {'lum': 1.1}",
        "colors  | 'colors': {'main': 'red'}",
        "colors  | 'colors': {'a b': '#ffffff'}",
        "colors  | 'colors': {'main': 7}",
        "cat     | 'cat': '../hats'",
        "preset  | 'preset': null"}, quoteCharacter = '~')
    void aLayerOutOfBoundsIsNamed(String field, String broken) {
        JsonObject layer = JsonParser.parseString(CAP).getAsJsonObject();
        JsonParser.parseString("{" + broken.replace('\'', '"') + "}").getAsJsonObject().entrySet()
                .forEach(entry -> layer.add(entry.getKey(), entry.getValue()));

        ProjectFileException refused = refused(project(CAP + "," + layer));

        assertEquals(ProjectFileException.Reason.LAYER, refused.reason());
        assertEquals(field, refused.field());
        assertEquals(2, refused.number());
    }

    @Test
    void aDrawingOfAnotherSizeIsRefused() {
        for (String pixels : List.of("", "AAAA", "not base64!",
                Base64.getEncoder().encodeToString(new byte[128 * 128 * 4]))) {
            ProjectFileException refused = refused(project("{\"kind\": \"paint\", \"paint\": \"" + pixels + "\"}"));
            assertEquals(ProjectFileException.Reason.LAYER, refused.reason());
            assertEquals("paint", refused.field());
        }
        assertEquals("paint", refused(project("{\"kind\": \"paint\"}")).field());
        assertEquals("kind", refused(project("7")).field());
    }

    // ------------------------------------------------------------------ the file itself

    @Test
    void aFileAlreadyThereIsNotReplaced(@TempDir Path folder) throws IOException {
        Path target = folder.resolve("made on demand");

        Path first = ProjectFile.write(target, "Mon Chevalier", "one");
        Path second = ProjectFile.write(target, "Mon Chevalier", "two");

        assertEquals("Mon Chevalier.json", first.getFileName().toString());
        assertEquals("Mon Chevalier (2).json", second.getFileName().toString());
        assertArrayEquals(bytes("one"), Files.readAllBytes(first));
        assertArrayEquals(bytes("two"), Files.readAllBytes(second));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "Chevalier (2) | Chevalier (2)",
        "../../evil    | ..-..-evil",
        "a/b\\c:d*?   | a-b-c-d-",
        "...           | skin",
        "Hiver.        | Hiver",
        "NUL           | _NUL",
        "com1.old      | _com1.old",
        "Console       | Console"})
    void aNameIsMadeFitForAnyFileSystem(String name, String expected) {
        assertEquals(expected, ProjectFile.fileName(name));
    }

    /** Accents are kept where the system can write them, and there is a file either way. */
    @Test
    void aNameTheSystemCannotSpellIsStillWritten(@TempDir Path folder) throws IOException {
        assertEquals("Bucheron -", ProjectFile.plain("B\u00fbcheron \u9f8d"));
        assertEquals("B\u00fbcheron", ProjectFile.fileName("B\u00fbcheron"));
        assertTrue(Files.isRegularFile(ProjectFile.write(folder, "B\u00fbcheron \u9f8d", "one")));
    }
}
