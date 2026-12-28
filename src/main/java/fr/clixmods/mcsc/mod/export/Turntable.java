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
import java.util.Map;

import fr.clixmods.mcsc.mod.export.SkinSheet.Part;
import fr.clixmods.mcsc.mod.skin.Png;

/**
 * The whole character, seen from one angle or turning once around: the render, the GIF
 * and the sheet of frames are the same shot, written out three ways.
 *
 * <p>A turn closes on itself. Frame {@code i} of {@code n} is {@code i / n} of the way
 * round and of the way through the pose's cycle, so the frame after the last would be
 * the first, and it is the one that is not written twice.
 */
public final class Turntable {
    /**
     * @param yaw      the angle it starts from, in radians
     * @param pitch    how far above the character the eye is, in radians
     * @param frames   how many pictures one turn is made of
     * @param animated whether the pose moves as the character turns
     */
    public record Shot(SkinSheet skin, FigurePose pose, double yaw, double pitch,
                       Backdrop backdrop, int frames, boolean animated) {
    }

    /** A picture is three wide for four tall, the site's proportions for a character. */
    private static final double ASPECT = 0.75;
    private static final double FILL = 0.94;
    private static final int COLUMNS = 6;
    /** One picture can afford more samples than forty-eight of them. */
    private static final int STILL_SAMPLES = 3;
    private static final int MOVING_SAMPLES = 2;

    private final Shot shot;
    private final boolean turning;
    private final FigureCamera.Framing framing;

    private Turntable(Shot shot, boolean turning) {
        this.shot = shot;
        this.turning = turning;
        FigureCamera.Fit fit = new FigureCamera.Fit();
        for (int index = 0; index < (turning ? shot.frames() : 1); index++) {
            fit.add(yaw(index), shot.pitch(), FigureShape.corners(pose(index), shot.skin().slim()));
        }
        this.framing = fit.solve(ASPECT, FILL, false);
    }

    /** The character from one angle, framed as large as it goes. */
    public static Picture still(Shot shot, int height) {
        return new Turntable(shot, false).draw(0, height, STILL_SAMPLES);
    }

    /** The character turning, framed so that no angle leaves the picture. */
    public static Turntable turning(Shot shot) {
        return new Turntable(shot, true);
    }

    public static int width(int height) {
        return (int) Math.round(height * ASPECT);
    }

    private double yaw(int index) {
        return this.shot.yaw() + (this.turning ? Math.PI * 2 * index / this.shot.frames() : 0);
    }

    private Map<Part, Transform> pose(int index) {
        return this.turning && this.shot.animated()
                ? this.shot.pose().at((double) index / this.shot.frames())
                : this.shot.pose().still();
    }

    /** One frame of the turn; any whole number will do, it goes round. */
    public Picture frame(int index, int height) {
        return draw(Math.floorMod(index, this.shot.frames()), height, MOVING_SAMPLES);
    }

    private Picture draw(int index, int height, int samples) {
        Picture figure = FigureRenderer.draw(this.shot.skin(), pose(index),
                this.framing.from(yaw(index), this.shot.pitch()), width(height), height, samples);
        if (this.shot.backdrop().kind() == Backdrop.Kind.NONE) {
            return figure;
        }
        Picture picture = this.shot.backdrop().paint(width(height), height);
        picture.over(figure, 0, 0);
        return picture;
    }

    public void writeGif(OutputStream out, int height, int framesPerSecond) throws IOException {
        // The format counts in hundredths, and browsers slow anything under two down.
        int delay = Math.max(2, Math.round(100.0F / framesPerSecond));
        new GifEncoder(width(height), height, delay, this.shot.backdrop().kind() == Backdrop.Kind.NONE)
                .write(out, this.shot.frames(), index -> frame(index, height));
    }

    /**
     * Every frame on one PNG, six to a row, written a row of frames at a time: forty-eight
     * of the largest are eighty megabytes of pixels, which never exist all at once.
     */
    public void writeSheet(OutputStream out, int height) throws IOException {
        int frames = this.shot.frames();
        int columns = sheetColumns(frames);
        int rows = (frames + columns - 1) / columns;
        int width = width(height);
        try (Png.Writer png = new Png.Writer(out, columns * width, rows * height)) {
            for (int row = 0; row < rows; row++) {
                // A row the last frames do not fill keeps the backdrop.
                Picture strip = this.shot.backdrop().kind() == Backdrop.Kind.NONE
                        ? new Picture(columns * width, height)
                        : this.shot.backdrop().paint(columns * width, height);
                for (int index = row * columns; index < Math.min(frames, (row + 1) * columns); index++) {
                    Picture frame = frame(index, height);
                    for (int y = 0; y < height; y++) {
                        System.arraycopy(frame.argb(), y * width, strip.argb(),
                                y * strip.width() + index % columns * width, width);
                    }
                }
                png.rows(strip.rgba());
            }
        }
    }

    public static int sheetColumns(int frames) {
        return Math.min(frames, COLUMNS);
    }
}
