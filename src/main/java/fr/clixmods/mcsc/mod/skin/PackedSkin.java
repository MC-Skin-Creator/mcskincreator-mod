/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * One element's 64x64 skin, kept compressed.
 *
 * <p>The library is some six thousand of these buffers, 16 KB each, and the models
 * window needs a piece of every category: held as they are, that is a hundred megabytes
 * of the game's heap. An element is mostly transparent, so compressed they are a few.
 * Unpacking one takes microseconds, and only the handful on the model or being blended
 * is ever wanted at a time.
 *
 * <p>Never written to once packed, so the same object is the same pixels.
 */
public final class PackedSkin {
    private final byte[] packed;
    private final int length;

    private PackedSkin(byte[] packed, int length) {
        this.packed = packed;
        this.length = length;
    }

    public static PackedSkin of(byte[] buffer) {
        return of(List.of(buffer)).get(0);
    }

    /** Packs a whole atlas with one compressor, whose native memory costs more than a buffer. */
    public static List<PackedSkin> of(List<byte[]> buffers) {
        Deflater deflater = new Deflater(Deflater.BEST_SPEED, true);
        try {
            List<PackedSkin> skins = new ArrayList<>(buffers.size());
            byte[] chunk = new byte[4096];
            for (byte[] buffer : buffers) {
                ByteArrayOutputStream out = new ByteArrayOutputStream(1024);
                deflater.reset();
                deflater.setInput(buffer);
                deflater.finish();
                while (!deflater.finished()) {
                    out.write(chunk, 0, deflater.deflate(chunk));
                }
                skins.add(new PackedSkin(out.toByteArray(), buffer.length));
            }
            return List.copyOf(skins);
        } finally {
            deflater.end();
        }
    }

    /** The pixels, as RGBA, in an array of the caller's own. */
    public byte[] unpack() {
        Inflater inflater = new Inflater(true);
        try {
            // A raw stream may need one byte past its end, which zlib asks for.
            inflater.setInput(Arrays.copyOf(this.packed, this.packed.length + 1));
            byte[] buffer = new byte[this.length];
            int read = 0;
            while (read < buffer.length) {
                int count = inflater.inflate(buffer, read, buffer.length - read);
                if (count == 0) {
                    throw new IllegalStateException("a packed skin ended early");
                }
                read += count;
            }
            return buffer;
        } catch (DataFormatException impossible) {
            throw new IllegalStateException("a packed skin does not unpack", impossible);
        } finally {
            inflater.end();
        }
    }

    /** What it takes in memory, compressed. */
    int packedLength() {
        return this.packed.length;
    }
}
