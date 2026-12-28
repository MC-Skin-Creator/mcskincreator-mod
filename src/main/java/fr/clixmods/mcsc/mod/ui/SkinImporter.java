/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Stream;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.skin.LayerPicture;
import fr.clixmods.mcsc.mod.skin.PaintSprites;
import fr.clixmods.mcsc.mod.skin.SkinImport;
import fr.clixmods.mcsc.mod.skin.SkinImportException;
import fr.clixmods.mcsc.mod.ui.window.ImportWindow;
import fr.clixmods.mcsc.mod.ui.window.ModalWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * What the import window works on: the import folder, the file being read, and the one that
 * was. The files are read off the client thread and everything else happens on it.
 *
 * <p>The import folder is {@code <game>/mcskincreator/import}, beside the exported skins
 * rather than among them. It is read again every second while the window is open, so a file
 * put there shows up on its own.
 */
final class SkinImporter implements AutoCloseable {
    private static final long SCAN_INTERVAL_MS = 1000;

    /** The longest name a skin takes from its file, as on the site. */
    private static final int MAX_NAME_CHARS = 40;

    private final Path folder;
    private final Runnable onChange;
    private final PaintSprites sprites = new PaintSprites();

    private List<Path> files = List.of();
    private Component refusal;
    private ImportWindow.Choice choice;
    private long scannedAt;
    /** Rises with every file asked for and on closing, so a late answer is dropped. */
    private int generation;

    /** @param onChange called on the client thread whenever the window has more to show */
    SkinImporter(Minecraft client, Runnable onChange) {
        this.folder = Export.folder(client).resolve("import");
        this.onChange = onChange;
    }

    /** Starts over with no file chosen, and builds the window. */
    ImportWindow window(Consumer<ImportWindow.Choice> asLayer, Consumer<ImportWindow.Choice> asSkin,
                        ModalWindow returnsTo) {
        forget();
        this.scannedAt = 0;
        return new ImportWindow(() -> new ImportWindow.State(this.files, this.refusal, this.choice),
                this::picture,
                new ImportWindow.Actions(this::choose, this::openFolder,
                        model -> {
                            this.choice = new ImportWindow.Choice(
                                    this.choice.name(), this.choice.texture(), model);
                            this.onChange.run();
                        },
                        () -> {
                            forget();
                            this.onChange.run();
                        },
                        () -> asLayer.accept(this.choice), () -> asSkin.accept(this.choice)),
                returnsTo);
    }

    private void forget() {
        this.generation++;
        this.choice = null;
        this.refusal = null;
        this.sprites.close();
    }

    private LayerPicture picture() {
        return this.choice == null ? null
                : this.sprites.of(this.choice.texture().pixels(), this.choice.model().slim());
    }

    /** Reads a file and shows it, or why it was refused. */
    void choose(Path file) {
        forget();
        int asked = this.generation;
        CompletableFuture.supplyAsync(() -> attempt(file))
                .thenAcceptAsync(result -> {
                    if (asked != this.generation) {
                        return;
                    }
                    this.choice = result.choice();
                    this.refusal = result.refusal();
                    this.onChange.run();
                }, task -> Minecraft.getInstance().execute(task));
    }

    private record Attempt(ImportWindow.Choice choice, Component refusal) {
    }

    private static Attempt attempt(Path file) {
        try {
            SkinImport.Texture texture = SkinImport.read(file);
            return new Attempt(new ImportWindow.Choice(nameOf(file), texture,
                    SkinImport.modelOf(texture.pixels())), null);
        } catch (SkinImportException refused) {
            MCSkinCreatorClient.LOGGER.info("Not importing {}: {}", file, refused.getMessage());
            return new Attempt(null, refusalOf(refused));
        }
    }

    private static Component refusalOf(SkinImportException refused) {
        return switch (refused.reason()) {
            case SIZE -> Component.translatable("import.mcskincreator.refused_size",
                    refused.width(), refused.height());
            case TOO_HEAVY -> Component.translatable("import.mcskincreator.refused_heavy",
                    SkinImport.MAX_BYTES / 1024);
            case UNREADABLE -> Component.translatable("import.mcskincreator.refused_unreadable");
        };
    }

    /** The file's name without its extension, or empty when nothing is left of it. */
    private static String nameOf(Path file) {
        String name = file.getFileName().toString().replaceFirst("\\.[^.]+$", "").strip();
        return name.length() <= MAX_NAME_CHARS ? name : name.substring(0, MAX_NAME_CHARS).strip();
    }

    /** Looks at the folder again when it is time to. Called on every tick of an open window. */
    void tick(long now) {
        if (now - this.scannedAt < SCAN_INTERVAL_MS) {
            return;
        }
        this.scannedAt = now;
        int asked = this.generation;
        CompletableFuture.supplyAsync(this::scan).thenAcceptAsync(found -> {
            if (asked == this.generation && !found.equals(this.files)) {
                this.files = found;
                this.onChange.run();
            }
        }, task -> Minecraft.getInstance().execute(task));
    }

    private List<Path> scan() {
        if (!Files.isDirectory(this.folder)) {
            return List.of();
        }
        try (Stream<Path> found = Files.list(this.folder)) {
            return found.filter(file -> file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                    .sorted(Comparator.comparing(file -> file.getFileName().toString(),
                            String.CASE_INSENSITIVE_ORDER))
                    .toList();
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not list the import folder", cause);
            return List.of();
        }
    }

    private void openFolder() {
        try {
            Files.createDirectories(this.folder);
            ScreenCompat.openPath(this.folder);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not open the import folder", cause);
            this.refusal = Component.translatable("toast.mcskincreator.folder_failed");
            this.onChange.run();
        }
    }

    /** Lets go of the pictures, and of whatever is still being read. */
    @Override
    public void close() {
        forget();
    }
}
