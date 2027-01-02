/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.world.entity.LivingEntity;

/**
 * The part of a player's movement the game keeps no smooth track of: going up or down, and
 * turning. It is drawn several times a frame under a shader pack, so time is measured and
 * not counted.
 */
public final class Momentum {
    /** The speed of a jump, and the one a fall is at its strongest from, in blocks a tick. */
    private static final double JUMP = 0.42;
    private static final double FALL = 0.8;
    /** The turn that swings what hangs all the way, in degrees a tick. */
    private static final double TURN = 14;
    /** Past this many seconds unseen, the character starts from rest. */
    private static final double FORGOTTEN = 1;

    private final Spring lift = new Spring(140, 15);
    private final Spring turn = new Spring(60, 8);
    private long seen;
    private int tick = -1;
    private float facing;
    private double turning;
    private double climbing;

    /** Of the players drawn lately; one who leaves goes with their entity. */
    private static final Map<LivingEntity, Momentum> ALL = new WeakHashMap<>();

    private Momentum() {
    }

    /** The momentum of {@code entity}, followed up to now. Client thread only. */
    public static Momentum of(LivingEntity entity) {
        Momentum momentum = ALL.computeIfAbsent(entity, unseen -> new Momentum());
        momentum.follow(entity);
        return momentum;
    }

    private void follow(LivingEntity entity) {
        long now = System.nanoTime();
        double seconds = (now - this.seen) / 1e9;
        this.seen = now;
        if (seconds > FORGOTTEN || entity.tickCount < this.tick) {
            this.lift.reset();
            this.turn.reset();
            this.tick = entity.tickCount;
            this.facing = entity.yBodyRotO;
            this.turning = 0;
            this.climbing = 0;
            return;
        }
        if (entity.tickCount > this.tick) {
            // The facing of the last tick: an inventory screen writes over the current one.
            double turned = Math.IEEEremainder(entity.yBodyRotO - this.facing, 360);
            this.turning = Drive.clamp(-turned / (entity.tickCount - this.tick) / TURN, -1, 1);
            this.facing = entity.yBodyRotO;
            this.tick = entity.tickCount;
            // Where they are and not their speed, which the game only knows of its own player.
            double climbed = entity.onGround() || entity.isPassenger() ? 0 : entity.getY() - entity.yo;
            this.climbing = Drive.clamp(climbed / (climbed > 0 ? JUMP : FALL), -1, 1);
        }
        this.lift.follow(this.climbing, seconds);
        this.turn.follow(this.turning, seconds);
    }

    /** Up to 1 going up, down to -1 falling. */
    public double lift() {
        return Drive.clamp(this.lift.value(), -1, 1);
    }

    /** -1 to 1, positive when turning to its own left. */
    public double turn() {
        return Drive.clamp(this.turn.value(), -1, 1);
    }
}
