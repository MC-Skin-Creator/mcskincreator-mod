/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.project;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import fr.clixmods.mcsc.mod.catalog.ThumbCrop;
import net.minecraft.network.chat.Component;

/**
 * One entry of the layer stack, and what has been done to it since it was stacked.
 *
 * <p>There are two kinds and no more, the two the site's own project format knows: an
 * {@link ElementLayer} names an element of the catalogue, a {@link PaintLayer} carries
 * its own pixels. What they share is here: being shown or not, the opacity, and the
 * hue, saturation and brightness laid over their pixels.
 *
 * <p>The bounds below are the server's, not the mod's: its project validator refuses
 * an opacity outside 0 to 100 and an adjustment outside its own range, naming the
 * path it refused. They are clamped on the way in rather than checked on the way out,
 * so a slider dragged past its end cannot build a project the server would send back.
 * The brightness slider stops at half of its range, here as on the site; a project that
 * goes further is still shown as it was made.
 */
public abstract sealed class Layer permits ElementLayer, PaintLayer {
    /** The project's own name for how much a layer glows, a factor of 0 to 1. */
    private static final String GLOW = "glow";

    private boolean visible = true;
    private int opacity = 100;
    private int hue;
    private int saturation = 100;
    private int brightness;
    /** What the project said of this layer that the mod has no use for. Never written into. */
    private JsonObject extras = new JsonObject();

    protected Layer() {
    }

    protected Layer(Layer source) {
        this.visible = source.visible;
        this.opacity = source.opacity;
        this.hue = source.hue;
        this.saturation = source.saturation;
        this.brightness = source.brightness;
        this.extras = source.extras;
    }

    /** A detached copy, which is what a history snapshot stores. */
    public abstract Layer copy();

    /** The copy the player asks for, which may be named as one. */
    public Layer duplicate() {
        return copy();
    }

    /** What the layer is called on its row. */
    public abstract Component name();

    /** What kind of thing it is, under the name: its category, or that it is a drawing. */
    public abstract Component categoryName();

    /** The region of the body the project files it under. It orders nothing. */
    public abstract String region();

    /** The part of the body this layer's picture shows. */
    public abstract ThumbCrop thumbCrop();

    public boolean visible() {
        return this.visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public int opacity() {
        return this.opacity;
    }

    public void setOpacity(int opacity) {
        this.opacity = Math.max(0, Math.min(100, opacity));
    }

    public int hue() {
        return this.hue;
    }

    public void setHue(int hue) {
        this.hue = Math.max(-180, Math.min(180, hue));
    }

    public int saturation() {
        return this.saturation;
    }

    public void setSaturation(int saturation) {
        this.saturation = Math.max(0, Math.min(200, saturation));
    }

    public int brightness() {
        return this.brightness;
    }

    public void setBrightness(int brightness) {
        this.brightness = Math.max(-100, Math.min(100, brightness));
    }

    /**
     * How much of the layer stays lit in the dark, in hundredths; 0 is an ordinary layer.
     * It stays in the document's own field, among the extras, and never reaches the skin.
     */
    public int glow() {
        JsonElement glow = this.extras.get(GLOW);
        return glow instanceof JsonPrimitive value && value.isNumber()
                ? (int) Math.round(Math.max(0, Math.min(1, value.getAsDouble())) * 100) : 0;
    }

    public void setGlow(int glow) {
        JsonObject extras = this.extras.deepCopy();
        extras.remove(GLOW);
        if (glow > 0) {
            extras.addProperty(GLOW, Math.min(100, glow) / 100.0);
        }
        this.extras = extras;
    }

    /**
     * The fields of the project this layer came with and the mod does not know, kept so that
     * they go back out with it. The caller must not write into it.
     */
    public JsonObject extras() {
        return this.extras;
    }

    public void setExtras(JsonObject extras) {
        this.extras = extras;
    }

    /** True while nothing has been adjusted, which is what lets the JSON stay short. */
    public boolean isUnadjusted() {
        return this.hue == 0 && this.saturation == 100 && this.brightness == 0;
    }

    /** Puts back everything the layer came with: no shift over its colours. */
    public void resetAdjustments() {
        this.hue = 0;
        this.saturation = 100;
        this.brightness = 0;
    }
}
