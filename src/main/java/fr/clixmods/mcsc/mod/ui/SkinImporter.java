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
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.player.PlayerSkinException;
import fr.clixmods.mcsc.mod.player.PlayerSkins;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.LayerPicture;
import fr.clixmods.mcsc.mod.skin.PaintSprites;
import fr.clixmods.mcsc.mod.skin.ProjectFile;
import fr.clixmods.mcsc.mod.skin.ProjectFileException;
import fr.clixmods.mcsc.mod.skin.SkinImport;
import fr.clixmods.mcsc.mod.skin.SkinImportException;
import fr.clixmods.mcsc.mod.ui.window.ImportWindow;
import fr.clixmods.mcsc.mod.ui.window.ModalWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * What the import window works on: the import folder, the skin being read, and the one that
 * was. Files are read and players looked up off the client thread, and everything else
 * happens on it.
 *
 * <p>The import folder is {@code <game>/mcskincreator/import}, beside the exported skins
 * rather than among them. It is read again every second while the window is open, so a file
 * put there shows up on its own.
 */
final class SkinImporter implements AutoCloseable {
    private static final long SCAN_INTERVAL_MS = 1000;

    /** One for the session: it keeps nothing but its connections. */
    private static final PlayerSkins PLAYERS = new PlayerSkins();

    /** The longest name a skin takes from its file, as on the site. */
    private static final int MAX_NAME_CHARS = 40;

    private final Path folder;
    private final Runnable onChange;
    private final Function<Project, Component> onProject;
    private final PaintSprites sprites = new PaintSprites();

    private List<Path> files = List.of();
    private boolean searching;
    private Component refusal;
    private ImportWindow.Choice choice;
    private long scannedAt;
    /** Rises with every skin asked for and on closing, so a late answer is dropped. */
    private int generation;

    /** A project file that was read: there is nothing to ask about it, so it is opened. */
    record Project(String name, JsonObject document) {
    }

    /**
     * @param onChange  called on the client thread whenever the window has more to show
     * @param onProject opens a project, on the client thread, and says why when it cannot
     */
    SkinImporter(Minecraft client, Runnable onChange, Function<Project, Component> onProject) {
        this.folder = Export.folder(client).resolve("import");
        this.onChange = onChange;
        this.onProject = onProject;
    }

    /** Starts over with no skin chosen, and builds the window. */
    ImportWindow window(Consumer<ImportWindow.Choice> asLayer, Consumer<ImportWindow.Choice> asSkin,
                        ModalWindow returnsTo) {
        forget();
        this.scannedAt = 0;
        return new ImportWindow(() -> new ImportWindow.State(
                this.files, this.searching, this.refusal, this.choice),
                this::picture,
                new ImportWindow.Actions(this::find, this::choose, this::openFolder,
                        model -> {
                            this.choice = new ImportWindow.Choice(
                                    this.choice.name(), this.choice.texture(), model, this.choice.player());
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
        this.searching = false;
        this.choice = null;
        this.refusal = null;
        this.sprites.close();
    }

    private LayerPicture picture() {
        return this.choice == null ? null
                : this.sprites.of(this.choice.texture().pixels(), this.choice.model().slim());
    }

    /** Reads a file and shows it, or why it was refused. A project is opened straight away. */
    void choose(Path file) {
        read(() -> attempt(file));
    }

    /** Looks a player up, or an image's address, and shows the skin or why there is none. */
    private void find(String query) {
        read(() -> attempt(query));
        this.searching = true;
        this.onChange.run();
    }

    private void read(Supplier<Attempt> attempt) {
        forget();
        int asked = this.generation;
        CompletableFuture.supplyAsync(attempt)
                .thenAcceptAsync(result -> {
                    if (asked != this.generation) {
                        return;
                    }
                    this.searching = false;
                    this.choice = result.choice();
                    this.refusal = result.project() == null ? result.refusal()
                            : this.onProject.apply(result.project());
                    this.onChange.run();
                }, task -> Minecraft.getInstance().execute(task));
    }

    private record Attempt(ImportWindow.Choice choice, Project project, Component refusal) {
    }

    private static boolean hasExtension(Path file, String extension) {
        return file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(extension);
    }

    private static Attempt attempt(Path file) {
        String name = nameOf(file.getFileName().toString());
        try {
            if (hasExtension(file, ProjectFile.EXTENSION)) {
                return new Attempt(null, new Project(name, ProjectFile.read(file)), null);
            }
            SkinImport.Texture texture = SkinImport.read(file);
            return new Attempt(new ImportWindow.Choice(name, texture,
                    SkinImport.modelOf(texture.pixels()), false), null, null);
        } catch (SkinImportException refused) {
            MCSkinCreatorClient.LOGGER.info("Not importing {}: {}", file, refused.getMessage());
            return new Attempt(null, null, refusalOf(refused));
        } catch (ProjectFileException refused) {
            MCSkinCreatorClient.LOGGER.info("Not opening {}: {}", file, refused.getMessage());
            return new Attempt(null, null, refusalOf(refused));
        }
    }

    private static Attempt attempt(String query) {
        Answer answer = ask(query);
        return new Attempt(answer.choice(), null, answer.refusal());
    }

    /**
     * What came of looking a player up.
     *
     * @param key      what finds them again, or null when nothing was found
     * @param choice   their skin, or null
     * @param refusal  why there is none, or null
     * @param hopeless whether asking for somebody else right now would end the same way
     */
    record Answer(String key, ImportWindow.Choice choice, Component refusal, boolean hopeless) {
        private static Answer refused(Component refusal) {
            return new Answer(null, null, refusal, false);
        }
    }

    /** Looks up a player or an image's address. Blocks, so never on the client thread. */
    static Answer ask(String query) {
        try {
            PlayerSkins.Found found = PLAYERS.find(query);
            String name = found.player() ? found.name() : nameOf(found.name());
            return new Answer(found.key(), new ImportWindow.Choice(name, found.texture(), found.model(),
                    found.player()), null, false);
        } catch (PlayerSkinException refused) {
            // Never the address that was typed, which can hold a key: its host at the most.
            MCSkinCreatorClient.LOGGER.info("No skin found: {} ({})", refused.reason(),
                    String.valueOf(refused.getCause()));
            return new Answer(null, null, refusalOf(refused), switch (refused.reason()) {
                case OFFLINE, RATE_LIMITED -> true;
                default -> false;
            });
        } catch (SkinImportException refused) {
            MCSkinCreatorClient.LOGGER.info("The image found is not a skin: {}", refused.getMessage());
            return Answer.refused(refusalOf(refused));
        } catch (RuntimeException cause) {
            // Never silent: the window would go on saying it is searching.
            MCSkinCreatorClient.LOGGER.warn("Looking a skin up failed", cause);
            return Answer.refused(Component.translatable("import.mcskincreator.refused_unavailable"));
        }
    }

    private static Component refusalOf(PlayerSkinException refused) {
        return Component.translatable(switch (refused.reason()) {
            case QUERY -> "import.mcskincreator.refused_query";
            case UNKNOWN_PLAYER -> "import.mcskincreator.refused_unknown_player";
            case NO_SKIN -> "import.mcskincreator.refused_no_skin";
            case RATE_LIMITED -> "import.mcskincreator.refused_rate_limited";
            case OFFLINE -> "import.mcskincreator.refused_offline";
            case UNAVAILABLE -> "import.mcskincreator.refused_unavailable";
            case ADDRESS_REFUSED -> "import.mcskincreator.refused_address";
            case ADDRESS_UNREACHABLE -> "import.mcskincreator.refused_unreachable";
        });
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

    private static Component refusalOf(ProjectFileException refused) {
        return switch (refused.reason()) {
            case UNREADABLE -> Component.translatable("project.mcskincreator.refused_unreadable");
            case TOO_HEAVY -> Component.translatable("project.mcskincreator.refused_heavy",
                    ProjectFile.MAX_BYTES / (1024 * 1024));
            case NOT_A_PROJECT -> Component.translatable("project.mcskincreator.refused_other");
            case VERSION -> Component.translatable("project.mcskincreator.refused_version");
            case EMPTY -> Component.translatable("project.mcskincreator.refused_empty");
            case TOO_MANY_LAYERS -> Component.translatable("project.mcskincreator.refused_layers",
                    refused.number(), SkinProject.MAX_LAYERS);
            case LAYER -> Component.translatable("project.mcskincreator.refused_layer",
                    refused.number(), refused.field());
        };
    }

    /** The file's name without its extension, or empty when nothing is left of it. */
    private static String nameOf(String file) {
        String name = file.replaceFirst("\\.[^.]+$", "").strip();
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
            return found.filter(file -> hasExtension(file, ".png") || hasExtension(file, ProjectFile.EXTENSION))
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
