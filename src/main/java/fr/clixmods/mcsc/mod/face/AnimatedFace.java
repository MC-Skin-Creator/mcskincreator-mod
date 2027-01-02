/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.face;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fr.clixmods.mcsc.engine.Composition;
import fr.clixmods.mcsc.mod.project.ElementLayer;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.Composite;

/**
 * A skin whose face moves: the sheet at rest, and what it takes to draw it at any other moment.
 *
 * <p>The game wears one sheet and cannot move a part of it, so a glance is another sheet, with
 * the head's sixteen first rows composed again from the layers. The rest never changes, and at
 * rest the sheet is the skin itself, byte for byte.
 */
public final class AnimatedFace {
    /** The head's rows of a sheet: all a face can change, and all that is kept of a layer. */
    private static final int HEAD_BYTES = 64 * 16 * 4;

    /** Where a moved texel may come from, nearest first: a gaze slides sideways before up or down. */
    private static final int[][] FROM = {{-1, 0}, {1, 0}, {-2, 0}, {2, 0}, {0, -1}, {0, 1}, {0, -2}, {0, 2}};

    private final byte[] rest;
    private final List<Part> parts;
    private List<FaceClock.State> shown;
    private byte[] sheet;

    /**
     * One layer of the stack.
     *
     * @param rgba     the layer as it is composed; only the head counts
     * @param settings the layer's own {@code anim}, as the project writes it; empty for none
     * @param kinds    what its colour map says of each texel of the head, or null
     */
    private record Part(int[] rgba, double opacity, String category, JsonObject settings, int[] kinds,
                        FaceAnim anim, FaceReader.Eyes eyes, FaceReader.Mouth mouth) {
        static Part of(int[] rgba, double opacity, String category, JsonObject settings, int[] kinds) {
            FaceAnim anim = FaceAnim.of(category, settings);
            return new Part(rgba, opacity, category, settings, kinds, anim,
                    anim.eyes() == null ? null : FaceReader.eyes(rgba, kinds, anim.eyes()),
                    anim.mouth() == null ? null : FaceReader.mouth(rgba, kinds, anim.mouth()));
        }

        boolean moves() {
            return this.eyes != null || this.mouth != null;
        }
    }

    private AnimatedFace(byte[] rest, List<Part> parts) {
        this.rest = rest;
        this.parts = parts;
        rest();
    }

    /**
     * The face of a project.
     *
     * @param rest what the project composes to
     * @return null when nothing in it moves
     */
    public static AnimatedFace of(SkinProject project, Composite.Pixels pixels, byte[] rest) {
        if (rest == null || rest.length != Composite.BYTES) {
            return null;
        }
        List<Part> parts = new ArrayList<>();
        for (Layer layer : project.layers()) {
            Composition.ComposedLayer ready = Composite.ready(layer, project.isSlim(), pixels);
            if (ready == null) {
                continue;
            }
            JsonObject settings = new JsonObject();
            if (layer.extras().has(FaceAnim.FIELD)) {
                settings.add(FaceAnim.FIELD, layer.extras().get(FaceAnim.FIELD));
            }
            String category = null;
            int[] kinds = null;
            if (layer instanceof ElementLayer element) {
                category = element.categoryId();
                String map = project.isSlim() && element.item().hasSlim()
                        ? element.item().slimColorMap() : element.item().colorMap();
                kinds = FaceReader.kinds(category, element.colorKeys(), FaceReader.decode(map), ready.buffer());
            }
            parts.add(Part.of(ready.buffer(), ready.opacity(), category, settings, kinds));
        }
        return of(rest, parts);
    }

    private static AnimatedFace of(byte[] rest, List<Part> parts) {
        return parts.stream().anyMatch(Part::moves) ? new AnimatedFace(rest, parts) : null;
    }

    /** The same face for another place to show it, which moves it at its own pace. */
    public AnimatedFace copy() {
        return new AnimatedFace(this.rest, this.parts);
    }

    /** The skin itself, face still. */
    public byte[] still() {
        return this.rest;
    }

    /** What the face shows since the last {@link #advance}. The caller must not write into it. */
    public byte[] sheet() {
        return this.sheet;
    }

    /** Puts the face back at rest. @return whether it was not */
    public boolean rest() {
        boolean moved = this.sheet != this.rest;
        this.sheet = this.rest;
        this.shown = List.of();
        return moved;
    }

    /**
     * Moves the face to where it is {@code ms} milliseconds in.
     *
     * @return whether {@link #sheet()} changed, which is a few times a second and not every frame
     */
    public boolean advance(long ms) {
        List<FaceClock.State> states = new ArrayList<>(this.parts.size());
        for (Part part : this.parts) {
            states.add(part.moves() ? FaceClock.at(part.anim(), ms) : FaceClock.State.REST);
        }
        if (states.equals(this.shown)) {
            return false;
        }
        this.shown = states;
        byte[] before = this.sheet;
        this.sheet = draw(states);
        return !Arrays.equals(before, this.sheet);
    }

    /** Whether there are eyes to open, close and turn. */
    public boolean hasEyes() {
        return this.parts.stream().anyMatch(part -> part.eyes() != null);
    }

    /** Whether there is a mouth to move. */
    public boolean hasMouth() {
        return this.parts.stream().anyMatch(part -> part.mouth() != null);
    }

    /**
     * The sheet with the face in a state of the caller's choosing, without the clock. Each
     * layer's own settings still hold: a fixed gaze stays fixed. Changes nothing to what
     * {@link #sheet} shows.
     */
    public byte[] at(FaceClock.State state) {
        return draw(this.parts.stream().map(part -> part.moves() ? state : FaceClock.State.REST).toList());
    }

    /**
     * Writes onto {@code rgba} the texels where {@code sheet}, one of this face's, differs from
     * the skin at rest, and no other: what else moves on that sheet keeps moving.
     */
    public void paint(byte[] sheet, byte[] rgba) {
        if (sheet != this.rest) {
            overlay(this.rest, sheet, rgba);
        }
    }

    /**
     * The site's overlay. A texel that took the colour of a neighbour takes the one that
     * neighbour has now on {@code rgba}: eyes of fire stay on fire when they look aside.
     */
    static void overlay(byte[] rest, byte[] sheet, byte[] rgba) {
        byte[] running = Arrays.copyOf(rgba, HEAD_BYTES);
        for (int texel = 0; texel < HEAD_BYTES / 4; texel++) {
            if (same(sheet, texel, rest, texel)) {
                continue;
            }
            byte[] source = sheet;
            int from = texel;
            for (int[] step : FROM) {
                int x = (texel & 63) + step[0];
                int y = (texel >> 6) + step[1];
                // Never past the edge of the 8 by 8 side of the head.
                if (x < 0 || y < 0 || x >> 3 != (texel & 63) >> 3 || y >> 3 != texel >> 9
                        || !same(sheet, texel, rest, y * 64 + x)) {
                    continue;
                }
                source = running;
                from = y * 64 + x;
                break;
            }
            System.arraycopy(source, from * 4, rgba, texel * 4, 4);
        }
    }

    private static boolean same(byte[] one, int texel, byte[] other, int otherTexel) {
        return Arrays.equals(one, texel * 4, texel * 4 + 4, other, otherTexel * 4, otherTexel * 4 + 4);
    }

    private byte[] draw(List<FaceClock.State> states) {
        List<Composition.ComposedLayer> stack = new ArrayList<>(this.parts.size());
        boolean moved = false;
        for (int index = 0; index < this.parts.size(); index++) {
            Part part = this.parts.get(index);
            FaceClock.State state = states.get(index);
            int[] rgba = part.rgba();
            if (part.moves() && !state.equals(FaceClock.State.REST)) {
                if (part.eyes() != null) {
                    rgba = FaceArtist.eyes(rgba, Composition.composite(stack), part.eyes(),
                            part.anim().eyes().look(), part.anim().eyes().blink(), state);
                }
                if (part.mouth() != null) {
                    rgba = FaceArtist.mouth(rgba, part.mouth(), state);
                }
            }
            moved |= rgba != part.rgba();
            stack.add(new Composition.ComposedLayer(true, part.opacity(), rgba));
        }
        if (!moved) {
            return this.rest;
        }
        int[] composed = Composition.composite(stack);
        byte[] drawn = this.rest.clone();
        for (int index = 0; index < HEAD_BYTES; index++) {
            drawn[index] = (byte) composed[index];
        }
        return drawn;
    }

    // ------------------------------------------------------------------ kept on disk

    /** Everything {@link #read} needs to move this face again, in another session. */
    public JsonObject write() {
        JsonObject json = new JsonObject();
        json.addProperty("sheet", Base64.getEncoder().encodeToString(this.rest));
        JsonArray layers = new JsonArray();
        for (Part part : this.parts) {
            JsonObject layer = new JsonObject();
            layer.addProperty("head", encode(part.rgba(), HEAD_BYTES));
            layer.addProperty("opacity", part.opacity());
            // What does not move needs no more than its pixels.
            if (part.moves()) {
                if (part.category() != null) {
                    layer.addProperty("cat", part.category());
                }
                layer.add("settings", part.settings());
                if (part.kinds() != null) {
                    layer.addProperty("kinds", encode(part.kinds(), HEAD_BYTES / 4));
                }
            }
            layers.add(layer);
        }
        json.add("layers", layers);
        return json;
    }

    /**
     * @return null when nothing in it moves
     * @throws RuntimeException when this is not what {@link #write} writes
     */
    public static AnimatedFace read(JsonObject json) {
        byte[] rest = Base64.getDecoder().decode(json.get("sheet").getAsString());
        if (rest.length != Composite.BYTES) {
            throw new IllegalArgumentException("a sheet of " + rest.length + " bytes");
        }
        List<Part> parts = new ArrayList<>();
        for (JsonElement element : json.getAsJsonArray("layers")) {
            JsonObject layer = element.getAsJsonObject();
            boolean moves = layer.has("settings");
            parts.add(Part.of(decode(layer.get("head").getAsString(), Composite.BYTES),
                    layer.get("opacity").getAsDouble(),
                    layer.has("cat") ? layer.get("cat").getAsString() : null,
                    moves ? layer.getAsJsonObject("settings") : new JsonObject(),
                    layer.has("kinds") ? decode(layer.get("kinds").getAsString(), HEAD_BYTES) : null));
        }
        return of(rest, parts);
    }

    private static String encode(int[] values, int length) {
        byte[] bytes = new byte[length];
        for (int index = 0; index < length; index++) {
            bytes[index] = (byte) values[index];
        }
        return Base64.getEncoder().encodeToString(bytes);
    }

    private static int[] decode(String text, int length) {
        byte[] bytes = Base64.getDecoder().decode(text);
        int[] values = new int[length];
        for (int index = 0; index < Math.min(length, bytes.length); index++) {
            values[index] = bytes[index] & 0xFF;
        }
        return values;
    }
}
