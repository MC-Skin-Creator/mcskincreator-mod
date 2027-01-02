/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.expression;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;

/** Reads a {@link PlayerStatus} from the running game: what the client already knows, and no more. */
final class PlayerStatusReader {
    private PlayerStatusReader() {
    }

    static PlayerStatus of(AbstractClientPlayer player, boolean bouncing) {
        // A player who cannot be hurt has neither hearts nor drumsticks on screen to look tired of.
        boolean carefree = player.getAbilities().invulnerable;
        return new PlayerStatus(player.isSleeping() || player.isDeadOrDying(), player.hurtTime > 0,
                player.isUnderWater(), share(player.getAirSupply(), player.getMaxAirSupply()),
                player.isOnFire(), carefree ? 1 : share(player.getHealth(), player.getMaxHealth()),
                // The server sends a player their own hunger and nobody else's.
                player instanceof LocalPlayer && !carefree ? player.getFoodData().getFoodLevel() : PlayerStatus.UNKNOWN_FOOD,
                bouncing);
    }

    private static float share(float left, float all) {
        return all <= 0 ? 1 : Math.max(0, Math.min(1, left / all));
    }
}
