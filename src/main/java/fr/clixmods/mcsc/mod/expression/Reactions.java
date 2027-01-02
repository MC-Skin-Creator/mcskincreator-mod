/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.expression;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import fr.clixmods.mcsc.mod.face.FaceClock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;

/**
 * What the game puts on the face of each player, as they are drawn.
 *
 * <p>Nothing here belongs to the player of this client: a hit, a bed, a fire are read on
 * anybody in sight, so a face received from another player reacts without a message being
 * sent. Hunger alone is private to each client.
 */
public final class Reactions {
    /** Weak: a player out of sight is forgotten with their entity. */
    private static final Map<AbstractClientPlayer, Reactions> SEEN = new WeakHashMap<>();

    private final ExpressionPlayer player = new ExpressionPlayer();
    private final Bounces bounces = new Bounces();

    private Reactions() {
    }

    /**
     * The face the game calls for, or null when it is at rest or the player is not in the
     * world. On the client thread only.
     */
    public static FaceClock.State of(UUID id) {
        AbstractClientPlayer player = find(id);
        return player == null ? null : SEEN.computeIfAbsent(player, seen -> new Reactions())
                .look(player, System.nanoTime() / 1e9);
    }

    private FaceClock.State look(AbstractClientPlayer seen, double now) {
        boolean bouncing = this.bounces.update(seen.onGround(), seen.getY(), seen.isSprinting(), now);
        return this.player.update(Expression.of(PlayerStatusReader.of(seen, bouncing)), now);
    }

    private static AbstractClientPlayer find(UUID id) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.player.getUUID().equals(id)) {
            return client.player;
        }
        ClientLevel level = client.level;
        if (level != null) {
            for (AbstractClientPlayer player : level.players()) {
                if (player.getUUID().equals(id)) {
                    return player;
                }
            }
        }
        return null;
    }
}
