/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/**
 * What the site makes of a made-up skin, written down once by running its own
 * {@code engine/avatar.ts} and {@code engine/gif.ts}: a digest per figure and per GIF, and
 * the camera of each avatar seen from an angle.
 *
 * <p>The skin is noise from a seed, so a texel read from the wrong place cannot pass for
 * the right one, and both sides can make it without a file in between.
 */
final class SiteExports {
    private SiteExports() {
    }

    static byte[] skin() {
        byte[] skin = new byte[64 * 64 * 4];
        int seed = 20261228;
        for (int index = 0; index < skin.length; index++) {
            seed = seed * 1103515245 + 12345;
            skin[index] = (byte) (seed >>> 16);
        }
        for (int index = 3; index < skin.length; index += 4) {
            int alpha = skin[index] & 0xFF;
            skin[index] = (byte) (alpha < 64 ? 0 : alpha < 160 ? 255 : alpha);
        }
        return skin;
    }

    /** A plain skin: every part opaque in one colour, nothing in the outer layer. */
    static SkinSheet plain(boolean slim) {
        byte[] skin = new byte[64 * 64 * 4];
        SkinSheet sheet = new SkinSheet(skin, slim);
        for (SkinSheet.Part part : SkinSheet.Part.values()) {
            for (SkinSheet.Face face : SkinSheet.Face.values()) {
                var rect = sheet.rect(part, face, false);
                for (int y = rect.y(); y < rect.y() + rect.h(); y++) {
                    for (int x = rect.x(); x < rect.x() + rect.w(); x++) {
                        int offset = (y * 64 + x) * 4;
                        skin[offset] = (byte) (40 + part.ordinal() * 40);
                        skin[offset + 1] = (byte) 200;
                        skin[offset + 2] = (byte) (40 + face.ordinal() * 40);
                        skin[offset + 3] = (byte) 255;
                    }
                }
            }
        }
        return new SkinSheet(skin, slim);
    }

    /** The lines whose first word is {@code kind}, split on spaces. */
    static List<String[]> lines(String kind) {
        try (InputStream stream = SiteExports.class.getResourceAsStream("/site-exports.txt")) {
            return new String(stream.readAllBytes(), StandardCharsets.US_ASCII).lines()
                    .map(line -> line.split(" ")).filter(line -> line[0].equals(kind)).toList();
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    static MessageDigest digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    static String hex(MessageDigest digest) {
        return HexFormat.of().formatHex(digest.digest());
    }
}
