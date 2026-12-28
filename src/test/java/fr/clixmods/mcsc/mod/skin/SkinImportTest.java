/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * What a file becomes on the way in, against the rules of the site's own import: the sizes
 * taken, the enlargements undone, the old format completed, and everything else refused.
 */
class SkinImportTest {
    /** Every texel its own colour, so one read from the wrong place shows. */
    private static int[] texel(int x, int y) {
        return new int[] {x * 3 + 1, y * 3 + 2, (x * 7 + y * 13) & 0xFF, 255};
    }

    /** An image of {@code width} by {@code height}, each texel a square of {@code factor}. */
    private static byte[] image(int width, int height, int factor) {
        byte[] rgba = new byte[width * height * 4];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int[] color = texel(x / factor, y / factor);
                for (int channel = 0; channel < 4; channel++) {
                    rgba[(y * width + x) * 4 + channel] = (byte) color[channel];
                }
            }
        }
        return rgba;
    }

    private static byte[] png(int width, int height, int factor) {
        return Png.encode(image(width, height, factor), width, height);
    }

    private static int[] at(byte[] pixels, int x, int y) {
        int offset = (y * 64 + x) * 4;
        return new int[] {pixels[offset] & 0xFF, pixels[offset + 1] & 0xFF,
            pixels[offset + 2] & 0xFF, pixels[offset + 3] & 0xFF};
    }

    private static SkinImportException refused(byte[] file) {
        return assertThrows(SkinImportException.class, () -> SkinImport.read(file));
    }

    @Test
    void aSkinOfTheRightSizeComesInAsItIs() throws SkinImportException {
        byte[] rgba = image(64, 64, 1);
        // A colour under alpha 0 and a half-seen one: neither is rounded on the way.
        rgba[3] = 0;
        rgba[7] = 100;

        SkinImport.Texture texture = SkinImport.read(Png.encode(rgba, 64, 64));

        assertArrayEquals(rgba, texture.pixels());
        assertFalse(texture.reduced());
        assertFalse(texture.legacy());
    }

    @ParameterizedTest
    @CsvSource({"2", "3", "16"})
    void anEnlargedSkinGivesBackTheOriginal(int factor) throws SkinImportException {
        SkinImport.Texture texture = SkinImport.read(png(64 * factor, 64 * factor, factor));

        assertArrayEquals(image(64, 64, 1), texture.pixels());
        assertTrue(texture.reduced());
    }

    @Test
    void anOldSkinHasItsLeftLimbsMirroredFromTheRight() throws SkinImportException {
        SkinImport.Texture texture = SkinImport.read(png(64, 32, 1));
        byte[] pixels = texture.pixels();

        assertTrue(texture.legacy());
        assertArrayEquals(texel(20, 10), at(pixels, 20, 10), "the upper half is untouched");
        // Front of the right arm, 44 to 47: the left arm's front, 36 to 39, runs backwards.
        assertArrayEquals(texel(47, 20), at(pixels, 36, 52));
        assertArrayEquals(texel(44, 31), at(pixels, 39, 63));
        // The sides trade places and keep their direction: outside stays outside.
        assertArrayEquals(texel(40, 20), at(pixels, 40, 52));
        assertArrayEquals(texel(48, 20), at(pixels, 32, 52));
        // The leg's front, 4 to 7, becomes 20 to 23.
        assertArrayEquals(texel(7, 20), at(pixels, 20, 52));
        // The outer layers of the lower half did not exist.
        assertArrayEquals(new int[] {0, 0, 0, 0}, at(pixels, 4, 40));
        assertArrayEquals(new int[] {0, 0, 0, 0}, at(pixels, 52, 52));
    }

    @Test
    void anEnlargedOldSkinIsReducedThenUnfolded() throws SkinImportException {
        assertArrayEquals(SkinImport.read(png(64, 32, 1)).pixels(),
                SkinImport.read(png(256, 128, 4)).pixels());
    }

    @Test
    void aSolidHatOnAnOldSkinIsErased() throws SkinImportException {
        byte[] pixels = SkinImport.read(png(64, 32, 1)).pixels();

        assertEquals(0, at(pixels, 32, 0)[3]);
        assertEquals(0, at(pixels, 63, 15)[3]);
        assertEquals(255, at(pixels, 31, 15)[3], "the head itself stays");
    }

    @Test
    void aHatWithOneSeeThroughTexelIsAHat() throws SkinImportException {
        byte[] rgba = image(64, 32, 1);
        rgba[(5 * 64 + 40) * 4 + 3] = 127;

        byte[] pixels = SkinImport.read(Png.encode(rgba, 64, 32)).pixels();

        assertEquals(255, at(pixels, 32, 0)[3]);
        assertEquals(127, at(pixels, 40, 5)[3]);
    }

    @Test
    void aSolidHatOnANewSkinIsKept() throws SkinImportException {
        assertEquals(255, at(SkinImport.read(png(64, 64, 1)).pixels(), 32, 0)[3]);
    }

    @ParameterizedTest
    @CsvSource({"32,32", "100,100", "96,96", "64,65", "64,16", "32,64", "128,32", "1088,1088", "2048,64"})
    void anyOtherSizeIsRefusedAndNamed(int width, int height) {
        SkinImportException refusal = refused(Png.encode(new byte[width * height * 4], width, height));

        assertEquals(SkinImportException.Reason.SIZE, refusal.reason());
        assertEquals(width, refusal.width());
        assertEquals(height, refusal.height());
    }

    @Test
    void aHugeImageIsRefusedOnItsHeader() {
        // 20000 by 20000, and nothing after the header: decoding it would fail as unreadable.
        byte[] header = Arrays.copyOf(png(64, 64, 1), 33);
        byte[] side = {0, 0, 0x4E, 0x20};
        System.arraycopy(side, 0, header, 16, 4);
        System.arraycopy(side, 0, header, 20, 4);
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(header, 12, 17);
        for (int index = 0; index < 4; index++) {
            header[29 + index] = (byte) (crc.getValue() >>> 24 - index * 8);
        }

        SkinImportException refusal = refused(header);

        assertEquals(SkinImportException.Reason.SIZE, refusal.reason());
        assertEquals(20000, refusal.width());
    }

    @Test
    void whatIsNotAnImageIsRefused() {
        byte[] whole = png(64, 64, 1);

        assertEquals(SkinImportException.Reason.UNREADABLE, refused(new byte[0]).reason());
        assertEquals(SkinImportException.Reason.UNREADABLE,
                refused("not an image".getBytes(StandardCharsets.UTF_8)).reason());
        assertEquals(SkinImportException.Reason.UNREADABLE,
                refused(Arrays.copyOf(whole, 40)).reason());
    }

    @Test
    void aFileTooHeavyForASkinIsRefused(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("heavy.png");
        Files.write(file, new byte[SkinImport.MAX_BYTES + 1]);

        SkinImportException refusal = assertThrows(SkinImportException.class, () -> SkinImport.read(file));

        assertEquals(SkinImportException.Reason.TOO_HEAVY, refusal.reason());
    }

    @Test
    void aFileThatIsGoneIsRefusedRatherThanThrown(@TempDir Path folder) {
        assertEquals(SkinImportException.Reason.UNREADABLE, assertThrows(SkinImportException.class,
                () -> SkinImport.read(folder.resolve("gone.png"))).reason());
    }

    @Test
    void theArmsAreGuessedFromWhatOnlyWideOnesReach() {
        byte[] pixels = new byte[Composite.BYTES];
        assertEquals(SkinModel.SLIM, SkinImport.modelOf(pixels));

        pixels[(20 * 64 + 55) * 4 + 3] = 1;
        assertEquals(SkinModel.WIDE, SkinImport.modelOf(pixels));

        pixels[(20 * 64 + 55) * 4 + 3] = 0;
        // Above the arm's side faces: the top of the arm says nothing of its width.
        pixels[(19 * 64 + 55) * 4 + 3] = (byte) 255;
        assertEquals(SkinModel.SLIM, SkinImport.modelOf(pixels));
    }
}
