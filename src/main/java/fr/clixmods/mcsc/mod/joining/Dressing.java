/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.joining;

import java.io.IOException;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.account.AccountSkin;
import fr.clixmods.mcsc.mod.account.SkinUploadException;
import fr.clixmods.mcsc.mod.account.WornLocally;
import fr.clixmods.mcsc.mod.account.WornSkin;
import fr.clixmods.mcsc.mod.player.PlayerProfile;
import fr.clixmods.mcsc.mod.project.CurrentProject;
import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.project.SkinLibrary;
import fr.clixmods.mcsc.mod.remote.McscApi;
import fr.clixmods.mcsc.mod.skin.SkinPixels;
import net.minecraft.client.Minecraft;

/**
 * Putting one saved skin on the account before a server is joined.
 *
 * <p>A server reads a player's skin as they log in, so the account has to wear it by then.
 * This reads the skin from the library, composes it, asks what the account wears, and sends
 * the skin when it is another one. All of it away from the render thread, and all of it
 * within {@link #PATIENCE}: whatever happens here, the player joins.
 *
 * <p>It ends exactly once, with an {@link Outcome}, which the waiting screen reads as it ticks.
 */
public final class Dressing {
    /** How long joining may be held back, everything included. */
    public static final Duration PATIENCE = Duration.ofSeconds(10);

    /** How long of it may go into asking what the account wears. */
    private static final Duration QUESTION = Duration.ofSeconds(3);

    /** What is kept of it for Mojang to answer in, once the cooldown lets a skin leave. */
    private static final Duration ANSWER = Duration.ofSeconds(2);

    /**
     * How long what was sent is trusted over what Mojang publishes, which goes on showing
     * the skin before for a while.
     */
    private static final Duration PROPAGATION = Duration.ofMinutes(5);

    public enum Outcome {
        /** The account was given the skin. */
        SENT,
        /** It was already wearing it, and nothing was sent. */
        ALREADY_WORN,
        /** The saved skin was deleted, or cannot be read. It is no longer chosen. */
        SKIN_GONE,
        /** The skin could not be put together: an element is missing, or the network is. */
        INCOMPLETE,
        /** The last skin change is too recent, or Mojang says there were too many. */
        TOO_SOON,
        /** Mojang no longer accepts this session. */
        SESSION_EXPIRED,
        /** Mojang answered, and refused. */
        REFUSED,
        /** Mojang could not be reached. */
        UNREACHABLE,
        /** It took longer than {@link #PATIENCE}. */
        TOO_SLOW;

        /** Whether the player joins with the skin they chose. */
        public boolean dressed() {
            return this == SENT || this == ALREADY_WORN;
        }
    }

    private final Minecraft client;
    private final String skinId;
    private final long deadline = System.nanoTime() + PATIENCE.toNanos();
    private final CompletableFuture<Outcome> outcome = new CompletableFuture<>();
    /** Set once the sheet is queued, and read by {@link #giveUp}. */
    private volatile Runnable withdraw = () -> { };

    private Dressing(Minecraft client, String skinId) {
        this.client = client;
        this.skinId = skinId;
    }

    /** Starts putting {@code skinId} on the account. */
    public static Dressing start(Minecraft client, String skinId) {
        Dressing dressing = new Dressing(client, skinId);
        CompletableFuture.supplyAsync(dressing::saved)
                .thenCompose(skin -> skin.isEmpty()
                        ? CompletableFuture.failedFuture(new ComposedSkin.UnreadableException())
                        : ComposedSkin.of(skin.get(), McscApi.shared()))
                .thenComposeAsync(dressing::wear)
                .whenComplete((outcome, failure) -> dressing.end(failure == null ? outcome : read(failure), failure));
        return dressing;
    }

    /** How it ended, or null while it has not. Never fails. */
    public Outcome outcome() {
        return this.outcome.getNow(null);
    }

    /** Whether the time allowed is up. */
    public boolean overdue() {
        return left().isZero();
    }

    /** Whole seconds of patience left, rounded up. */
    public long secondsLeft() {
        return (left().toMillis() + 999) / 1000;
    }

    /**
     * Stops waiting. A skin that has not left yet never does; one already on its way to
     * Mojang cannot be called back, and is worn if it is accepted.
     */
    public void giveUp() {
        this.outcome.complete(Outcome.TOO_SLOW);
        this.withdraw.run();
    }

    private Duration left() {
        return Duration.ofNanos(Math.max(0, this.deadline - System.nanoTime()));
    }

    private Optional<SavedSkin> saved() {
        try {
            return new SkinLibrary(Platform.configDir().resolve("mcskincreator").resolve("skins")).find(this.skinId);
        } catch (IllegalArgumentException notAnIdentifier) {
            return Optional.empty();
        }
    }

    private CompletableFuture<Outcome> wear(ComposedSkin skin) {
        return worn(skin).thenCompose(already -> {
            if (already) {
                return CompletableFuture.completedFuture(Outcome.ALREADY_WORN);
            }
            if (this.outcome.isDone()) {
                return CompletableFuture.completedFuture(Outcome.TOO_SLOW);
            }
            AccountSkin.Sending sending = AccountSkin.sendNow(this.client, skin.sheet(), skin.model(),
                    left().minus(ANSWER));
            this.withdraw = sending.withdraw();
            if (this.outcome.isDone()) {
                // Given up on between the two lines above.
                sending.withdraw().run();
            }
            // Whether or not anyone still waits: an accepted skin is on the account.
            return sending.done().thenApplyAsync(accepted -> {
                WornLocally.wear(this.client, skin.sheet(), skin.model());
                return Outcome.SENT;
            }, this.client);
        });
    }

    /** Whether the account wears this very skin. What cannot be known is a no. */
    private CompletableFuture<Boolean> worn(ComposedSkin skin) {
        if (AccountSkin.sentWithin(PROPAGATION)) {
            return CompletableFuture.completedFuture(
                    AccountSkin.justSent(skin.sheet(), skin.model(), PROPAGATION));
        }
        UUID player = this.client.getUser().getProfileId();
        return WornSkin.profile(player)
                .thenCompose(profile -> profile.isEmpty()
                        ? CompletableFuture.completedFuture(false)
                        : wears(profile.get(), skin))
                .completeOnTimeout(false, QUESTION.toMillis(), TimeUnit.MILLISECONDS)
                .exceptionally(failure -> {
                    MCSkinCreatorClient.LOGGER.warn("Reading the account's skin failed", failure);
                    return false;
                });
    }

    private static CompletableFuture<Boolean> wears(PlayerProfile profile, ComposedSkin skin) {
        if (profile.skin().isEmpty() || profile.model() != skin.model()) {
            return CompletableFuture.completedFuture(false);
        }
        String wanted = SkinPixels.fingerprint(skin.sheet());
        String address = profile.skin().get();
        CurrentProject.State state = CurrentProject.get();
        if (state != null && state.account() != null && state.account().address().equals(address)) {
            // An address carries the hash of its pixels: one already read is known.
            return CompletableFuture.completedFuture(state.account().fingerprint().equals(wanted));
        }
        return WornSkin.download(address).thenApply(png -> {
            try {
                byte[] pixels = SkinPixels.rgba(png);
                return pixels != null && SkinPixels.fingerprint(pixels).equals(wanted);
            } catch (IOException unreadable) {
                return false;
            }
        });
    }

    private void end(Outcome ended, Throwable failure) {
        if (ended == Outcome.TOO_SOON) {
            MCSkinCreatorClient.LOGGER.info("Joining without the skin chosen for this server: too soon to change it");
        } else if (failure != null) {
            // What failed, never the request: see SkinUploadException.
            MCSkinCreatorClient.LOGGER.warn("Joining without the skin chosen for this server: {}", ended, failure);
        }
        if (ended == Outcome.SKIN_GONE) {
            ServerSkins.get().forget(this.skinId);
        }
        this.outcome.complete(ended);
    }

    static Outcome read(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ComposedSkin.UnreadableException) {
                return Outcome.SKIN_GONE;
            }
            if (cause instanceof ComposedSkin.IncompleteException) {
                return Outcome.INCOMPLETE;
            }
            if (cause instanceof AccountSkin.TooSoonException) {
                return Outcome.TOO_SOON;
            }
            if (cause instanceof SkinUploadException refusal) {
                return switch (refusal.reason()) {
                    case RATE_LIMITED -> Outcome.TOO_SOON;
                    case SESSION_EXPIRED -> Outcome.SESSION_EXPIRED;
                    case REFUSED -> Outcome.REFUSED;
                };
            }
        }
        return Outcome.UNREACHABLE;
    }
}
