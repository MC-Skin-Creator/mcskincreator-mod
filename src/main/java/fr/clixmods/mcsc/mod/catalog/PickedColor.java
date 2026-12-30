/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.catalog;

import java.util.function.IntConsumer;

/**
 * A colour while it is being chosen: the colour itself, and where the player's hand is on
 * the square and the strip it is chosen from.
 *
 * <p>The place is kept rather than read back from the colour. A grey has no hue and black
 * has no saturation either, so a marker that followed the colour alone would jump to the
 * corner the moment it touched an edge, and lose the hue the player was working in.
 */
public final class PickedColor {
    private final IntConsumer changed;
    private int rgb;
    private double hue;
    private double saturation;
    private double brightness;

    /** @param changed told the colour each time it really changes, by whichever way */
    public PickedColor(int rgb, IntConsumer changed) {
        this.changed = changed;
        this.rgb = rgb & 0xFFFFFF;
        place();
    }

    public int rgb() {
        return this.rgb;
    }

    /** In degrees, from 0 to 360 included: both ends of the strip are the same red. */
    public double hue() {
        return this.hue;
    }

    /** From 0, a grey, to 1. */
    public double saturation() {
        return this.saturation;
    }

    /** From 0, black, to 1. */
    public double brightness() {
        return this.brightness;
    }

    /** Takes a whole colour, exactly: typed, copied, or put back. */
    public void take(int whole) {
        int before = this.rgb;
        this.rgb = whole & 0xFFFFFF;
        if (this.rgb != before) {
            place();
            this.changed.accept(this.rgb);
        }
    }

    public void setHue(double degrees) {
        this.hue = Math.max(0, Math.min(360, degrees));
        mix();
    }

    public void setShade(double saturation, double brightness) {
        this.saturation = Math.max(0, Math.min(1, saturation));
        this.brightness = Math.max(0, Math.min(1, brightness));
        mix();
    }

    private void mix() {
        int mixed = Rgb.fromHsv(this.hue, this.saturation, this.brightness);
        if (mixed != this.rgb) {
            this.rgb = mixed;
            this.changed.accept(mixed);
        }
    }

    private void place() {
        double[] read = Rgb.toHsv(this.rgb);
        this.brightness = read[2];
        if (read[2] > 0) {
            this.saturation = read[1];
        }
        if (read[1] > 0) {
            this.hue = read[0];
        }
    }
}
