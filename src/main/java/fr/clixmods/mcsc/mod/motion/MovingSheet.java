/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.motion;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.clixmods.mcsc.engine.Composition;
import fr.clixmods.mcsc.mod.skin.LiveSkin;

/**
 * A stack with at least one layer that moves, ready to be composed again and again.
 *
 * <p>Recolouring and shifting a layer is done once. What is left to do for a picture is the
 * effects and the stacking, and the still layers under the first moving one are stacked once
 * and for all: on a skin of a dozen layers that is most of it.
 */
public final class MovingSheet implements LiveSkin.Painter {
    /**
     * One layer, recoloured and shifted already.
     *
     * @param pixels a whole sheet, one channel per entry; never written into
     * @param motion null for a still one
     */
    public record Part(int[] pixels, double opacity, Motion motion) {
    }

    private final List<Part> parts;
    private final boolean slim;

    private MovingSheet(List<Part> parts, boolean slim) {
        this.parts = parts;
        this.slim = slim;
    }

    /** @return the moving stack, or null when nothing in it moves */
    public static MovingSheet of(List<Part> layers, boolean slim) {
        int first = 0;
        while (first < layers.size() && layers.get(first).motion() == null) {
            first++;
        }
        if (first == layers.size()) {
            return null;
        }
        List<Part> parts = new ArrayList<>();
        if (first > 0) {
            List<Composition.ComposedLayer> under = new ArrayList<>();
            for (Part still : layers.subList(0, first)) {
                under.add(new Composition.ComposedLayer(true, still.opacity(), still.pixels()));
            }
            parts.add(new Part(Composition.composite(under), 1, null));
        }
        parts.addAll(layers.subList(first, layers.size()));
        return new MovingSheet(List.copyOf(parts), slim);
    }

    /** What {@link LiveSkin} is handed for a stack that may not move. */
    public static List<LiveSkin.Painter> painters(MovingSheet sheet) {
        return sheet == null ? List.of() : List.of(sheet);
    }

    public boolean slim() {
        return this.slim;
    }

    @Override
    public long frame(long millis) {
        return Motion.frame(millis);
    }

    /** Paints the whole stack: whatever the sheet held is the same skin at rest. */
    @Override
    public void paint(byte[] rgba, long millis) {
        write(at(frame(millis)), rgba);
    }

    /** The stack as it is at the n-th picture, one channel per entry. */
    int[] at(long frame) {
        List<Composition.ComposedLayer> stack = new ArrayList<>(this.parts.size());
        for (Part part : this.parts) {
            int[] pixels = part.pixels();
            if (part.motion() != null) {
                pixels = new int[Composition.BYTES];
                MotionPaint.paint(part.pixels(), part.motion(), part.motion().phase(frame), this.slim, pixels);
            }
            stack.add(new Composition.ComposedLayer(true, part.opacity(), pixels));
        }
        return Composition.composite(stack);
    }

    /** The same stack with every effect off: the skin that was sent to the account. */
    public byte[] rest() {
        List<Composition.ComposedLayer> stack = new ArrayList<>(this.parts.size());
        for (Part part : this.parts) {
            stack.add(new Composition.ComposedLayer(true, part.opacity(), part.pixels()));
        }
        byte[] rgba = new byte[Composition.BYTES];
        write(Composition.composite(stack), rgba);
        return rgba;
    }

    /** The effects alone, small enough to be sent: see {@link FlatMotion}. */
    public JsonArray flat() {
        return FlatMotion.json(this.parts);
    }

    private static void write(int[] channels, byte[] rgba) {
        for (int index = 0; index < channels.length; index++) {
            rgba[index] = (byte) channels[index];
        }
    }

    /** All of it, for a file: the pixels are kept so that no catalogue is needed to read it back. */
    public JsonObject json() {
        JsonArray layers = new JsonArray();
        for (Part part : this.parts) {
            JsonObject layer = Motion.put(new JsonObject(), part.motion());
            byte[] pixels = new byte[Composition.BYTES];
            write(part.pixels(), pixels);
            layer.addProperty("opacity", part.opacity());
            layer.addProperty("pixels", Base64.getEncoder().encodeToString(pixels));
            layers.add(layer);
        }
        JsonObject json = new JsonObject();
        json.addProperty("slim", this.slim);
        json.add("layers", layers);
        return json;
    }

    /**
     * @return what {@link #json} wrote, or null when nothing in it moves
     * @throws RuntimeException when it is anything else
     */
    public static MovingSheet read(JsonObject json) {
        List<Part> parts = new ArrayList<>();
        for (JsonElement element : json.getAsJsonArray("layers")) {
            JsonObject layer = element.getAsJsonObject();
            byte[] pixels = Base64.getDecoder().decode(layer.get("pixels").getAsString());
            if (pixels.length != Composition.BYTES) {
                throw new IllegalArgumentException("a layer of " + pixels.length + " bytes");
            }
            int[] channels = new int[pixels.length];
            for (int index = 0; index < pixels.length; index++) {
                channels[index] = pixels[index] & 0xFF;
            }
            parts.add(new Part(channels, layer.get("opacity").getAsDouble(), Motion.read(layer)));
        }
        return of(parts, json.get("slim").getAsBoolean());
    }
}
