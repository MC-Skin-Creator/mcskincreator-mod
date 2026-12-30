/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.preview;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.catalog.CatalogCategory;
import fr.clixmods.mcsc.mod.catalog.CatalogModel;
import fr.clixmods.mcsc.mod.catalog.CatalogText;
import fr.clixmods.mcsc.mod.catalog.SkinStyle;
import fr.clixmods.mcsc.mod.export.FigurePose;
import fr.clixmods.mcsc.mod.export.SkinSheet;
import fr.clixmods.mcsc.mod.joining.ServerSkins;
import fr.clixmods.mcsc.mod.project.PaintLayer;
import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.SkinImport;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import fr.clixmods.mcsc.mod.skin.SkinThumbnails;
import fr.clixmods.mcsc.mod.ui.EditorScale;
import fr.clixmods.mcsc.mod.ui.window.AboutWindow;
import fr.clixmods.mcsc.mod.ui.window.AvatarWindow;
import fr.clixmods.mcsc.mod.ui.window.CardWindow;
import fr.clixmods.mcsc.mod.ui.window.ConfirmWindow;
import fr.clixmods.mcsc.mod.ui.window.ImportWindow;
import fr.clixmods.mcsc.mod.ui.window.ModalWindow;
import fr.clixmods.mcsc.mod.ui.window.ModelsWindow;
import fr.clixmods.mcsc.mod.ui.window.NameWindow;
import fr.clixmods.mcsc.mod.ui.window.ServerSkinWindow;
import fr.clixmods.mcsc.mod.ui.window.SkinsWindow;
import fr.clixmods.mcsc.mod.ui.window.TextWindow;
import fr.clixmods.mcsc.mod.ui.window.TurntableWindow;
import net.minecraft.network.chat.Component;

/**
 * Renders every window over the editor and writes the pictures out.
 *
 * <p>The same deal as {@link EditorPreviewTest}: nothing is compared, the pictures are
 * there to be looked at. {@code build/ui-preview/windows/} holds one per window, as a
 * 1080p screen shows it.
 *
 * <p>The windows are built here the way the screen builds them. The screen itself needs
 * a running client, so the few lines that assemble each one are repeated rather than
 * reached.
 */
class WindowPreviewTest {
    private static final Path OUTPUT = Paths.get("build", "ui-preview", "windows");

    @Test
    void everyWindowRenders() throws IOException {
        Files.createDirectories(OUTPUT);
        write("export", exportWindow(true), -1, -1);
        write("export-no-session", exportWindow(false), -1, -1);
        write("apply", new ConfirmWindow("window.mcskincreator.apply", List.of(
                TextWindow.Line.of("apply.mcskincreator.what"),
                TextWindow.Line.of("apply.mcskincreator.model"),
                TextWindow.Line.warning("apply.mcskincreator.propagation")),
                () -> Component.translatable("apply.mcskincreator.confirm"), () -> true, () -> { }, null),
                -1, -1);
        write("name", new NameWindow("window.mcskincreator.name", "mon-skin",
                Component.translatable("export.mcskincreator.name_hint"),
                name -> { }, () -> { }, null), -1, -1);
        write("about", new AboutWindow("0.3.0", "clixmods", uri -> { }), -1, -1);
        write("models", modelsWindow(), -1, -1);
        write("skins", skinsWindow(), -1, -1);
        write("server-skin", serverSkinWindow(true, "skin1", null, 0), -1, -1);
        write("server-skin-none", serverSkinWindow(true, null, null, 0), -1, -1);
        write("server-skin-falls-back", serverSkinWindow(true, null, "skin2", 1), -1, -1);
        write("server-skin-elsewhere", serverSkinWindow(true, null, "skin2", 2), -1, -1);
        write("server-skin-no-session", serverSkinWindow(false, "skin1", null, 0), -1, -1);
        write("import", importWindow(new ImportWindow.State(List.of(), false, null, null)), -1, -1);
        write("import-files", importWindow(new ImportWindow.State(
                List.of(Path.of("bucheron.json"), Path.of("chevalier.png"), Path.of("mon-vieux-skin-de-2011.png")), false,
                Component.translatable("import.mcskincreator.refused_size", 100, 100), null)), -1, -1);
        write("import-project-refused", importWindow(new ImportWindow.State(List.of(), false,
                Component.translatable("project.mcskincreator.refused_layer", 12, "opacity"), null)), -1, -1);
        write("save-project", new NameWindow("window.mcskincreator.save_project", "Mon skin du dimanche",
                Component.translatable("skins.mcskincreator.save_file.hint"), name -> { }, () -> { }, null), -1, -1);
        write("import-chosen", importWindow(new ImportWindow.State(List.of(), false, null,
                new ImportWindow.Choice("mon-vieux-skin-de-2011",
                        new SkinImport.Texture(new byte[PaintLayer.BYTES], 128, 64), SkinModel.WIDE, false))), -1, -1);
        write("import-searching", importWindow(new ImportWindow.State(List.of(), true, null, null)), -1, -1);
        write("import-unknown-player", importWindow(new ImportWindow.State(List.of(), false,
                Component.translatable("import.mcskincreator.refused_unknown_player"), null)), -1, -1);
        write("import-player", importWindow(new ImportWindow.State(List.of(), false, null,
                new ImportWindow.Choice("Notch",
                        new SkinImport.Texture(new byte[PaintLayer.BYTES], 64, 64), SkinModel.WIDE, true))), -1, -1);
    }

    private static ModalWindow importWindow(ImportWindow.State state) {
        return new ImportWindow(() -> state, () -> null, new ImportWindow.Actions(
                query -> { }, file -> { }, () -> { }, model -> { }, () -> { }, () -> { }, () -> { }), null);
    }

    /** The windows beside the scene, a skin pointed at, at the sizes that rearrange them. */
    @Test
    void theSkinListsLeaveTheSceneInSight() throws IOException {
        Files.createDirectories(OUTPUT);
        SkinProject pointed = new SkinProject();
        pointed.setModel(SkinModel.SLIM);
        for (CatalogCategory category : EditorPreview.sampleCatalog().categories()) {
            pointed.add(category, category.items().get(0), "en");
        }
        pointed.select(null);
        for (int[] size : new int[][] {{960, 540}, {854, 480}, {640, 360}, {427, 240}, {320, 240}, {360, 640}}) {
            for (String name : List.of("models", "skins", "server-skin")) {
                EditorPreview preview = new EditorPreview().withCatalog(EditorPreview.sampleCatalog())
                        .withLayers(5).showing(pointed).pointingAt(60, size[1] * 3 / 4)
                        .withWindow(switch (name) {
                            case "models" -> modelsWindow();
                            case "skins" -> skinsWindow();
                            default -> serverSkinWindow(true, "skin1", null, 0);
                        });
                ImageIO.write(preview.render(size[0], size[1], 2), "png",
                        OUTPUT.resolve(name + "-" + size[0] + "x" + size[1] + ".png").toFile());
            }
        }
    }

    /** The export window with the pointer on its first card, to see the lit state. */
    @Test
    void theExportWindowLightsUp() throws IOException {
        Files.createDirectories(OUTPUT);
        write("export-hover", exportWindow(true), 480, 230);
    }

    /** The windows that set up an exported picture, with the picture they would write. */
    @Test
    void thePictureWindowsRender() throws IOException {
        Files.createDirectories(OUTPUT);
        SkinSheet skin = new SkinSheet(exampleSkin(), false);
        for (TurntableWindow.Kind kind : TurntableWindow.Kind.values()) {
            DrawnNow picture = new DrawnNow("render");
            write("picture-" + kind.name().toLowerCase(java.util.Locale.ROOT), new TurntableWindow(kind, skin,
                    FigurePose.WALK, 30, picture, () -> { }, choice -> { }, null), -1, -1, picture);
        }
        DrawnNow picture = new DrawnNow("avatar");
        DrawnNow tiles = new DrawnNow("avatar_styles");
        write("picture-avatar", new AvatarWindow(skin, picture, tiles, () -> { }, choice -> { }, null),
                -1, -1, picture, tiles);
    }

    /** A skin with a face and clothes, so a picture of it can be told the right way up. */
    private static byte[] exampleSkin() {
        byte[] skin = new byte[64 * 64 * 4];
        paint(skin, 0, 0, 32, 16, 0xC89878);
        paint(skin, 0, 0, 32, 10, 0x5A3A22);
        paint(skin, 9, 12, 2, 1, 0xFFFFFF);
        paint(skin, 13, 12, 2, 1, 0xFFFFFF);
        paint(skin, 10, 12, 1, 1, 0x3C6E9E);
        paint(skin, 13, 12, 1, 1, 0x3C6E9E);
        paint(skin, 11, 14, 2, 1, 0xA03B31);
        paint(skin, 16, 16, 40, 16, 0x3C6E9E);
        paint(skin, 40, 26, 16, 6, 0xC89878);
        paint(skin, 32, 48, 16, 16, 0x3C6E9E);
        paint(skin, 32, 58, 16, 6, 0xC89878);
        paint(skin, 0, 16, 16, 16, 0x4A4A54);
        paint(skin, 16, 48, 16, 16, 0x4A4A54);
        return skin;
    }

    private static void paint(byte[] skin, int left, int top, int width, int height, int rgb) {
        for (int y = top; y < top + height; y++) {
            for (int x = left; x < left + width; x++) {
                int offset = (y * 64 + x) * 4;
                skin[offset] = (byte) (rgb >> 16);
                skin[offset + 1] = (byte) (rgb >> 8);
                skin[offset + 2] = (byte) rgb;
                skin[offset + 3] = (byte) 255;
            }
        }
    }

    static ModalWindow exportWindow(boolean canApply) {
        List<CardWindow.Card> cards = new ArrayList<>();
        cards.add(new CardWindow.Card("export.mcskincreator.file",
                "export.mcskincreator.file_detail", () -> { }));
        cards.add(new CardWindow.Card("export.mcskincreator.front",
                "export.mcskincreator.front_detail", () -> { }));
        for (String picture : List.of("avatar", "render", "gif", "sheet")) {
            cards.add(new CardWindow.Card("export.mcskincreator." + picture,
                    "export.mcskincreator." + picture + "_detail", () -> { }));
        }
        cards.add(new CardWindow.Card("export.mcskincreator.folder",
                "export.mcskincreator.folder_detail", () -> { }));
        CardWindow.Lead lead = canApply
                ? new CardWindow.Lead(new CardWindow.Card("export.mcskincreator.account",
                        "export.mcskincreator.account_detail", () -> { }), EditorPreview::mark)
                : null;
        return new CardWindow("window.mcskincreator.export", lead, cards,
                canApply ? null : Component.translatable("export.mcskincreator.no_session"),
                Component.translatable("export.mcskincreator.or_file"), null);
    }

    private static ModalWindow modelsWindow() {
        String[] names = {"Adventurer", "Knight in bronze", "Farmer", "Miner", "Wizard",
            "Pirate captain", "Explorer", "Ranger", "Chef", "Builder"};
        List<CatalogModel> models = new ArrayList<>();
        for (String name : names) {
            models.add(new CatalogModel(name.toLowerCase(java.util.Locale.ROOT),
                    new CatalogText(name, name, name), CatalogModel.Kind.MODEL, false, List.of()));
        }
        return new ModelsWindow(() -> models, text -> Component.literal(text.base()),
                () -> null, model -> { }, model -> { },
                List.of(SkinStyle.CLASSIC, SkinStyle.BARE_BONES, SkinStyle.GRADIENT, SkinStyle.GRADIENT_DETAILED),
                () -> SkinStyle.CLASSIC, style -> { }, null);
    }

    /** @param opened which entry of the menu it stands on: two servers, then all the others */
    private static ModalWindow serverSkinWindow(boolean signedIn, String chosen, String elsewhere, int opened)
            throws IOException {
        List<ServerSkinWindow.Server> servers = List.of(
                new ServerSkinWindow.Server("play.example.net", "Survie entre amis"),
                new ServerSkinWindow.Server("mini.example.net", "Mini-jeux"), ServerSkinWindow.Server.ELSEWHERE);
        ServerSkins choices = ServerSkins.at(Files.createTempDirectory("mcsc").resolve("server-skins.json"));
        choices.choose("play.example.net", "Survie entre amis", chosen);
        choices.chooseElsewhere(elsewhere);
        return new ServerSkinWindow(() -> new SkinsWindow.Library(savedSkins(), false, Component.empty()), choices,
                servers.subList(0, 2), servers.get(opened), new SkinThumbnails(), signedIn, () -> { }, skin -> { });
    }

    private static List<SavedSkin> savedSkins() {
        List<SavedSkin> skins = new ArrayList<>();
        String[] names = {"Mon skin du dimanche", "Chevalier", "Test couleurs", "Hiver"};
        long now = 1_790_000_000_000L;
        for (int index = 0; index < names.length; index++) {
            skins.add(new SavedSkin("skin" + index, names[index], now - index * 86_400_000L,
                    JsonParser.parseString("{\"layers\":[{}]}").getAsJsonObject()));
        }
        return skins;
    }

    private static ModalWindow skinsWindow() {
        List<SavedSkin> skins = savedSkins();
        // The first entry is the project in progress, so the preview shows both kinds of row.
        return new SkinsWindow(() -> new SkinsWindow.Library(skins, false, Component.empty()),
                () -> "skin0", new SkinThumbnails(), new SkinsWindow.Actions(
                        skin -> { }, skin -> { }, skin -> { }, skin -> { }, () -> { }, () -> { }, () -> { }), skin -> { });
    }

    private static void write(String name, ModalWindow window, int pointerX, int pointerY,
                              DrawnNow... pictures)
            throws IOException {
        EditorPreview preview = new EditorPreview().withCatalog(EditorPreview.sampleCatalog())
                .withLayers(5).withWindow(window).withPictures(pictures)
                .pointingAt(pointerX, pointerY);
        // A 1080p window, at the scale the editor takes in one: what a player sees.
        int scale = EditorScale.scaleFor(1920, 1080, 4, EditorScale.AUTOMATIC);
        ImageIO.write(preview.render(1920 / scale, 1080 / scale, scale), "png",
                OUTPUT.resolve(name + ".png").toFile());
    }
}
