/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.io.ByteArrayOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * The pixels of a skin on their way from one player to the others: 64 by 64, four bytes each,
 * and nothing else.
 *
 * <p>Not a PNG on purpose. A PNG has sizes, chunks and options, and a decoder that would run
 * on what a stranger sent. This is the pixels alone, compressed: whatever arrives either
 * inflates to exactly {@link #BYTES} bytes or is refused, and never to more.
 *
 * @param name   the SHA-256 of the pixels, which is what everyone calls it by
 * @param packed the pixels compressed, in the base64 a command takes
 */
public record SkinImage(String name, String packed) {
    public static final int BYTES = 64 * 64 * 4;
    /** What pixels that do not compress at all take, in base64. */
    static final int MOST_CHARS = (BYTES + 64) * 4 / 3 + 4;

    /** @param rgba a whole skin, straight-alpha RGBA */
    public static SkinImage of(byte[] rgba) {
        if (rgba.length != BYTES) {
            throw new IllegalArgumentException("not a 64 by 64 skin");
        }
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        try {
            deflater.setInput(rgba);
            deflater.finish();
            ByteArrayOutputStream packed = new ByteArrayOutputStream(2048);
            byte[] buffer = new byte[2048];
            while (!deflater.finished()) {
                packed.write(buffer, 0, deflater.deflate(buffer));
            }
            return new SkinImage(name(rgba), Base64.getUrlEncoder().withoutPadding().encodeToString(packed.toByteArray()));
        } finally {
            deflater.end();
        }
    }

    /** The pixels in {@code packed}, or null when it holds anything but one whole skin. */
    public static byte[] unpack(String packed) {
        if (packed.length() > MOST_CHARS) {
            return null;
        }
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(Base64.getUrlDecoder().decode(packed));
            // One byte more than a skin: room to see that there is too much, and no more.
            byte[] pixels = new byte[BYTES + 1];
            int length = 0;
            while (length < pixels.length) {
                int read = inflater.inflate(pixels, length, pixels.length - length);
                if (read == 0) {
                    break;
                }
                length += read;
            }
            return length == BYTES && inflater.finished() && inflater.getRemaining() == 0
                    ? Arrays.copyOf(pixels, BYTES) : null;
        } catch (IllegalArgumentException | DataFormatException malformed) {
            return null;
        } finally {
            inflater.end();
        }
    }

    static String name(byte[] rgba) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(rgba));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    public static boolean isName(String text) {
        return text.matches("[0-9a-f]{64}");
    }
}
