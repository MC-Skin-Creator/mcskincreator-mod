/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.scene.ScenePose;
import fr.clixmods.mcsc.mod.skin.FrontSprite;
import fr.clixmods.mcsc.mod.skin.Png;
import fr.clixmods.mcsc.mod.skin.SkinImport;
import fr.clixmods.mcsc.mod.skin.SkinImportException;

/**
 * The scenes, kept in the mod's config folder: one file per world or server, and beside them
 * one PNG per skin somebody wears.
 *
 * <p>In the config folder and not in the world's own, so a world is never touched and a
 * server's scene has somewhere to be. The skins are kept as pixels, under their fingerprint:
 * a scene comes back whatever has become of the skin in "My skins", and with no network.
 *
 * <p>Reads and writes files, so callers keep it off the client thread.
 */
public final class StudioFile {
    private static final int VERSION = 1;
    private static final String SCENE = ".json";
    private static final String SKINS = "skins";

    /** A scene as it was kept, and the pixels of every skin in it that could be read. */
    public record Kept(List<StudioActor> actors, Map<String, byte[]> skins) {
        public static final Kept NOTHING = new Kept(List.of(), Map.of());
    }

    private final Path folder;

    public StudioFile(Path folder) {
        this.folder = folder;
    }

    /** What was kept for {@code place}: nothing when there is no file, or none that can be read. */
    public Kept read(String place) {
        Path file = this.folder.resolve(place + SCENE);
        if (!Files.isRegularFile(file)) {
            return Kept.NOTHING;
        }
        try {
            List<StudioActor> actors = parse(JsonParser.parseString(
                    Files.readString(file, StandardCharsets.UTF_8)));
            Map<String, byte[]> skins = new HashMap<>();
            for (StudioActor actor : actors) {
                String skin = actor.look().skin();
                if (!skins.containsKey(skin)) {
                    byte[] pixels = skin(skin);
                    if (pixels != null) {
                        skins.put(skin, pixels);
                    }
                }
            }
            return new Kept(actors, skins);
        } catch (IOException | JsonParseException | IllegalStateException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the studio scene {}", file, cause);
            return Kept.NOTHING;
        }
    }

    private byte[] skin(String fingerprint) {
        Path file = skinFile(fingerprint);
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            return SkinImport.read(file).pixels();
        } catch (SkinImportException damaged) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the studio skin {}", file, damaged);
            return null;
        }
    }

    /**
     * Writes the scene down, or takes its file away when nobody is left in it.
     *
     * @param skins the pixels of the skins worn. One already kept is not written again: its
     *              name is what it holds
     */
    public void write(String place, List<StudioActor> actors, Map<String, byte[]> skins) throws IOException {
        Path file = this.folder.resolve(place + SCENE);
        if (actors.isEmpty()) {
            Files.deleteIfExists(file);
            return;
        }
        Files.createDirectories(this.folder.resolve(SKINS));
        for (Map.Entry<String, byte[]> skin : skins.entrySet()) {
            Path picture = skinFile(skin.getKey());
            if (!Files.exists(picture)) {
                replace(picture, Png.encode(skin.getValue(), FrontSprite.SKIN_SIZE, FrontSprite.SKIN_SIZE));
            }
        }
        replace(file, document(actors).toString().getBytes(StandardCharsets.UTF_8));
    }

    /** Beside itself and then moved, so a game that stops halfway leaves the previous version. */
    private static void replace(Path file, byte[] content) throws IOException {
        Path partial = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(partial, content);
        try {
            Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private Path skinFile(String fingerprint) {
        return this.folder.resolve(SKINS).resolve(fingerprint + ".png");
    }

    // ------------------------------------------------------------------ the document

    static JsonObject document(List<StudioActor> actors) {
        JsonArray list = new JsonArray();
        for (StudioActor actor : actors) {
            JsonObject json = new JsonObject();
            json.addProperty("id", actor.id());
            json.addProperty("name", actor.name());
            StudioActor.Spot spot = actor.spot();
            json.addProperty("dimension", spot.dimension());
            json.addProperty("x", spot.x());
            json.addProperty("y", spot.y());
            json.addProperty("z", spot.z());
            json.addProperty("yaw", spot.yaw());
            StudioActor.Stance stance = actor.stance();
            json.addProperty("pose", stance.pose().name().toLowerCase(Locale.ROOT));
            json.addProperty("animated", stance.animated());
            json.addProperty("moment", stance.moment());
            json.addProperty("head_yaw", stance.headYaw());
            json.addProperty("head_pitch", stance.headPitch());
            json.addProperty("lift", stance.lift());
            StudioActor.Look look = actor.look();
            json.addProperty("skin", look.skin());
            json.addProperty("slim", look.slim());
            json.add("equipment", look.equipment());
            list.add(json);
        }
        JsonObject document = new JsonObject();
        document.addProperty("v", VERSION);
        document.add("actors", list);
        return document;
    }

    /** The characters of a document. One that makes no sense is left out, the others stay. */
    static List<StudioActor> parse(JsonElement document) {
        List<StudioActor> actors = new ArrayList<>();
        if (document == null || !document.isJsonObject()
                || !(document.getAsJsonObject().get("actors") instanceof JsonArray list)) {
            return actors;
        }
        for (JsonElement entry : list) {
            try {
                StudioActor actor = actor(entry.getAsJsonObject());
                if (actor != null) {
                    actors.add(actor);
                }
            } catch (IllegalStateException | IllegalArgumentException | UnsupportedOperationException
                    | NullPointerException malformed) {
                MCSkinCreatorClient.LOGGER.warn("Leaving a character out of the studio scene", malformed);
            }
        }
        return actors;
    }

    private static StudioActor actor(JsonObject json) {
        double x = json.get("x").getAsDouble();
        double y = json.get("y").getAsDouble();
        double z = json.get("z").getAsDouble();
        String skin = json.get("skin").getAsString();
        // The fingerprint becomes a file's name, so it is a fingerprint or it is nothing.
        if (!Double.isFinite(x + y + z) || !skin.matches("[0-9a-f]{64}")) {
            return null;
        }
        return new StudioActor(json.get("id").getAsString(), json.get("name").getAsString(),
                new StudioActor.Spot(json.get("dimension").getAsString(), x, y, z, number(json, "yaw")),
                new StudioActor.Stance(
                        ScenePose.valueOf(json.get("pose").getAsString().toUpperCase(Locale.ROOT)),
                        json.get("animated").getAsBoolean(), number(json, "moment"),
                        number(json, "head_yaw"), number(json, "head_pitch"), number(json, "lift")),
                new StudioActor.Look(skin, json.get("slim").getAsBoolean(),
                        json.get("equipment") instanceof JsonObject worn ? worn : new JsonObject()));
    }

    private static float number(JsonObject json, String key) {
        float value = json.get(key).getAsFloat();
        if (!Float.isFinite(value)) {
            throw new IllegalArgumentException(key + " is not a number");
        }
        return value;
    }
}
