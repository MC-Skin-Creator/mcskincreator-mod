/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.player.KnownPlayers;
import fr.clixmods.mcsc.mod.skin.LayerPicture;
import fr.clixmods.mcsc.mod.skin.PaintSprites;
import fr.clixmods.mcsc.mod.ui.window.ImportWindow;
import fr.clixmods.mcsc.mod.ui.window.NewWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * The players the "New" window lists: who they are, what they wear, and looking one up.
 *
 * <p>Mojang is asked off the client thread and everything else happens on it. What was read
 * is kept for the session, and asked for again only once it is old: opening the window ten
 * times in a row costs Mojang one reading.
 */
final class PlayerShelf implements AutoCloseable {
    private static final long FRESH_MS = 10 * 60 * 1000;
    /** A player who could not be read is tried again sooner. */
    private static final long RETRY_MS = 30 * 1000;

    /** What was read of a player: their skin, or why there is none. One of the two is null. */
    private record Reading(ImportWindow.Choice choice, Component refusal, long at) {
        private boolean old(long now) {
            return now - this.at > (this.choice == null || this.refusal != null ? RETRY_MS : FRESH_MS);
        }
    }

    /** For the session, by key, so that they outlive the editor. Client thread only. */
    private static final Map<String, Reading> READ = new HashMap<>();
    private static final Set<String> UNDER_WAY = new HashSet<>();

    private final KnownPlayers known;
    private final Runnable onChange;
    private final Consumer<ImportWindow.Choice> onStart;
    // One for each kind of arms: a sheet of pictures is drawn for one of the two.
    private final PaintSprites wide = new PaintSprites();
    private final PaintSprites slim = new PaintSprites();

    private boolean searching;
    private Component refusal;
    private boolean closed;
    /** Rises with every search and on leaving, so a late answer starts nothing. */
    private int generation;

    /**
     * @param onChange called whenever the window has more to show
     * @param onStart  starts a new skin from the one that was asked for
     */
    PlayerShelf(KnownPlayers known, Runnable onChange, Consumer<ImportWindow.Choice> onStart) {
        this.known = known;
        this.onChange = onChange;
        this.onStart = onStart;
    }

    // ------------------------------------------------------------------ what the window shows

    NewWindow.Players state() {
        List<NewWindow.Player> listed = new ArrayList<>();
        for (KnownPlayers.Player player : this.known.all()) {
            Reading reading = READ.get(player.key());
            listed.add(new NewWindow.Player(player.key(), player.name(),
                    reading == null ? null : reading.choice(), reading == null ? null : reading.refusal()));
        }
        return new NewWindow.Players(listed, this.searching, this.refusal);
    }

    /** A player's front view, or null until their skin is here. */
    LayerPicture picture(NewWindow.Player player) {
        ImportWindow.Choice choice = player.choice();
        return choice == null ? null
                : (choice.model().slim() ? this.slim : this.wide)
                        .of(choice.texture().pixels(), choice.model().slim());
    }

    // ------------------------------------------------------------------ reading them

    /** The window opens: nothing is being looked up, and what is old is read again. */
    void open() {
        leave();
        long now = System.currentTimeMillis();
        List<String> old = new ArrayList<>();
        for (KnownPlayers.Player player : this.known.all()) {
            Reading reading = READ.get(player.key());
            if ((reading == null || reading.old(now)) && UNDER_WAY.add(player.key())) {
                old.add(player.key());
            }
        }
        if (!old.isEmpty()) {
            CompletableFuture.runAsync(() -> readAgain(old));
        }
    }

    /** One after the other: Mojang limits how often it answers. */
    private void readAgain(List<String> keys) {
        SkinImporter.Answer hopeless = null;
        for (String key : keys) {
            SkinImporter.Answer answer = hopeless != null ? hopeless : SkinImporter.ask(key);
            if (answer.hopeless()) {
                hopeless = answer;
            }
            Minecraft.getInstance().execute(() -> {
                UNDER_WAY.remove(key);
                keep(key, answer);
                if (!this.closed) {
                    this.onChange.run();
                }
            });
        }
    }

    private void keep(String key, SkinImporter.Answer answer) {
        Reading before = READ.get(key);
        // A skin read earlier is still one to start from when it cannot be read again.
        ImportWindow.Choice choice = answer.choice() != null ? answer.choice()
                : before == null ? null : before.choice();
        READ.put(key, new Reading(choice, answer.refusal(), System.currentTimeMillis()));
        if (answer.choice() != null && !answer.choice().name().isEmpty()) {
            this.known.rename(key, answer.choice().name());
        }
    }

    /** Whatever was being looked up is no longer wanted. */
    void leave() {
        this.generation++;
        this.searching = false;
        this.refusal = null;
    }

    // ------------------------------------------------------------------ starting from one

    /** Looks somebody up, keeps them in the list and starts from their skin; or says why not. */
    void find(String query) {
        leave();
        this.searching = true;
        int asked = this.generation;
        this.onChange.run();
        CompletableFuture.supplyAsync(() -> SkinImporter.ask(query))
                .whenCompleteAsync((answer, failure) -> {
                    if (asked != this.generation || this.closed) {
                        return;
                    }
                    this.searching = false;
                    if (failure != null) {
                        MCSkinCreatorClient.LOGGER.warn("Looking a player up failed", failure);
                        this.refusal = Component.translatable("import.mcskincreator.refused_unavailable");
                    } else if (answer.choice() == null) {
                        this.refusal = answer.refusal();
                    } else {
                        // An image whose address says nothing of it still needs a name here.
                        String name = answer.choice().name().isEmpty()
                                ? Component.translatable("layer.mcskincreator.imported").getString()
                                : answer.choice().name();
                        this.known.add(new KnownPlayers.Player(answer.key(), name));
                        keep(answer.key(), answer);
                        this.onStart.accept(answer.choice());
                        return;
                    }
                    this.onChange.run();
                }, task -> Minecraft.getInstance().execute(task));
    }

    /** Starts from a listed player, who is looked up now when their skin is not here. */
    void start(NewWindow.Player player) {
        if (player.choice() != null) {
            this.onStart.accept(player.choice());
        } else if (!this.searching) {
            find(player.key());
        }
    }

    void remove(NewWindow.Player player) {
        this.known.remove(player.key());
        READ.remove(player.key());
        List<byte[]> shown = READ.values().stream().filter(reading -> reading.choice() != null)
                .map(reading -> reading.choice().texture().pixels()).toList();
        this.wide.retain(shown);
        this.slim.retain(shown);
        this.onChange.run();
    }

    @Override
    public void close() {
        leave();
        this.closed = true;
        this.wide.close();
        this.slim.close();
    }
}
