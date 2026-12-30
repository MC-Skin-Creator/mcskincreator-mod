/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalLong;

import org.junit.jupiter.api.Test;

class WearPlanTest {
    private static final long START = 1_790_000_000_000L;

    @Test
    void theFirstChangeIsShownAtOnceAndTheNextWaits() {
        WearPlan plan = new WearPlan();
        assertEquals(OptionalLong.of(0), plan.ask(START));
        plan.due(true, START);
        assertEquals(OptionalLong.of(WearPlan.GAP - 1000), plan.ask(START + 1000));
        assertTrue(plan.ask(START + 2000).isEmpty(), "one is already due");
        plan.due(true, START + WearPlan.GAP);
        assertEquals(OptionalLong.of(0), plan.ask(START + WearPlan.GAP * 3));
    }

    @Test
    void whatChangedNothingCostsNothing() {
        WearPlan plan = new WearPlan();
        plan.ask(START);
        plan.due(false, START);
        assertEquals(OptionalLong.of(0), plan.ask(START + 1));
    }

    @Test
    void anHourHoldsSoManyChangesAndNoMore() {
        WearPlan plan = new WearPlan();
        long now = START;
        for (int change = 0; change < WearPlan.HOURLY; change++) {
            assertEquals(OptionalLong.of(0), plan.ask(now));
            plan.due(true, now);
            now += WearPlan.GAP;
        }
        assertEquals(OptionalLong.of(START + WearPlan.HOUR - now), plan.ask(now));
    }

    @Test
    void aClockSetBackDoesNotHoldAPlayerForLong() {
        WearPlan plan = new WearPlan();
        plan.ask(START);
        plan.due(true, START);
        assertEquals(OptionalLong.of(WearPlan.GAP), plan.ask(START - 1_000_000));
    }
}
