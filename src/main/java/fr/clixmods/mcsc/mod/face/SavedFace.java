/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.face;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.account.WornSkin;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import fr.clixmods.mcsc.mod.skin.SkinPixels;
import net.minecraft.client.Minecraft;

/**
 * The applied skin's face, kept on this computer from one session to the next.
 *
 * <p>The account only has the sheet at rest: what moves it is the layers it was made of, which
 * nothing but this client knows. They are written down when a skin is applied, and read back the
 * first time the player is drawn in a later session.
 *
 * <p>By then the account may wear something else, put on from the website or the launcher.
 * So the face only comes back on the very skin it was drawn for, once the account has said what
 * it wears; not knowing leaves the game's own answer alone.
 */
public final class SavedFace {
    private static final String FILE_NAME = "face.json";
    private static final String WEARER = "player";
    private static final String SLIM = "slim";

    private static boolean loaded;
    private static UUID wearer;
    private static JsonObject saved;

    private SavedFace() {
    }

    /** Remembers the face of the skin just applied, or that it has none. */
    public static synchronized void save(UUID id, SkinModel model, AnimatedFace face) {
        // What this session applied is the truth from now on, not what an older one left.
        loaded = true;
        wearer = null;
        saved = null;
        Path file = file();
        try {
            if (face == null) {
                Files.deleteIfExists(file);
                return;
            }
            JsonObject json = face.write();
            json.addProperty(WEARER, id.toString());
            json.addProperty(SLIM, model == SkinModel.SLIM);
            Files.createDirectories(file.getParent());
            Files.writeString(file, json.toString(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not write the animated face to {}", file, cause);
        }
    }

    /**
     * Gives {@code put} the face saved for {@code id}, if the account still wears its skin.
     *
     * <p>Asked about every player drawn, so everything but the first question is a comparison.
     * {@code put} is called on the client thread, later, or never.
     */
    public static synchronized void restore(UUID id, BiConsumer<AnimatedFace, SkinModel> put) {
        if (!loaded) {
            load();
        }
        if (wearer == null || !wearer.equals(id)) {
            return;
        }
        JsonObject json = saved;
        wearer = null;
        saved = null;
        WornSkin.address(id).thenCompose(address -> address.isEmpty()
                ? CompletableFuture.completedFuture((byte[]) null)
                : WornSkin.download(address.get())).whenComplete((png, failure) ->
                Minecraft.getInstance().execute(() -> {
                    if (failure != null) {
                        MCSkinCreatorClient.LOGGER.warn("The face stays still: the account's skin could not be read",
                                failure);
                    } else if (png != null) {
                        putBack(json, png, put);
                    }
                }));
    }

    private static void putBack(JsonObject json, byte[] png, BiConsumer<AnimatedFace, SkinModel> put) {
        try {
            AnimatedFace face = AnimatedFace.read(json);
            if (face != null && SkinPixels.same(SkinPixels.rgba(png), face.still())) {
                put.accept(face, json.get(SLIM).getAsBoolean() ? SkinModel.SLIM : SkinModel.WIDE);
            }
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Unreadable animated face in {}", file(), cause);
        }
    }

    private static void load() {
        loaded = true;
        Path file = file();
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            wearer = UUID.fromString(json.get(WEARER).getAsString());
            saved = json;
        } catch (IOException | JsonParseException | IllegalStateException | IllegalArgumentException
                | NullPointerException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the animated face from {}", file, cause);
        }
    }

    private static Path file() {
        return Platform.configDir().resolve("mcskincreator").resolve(FILE_NAME);
    }
}
