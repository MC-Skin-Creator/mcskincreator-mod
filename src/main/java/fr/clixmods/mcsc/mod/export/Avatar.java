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
import java.util.ArrayList;
import java.util.List;

/**
 * A square picture of the skin, for a profile: one style, and how it is set.
 *
 * <p>The site's avatars ({@code engine/avatar.ts}), under the same names and with the
 * same settings but for its landscapes, which are pictures the mod does not carry.
 *
 * @param fill     how much of the picture the figure takes, in percent
 * @param yaw      in degrees, for a style that turns
 * @param pitch    in degrees, for a style that turns
 * @param facing   for a flat style that offers it, null for the one it was drawn for
 * @param item     what the chest holds, for the one style with a chest
 * @param backdrop what it stands on; the medal reads its ring's colour from it
 * @param round    whether the picture is cut to a disc
 */
public record Avatar(SkinSheet skin, AvatarStyle style, int fill, int yaw, int pitch,
                     AvatarStyle.Facing facing, ChestItem item, Backdrop backdrop, boolean round) {
    private static final int SAMPLES = 3;
    private static final double MEDAL_RING = 0.075;
    private static final double MEDAL_EDGE = 0.014;
    private static final int MEDAL_INK = 0xFF0D0D0F;

    /** Where a flat figure goes: a whole magnification, and its corner. */
    record Place(int scale, int x, int y) {
        static Place of(int width, int height, int size, double fill, boolean seated) {
            int scale = Math.max(1, (int) Math.floor(size * fill / Math.max(width, height)));
            int x = (int) Math.round((size - width * scale) / 2.0);
            int y = seated ? size - height * scale : (int) Math.round((size - height * scale) / 2.0);
            return new Place(scale, x, y);
        }
    }

    /** Frame {@code index} of the avatar, {@code size} pixels square. */
    public Picture draw(int size, int index) {
        if (this.style == AvatarStyle.MEDAL) {
            return medal(size);
        }
        Picture picture = this.backdrop.paint(size, size);
        if (this.style.turns()) {
            picture.over(this.style == AvatarStyle.OUTLINE
                    ? OutlineFigure.draw(this.skin, Math.toRadians(this.yaw), Math.toRadians(this.pitch),
                            size, this.fill / 100.0)
                    : solid(size, this.fill / 100.0), 0, 0);
        } else {
            flat(picture, index);
        }
        if (this.round) {
            double radius = size / 2.0;
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    int at = y * size + x;
                    picture.argb()[at] = Picture.fade(picture.argb()[at], disc(x, y, radius, radius));
                }
            }
        }
        return picture;
    }

    /** Whether any of the picture is see-through, which a GIF has to be told. */
    private boolean holes() {
        return this.round || this.backdrop.kind() == Backdrop.Kind.NONE;
    }

    /** Every frame of a style that moves, as a GIF that loops. */
    public void writeGif(OutputStream out, int size) throws IOException {
        new GifEncoder(size, size, Math.round(this.style.delay() / 10.0F), holes())
                .write(out, this.style.frames(), index -> draw(size, index));
    }

    private void flat(Picture picture, int index) {
        Picture figure = FlatFigures.draw(this.skin, this.style, index, this.facing, this.item);
        Place place = Place.of(figure.width(), figure.height(), picture.width(),
                this.fill / 100.0, this.style.seated());
        for (int y = 0; y < figure.height() * place.scale(); y++) {
            for (int x = 0; x < figure.width() * place.scale(); x++) {
                picture.over(place.x() + x, place.y() + y,
                        figure.at(x / place.scale(), y / place.scale()));
            }
        }
    }

    private Picture solid(int size, double share) {
        AvatarStyle.Solid solid = this.style.solid();
        double turn = Math.toRadians(this.yaw);
        double tilt = Math.toRadians(this.pitch);
        FigureCamera camera = camera(solid.box(), turn, tilt, share, this.style.seated());
        return FigureRenderer.draw(this.skin, solid.placed(), camera, size, size, SAMPLES);
    }

    /** The camera that shows a box so that it takes {@code share} of a square picture. */
    static FigureCamera camera(double[] box, double yaw, double pitch, double share, boolean seated) {
        List<double[]> corners = new ArrayList<>();
        for (int index = 0; index < 8; index++) {
            corners.add(new double[] {box[(index & 1) == 0 ? 0 : 3], box[(index & 2) == 0 ? 1 : 4],
                box[(index & 4) == 0 ? 2 : 5]});
        }
        return new FigureCamera.Fit().add(yaw, pitch, corners).solve(1, share, seated).from(yaw, pitch);
    }

    /**
     * Head and shoulders on a dark disc, in a ring of the chosen colour. It is round
     * whatever else is asked, and see-through outside the ring.
     */
    private Picture medal(int size) {
        double radius = size / 2.0;
        double edge = size * MEDAL_EDGE;
        double ring = size * MEDAL_RING;
        double inner = radius - edge * 2 - ring;
        Picture picture = new Picture(size, size);
        Picture figure = solid(size, this.fill / 100.0 * inner / radius);
        int lift = (int) Math.round((radius - inner) * 0.6);
        int light = Backdrop.mix(this.backdrop.rgb(), 255, 0.3);
        int dark = Backdrop.mix(this.backdrop.rgb(), 0, 0.3);
        for (int y = 0; y < size; y++) {
            double down = (y + 0.5) / size;
            int band = down < 0.5 ? Backdrop.fade(light, this.backdrop.rgb(), down * 2)
                    : Backdrop.fade(this.backdrop.rgb(), dark, down * 2 - 1);
            for (int x = 0; x < size; x++) {
                // Lit from above: the disc's glow sits higher than its middle.
                double glow = Math.hypot(x + 0.5 - radius, y + 0.5 - size * 0.38) / (inner * 1.2);
                double inside = disc(x, y, radius, inner);
                int pixel = Backdrop.fade(0xFF44464C, 0xFF0C0C0E, glow);
                if (y + lift < size) {
                    pixel = Picture.blend(pixel, figure.at(x, y + lift));
                }
                // From the outside in, each disc over the last: rim, ring, rim, portrait.
                picture.over(x, y, Picture.fade(MEDAL_INK, disc(x, y, radius, radius)));
                picture.over(x, y, Picture.fade(band, disc(x, y, radius, radius - edge)));
                picture.over(x, y, Picture.fade(MEDAL_INK, disc(x, y, radius, inner + edge)));
                picture.over(x, y, Picture.fade(pixel, inside));
            }
        }
        return picture;
    }

    /** How much of a pixel a centred disc covers, 0 to 1. */
    private static double disc(int x, int y, double centre, double radius) {
        return radius - Math.hypot(x + 0.5 - centre, y + 0.5 - centre) + 0.5;
    }
}
