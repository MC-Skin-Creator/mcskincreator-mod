/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.glow;

import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.SkinProject;
import fr.clixmods.mcsc.mod.skin.Composite;

/**
 * What of a skin stays lit in the dark: the composed sheet again, with the glow of each
 * texel for an alpha. Laid over the skin at full light, it gives
 * {@code colour x (light x (1 - glow) + glow)}, which is what the site draws.
 *
 * <p>The glow stacks the way the colours do: a layer hides the glow of what it covers, in
 * proportion to its opacity. The calculation is the site's ({@code engine/glow.ts}); a
 * change there is carried over here. The skin itself is never touched.
 */
public final class GlowSheet {
    private GlowSheet() {
    }

    /**
     * @param composed the stack composed, as {@link Composite#of(SkinProject, Composite.Pixels)}
     *                 gives it
     * @return a 64x64 RGBA sheet, or null when nothing that shows glows
     */
    public static byte[] of(SkinProject project, Composite.Pixels pixels, byte[] composed) {
        if (composed == null || composed.length != Composite.BYTES
                || project.layers().stream().noneMatch(layer -> layer.visible() && layer.glow() > 0)) {
            return null;
        }
        double[] glow = new double[Composite.BYTES / 4];
        for (Layer layer : project.layers()) {
            byte[] buffer = layer.visible() ? Composite.buffer(layer, project.isSlim(), pixels) : null;
            if (buffer == null || buffer.length < Composite.BYTES) {
                continue;
            }
            double opacity = layer.opacity() / 100.0;
            double own = layer.glow() / 100.0;
            for (int texel = 0; texel < glow.length; texel++) {
                // Neither a colour key nor an adjustment changes an alpha: the layer's own will do.
                double alpha = (buffer[texel * 4 + 3] & 0xFF) / 255.0 * opacity;
                glow[texel] = own * alpha + glow[texel] * (1 - alpha);
            }
        }
        byte[] sheet = new byte[Composite.BYTES];
        boolean any = false;
        for (int texel = 0; texel < glow.length; texel++) {
            int alpha = (int) Math.round(glow[texel] * 255);
            if (alpha > 0) {
                any = true;
                System.arraycopy(composed, texel * 4, sheet, texel * 4, 3);
                sheet[texel * 4 + 3] = (byte) alpha;
            }
        }
        return any ? sheet : null;
    }
}
