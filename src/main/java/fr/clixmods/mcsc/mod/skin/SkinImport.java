/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.List;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;

import fr.clixmods.mcsc.engine.Composition;
import fr.clixmods.mcsc.engine.Model;

/**
 * A skin made elsewhere, brought to the one shape the editor works in: 64x64, straight
 * RGBA.
 *
 * <p>The rules are the site's own import, reproduced so that a file gives the same pixels
 * in both places. Accepted: 64x64, 64x32, and whole multiples of either. An "HD" skin is
 * nearly always a nearest-neighbour enlargement, which taking one texel in {@code n} gives
 * back exactly; anything else is refused rather than squashed. A 64x32 skin has no left
 * arm and no left leg, the game having mirrored the right ones, so they are painted from
 * those.
 *
 * <p>Decoded with the JDK, as the server does, rather than with the game's
 * {@code NativeImage}: the size is read from the header before a single pixel is
 * allocated, an oddly encoded PNG comes out in the same colours, and none of it needs a
 * running game. No network and no disk cache: what is read stays in memory.
 */
public final class SkinImport {
    /** The largest side decoded: sixteen times a skin. Past it the header alone refuses. */
    public static final int MAX_SIDE = 1024;

    /** The heaviest file read. An enlarged skin compresses to some tens of kilobytes. */
    public static final int MAX_BYTES = 512 * 1024;

    private static final int SIDE = Model.SIZE;
    /** Rows of the old format, which stops above the left limbs. */
    private static final int LEGACY_ROWS = 32;
    /** At this alpha or above, the game counts a texel of an old skin as solid. */
    private static final int SOLID_ALPHA = 128;

    /**
     * A skin that was read.
     *
     * @param pixels {@link Composite#BYTES} of RGBA, whatever the file's size was
     * @param width  the file's own width
     * @param height the file's own height
     */
    public record Texture(byte[] pixels, int width, int height) {
        /** Whether the file was larger than a skin, and so reduced. */
        public boolean reduced() {
            return this.width > SIDE;
        }

        /** Whether the file was in the old format, half as high as it is wide. */
        public boolean legacy() {
            return this.height * 2 == this.width;
        }
    }

    private SkinImport() {
    }

    public static Texture read(Path file) throws SkinImportException {
        byte[] bytes;
        try (InputStream in = Files.newInputStream(file)) {
            // One byte past the limit is enough to know, whatever the file weighs.
            bytes = in.readNBytes(MAX_BYTES + 1);
        } catch (IOException cause) {
            throw SkinImportException.unreadable(cause);
        }
        return read(bytes);
    }

    public static Texture read(byte[] file) throws SkinImportException {
        if (file.length > MAX_BYTES) {
            throw SkinImportException.tooHeavy();
        }
        BufferedImage image = decode(file);
        int width = image.getWidth();
        int height = image.getHeight();
        boolean legacy = height * 2 == width;
        byte[] pixels = sample(image, width / SIDE, legacy ? LEGACY_ROWS : SIDE);
        if (legacy) {
            unfold(pixels);
        }
        return new Texture(pixels, width, height);
    }

    private static boolean isSkinSize(int width, int height) {
        return width >= SIDE && width <= MAX_SIDE && width % SIDE == 0
                && (height == width || height * 2 == width);
    }

    /** Decodes the image once its header has said it is the size of a skin. */
    private static BufferedImage decode(byte[] file) throws SkinImportException {
        try (ImageInputStream in = new MemoryCacheImageInputStream(new ByteArrayInputStream(file))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                throw SkinImportException.unreadable(null);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (!isSkinSize(width, height)) {
                    throw SkinImportException.size(width, height);
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException cause) {
            // A damaged file can fail either way, depending on where the damage is.
            throw SkinImportException.unreadable(cause);
        }
    }

    /** One texel in {@code factor}, both ways, unfiltered. */
    private static byte[] sample(BufferedImage image, int factor, int rows) {
        byte[] pixels = new byte[Composition.BYTES];
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < SIDE; x++) {
                int argb = image.getRGB(x * factor, y * factor);
                int offset = offset(x, y);
                pixels[offset] = (byte) (argb >>> 16);
                pixels[offset + 1] = (byte) (argb >>> 8);
                pixels[offset + 2] = (byte) argb;
                pixels[offset + 3] = (byte) (argb >>> 24);
            }
        }
        return pixels;
    }

    /**
     * Completes, in place, a 64x64 buffer whose upper half holds a 64x32 skin: the left
     * arm and leg are the right ones mirrored, face by face.
     *
     * <p>And the head's outer layer, when it is solid all over, does not count: many skins
     * of that time filled it with black, which the game erases.
     */
    public static void unfold(byte[] pixels) {
        if (solidHat(pixels)) {
            for (int y = 0; y < 16; y++) {
                for (int x = 32; x < SIDE; x++) {
                    pixels[offset(x, y) + 3] = 0;
                }
            }
        }
        for (String part : List.of("armL", "legL")) {
            for (String face : Model.FACES) {
                Model.Rect rect = Model.faceRect(part, face, "base", false);
                for (int y = rect.y(); y < rect.y() + rect.h(); y++) {
                    for (int x = rect.x(); x < rect.x() + rect.w(); x++) {
                        int[] source = Model.mirrorTexel(x, y, false);
                        if (source != null) {
                            System.arraycopy(pixels, offset(source[0], source[1]),
                                    pixels, offset(x, y), 4);
                        }
                    }
                }
            }
        }
    }

    private static boolean solidHat(byte[] pixels) {
        for (int y = 0; y < 16; y++) {
            for (int x = 32; x < SIDE; x++) {
                if ((pixels[offset(x, y) + 3] & 0xFF) < SOLID_ALPHA) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * The model a skin was drawn for, guessed as the site guesses it: a file does not say.
     * The two columns at the back of the right arm that only four pixel arms reach are empty
     * on a slim skin.
     */
    public static SkinModel modelOf(byte[] pixels) {
        for (int y = 20; y < 32; y++) {
            if (pixels[offset(54, y) + 3] != 0 || pixels[offset(55, y) + 3] != 0) {
                return SkinModel.WIDE;
            }
        }
        return SkinModel.SLIM;
    }

    private static int offset(int x, int y) {
        return (y * SIDE + x) * 4;
    }
}
