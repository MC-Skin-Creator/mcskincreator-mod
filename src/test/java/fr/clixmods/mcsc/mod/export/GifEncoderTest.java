/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;

import org.junit.jupiter.api.Test;

/** The GIFs, against the site's bytes and against a reader that is not ours. */
class GifEncoderTest {
    /** What a reader found in a GIF. */
    record Read(List<BufferedImage> frames, List<Integer> delays, boolean endless) {
        static Read of(byte[] gif) throws IOException {
            ImageReader reader = ImageIO.getImageReadersByFormatName("gif").next();
            try (ImageInputStream stream = ImageIO.createImageInputStream(new ByteArrayInputStream(gif))) {
                reader.setInput(stream);
                List<BufferedImage> frames = new ArrayList<>();
                List<Integer> delays = new ArrayList<>();
                boolean endless = false;
                for (int index = 0; index < reader.getNumImages(true); index++) {
                    frames.add(reader.read(index));
                    IIOMetadataNode root = (IIOMetadataNode) reader.getImageMetadata(index)
                            .getAsTree("javax_imageio_gif_image_1.0");
                    IIOMetadataNode control = (IIOMetadataNode) root
                            .getElementsByTagName("GraphicControlExtension").item(0);
                    delays.add(Integer.parseInt(control.getAttribute("delayTime")));
                    IIOMetadataNode loop = (IIOMetadataNode) root
                            .getElementsByTagName("ApplicationExtension").item(0);
                    if (loop != null) {
                        byte[] data = (byte[]) loop.getUserObject();
                        endless = data[0] == 1 && data[1] == 0 && data[2] == 0;
                    }
                }
                return new Read(frames, delays, endless);
            } finally {
                reader.dispose();
            }
        }
    }

    static byte[] encode(int width, int height, int delay, boolean transparent, int count,
                         IntFunction<Picture> frames) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new GifEncoder(width, height, delay, transparent).write(out, count, frames);
        return out.toByteArray();
    }

    /** Noise in far more colours than a palette holds, moved along at each frame. */
    private static Picture noise(int frame) {
        byte[] skin = SiteExports.skin();
        Picture picture = new Picture(64, 64);
        for (int pixel = 0; pixel < picture.argb().length; pixel++) {
            int at = (pixel + frame * 64) * 4 % skin.length;
            picture.argb()[pixel] = (skin[at + 3] & 0xFF) << 24 | (skin[at] & 0xFF) << 16
                    | (skin[at + 1] & 0xFF) << 8 | skin[at + 2] & 0xFF;
        }
        return picture;
    }

    @Test
    void writesTheSitesOwnBytes() throws IOException {
        for (String[] line : SiteExports.lines("gif")) {
            var digest = SiteExports.digest();
            digest.update(encode(64, 64, 7, "transparent".equals(line[3]), 3, GifEncoderTest::noise));
            assertEquals(line[5], SiteExports.hex(digest), line[3]);
        }
    }

    @Test
    void comesBackPixelForPixelWhenItsColoursFitThePalette() throws IOException {
        // Large enough to fill the code table many times over, which is where a slip in
        // the width of a code shows.
        IntFunction<Picture> frames = frame -> {
            Picture picture = new Picture(300, 200);
            int seed = frame + 1;
            for (int pixel = 0; pixel < picture.argb().length; pixel++) {
                seed = seed * 1103515245 + 12345;
                int value = seed >>> 16 & 0x7F;
                picture.argb()[pixel] = value == 0 ? 0 : 0xFF000000 | value << 17 | value << 8 | frame;
            }
            return picture;
        };
        Read read = Read.of(encode(300, 200, 7, true, 2, frames));

        assertEquals(2, read.frames().size());
        assertEquals(List.of(7, 7), read.delays());
        assertTrue(read.endless());
        for (int frame = 0; frame < 2; frame++) {
            Picture expected = frames.apply(frame);
            BufferedImage image = read.frames().get(frame);
            assertEquals(300, image.getWidth());
            assertEquals(200, image.getHeight());
            for (int y = 0; y < 200; y++) {
                for (int x = 0; x < 300; x++) {
                    int wanted = expected.at(x, y);
                    int got = image.getRGB(x, y);
                    assertEquals(wanted >>> 24, got >>> 24, "alpha at " + x + "," + y);
                    if (wanted != 0) {
                        assertEquals(wanted, got, "colour at " + x + "," + y);
                    }
                }
            }
        }
    }

    @Test
    void anOpaqueGifHasNoHole() throws IOException {
        Read read = Read.of(encode(64, 64, 5, false, 3, GifEncoderTest::noise));
        for (BufferedImage frame : read.frames()) {
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    assertEquals(0xFF, frame.getRGB(x, y) >>> 24);
                }
            }
        }
    }
}
