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

    private final byte[] rest;
    private final List<Part> parts;
    private final boolean reacts;
    private List<FaceClock.State> shown;
    private boolean imposed;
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

    private AnimatedFace(byte[] rest, List<Part> parts, boolean reacts) {
        this.rest = rest;
        this.parts = parts;
        this.reacts = reacts;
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
        return of(rest, parts, project.reactsToGame());
    }

    private static AnimatedFace of(byte[] rest, List<Part> parts, boolean reacts) {
        return parts.stream().anyMatch(Part::moves) ? new AnimatedFace(rest, parts, reacts) : null;
    }

    /** The same face for another place to show it, which moves it at its own pace. */
    public AnimatedFace copy() {
        return new AnimatedFace(this.rest, this.parts, this.reacts);
    }

    /** Whether the game may put an expression on it. */
    public boolean reacts() {
        return this.reacts;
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
        return advance(ms, null);
    }

    /**
     * The same, unless the game calls for an expression, which then takes over from the clock.
     *
     * <p>It goes past the layer's settings: a fixed gaze or eyes that never blink are manners
     * at rest, and a player asleep shuts their eyes all the same. Eyes or a mouth switched off
     * stay out of it.
     *
     * @param expression null for none
     */
    public boolean advance(long ms, FaceClock.State expression) {
        List<FaceClock.State> states = new ArrayList<>(this.parts.size());
        for (Part part : this.parts) {
            states.add(!part.moves() ? FaceClock.State.REST
                    : expression == null ? FaceClock.at(part.anim(), ms) : expression);
        }
        if (states.equals(this.shown) && this.imposed == (expression != null)) {
            return false;
        }
        this.shown = states;
        this.imposed = expression != null;
        byte[] before = this.sheet;
        this.sheet = draw(states, this.imposed);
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
        return draw(this.parts.stream().map(part -> part.moves() ? state : FaceClock.State.REST).toList(), false);
    }

    /**
     * Writes onto {@code rgba} the texels where {@code sheet}, one of this face's, differs from
     * the skin at rest, and no other: what else moves on that sheet keeps moving.
     */
    public void paint(byte[] sheet, byte[] rgba) {
        for (int at = 0; sheet != this.rest && at < HEAD_BYTES; at += 4) {
            if (!Arrays.equals(sheet, at, at + 4, this.rest, at, at + 4)) {
                System.arraycopy(sheet, at, rgba, at, 4);
            }
        }
    }

    /** @param imposed the states are an expression, which goes past the settings of the layers */
    private byte[] draw(List<FaceClock.State> states, boolean imposed) {
        List<Composition.ComposedLayer> stack = new ArrayList<>(this.parts.size());
        boolean moved = false;
        for (int index = 0; index < this.parts.size(); index++) {
            Part part = this.parts.get(index);
            FaceClock.State state = states.get(index);
            int[] rgba = part.rgba();
            if (part.moves() && !state.equals(FaceClock.State.REST)) {
                if (part.eyes() != null) {
                    rgba = FaceArtist.eyes(rgba, Composition.composite(stack), part.eyes(),
                            imposed ? Math.max(1, part.anim().eyes().look()) : part.anim().eyes().look(),
                            imposed || part.anim().eyes().blink(), state);
                }
                if (part.mouth() != null) {
                    // A mouth that cannot smile opens for joy instead.
                    boolean gape = imposed && state.mouth() == 2 && part.mouth().smile().isEmpty();
                    rgba = FaceArtist.mouth(rgba, part.mouth(), gape
                            ? new FaceClock.State(state.dx(), state.dy(), state.lid(), 1) : state);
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
        if (!this.reacts) {
            json.addProperty(SkinProject.EXPRESSIONS, false);
        }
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
        return of(rest, parts, SkinProject.reactsToGame(json));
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
