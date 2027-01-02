/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.expression;

/**
 * What a client knows of a player, and no more.
 *
 * @param air      the air left, from 1 down to 0
 * @param health   the life left, from 1 down to 0
 * @param food     out of 20, or {@link #UNKNOWN_FOOD} for anybody but the player of this
 *                 client: the server tells nobody else
 * @param bouncing jumping on the spot, again and again
 */
public record PlayerStatus(boolean asleep, boolean hurt, boolean underWater, float air, boolean onFire,
                           float health, int food, boolean bouncing) {
    public static final int UNKNOWN_FOOD = -1;

    public static final PlayerStatus WELL = new PlayerStatus(false, false, false, 1, false, 1, 20, false);
}
