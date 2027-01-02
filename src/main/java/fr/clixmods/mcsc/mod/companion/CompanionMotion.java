/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.companion;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.util.Mth;

/**
 * What a companion remembers from one frame to the next, which {@link CompanionPose} does not:
 * it jumps to its next perch instead of appearing there, and takes off and lands smoothly.
 * One memory per entity, of the few last seen.
 */
final class CompanionMotion {
    private static final int REMEMBERED = 32;
    /** Nobody drew it for this long: it starts afresh. */
    private static final double FORGOTTEN = 0.5;
    private static final double HOP = 0.32;
    private static final double AIR_PER_SECOND = 6;

    private static final Map<Integer, CompanionMotion> BY_ENTITY = new LinkedHashMap<>(16, 0.75F, true);

    private double seen = Double.NEGATIVE_INFINITY;
    private double air;
    private CompanionPose.Perch perch;
    private CompanionPose.Perch from;
    private double left;

    private CompanionMotion() {
    }

    static CompanionMotion of(int entity) {
        CompanionMotion motion = BY_ENTITY.computeIfAbsent(entity, id -> new CompanionMotion());
        if (BY_ENTITY.size() > REMEMBERED) {
            Iterator<CompanionMotion> oldest = BY_ENTITY.values().iterator();
            oldest.next();
            oldest.remove();
        }
        return motion;
    }

    /** Takes the time of the frame, before anything else is asked; eases {@link #air()} on the way. */
    void frame(double seconds, boolean airborne) {
        double passed = seconds - this.seen;
        if (passed < 0 || passed > FORGOTTEN) {
            this.perch = null;
            this.from = null;
            this.air = airborne ? 1 : 0;
            passed = 0;
        }
        this.seen = seconds;
        // A shader pack draws the character several times a frame, no time passing in between.
        this.left = Math.max(0, this.left - passed);
        double step = passed * AIR_PER_SECOND;
        this.air = airborne ? Math.min(1, this.air + step) : Math.max(0, this.air - step);
    }

    double air() {
        return this.air;
    }

    /** Where it is on its way to {@code to}. */
    CompanionPose.Perch towards(CompanionPose.Perch to) {
        if (this.perch != null && this.perch.spot() != to.spot()) {
            this.from = this.perch;
            this.left = HOP;
        }
        if (this.from == null || this.left <= 0) {
            this.from = null;
            this.perch = to;
            return to;
        }
        double u = 1 - this.left / HOP;
        // From one shoulder to the other, the head is in the way.
        double arc = (Math.abs(to.x() - this.from.x()) > 8 ? 11 : 3) * Math.sin(u * Math.PI);
        CompanionPose.Perch between = new CompanionPose.Perch(to.spot(),
                Mth.lerp(u, this.from.x(), to.x()), Mth.lerp(u, this.from.y(), to.y()) + arc,
                Mth.lerp(u, this.from.z(), to.z()), Mth.lerp(u, this.from.tilt(), to.tilt()),
                Mth.lerp(u, this.from.yaw(), to.yaw()), 0);
        // Kept as the way there, so that a change of mind in the air starts from the air.
        this.perch = between;
        return between;
    }
}
