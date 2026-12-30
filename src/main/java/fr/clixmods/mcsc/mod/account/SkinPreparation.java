/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.account;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionException;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.server.SignedSkin;
import fr.clixmods.mcsc.mod.server.SkinParts;
import fr.clixmods.mcsc.mod.server.SkinRequest;
import fr.clixmods.mcsc.mod.skin.AppliedSkin;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import fr.clixmods.mcsc.mod.skin.SkinPixels;
import net.minecraft.client.Minecraft;

/**
 * Has Mojang sign the skins of the rules, once, so that a server can show them later.
 *
 * <p>Mojang signs what an account wears and nothing else. So each skin is put on the account,
 * its signed property is read from the public profile, and the skin the account had is put
 * back at the end - whether the rest went well, failed or was stopped. This is the one thing
 * in the mod that changes the account several times for one press, and it never starts
 * without that press: the window says what will happen, and for how long.
 *
 * <p>The skin to put back is on disk before anything is sent, see {@link OriginalSkin}. When
 * it could not be put back, {@link #unfinished} says so until it is.
 */
public final class SkinPreparation {
    public enum Stage { IDLE, PREPARING, PUTTING_BACK }

    /** Why the last one ended early. */
    public enum Problem { NONE, DEFAULT_SKIN, SESSION_EXPIRED, FAILED }

    /** @param done how many skins are signed, out of {@code total} */
    public record State(Stage stage, int done, int total, Problem problem) {
        static final State NOTHING = new State(Stage.IDLE, 0, 0, Problem.NONE);
    }

    /** A skin to have signed: what it looks like, see {@link #look}, and its pixels. */
    public record Wanted(String look, byte[] sheet, SkinModel model) {
    }

    /** Mojang can hand out the old profile for a moment after a change. In seconds. */
    private static final int[] WAITS = {1, 3, 5, 10, 20, 40, 60, 60};
    private static final int ATTEMPTS = 3;

    private static volatile State state = State.NOTHING;
    private static volatile boolean stopping;

    /** Raised to leave the skins still to do, and go straight to putting the original back. */
    private static final class StoppedException extends Exception {
        private static final long serialVersionUID = 1L;
    }

    private static final class DefaultSkinException extends Exception {
        private static final long serialVersionUID = 1L;
    }

    private SkinPreparation() {
    }

    public static State state() {
        return state;
    }

    public static boolean running() {
        return state.stage() != Stage.IDLE;
    }

    /** Whether the account still wears a skin of the rules, for want of having been given its own back. */
    public static boolean unfinished() {
        return !running() && Files.isRegularFile(file());
    }

    /** What tells two skins apart: the pixels that show, and the arms. */
    public static String look(byte[] rgba, SkinModel model) {
        return SkinPixels.fingerprint(rgba) + (model.slim() ? "-slim" : "-classic");
    }

    private static Path file() {
        return Platform.configDir().resolve("mcskincreator").resolve(OriginalSkin.FILE_NAME);
    }

    /** Starts, and returns at once. Does nothing while one is running. */
    public static synchronized void start(Minecraft client, List<Wanted> skins) {
        if (running() || !AccountSkin.available(client)) {
            return;
        }
        launch(client, List.copyOf(skins));
    }

    /** Puts the account's own skin back, after a game that stopped before it was done. */
    public static synchronized void putBack(Minecraft client) {
        start(client, List.of());
    }

    /** Leaves out the skins still to do. The account's own is put back all the same. */
    public static void stop() {
        stopping = true;
    }

    /**
     * The player applied a skin: it takes the place of the one to put back.
     *
     * @return whether this will send it; otherwise it is for the caller to send
     */
    static synchronized boolean takesOver(Minecraft client, byte[] png, boolean slim) {
        try {
            if (running()) {
                new OriginalSkin(client.getUser().getProfileId(), png, slim).write(file());
                stopping = true;
                return true;
            }
            // The account is about to wear what the player wants: nothing to put back any more.
            Files.deleteIfExists(file());
        } catch (IOException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not keep the applied skin to put it on last", cause);
        }
        return false;
    }

    private static void launch(Minecraft client, List<Wanted> skins) {
        stopping = false;
        state = new State(skins.isEmpty() ? Stage.PUTTING_BACK : Stage.PREPARING, 0, skins.size(), Problem.NONE);
        Thread thread = new Thread(() -> run(client, skins), "mcskincreator-signing");
        thread.setDaemon(true);
        thread.start();
    }

    // ------------------------------------------------------------------ on a thread of its own

    private static void run(Minecraft client, List<Wanted> skins) {
        Problem problem = Problem.NONE;
        try {
            if (!skins.isEmpty()) {
                prepare(client, skins);
            }
        } catch (StoppedException stopped) {
            MCSkinCreatorClient.LOGGER.info("Stopped having the automatic skins signed");
        } catch (DefaultSkinException none) {
            problem = Problem.DEFAULT_SKIN;
        } catch (IOException | InterruptedException | RuntimeException failure) {
            problem = problem(failure);
            MCSkinCreatorClient.LOGGER.warn("Having the automatic skins signed failed", failure);
        }
        while (true) {
            boolean failed = false;
            try {
                putBackNow(client);
            } catch (IOException | InterruptedException | RuntimeException failure) {
                failed = true;
                problem = problem(failure);
                MCSkinCreatorClient.LOGGER.warn("The account's own skin could not be put back", failure);
            }
            synchronized (SkinPreparation.class) {
                // A skin applied since then left its file, and was told it would be sent.
                if (failed || !Files.isRegularFile(file())) {
                    state = new State(Stage.IDLE, state.done(), state.total(), problem);
                    return;
                }
            }
        }
    }

    private static Problem problem(Throwable failure) {
        SkinUploadException refusal = AccountSkin.refusal(failure);
        return refusal != null && refusal.reason() == SkinUploadException.Reason.SESSION_EXPIRED
                ? Problem.SESSION_EXPIRED : Problem.FAILED;
    }

    private static void prepare(Minecraft client, List<Wanted> skins)
            throws IOException, InterruptedException, StoppedException, DefaultSkinException {
        UUID account = client.getUser().getProfileId();
        SkinParts.Signed worn = signed(account);
        SignedSkin original = worn == null ? null : SignedSkin.read(worn.value());
        if (original == null) {
            throw new IOException("the account's profile could not be read");
        }
        String wornLook = null;
        // One left from last time is the real one: the account wears a skin of the rules.
        if (OriginalSkin.read(file()) == null) {
            if (original.texture() == null) {
                // Nothing to send back: a default skin is not a picture of the account's.
                throw new DefaultSkinException();
            }
            byte[] png = WornSkin.download("https://textures.minecraft.net/texture/" + original.texture()).join();
            byte[] rgba = SkinPixels.rgba(png);
            wornLook = rgba == null ? null : look(rgba, original.model());
            new OriginalSkin(account, png, original.model().slim()).write(file());
        }

        int done = 0;
        for (Wanted skin : skins) {
            if (skin.look().equals(wornLook)) {
                SignedSkins.get().put(skin.look(), worn);
            } else {
                byte[] png = AccountSkin.toPng(skin.sheet());
                SkinRequest name = new SkinRequest(send(client, png, skin.model().slim(), true)
                        .orElseThrow(() -> new IOException("Mojang did not name the skin it took")), skin.model());
                SignedSkins.get().put(skin.look(), waitFor(account, name));
            }
            done++;
            state = new State(Stage.PREPARING, done, skins.size(), Problem.NONE);
        }
    }

    private static void putBackNow(Minecraft client) throws IOException, InterruptedException {
        OriginalSkin original = OriginalSkin.read(file());
        if (original == null) {
            return;
        }
        if (!original.account().equals(client.getUser().getProfileId())) {
            throw new IOException("the skin to put back belongs to another account");
        }
        state = new State(Stage.PUTTING_BACK, state.done(), state.total(), Problem.NONE);
        Optional<String> texture;
        try {
            texture = send(client, original.png(), original.slim(), false);
        } catch (StoppedException impossible) {
            throw new IllegalStateException(impossible);
        }
        synchronized (SkinPreparation.class) {
            OriginalSkin now = OriginalSkin.read(file());
            if (now != null && !Arrays.equals(now.png(), original.png())) {
                return;   // another one was applied while this one was going up: the caller sends it
            }
            Files.deleteIfExists(file());
        }
        // It may be another than before, or the player may have joined with one of the rules'.
        SkinModel model = original.slim() ? SkinModel.SLIM : SkinModel.WIDE;
        ServerNotice.accepted(client, texture.orElse(null), model);
        byte[] rgba = SkinPixels.rgba(original.png());
        if (rgba != null) {
            client.execute(() -> wear(original.account(), rgba, model));
        }
    }

    private static void wear(UUID account, byte[] rgba, SkinModel model) {
        try {
            AppliedSkin.wear(account, rgba, model);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Wearing the skin put back failed", cause);
        }
    }

    /** Sends one skin once the cooldown allows, and again when Mojang says to wait. */
    private static Optional<String> send(Minecraft client, byte[] png, boolean slim, boolean stoppable)
            throws InterruptedException, StoppedException {
        for (int attempt = 1; ; attempt++) {
            pause(AccountSkin.cooldownLeft(), stoppable);
            try {
                return AccountSkin.uploadNow(client, png, slim).join();
            } catch (CompletionException failure) {
                SkinUploadException refusal = AccountSkin.refusal(failure);
                if (attempt >= ATTEMPTS || refusal == null
                        || refusal.reason() != SkinUploadException.Reason.RATE_LIMITED) {
                    throw failure;
                }
            }
        }
    }

    /** The signed property, once the profile shows {@code name}. */
    private static SkinParts.Signed waitFor(UUID account, SkinRequest name)
            throws IOException, InterruptedException, StoppedException {
        for (int wait : WAITS) {
            pause(wait * 1000L, true);
            SkinParts.Signed signed = signed(account);
            SignedSkin skin = signed == null ? null : SignedSkin.read(signed.value());
            if (skin != null && skin.answers(name)) {
                SkinParts.split(signed);   // refused here rather than on every server
                return signed;
            }
        }
        throw new IOException("Mojang went on handing out the old profile");
    }

    private static void pause(long millis, boolean stoppable) throws InterruptedException, StoppedException {
        long until = System.currentTimeMillis() + millis;
        do {
            if (stoppable && stopping) {
                throw new StoppedException();
            }
            Thread.sleep(Math.max(0, Math.min(250, until - System.currentTimeMillis())));
        } while (System.currentTimeMillis() < until);
    }

    // ------------------------------------------------------------------ the public profile

    /** The account's property as Mojang signs it now, or null for a profile without one. */
    private static SkinParts.Signed signed(UUID account) {
        return signed(WornSkin.signedProfile(account).join());
    }

    static SkinParts.Signed signed(String profile) {
        try {
            JsonArray properties = JsonParser.parseString(profile).getAsJsonObject().getAsJsonArray("properties");
            for (JsonElement element : properties) {
                JsonObject property = element.getAsJsonObject();
                if ("textures".equals(property.get("name").getAsString()) && property.has("signature")) {
                    return new SkinParts.Signed(property.get("value").getAsString(),
                            property.get("signature").getAsString());
                }
            }
        } catch (RuntimeException malformed) {
            MCSkinCreatorClient.LOGGER.warn("Unreadable profile from the session server", malformed);
        }
        return null;
    }
}
