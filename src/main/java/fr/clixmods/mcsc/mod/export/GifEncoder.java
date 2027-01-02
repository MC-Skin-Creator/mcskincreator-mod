/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * Writes a looping GIF: the site's encoder ({@code engine/gif.ts}), byte for byte.
 *
 * <p>One palette of 256 colours serves every frame, chosen by median cut over all of
 * them, because a palette per frame makes a still colour flicker as the picture turns.
 * That takes two passes, so a frame is <strong>asked for twice</strong> rather than kept:
 * drawing it again costs a few milliseconds, and keeping forty-eight costs the game
 * eighty megabytes.
 */
final class GifEncoder {
    private static final int COLORS = 256;
    private static final int CLEAR = 256;
    private static final int END = 257;
    private static final int MAX_CODES = 4096;
    private static final int OPAQUE_FROM = 128;

    private final int width;
    private final int height;
    private final int delay;
    private final boolean transparent;

    /** @param delay how long a frame stays, in hundredths of a second */
    GifEncoder(int width, int height, int delay, boolean transparent) {
        this.width = width;
        this.height = height;
        this.delay = delay;
        this.transparent = transparent;
    }

    /** @param frames draws one of the {@code count} frames, the same each time it is asked */
    void write(OutputStream out, int count, IntFunction<Picture> frames) throws IOException {
        Map<Integer, int[]> histogram = new LinkedHashMap<>();
        for (int index = 0; index < count; index++) {
            count(frames.apply(index), histogram);
        }
        Palette palette = new Palette(medianCut(histogram, this.transparent ? COLORS - 1 : COLORS));

        out.write("GIF89a".getBytes(StandardCharsets.US_ASCII));
        writeShort(out, this.width);
        writeShort(out, this.height);
        // A palette for the whole file, 256 entries of it.
        out.write(new byte[] {(byte) 0xF7, 0, 0});
        out.write(palette.bytes());
        out.write(new byte[] {0x21, (byte) 0xFF, 11});
        out.write("NETSCAPE2.0".getBytes(StandardCharsets.US_ASCII));
        // Loop, zero times: for ever.
        out.write(new byte[] {3, 1, 0, 0, 0});
        for (int index = 0; index < count; index++) {
            frame(out, indices(frames.apply(index), palette));
        }
        out.write(0x3B);
    }

    private boolean hole(int argb) {
        return this.transparent && argb >>> 24 < OPAQUE_FROM;
    }

    private void count(Picture frame, Map<Integer, int[]> histogram) {
        int last = -1;
        int[] seen = null;
        for (int argb : frame.argb()) {
            if (hole(argb)) {
                continue;
            }
            int rgb = argb & 0xFFFFFF;
            if (rgb != last || seen == null) {
                seen = histogram.computeIfAbsent(rgb, missing -> new int[1]);
                last = rgb;
            }
            seen[0]++;
        }
    }

    private byte[] indices(Picture frame, Palette palette) {
        byte[] indices = new byte[frame.argb().length];
        for (int pixel = 0; pixel < indices.length; pixel++) {
            int argb = frame.argb()[pixel];
            indices[pixel] = (byte) (hole(argb) ? COLORS - 1 : palette.nearest(argb & 0xFFFFFF));
        }
        return indices;
    }

    private void frame(OutputStream out, byte[] indices) throws IOException {
        // The frame is wiped before the next one, or a transparent one would pile up.
        out.write(new byte[] {0x21, (byte) 0xF9, 4, (byte) (2 << 2 | (this.transparent ? 1 : 0))});
        writeShort(out, this.delay);
        out.write(this.transparent ? COLORS - 1 : 0);
        out.write(0);
        out.write(0x2C);
        writeShort(out, 0);
        writeShort(out, 0);
        writeShort(out, this.width);
        writeShort(out, this.height);
        out.write(0);
        out.write(8);
        Blocks blocks = new Blocks(out);
        compress(blocks, indices);
        blocks.finish();
    }

    private static void writeShort(OutputStream out, int value) throws IOException {
        out.write(value & 0xFF);
        out.write(value >>> 8 & 0xFF);
    }

    // ------------------------------------------------------------- the palette

    /** Up to 256 colours, and which of them is closest to any other. */
    private static final class Palette {
        private final int[] colors;
        private final Map<Integer, Integer> known = new HashMap<>();
        private int last = -1;
        private int lastIndex;

        private Palette(int[] colors) {
            this.colors = colors;
        }

        private byte[] bytes() {
            byte[] bytes = new byte[COLORS * 3];
            for (int index = 0; index < this.colors.length; index++) {
                bytes[index * 3] = (byte) (this.colors[index] >>> 16);
                bytes[index * 3 + 1] = (byte) (this.colors[index] >>> 8);
                bytes[index * 3 + 2] = (byte) this.colors[index];
            }
            return bytes;
        }

        private int nearest(int rgb) {
            if (rgb != this.last) {
                this.last = rgb;
                this.lastIndex = this.known.computeIfAbsent(rgb, this::search);
            }
            return this.lastIndex;
        }

        private int search(int rgb) {
            int best = 0;
            double closest = Double.POSITIVE_INFINITY;
            for (int index = 0; index < this.colors.length; index++) {
                double red = (this.colors[index] >>> 16 & 0xFF) - (rgb >>> 16 & 0xFF);
                double green = (this.colors[index] >>> 8 & 0xFF) - (rgb >>> 8 & 0xFF);
                double blue = (this.colors[index] & 0xFF) - (rgb & 0xFF);
                // Green weighs most: it is what an eye tells apart best.
                double distance = red * red * 0.3 + green * green * 0.59 + blue * blue * 0.11;
                if (distance < closest) {
                    closest = distance;
                    best = index;
                }
            }
            return best;
        }
    }

    /** Colours with how many pixels each covers, and the channel they differ most by. */
    private static final class Box {
        private final int[][] samples;
        private final int shift;
        private final double score;

        private Box(int[][] samples) {
            this.samples = samples;
            int[] range = new int[3];
            for (int channel = 0; channel < 3; channel++) {
                int low = 255;
                int high = 0;
                for (int[] sample : samples) {
                    int value = sample[0] >>> 16 - channel * 8 & 0xFF;
                    low = Math.min(low, value);
                    high = Math.max(high, value);
                }
                range[channel] = high - low;
            }
            int widest = range[0] >= range[1] && range[0] >= range[2] ? 0 : range[1] >= range[2] ? 1 : 2;
            this.shift = 16 - widest * 8;
            this.score = samples.length < 2 ? -1 : range[widest] * StrictMath.log(samples.length + 1);
        }

        /** Two boxes of as many pixels each, or near enough. */
        private List<Box> split() {
            Arrays.sort(this.samples, Comparator.comparingInt(sample -> sample[0] >>> this.shift & 0xFF));
            long total = 0;
            for (int[] sample : this.samples) {
                total += sample[1];
            }
            long passed = 0;
            int cut = 1;
            for (int index = 0; index < this.samples.length; index++) {
                passed += this.samples[index][1];
                if (passed >= total / 2.0) {
                    cut = index + 1;
                    break;
                }
            }
            cut = Math.min(cut, this.samples.length - 1);
            return List.of(new Box(Arrays.copyOfRange(this.samples, 0, cut)),
                    new Box(Arrays.copyOfRange(this.samples, cut, this.samples.length)));
        }

        private int average() {
            double[] sums = new double[3];
            double count = 0;
            for (int[] sample : this.samples) {
                for (int channel = 0; channel < 3; channel++) {
                    sums[channel] += (double) (sample[0] >>> 16 - channel * 8 & 0xFF) * sample[1];
                }
                count += sample[1];
            }
            return (int) Math.round(sums[0] / count) << 16 | (int) Math.round(sums[1] / count) << 8
                    | (int) Math.round(sums[2] / count);
        }
    }

    private static int[] medianCut(Map<Integer, int[]> histogram, int limit) {
        if (histogram.isEmpty()) {
            return new int[1];
        }
        List<Box> boxes = new ArrayList<>();
        boxes.add(new Box(histogram.entrySet().stream()
                .map(entry -> new int[] {entry.getKey(), entry.getValue()[0]}).toArray(int[][]::new)));
        while (boxes.size() < limit) {
            int widest = 0;
            for (int index = 1; index < boxes.size(); index++) {
                if (boxes.get(index).score > boxes.get(widest).score) {
                    widest = index;
                }
            }
            if (boxes.get(widest).score <= 0) {
                break;
            }
            List<Box> halves = boxes.remove(widest).split();
            boxes.addAll(widest, halves);
        }
        return boxes.stream().mapToInt(Box::average).toArray();
    }

    // ------------------------------------------------------------- the pixels

    /** Codes of nine to twelve bits, packed into the blocks of 255 bytes a GIF is cut in. */
    private static final class Blocks {
        private final OutputStream out;
        private final byte[] block = new byte[255];
        private int filled;
        private int pending;
        private int bits;

        private Blocks(OutputStream out) {
            this.out = out;
        }

        private void code(int code, int size) throws IOException {
            this.pending |= code << this.bits;
            this.bits += size;
            while (this.bits >= 8) {
                put(this.pending);
                this.pending >>>= 8;
                this.bits -= 8;
            }
        }

        private void put(int value) throws IOException {
            this.block[this.filled++] = (byte) value;
            if (this.filled == this.block.length) {
                flush();
            }
        }

        private void flush() throws IOException {
            if (this.filled > 0) {
                this.out.write(this.filled);
                this.out.write(this.block, 0, this.filled);
                this.filled = 0;
            }
        }

        private void finish() throws IOException {
            if (this.bits > 0) {
                put(this.pending);
            }
            flush();
            this.out.write(0);
        }
    }

    /** LZW, as the format describes it. */
    private static void compress(Blocks blocks, byte[] indices) throws IOException {
        // The code for a known run followed by one more pixel, zero for none: a flat
        // table, since a frame asks it once per pixel.
        short[] codes = new short[MAX_CODES * COLORS];
        int size = 9;
        int next = END + 1;
        blocks.code(CLEAR, size);
        int run = indices[0] & 0xFF;
        for (int index = 1; index < indices.length; index++) {
            int pixel = indices[index] & 0xFF;
            int known = codes[run * COLORS + pixel];
            if (known != 0) {
                run = known;
                continue;
            }
            blocks.code(run, size);
            if (next == MAX_CODES) {
                blocks.code(CLEAR, size);
                Arrays.fill(codes, (short) 0);
                next = END + 1;
                size = 9;
            } else {
                if (next >= 1 << size && size < 12) {
                    size++;
                }
                codes[run * COLORS + pixel] = (short) next++;
            }
            run = pixel;
        }
        blocks.code(run, size);
        blocks.code(END, size);
    }
}
