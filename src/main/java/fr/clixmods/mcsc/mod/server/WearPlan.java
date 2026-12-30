/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.util.OptionalLong;

/**
 * How often one player may be shown with another skin, whatever their client asks: each
 * change sends them again to everyone around.
 *
 * <p>A change that comes too soon waits its turn, and only the last one asked for is shown.
 * Plain arithmetic over a clock passed in, and touched by the server's thread alone.
 */
final class WearPlan {
    /** The least time between two changes. */
    static final long GAP = 5_000;
    static final int HOURLY = 240;
    static final long HOUR = 3_600_000;

    private boolean waiting;
    private long nextAllowed;
    private long hourStart;
    private int thisHour;

    /** @return how long before the skin asked for may be shown, or empty when one is already due */
    OptionalLong ask(long now) {
        if (this.waiting) {
            return OptionalLong.empty();
        }
        this.waiting = true;
        if (now - this.hourStart >= HOUR) {
            this.hourStart = now;
            this.thisHour = 0;
        }
        long wait = this.thisHour >= HOURLY ? this.hourStart + HOUR - now : Math.min(GAP, this.nextAllowed - now);
        return OptionalLong.of(Math.max(0, wait));
    }

    /** The wait is over. {@code changed} says whether anything was shown. */
    void due(boolean changed, long now) {
        this.waiting = false;
        if (changed) {
            this.thisHour++;
            this.nextAllowed = now + GAP;
        }
    }
}
