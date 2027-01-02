/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalLong;

import fr.clixmods.mcsc.mod.skin.SkinModel;
import org.junit.jupiter.api.Test;

/** How often one player can have the server ask Mojang, whatever they send. */
class LookupPlanTest {
    private static final long NOW = 1_800_000_000_000L;
    private static final SkinRequest FIRST = new SkinRequest("a1", SkinModel.WIDE);
    private static final SkinRequest SECOND = new SkinRequest("b2", SkinModel.SLIM);

    private final LookupPlan plan = new LookupPlan();

    @Test
    void theFirstRequestIsLookedUpAtOnce() {
        assertEquals(OptionalLong.of(0), this.plan.ask(FIRST, false, NOW));
        assertEquals(FIRST, this.plan.wanted());
    }

    @Test
    void aRequestMadeMeanwhileReplacesTheFirstAndStartsNothing() {
        this.plan.ask(FIRST, false, NOW);

        assertEquals(OptionalLong.empty(), this.plan.ask(SECOND, false, NOW));
        assertEquals(SECOND, this.plan.wanted());
    }

    @Test
    void typingTheCommandMeanwhileKeepsWhatIsWaitedFor() {
        this.plan.ask(FIRST, false, NOW);

        assertEquals(OptionalLong.empty(), this.plan.ask(null, true, NOW));
        assertEquals(FIRST, this.plan.wanted());
        assertTrue(this.plan.tell());
    }

    @Test
    void theNextRequestWaitsForTheGap() {
        this.plan.ask(FIRST, false, NOW);
        this.plan.looked(NOW);
        this.plan.end();

        assertEquals(OptionalLong.of(LookupPlan.GAP - 1_000), this.plan.ask(SECOND, false, NOW + 1_000));
    }

    @Test
    void aClockSetBackDoesNotLockAPlayerOut() {
        this.plan.ask(FIRST, false, NOW);
        this.plan.looked(NOW);
        this.plan.end();

        assertEquals(OptionalLong.of(LookupPlan.GAP), this.plan.ask(SECOND, false, NOW - LookupPlan.HOUR));
    }

    @Test
    void anUnansweredRequestIsGivenUpInTheEnd() {
        long now = NOW + this.plan.ask(FIRST, false, NOW).orElseThrow();
        int looks = 0;
        OptionalLong again = OptionalLong.of(0);
        while (again.isPresent()) {
            now += again.getAsLong();
            this.plan.looked(now);
            looks++;
            again = this.plan.again(now);
            assertTrue(again.isEmpty() || again.getAsLong() >= LookupPlan.GAP);
        }

        assertEquals(7, looks);
        assertTrue(now - NOW <= 200_000, "given up within a few minutes");
        assertTrue(this.plan.ask(SECOND, false, now).isPresent(), "and a new one can start");
    }

    /** The worst a player can do: a different skin asked for at every look, for ever. */
    @Test
    void aPlayerWhoNeverStopsAskingIsHeldToTheHoursLooks() {
        long now = NOW;
        int looks = 0;
        OptionalLong wait = OptionalLong.empty();
        while (now < NOW + LookupPlan.HOUR) {
            if (wait.isEmpty()) {
                wait = this.plan.ask(looks % 2 == 0 ? FIRST : SECOND, false, now);
            }
            if (wait.isEmpty()) {
                now += 1_000;
                continue;
            }
            now += wait.getAsLong();
            this.plan.looked(now);
            looks++;
            this.plan.ask(looks % 2 == 0 ? FIRST : SECOND, false, now);
            wait = this.plan.again(now);
        }

        assertEquals(LookupPlan.HOURLY, looks);
        assertTrue(this.plan.ask(FIRST, false, NOW + LookupPlan.HOUR).isPresent(), "until the hour is over");
    }

    @Test
    void aPlanIsForgottenOnlyOnceItLimitsNothing() {
        this.plan.ask(FIRST, false, NOW);
        assertFalse(this.plan.stale(NOW + 2 * LookupPlan.HOUR), "still running");
        this.plan.looked(NOW);
        this.plan.end();
        assertFalse(this.plan.stale(NOW + 1_000));
        assertTrue(this.plan.stale(NOW + LookupPlan.HOUR));
    }
}
