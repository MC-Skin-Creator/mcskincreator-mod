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
 * When the server may ask Mojang for one player's profile, however often that player asks.
 *
 * <p>A request is followed by a look at once, then by others further and further apart
 * while Mojang still hands out the old profile. A request that arrives meanwhile starts no
 * second series: it replaces what the running one waits for. So a player is looked up at
 * most once every {@link #GAP} milliseconds and {@link #HOURLY} times an hour, whatever
 * they send.
 *
 * <p>Plain arithmetic over a clock passed in, and touched by the server's thread alone.
 */
final class LookupPlan {
    /** The least time between two looks at one player's profile. */
    static final long GAP = 5_000;

    /** How many looks one player can cost in an hour. */
    static final int HOURLY = 60;

    static final long HOUR = 3_600_000;

    /** The waits after a look that brought nothing new. The request is given up after the last. */
    private static final long[] WAITS = {GAP, 10_000, 20_000, 40_000, 60_000, 60_000};

    /** The skin waited for, or null for whatever is new. */
    private SkinRequest wanted;
    /** Whether the player typed the request themselves, and so is told how it ended. */
    private boolean tell;
    private boolean running;
    private int looks;
    private long nextAllowed;
    private long hourStart;
    private int thisHour;

    /**
     * Takes a request in.
     *
     * @return how long to wait before looking, or empty when a look is already on its way or
     *         the hour's looks are spent
     */
    OptionalLong ask(SkinRequest wanted, boolean tell, long now) {
        if (this.running) {
            // A bare request asks for less than the one running: it changes nothing.
            if (wanted != null && !wanted.equals(this.wanted)) {
                this.wanted = wanted;
                this.looks = 0;
            }
            this.tell |= tell;
            return OptionalLong.empty();
        }
        if (spent(now)) {
            return OptionalLong.empty();
        }
        this.wanted = wanted;
        this.tell = tell;
        this.running = true;
        this.looks = 0;
        // Never more than the gap, even if the machine's clock was set back meanwhile.
        return OptionalLong.of(Math.min(GAP, Math.max(0, this.nextAllowed - now)));
    }

    /** Counts a look that has just been made. */
    void looked(long now) {
        if (now - this.hourStart >= HOUR) {
            this.hourStart = now;
            this.thisHour = 0;
        }
        this.thisHour++;
        this.looks++;
        this.nextAllowed = now + GAP;
    }

    /** How long to wait before looking again, or empty when the request is given up. */
    OptionalLong again(long now) {
        if (this.looks > WAITS.length || spent(now)) {
            this.running = false;
            return OptionalLong.empty();
        }
        return OptionalLong.of(WAITS[Math.max(0, this.looks - 1)]);
    }

    /** Ends the request, answered or not. */
    void end() {
        this.running = false;
    }

    SkinRequest wanted() {
        return this.wanted;
    }

    boolean tell() {
        return this.tell;
    }

    /** Whether the hour's looks are used up. */
    boolean spent(long now) {
        return this.thisHour >= HOURLY && now - this.hourStart < HOUR;
    }

    /** Whether forgetting this plan would let nobody look more often. */
    boolean stale(long now) {
        return !this.running && now - this.hourStart >= HOUR && now >= this.nextAllowed;
    }
}
