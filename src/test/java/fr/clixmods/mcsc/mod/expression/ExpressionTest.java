/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.expression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.clixmods.mcsc.mod.face.FaceClock.State;
import org.junit.jupiter.api.Test;

class ExpressionTest {
    private static PlayerStatus status(boolean asleep, boolean hurt, boolean underWater, float air,
                                       boolean onFire, float health, int food, boolean bouncing) {
        return new PlayerStatus(asleep, hurt, underWater, air, onFire, health, food, bouncing);
    }

    @Test
    void aPlayerInGoodShapeHasNoExpression() {
        assertNull(Expression.of(PlayerStatus.WELL));
    }

    @Test
    void theMostPressingComesFirst() {
        assertEquals(Expression.SLEEP, Expression.of(status(true, true, true, 0, true, 0.1F, 0, true)));
        assertEquals(Expression.HURT, Expression.of(status(false, true, true, 0, true, 0.1F, 0, true)));
        assertEquals(Expression.DROWN, Expression.of(status(false, false, true, 0, true, 0.1F, 0, true)));
        assertEquals(Expression.BURN, Expression.of(status(false, false, false, 0, true, 0.1F, 0, true)));
        assertEquals(Expression.WEAK, Expression.of(status(false, false, false, 1, false, 0.3F, 0, true)));
        assertEquals(Expression.JOY, Expression.of(status(false, false, false, 1, false, 1, 0, true)));
        assertEquals(Expression.HUNGRY, Expression.of(status(false, false, false, 1, false, 1, 6, false)));
    }

    @Test
    void nothingJustAboveAThreshold() {
        assertNull(Expression.of(status(false, false, true, 0.9F, false, 0.35F, 7, false)));
        // Out of the water, getting its breath back.
        assertNull(Expression.of(status(false, false, false, 0.1F, false, 1, 20, false)));
    }

    @Test
    void theHungerOfAnotherPlayerIsNotGuessed() {
        assertNull(Expression.of(status(false, false, false, 1, false, 1, PlayerStatus.UNKNOWN_FOOD, false)));
    }

    @Test
    void aHitShutsTheEyesAtOnceThenOpensThemByHalves() {
        ExpressionPlayer player = new ExpressionPlayer();
        assertNull(player.update(null, 0));
        assertEquals(new State(0, 0, 2, 1), player.update(Expression.HURT, 1));
        assertEquals(2, player.update(null, 1.2).lid());
        assertEquals(new State(0, 0, 2, 0), player.update(null, 1.5));
        assertEquals(1, player.update(null, 1.565).lid());
        assertNull(player.update(null, 1.63));
    }

    @Test
    void sleepComesSlowly() {
        ExpressionPlayer player = new ExpressionPlayer();
        double[] times = {0, 0.2, 0.36, 0.5, 0.71, 2};
        int[] lids = {0, 0, 1, 1, 2, 2};
        for (int i = 0; i < times.length; i++) {
            assertEquals(lids[i], player.update(Expression.SLEEP, times[i]).lid());
        }
    }

    @Test
    void aHitInterruptsHungerWhichComesBack() {
        ExpressionPlayer player = new ExpressionPlayer();
        player.update(Expression.HUNGRY, 0);
        assertEquals(2, player.update(Expression.HURT, 0.35).lid());
        player.update(Expression.HUNGRY, 0.9);
        assertEquals(Expression.HUNGRY, player.playing());
        assertEquals(1, player.update(Expression.HUNGRY, 1.2).lid());
    }

    @Test
    void aFlameThatFlickersDoesNotTwitchTheFace() {
        ExpressionPlayer player = new ExpressionPlayer();
        for (int i = 0; i < 12; i++) {
            player.update(i % 2 == 0 ? Expression.BURN : null, i * 0.05);
            assertEquals(Expression.BURN, player.playing());
        }
    }

    @Test
    void joyIsThreeJumpsOnTheSpot() {
        Bounces bounces = new Bounces();
        assertFalse(jump(bounces, 0, false));
        assertFalse(jump(bounces, 0.6, false));
        assertTrue(jump(bounces, 1.2, false));
        assertFalse(bounces.update(true, 64, false, 3));
    }

    @Test
    void neitherRunningJumpsNorStepsDownAreJoy() {
        Bounces running = new Bounces();
        Bounces falling = new Bounces();
        for (int i = 0; i < 8; i++) {
            assertFalse(jump(running, i * 0.6, true));
            falling.update(true, 64 - i, false, i * 0.6);
            assertFalse(falling.update(false, 63.9 - i, false, i * 0.6 + 0.05));
        }
    }

    private static boolean jump(Bounces bounces, double at, boolean running) {
        bounces.update(true, 64, running, at);
        return bounces.update(false, 64.42, running, at + 0.05);
    }
}
