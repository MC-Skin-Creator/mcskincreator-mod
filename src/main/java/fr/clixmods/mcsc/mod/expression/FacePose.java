/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.expression;

/**
 * A face for one moment, in terms any skin can answer.
 *
 * @param lids  0 open, 1 half shut, 2 shut
 * @param mouth 0 at rest, 1 open, 2 smiling
 * @param dx    where the eyes look, in texels: +1 is the right of the screen
 * @param dy    the same downwards: +1 is down
 */
public record FacePose(int lids, int mouth, int dx, int dy) {
    public static final FacePose REST = new FacePose(0, 0, 0, 0);

    static FacePose of(int lids, int mouth) {
        return new FacePose(lids, mouth, 0, 0);
    }

    FacePose withLids(int lids) {
        return new FacePose(lids, this.mouth, this.dx, this.dy);
    }
}
