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
import java.util.BitSet;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.clixmods.mcsc.engine.Composition;
import fr.clixmods.mcsc.mod.skin.LiveSkin;

/**
 * The effects of a skin for somebody who only has the skin itself: another player, whose
 * game downloads the flat picture from Mojang and knows nothing of its layers.
 *
 * <p>Each effect travels with the texels its layer can be seen on, one bit each, about seven
 * hundred characters: {@code [{"effect", "speed", "strength", "texels"}]}. It is then painted on
 * the flat picture there. An opaque layer comes out as it does here; one that is half
 * transparent shows the effect over what was under it too.
 *
 * <p>Nothing here knows the game: this is read on a server as well.
 */
public final class FlatMotion implements LiveSkin.Painter {
    /** Past this many, the lowest effects stay home: the whole look has to stay small. */
    static final int MAX_EFFECTS = 8;

    private static final int TEXELS = Composition.BYTES / 4;
    private static final int MASK_BYTES = TEXELS / 8;

    private record Patch(Motion motion, BitSet texels) {
    }

    private final List<Patch> patches;
    private final boolean slim;

    private FlatMotion(List<Patch> patches, boolean slim) {
        this.patches = patches;
        this.slim = slim;
    }

    /** What {@code layers}, bottom first, comes to on the flat picture. */
    static JsonArray json(List<MovingSheet.Part> layers) {
        List<Patch> patches = new ArrayList<>();
        BitSet covered = new BitSet(TEXELS);
        for (int index = layers.size() - 1; index >= 0; index--) {
            MovingSheet.Part layer = layers.get(index);
            BitSet drawn = new BitSet(TEXELS);
            BitSet opaque = new BitSet(TEXELS);
            for (int texel = 0; texel < TEXELS; texel++) {
                double alpha = layer.pixels()[texel * 4 + 3] * layer.opacity();
                drawn.set(texel, alpha > 0);
                opaque.set(texel, alpha >= 255);
            }
            drawn.andNot(covered);
            if (layer.motion() != null && !drawn.isEmpty() && patches.size() < MAX_EFFECTS) {
                patches.add(0, new Patch(layer.motion(), drawn));
            }
            covered.or(opaque);
        }
        JsonArray json = new JsonArray();
        for (Patch patch : patches) {
            JsonObject entry = patch.motion.json();
            byte[] mask = new byte[MASK_BYTES];
            byte[] used = patch.texels.toByteArray();
            System.arraycopy(used, 0, mask, 0, used.length);
            entry.addProperty("texels", Base64.getEncoder().encodeToString(mask));
            json.add(entry);
        }
        return json;
    }

    /**
     * Reads what somebody else's game sent, so nothing in it is believed: an entry that is
     * not an effect this version knows, over a mask of the right size, is passed over.
     *
     * @return null when nothing is left to paint
     */
    public static FlatMotion read(JsonElement json, boolean slim) {
        List<Patch> patches = new ArrayList<>();
        if (json instanceof JsonArray entries) {
            for (JsonElement element : entries) {
                Motion motion = Motion.parse(element);
                BitSet texels = motion == null ? null : texels(element.getAsJsonObject().get("texels"));
                if (texels != null && patches.size() < MAX_EFFECTS) {
                    patches.add(new Patch(motion, texels));
                }
            }
        }
        return patches.isEmpty() ? null : new FlatMotion(List.copyOf(patches), slim);
    }

    private static BitSet texels(JsonElement value) {
        if (value == null || !value.isJsonPrimitive()) {
            return null;
        }
        try {
            byte[] mask = Base64.getDecoder().decode(value.getAsString());
            return mask.length == MASK_BYTES ? BitSet.valueOf(mask) : null;
        } catch (IllegalArgumentException notBase64) {
            return null;
        }
    }

    @Override
    public long frame(long millis) {
        return Motion.frame(millis);
    }

    @Override
    public void paint(byte[] rgba, long millis) {
        int[] out = new int[Composition.BYTES];
        for (Patch patch : this.patches) {
            int[] layer = new int[Composition.BYTES];
            for (int texel = patch.texels.nextSetBit(0); texel >= 0; texel = patch.texels.nextSetBit(texel + 1)) {
                for (int channel = texel * 4; channel < texel * 4 + 4; channel++) {
                    layer[channel] = rgba[channel] & 0xFF;
                }
            }
            MotionPaint.paint(layer, patch.motion, patch.motion.phase(Motion.frame(millis)), this.slim, out);
            for (int texel = patch.texels.nextSetBit(0); texel >= 0; texel = patch.texels.nextSetBit(texel + 1)) {
                for (int channel = texel * 4; channel < texel * 4 + 3; channel++) {
                    rgba[channel] = (byte) out[channel];
                }
            }
        }
    }
}
