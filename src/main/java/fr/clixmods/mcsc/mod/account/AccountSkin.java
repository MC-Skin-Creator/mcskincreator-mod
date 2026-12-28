/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.account;

import java.time.Duration;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.skin.FrontSprite;
import fr.clixmods.mcsc.mod.skin.Png;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import net.minecraft.client.Minecraft;

/**
 * Applying the composed skin to the player's Minecraft account: the whole of what the
 * rest of the mod may call, and the edge of the only package that ever holds the
 * session token.
 *
 * <p>An upload changes the account, for everyone, everywhere, and it persists after the
 * game is shut — but it is not something the player should wait on. {@link #apply} only
 * queues the sheet: a background thread sends it once the {@link UploadCooldown} allows,
 * which is at once when nothing was sent lately and after the wait otherwise. The player
 * is never blocked and never told; what they see is the skin the caller puts on them
 * locally.
 *
 * <p>{@link #sendNow} is the other way in, for the skin of a server about to be joined:
 * the same queue, but it says how it went and is never sent late.
 *
 * <p>Only the newest queued sheet is ever sent. Applying three times during a cooldown
 * costs one upload of the last one, which is what the account should end up wearing.
 *
 * <p>State lives here rather than in the screen because closing the editor must not
 * cancel anything, and must not clear the cooldown either.
 */
public final class AccountSkin {
    private static final UploadCooldown COOLDOWN = new UploadCooldown();

    private static final ScheduledExecutorService TIMER =
            Executors.newSingleThreadScheduledExecutor(task -> {
                Thread thread = new Thread(task, "mcskincreator-upload");
                thread.setDaemon(true);
                return thread;
            });

    private static final Object LOCK = new Object();

    /** The newest sheet not yet sent. Guarded by {@link #LOCK}. */
    private static Pending pending;

    /** Whether a send is scheduled or in flight, so there is never a second one. Guarded by {@link #LOCK}. */
    private static boolean armed;

    /** The sheet being sent at this moment. Guarded by {@link #LOCK}. */
    private static Pending flying;

    /** The last sheet Mojang accepted, and when. Guarded by {@link #LOCK}. */
    private static Pending accepted;
    private static long acceptedAt;

    /**
     * One sheet on its way.
     *
     * @param once whether it is worth nothing later: a skin sent for a server that is about
     *             to be joined is not tried again after a refusal
     * @param done completed when Mojang accepted it, or with why it did not
     */
    private record Pending(byte[] png, boolean slim, boolean once, CompletableFuture<Void> done) {
        private Pending(byte[] png, boolean slim, boolean once) {
            this(png, slim, once, new CompletableFuture<>());
        }

        boolean same(byte[] png, boolean slim) {
            return this.slim == slim && Arrays.equals(this.png, png);
        }
    }

    /** Nothing was sent: the last skin change is too recent for another one now. */
    public static final class TooSoonException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final long seconds;

        private TooSoonException(long seconds) {
            super("the last skin change was too recent, " + seconds + " s to go");
            this.seconds = seconds;
        }

        public long seconds() {
            return this.seconds;
        }
    }

    /**
     * A sheet sent for right now.
     *
     * @param done     completed when Mojang accepted it; fails with a {@link TooSoonException}
     *                 or a {@link SkinUploadException} otherwise
     * @param withdraw takes the sheet back if it has not left yet, so that giving up on it
     *                 does not send it later
     */
    public record Sending(CompletableFuture<Void> done, Runnable withdraw) {
    }

    private AccountSkin() {
    }

    /**
     * Whether this session could upload at all.
     *
     * <p>This is what decides that the button exists. It does not change while the game
     * runs, so a screen can ask it once when it builds itself.
     */
    public static boolean available(Minecraft client) {
        return GameSession.canUpload(client);
    }

    /**
     * Queues {@code sheet} for the account this session belongs to, and returns at once.
     *
     * <p>{@code sheet} is what the composer answered, in either of the two shapes it
     * uses: a PNG goes as it is, and a raw RGBA buffer is encoded first, here, on the
     * caller's thread — a 64x64 image, which costs nothing worth measuring.
     *
     * <p>Whether it reaches Mojang is not reported: a refusal or a dead network is
     * logged, and a rate limit is waited out and retried.
     *
     * @throws RuntimeException when {@code sheet} is not an image, before anything is queued
     */
    public static void apply(Minecraft client, byte[] sheet, SkinModel model) {
        byte[] png = toPng(sheet);
        synchronized (LOCK) {
            pending = new Pending(png, model == SkinModel.SLIM, false);
            if (armed) {
                return;
            }
            armed = true;
        }
        arm(client);
    }

    /**
     * Sends {@code sheet} now or not at all, for a caller that is waiting on it.
     *
     * <p>It goes through the same queue and the same cooldown as {@link #apply}, and is
     * refused at once when the cooldown outlasts {@code patience}: a skin that would only
     * leave after its caller gave up is a skin nobody asked for any more.
     */
    public static Sending sendNow(Minecraft client, byte[] sheet, SkinModel model, Duration patience) {
        byte[] png = toPng(sheet);
        boolean slim = model == SkinModel.SLIM;
        Pending mine;
        Pending replaced;
        synchronized (LOCK) {
            if (flying != null) {
                // Its success starts the cooldown again, so a different skin has no chance.
                return flying.same(png, slim)
                        ? new Sending(flying.done(), () -> { })
                        : tooSoon(UploadCooldown.AFTER_UPLOAD.toSeconds());
            }
            long now = System.currentTimeMillis();
            if (COOLDOWN.millisLeft(now) > patience.toMillis()) {
                return tooSoon(COOLDOWN.secondsLeft(now));
            }
            mine = new Pending(png, slim, true);
            replaced = pending;
            pending = mine;
            if (!armed) {
                armed = true;
                arm(client);
            }
        }
        return new Sending(mine.done(), () -> withdraw(mine, replaced));
    }

    private static Sending tooSoon(long seconds) {
        return new Sending(CompletableFuture.failedFuture(new TooSoonException(seconds)), () -> { });
    }

    /** Takes {@code mine} back, and puts back the skin the player had applied before it. */
    private static void withdraw(Pending mine, Pending replaced) {
        synchronized (LOCK) {
            if (pending == mine) {
                pending = replaced == null || replaced.once() ? null : replaced;
            }
        }
    }

    /**
     * Whether {@code sheet} is the last thing this session put on the account, and nothing
     * is on its way to replace it.
     *
     * @param within how long ago at most: the account can be changed elsewhere since
     */
    public static boolean justSent(byte[] sheet, SkinModel model, Duration within) {
        byte[] png = toPng(sheet);
        synchronized (LOCK) {
            return flying == null && accepted != null && accepted.same(png, model == SkinModel.SLIM)
                    && System.currentTimeMillis() - acceptedAt < within.toMillis();
        }
    }

    /** Whether this session put any skin on the account less than {@code within} ago. */
    public static boolean sentWithin(Duration within) {
        synchronized (LOCK) {
            return flying != null
                    || accepted != null && System.currentTimeMillis() - acceptedAt < within.toMillis();
        }
    }

    /** Schedules the next send for when the cooldown lets it go. */
    private static void arm(Minecraft client) {
        long wait = COOLDOWN.millisLeft(System.currentTimeMillis());
        TIMER.schedule(() -> send(client), wait, TimeUnit.MILLISECONDS);
    }

    private static void send(Minecraft client) {
        Pending next;
        synchronized (LOCK) {
            next = pending;
            pending = null;
            if (next == null) {
                armed = false;
                return;
            }
            flying = next;
        }
        try {
            // Read here and handed straight on: the token is an argument from this line to
            // the request and is held nowhere in between.
            String accessToken = GameSession.accessToken(client);
            MojangSkins.upload(accessToken, next.png(), MojangSkins.variant(next.slim()))
                    .whenComplete((nothing, failure) -> finished(client, next, failure));
        } catch (RuntimeException cause) {
            finished(client, next, cause);
        }
    }

    private static void finished(Minecraft client, Pending sent, Throwable failure) {
        long now = System.currentTimeMillis();
        boolean retry = false;
        if (failure == null) {
            COOLDOWN.lockAfterUpload(now);
        } else {
            // A refusal for going too fast is the one failure that says how long to
            // wait, and ignoring it is how a session gets limited for longer. It is also
            // the one worth trying again; the rest would only fail the same way.
            SkinUploadException refusal = refusal(failure);
            if (refusal != null && refusal.reason() == SkinUploadException.Reason.RATE_LIMITED) {
                COOLDOWN.lockUntilRetry(now, refusal.retryAfter().orElse(null));
                retry = !sent.once();
            } else {
                // The status and what threw, never the request: the log is the one place
                // the token must not reach.
                MCSkinCreatorClient.LOGGER.warn("Applying the skin to the account failed",
                        failure);
            }
        }
        boolean more;
        synchronized (LOCK) {
            flying = null;
            if (failure == null) {
                accepted = sent;
                acceptedAt = now;
            }
            if (retry && pending == null) {
                pending = sent;
            }
            more = pending != null;
            armed = more;
        }
        if (more) {
            arm(client);
        }
        // Last, so that whoever was waiting finds the state above already settled.
        if (failure == null) {
            sent.done().complete(null);
        } else if (!retry) {
            sent.done().completeExceptionally(failure);
        }
    }

    /** Mojang's refusal inside a failure, or null when it never answered one. */
    public static SkinUploadException refusal(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SkinUploadException upload) {
                return upload;
            }
        }
        return null;
    }

    /** A sheet as Mojang takes it, encoding the raw shape and leaving a PNG alone. */
    private static byte[] toPng(byte[] sheet) {
        if (Png.isPng(sheet)) {
            return sheet;
        }
        return Png.encode(sheet, FrontSprite.SKIN_SIZE, FrontSprite.SKIN_SIZE);
    }
}
