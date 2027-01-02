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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/**
 * The applied skin's face, kept on this computer from one session to the next.
 *
 * <p>The account only has the sheet at rest: what moves it is the layers it was made of, which
 * nothing but this client knows. Putting it back on is {@code WornMotion}'s, which asks the
 * account once for the face and the effects.
 */
public final class SavedFace {
    private static final String FILE_NAME = "face.json";
    private static final String WEARER = "player";
    private static final String SLIM = "slim";

    /** A face as it was kept, and the model its skin was applied with. */
    public record Kept(AnimatedFace face, SkinModel model) {
    }

    private SavedFace() {
    }

    /** Remembers the face of the skin just applied, or that it has none. */
    public static void save(UUID id, SkinModel model, AnimatedFace face) {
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

    /** The face kept for {@code wearer}, or null when there is none. */
    public static Kept read(UUID wearer) {
        Path file = file();
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!wearer.toString().equals(json.get(WEARER).getAsString())) {
                return null;
            }
            AnimatedFace face = AnimatedFace.read(json);
            return face == null ? null
                    : new Kept(face, json.get(SLIM).getAsBoolean() ? SkinModel.SLIM : SkinModel.WIDE);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the animated face from {}", file, cause);
            return null;
        }
    }

    private static Path file() {
        return Platform.configDir().resolve("mcskincreator").resolve(FILE_NAME);
    }
}
