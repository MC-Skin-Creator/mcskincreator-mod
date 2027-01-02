/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.motion;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.Platform;
import fr.clixmods.mcsc.mod.account.WornSkin;
import fr.clixmods.mcsc.mod.face.FacePainter;
import fr.clixmods.mcsc.mod.face.SavedFace;
import fr.clixmods.mcsc.mod.skin.AppliedSkin;
import fr.clixmods.mcsc.mod.skin.GameSkins;
import fr.clixmods.mcsc.mod.skin.LiveSkin;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import fr.clixmods.mcsc.mod.skin.SkinPixels;
import net.minecraft.client.Minecraft;

/**
 * The moving skin of this client's player, from one launch to the next.
 *
 * <p>The account only ever holds the skin at rest: the effects stay on this computer, in one
 * file, beside the accessories. But an accessory goes on any skin and an effect goes on one:
 * if the skin was changed since, in the launcher or on another computer, painting the old one
 * back over it would be a lie. So at launch the account is asked what it wears, and the
 * effects only come back on the very pixels they were made for. The animated face, kept in
 * {@link SavedFace}, comes back with them: the account is asked once for the two.
 */
public final class WornMotion {
    private static final String FILE_NAME = "motion.json";
    private static final String WEARER = "player";

    /** The account is asked once per launch, and not at all once a skin has been applied. */
    private static volatile boolean settled;

    private WornMotion() {
    }

    /** Keeps what was just applied, or forgets the last one when {@code sheet} is null. */
    public static void remember(UUID wearer, MovingSheet sheet) {
        settled = true;
        Path file = file();
        try {
            if (sheet == null) {
                Files.deleteIfExists(file);
                return;
            }
            JsonObject json = sheet.json();
            json.addProperty(WEARER, wearer.toString());
            Files.createDirectories(file.getParent());
            Files.writeString(file, json.toString(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not write the animated skin to {}", file, cause);
        }
    }

    /**
     * Puts the effects back on, the first time the player of this client is drawn.
     *
     * <p>Called for every player on every frame: past the first time it is one read.
     */
    public static void restore(UUID drawn) {
        if (settled) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (!drawn.equals(GameSkins.localId(client))) {
            return;
        }
        settled = true;
        CompletableFuture.supplyAsync(() -> Kept.of(read(drawn), SavedFace.read(drawn))).thenAccept(kept -> {
            if (kept != null) {
                wears(drawn, kept.rest()).thenAccept(same -> {
                    if (same) {
                        client.execute(() -> wear(drawn, kept));
                    }
                });
            }
        }).exceptionally(cause -> {
            MCSkinCreatorClient.LOGGER.warn("Could not put the animated skin back on", cause);
            return null;
        });
    }

    /** What was kept of one skin: its effects, its face, or both. */
    record Kept(byte[] rest, SkinModel model, List<LiveSkin.Painter> painters) {
        /** @return null when nothing was kept */
        static Kept of(MovingSheet sheet, SavedFace.Kept face) {
            if (sheet == null) {
                return face == null ? null
                        : new Kept(face.face().still(), face.model(), FacePainter.over(List.of(), face.face()));
            }
            byte[] rest = sheet.rest();
            // Two files of two skins, should one of them not have been written: the effects win.
            boolean together = face != null && Arrays.equals(rest, face.face().still());
            return new Kept(rest, sheet.slim() ? SkinModel.SLIM : SkinModel.WIDE,
                    FacePainter.over(List.of(sheet), together ? face.face() : null));
        }
    }

    private static void wear(UUID wearer, Kept kept) {
        if (AppliedSkin.isWorn()) {
            // One was applied while the account was being asked.
            return;
        }
        try {
            AppliedSkin.wear(wearer, kept.rest(), kept.model(), kept.painters());
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not put the animated skin back on", cause);
        }
    }

    /** Whether the account wears exactly these pixels. Offline, nobody knows, so no. */
    private static CompletableFuture<Boolean> wears(UUID wearer, byte[] rest) {
        return WornSkin.address(wearer)
                .thenCompose(address -> address.isEmpty() ? CompletableFuture.completedFuture(false)
                        : WornSkin.download(address.get()).thenApply(png -> same(png, rest)))
                .exceptionally(cause -> {
                    MCSkinCreatorClient.LOGGER.info("The account's skin could not be read, so the effects stay off");
                    return false;
                });
    }

    private static boolean same(byte[] png, byte[] rest) {
        try {
            return SkinPixels.same(SkinPixels.rgba(png), SkinPixels.normalized(rest));
        } catch (IOException unreadable) {
            return false;
        }
    }

    private static MovingSheet read(UUID wearer) {
        Path file = file();
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            return wearer.toString().equals(json.get(WEARER).getAsString()) ? MovingSheet.read(json) : null;
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not read the animated skin from {}", file, cause);
            return null;
        }
    }

    private static Path file() {
        return Platform.configDir().resolve("mcskincreator").resolve(FILE_NAME);
    }
}
