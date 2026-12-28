/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.paint;

import fr.clixmods.mcsc.engine.Model;

/** The two shells of the player model: the body, and what is worn over it. */
public enum SkinShell {
    INNER("base"),
    OUTER("over");

    private final String id;

    SkinShell(String id) {
        this.id = id;
    }

    /** What {@code mcsc-engine} calls it. */
    public String id() {
        return this.id;
    }

    /** Whether a texel is on this shell. One that no part of the model shows is on neither. */
    public boolean holds(int x, int y, boolean slim) {
        Model.Texel texel = Model.texelInfo(x, y, slim);
        return texel != null && this.id.equals(texel.layer());
    }
}
