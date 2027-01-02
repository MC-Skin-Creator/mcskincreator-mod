/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.export.Avatar;
import fr.clixmods.mcsc.mod.export.FigurePose;
import fr.clixmods.mcsc.mod.export.Picture;
import fr.clixmods.mcsc.mod.export.SkinSheet;
import fr.clixmods.mcsc.mod.export.Turntable;
import fr.clixmods.mcsc.mod.scene.ScenePose;
import fr.clixmods.mcsc.mod.skin.Png;
import fr.clixmods.mcsc.mod.skin.SkinPixels;
import fr.clixmods.mcsc.mod.ui.window.AvatarWindow;
import fr.clixmods.mcsc.mod.ui.window.CardWindow;
import fr.clixmods.mcsc.mod.ui.window.ModalWindow;
import fr.clixmods.mcsc.mod.ui.window.NameWindow;
import fr.clixmods.mcsc.mod.ui.window.TurntableWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * The exports that are pictures of the skin rather than the skin: from the card in the
 * export window, through the settings and the name, to the file.
 *
 * <p>Nothing is drawn or written on the client thread. A long GIF is several seconds of
 * work, so it goes to a thread of its own at the lowest priority, and the player goes on
 * editing: what is written is the skin as it was when they asked.
 */
final class PictureExports {
    /** What the exports need of the screen they are on. */
    interface Host {
        /** The composed sheet, or null while there is nothing to export. */
        byte[] composed();

        boolean slim();

        ScenePose pose();

        /** How far round the figure in the scene is turned, in radians. */
        float turn();

        /** The window open now, or null. */
        ModalWindow window();

        void open(ModalWindow window);

        void relayout();
    }

    /** Writes a file's content. */
    private interface Body {
        void write(OutputStream out) throws IOException;
    }

    private static final Executor FILES = worker("export");
    private static final Executor PREVIEWS = worker("preview");

    private final Minecraft client;
    private final Host host;
    private final Toasts toasts;

    PictureExports(Minecraft client, Host host, Toasts toasts) {
        this.client = client;
        this.host = host;
        this.toasts = toasts;
    }

    /** One thread, gone after half a minute of nothing to do, that never keeps the game open. */
    private static Executor worker(String name) {
        ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, 30, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(), task -> {
                    Thread thread = new Thread(task, "MC Skin Creator " + name);
                    thread.setDaemon(true);
                    thread.setPriority(Thread.MIN_PRIORITY);
                    return thread;
                });
        worker.allowCoreThreadTimeOut(true);
        return worker;
    }

    List<CardWindow.Card> cards() {
        return List.of(
                card("avatar", this::openAvatar),
                card("render", () -> openTurntable(TurntableWindow.Kind.RENDER)),
                card("gif", () -> openTurntable(TurntableWindow.Kind.GIF)),
                card("sheet", () -> openTurntable(TurntableWindow.Kind.SHEET)));
    }

    private static CardWindow.Card card(String id, Runnable action) {
        return new CardWindow.Card("export.mcskincreator." + id, "export.mcskincreator." + id + "_detail", action);
    }

    // ------------------------------------------------------------ the windows

    private void withSkin(Consumer<SkinSheet> then) {
        byte[] composed = this.host.composed();
        if (composed == null) {
            this.toasts.error(Component.translatable("toast.mcskincreator.nothing_to_export"));
            return;
        }
        try {
            then.accept(new SkinSheet(SkinPixels.rgba(composed), this.host.slim()));
        } catch (IOException | RuntimeException failure) {
            failed(failure);
        }
    }

    private LivePicture picture(String purpose) {
        return new DrawnPicture(purpose, PREVIEWS, this.client);
    }

    private void openAvatar() {
        withSkin(skin -> this.host.open(new AvatarWindow(skin, picture("avatar"), picture("avatar_styles"),
                this.host::relayout, choice -> {
                    Avatar avatar = choice.avatar();
                    int size = choice.size();
                    if (choice.moving()) {
                        name("avatar", ".gif", out -> avatar.writeGif(out, size));
                    } else {
                        name("avatar", ".png", png(() -> avatar.draw(size, 0)));
                    }
                }, null)));
    }

    private void openTurntable(TurntableWindow.Kind kind) {
        // The scene keeps its turn between nothing and a whole one, the slider half of one
        // either way; and it turns the character where an export turns the eye.
        int turned = (int) Math.round(Math.toDegrees(this.host.turn()));
        int yaw = Math.floorMod(turned + 180, 360) - 180;
        withSkin(skin -> this.host.open(new TurntableWindow(kind, skin,
                FigurePose.named(this.host.pose().name()), yaw, picture("render"),
                this.host::relayout, this::named, null)));
    }

    private void named(TurntableWindow.Choice choice) {
        Turntable.Shot shot = choice.shot();
        int height = choice.height();
        switch (choice.kind()) {
            case RENDER -> name("skin-render", ".png", png(() -> Turntable.still(shot, height)));
            case GIF -> name("skin-turning", ".gif", out ->
                    Turntable.turning(shot).writeGif(out, height, choice.framesPerSecond()));
            case SHEET -> name("skin-sheet", ".png", out ->
                    Turntable.turning(shot).writeSheet(out, height));
        }
    }

    private static Body png(Supplier<Picture> draw) {
        return out -> {
            Picture picture = draw.get();
            try (Png.Writer png = new Png.Writer(out, picture.width(), picture.height())) {
                png.rows(picture.rgba());
            }
        };
    }

    // --------------------------------------------------------------- the file

    /** Asks for a name, the way every export does, and then writes the file. */
    private void name(String suggested, String extension, Body body) {
        String hint = ".gif".equals(extension) ? "export.mcskincreator.name_hint_gif"
                : "export.mcskincreator.name_hint";
        this.host.open(new NameWindow("window.mcskincreator.file_name", suggested, Component.translatable(hint),
                name -> {
                    // Named, the picture is on its way: nothing to go back to.
                    this.host.open(null);
                    write(Export.safe(name) + extension, body);
                }, () -> { }, this.host.window()));
    }

    private void write(String file, Body body) {
        Path folder = Export.folder(this.client);
        this.toasts.ok(Component.translatable("toast.mcskincreator.export_started", file));
        FILES.execute(() -> {
            try {
                save(folder, file, body);
                this.client.execute(() -> this.toasts.ok(
                        Component.translatable("toast.mcskincreator.picture_exported", file)));
            } catch (IOException | RuntimeException | OutOfMemoryError failure) {
                this.client.execute(() -> failed(failure));
            }
        });
    }

    private void failed(Throwable failure) {
        MCSkinCreatorClient.LOGGER.warn("Could not export the picture", failure);
        this.toasts.error(Component.translatable("toast.mcskincreator.export_failed"));
    }

    /** Written beside its name and put there once whole, so a file is never half a picture. */
    private static void save(Path folder, String file, Body body) throws IOException {
        Files.createDirectories(folder);
        Path partial = folder.resolve(file + ".part");
        try {
            try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(partial))) {
                body.write(out);
            }
            Files.move(partial, folder.resolve(file), StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(partial);
        }
    }
}
