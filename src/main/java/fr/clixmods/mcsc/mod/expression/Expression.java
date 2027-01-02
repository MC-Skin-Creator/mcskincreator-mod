/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.expression;

import java.util.function.Predicate;

import fr.clixmods.mcsc.mod.face.FaceClock.State;

/**
 * The expressions the game puts on a face, in order of priority: the first whose cause
 * holds is the one that shows. What is brief and violent comes before what lasts, or a
 * starving player would never wince.
 *
 * <p>The site plays the same table ({@code engine/expressions.ts}) for its preview. A
 * number changed here is changed there.
 */
public enum Expression {
    SLEEP(0.4, 0.35, 0.25, PlayerStatus::asleep),
    HURT(0.5, 0, 0.06, PlayerStatus::hurt),
    DROWN(0.6, 0.06, 0.06, status -> status.underWater() && status.air() <= Expression.LOW_AIR),
    BURN(0.6, 0.06, 0.06, PlayerStatus::onFire),
    WEAK(0.6, 0.12, 0.12, status -> status.health() <= Expression.LOW_HEALTH),
    JOY(1.2, 0.06, 0.06, PlayerStatus::bouncing),
    HUNGRY(0.6, 0.2, 0.12, status -> status.food() != PlayerStatus.UNKNOWN_FOOD
            && status.food() <= Expression.LOW_FOOD);

    /** Three hearts out of ten, and the three drumsticks under which the game stops a sprint. */
    private static final float LOW_HEALTH = 0.3F;
    private static final float LOW_AIR = 0.3F;
    private static final int LOW_FOOD = 6;

    /** The shortest time it stays once begun, in seconds: a flickering flame must not twitch a face. */
    final double hold;
    /** Time one step of the eyelids takes, in seconds, on the way in and on the way out. */
    final double lidIn;
    final double lidOut;
    private final Predicate<PlayerStatus> cause;

    Expression(double hold, double lidIn, double lidOut, Predicate<PlayerStatus> cause) {
        this.hold = hold;
        this.lidIn = lidIn;
        this.lidOut = lidOut;
        this.cause = cause;
    }

    /** What this status calls for, or null for a face at rest. */
    public static Expression of(PlayerStatus status) {
        for (Expression expression : values()) {
            if (expression.cause.test(status)) {
                return expression;
            }
        }
        return null;
    }

    /** The face, {@code t} seconds after the expression began. */
    State pose(double t) {
        return switch (this) {
            case SLEEP -> new State(0, 0, 2, 0);
            case HURT -> new State(0, 0, 2, 1);
            // Bubbles: the mouth opens and shuts, the eyes look for the surface.
            case DROWN -> new State(0, -1, 0, beat(t, 0.7, 0.35) ? 1 : 0);
            // Panic: the eyes dart from one side to the other.
            case BURN -> new State(beat(t, 0.5, 0.25) ? -1 : 1, 0, 0, 1);
            // Out of breath.
            case WEAK -> new State(0, 0, heavy(t, 3.2, 0.6), beat(t, 1.6, 0.6) ? 1 : 0);
            case JOY -> new State(0, 0, 0, 2);
            case HUNGRY -> new State(0, beat(t, 4, 2) ? 1 : 0, heavy(t, 4, 0.9), 0);
        };
    }

    /**
     * Eyelids that weigh: half shut, and shut for {@code shut} seconds at the end of each
     * period. Most eyes are one texel high and have no half shut: on them, only the long
     * blink tells.
     */
    private static int heavy(double t, double period, double shut) {
        return beat(t, period, period - shut) ? 1 : 2;
    }

    private static boolean beat(double t, double period, double on) {
        return t % period < on;
    }
}
