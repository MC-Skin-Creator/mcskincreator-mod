/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.expression;

import fr.clixmods.mcsc.mod.face.FaceClock.State;

/**
 * Plays the expressions one after the other: how long each one stays, and eyelids that
 * close and open one step at a time. The time is given, never read.
 */
public final class ExpressionPlayer {
    private Expression current;
    private double since;

    /** The eyelids as last shown, when they last moved, and how fast they open again. */
    private int lids;
    private double moved;
    private double out;

    Expression playing() {
        return this.current;
    }

    /** The face at {@code now}, in seconds, or null once it is back at rest. */
    public State update(Expression wanted, double now) {
        if (wanted != this.current) {
            boolean overruled = this.current != null && wanted != null
                    && wanted.ordinal() < this.current.ordinal();
            if (this.current == null || overruled || now - this.since >= this.current.hold) {
                begin(wanted, now);
            }
        }
        State target = this.current == null ? State.REST
                : this.current.pose(Math.max(0, now - this.since));
        double step = this.current == null ? this.out
                : target.lid() > this.lids ? this.current.lidIn : this.current.lidOut;
        while (this.lids != target.lid() && now - this.moved >= step) {
            this.lids += Integer.signum(target.lid() - this.lids);
            this.moved += step;
        }
        if (this.lids == target.lid()) {
            this.moved = now;
        }
        return this.current == null && this.lids == 0 ? null
                : new State(target.dx(), target.dy(), this.lids, target.mouth());
    }

    private void begin(Expression expression, double now) {
        if (this.current != null) {
            this.out = this.current.lidOut;
        }
        this.current = expression;
        this.since = now;
        this.moved = now;
    }
}
