/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.rules.Condition.Kind;

class RuleChooserTest {
    private static final SkinRule HURT = new SkinRule("hurt", Condition.of(Kind.HEALTH).withAmount(3), "a");
    private static final SkinRule DAY = new SkinRule("day", Condition.of(Kind.DAY), "b");
    private static final Predicate<SkinRule> ALL = rule -> true;

    private final RuleChooser chooser = new RuleChooser();

    private SkinRule tick(List<SkinRule> rules, float health, int times) {
        SkinRule worn = null;
        for (int count = 0; count < times; count++) {
            worn = this.chooser.tick(rules, ConditionTest.at(health, 20), ALL);
        }
        return worn;
    }

    @Test
    void theFirstRuleThatHoldsWins() {
        assertEquals(HURT, tick(List.of(HURT, DAY), 4, 1));
        this.chooser.reset();
        assertEquals(DAY, tick(List.of(DAY, HURT), 4, 1));
        this.chooser.reset();
        assertEquals(DAY, tick(List.of(HURT, DAY), 20, 1));
    }

    @Test
    void withNoneTheUsualSkinIsWorn() {
        assertNull(tick(List.of(HURT), 20, 40));
        assertNull(tick(List.of(), 2, 40));
    }

    @Test
    void aChangeWaitsASecond() {
        tick(List.of(HURT, DAY), 20, 5);
        assertEquals(DAY, tick(List.of(HURT, DAY), 4, RuleChooser.DELAY - 1));
        assertEquals(HURT, tick(List.of(HURT, DAY), 4, 1));
    }

    @Test
    void whatDoesNotLastChangesNothing() {
        List<SkinRule> rules = List.of(HURT);
        tick(rules, 20, 5);
        for (int time = 0; time < 10; time++) {
            assertNull(tick(rules, 4, RuleChooser.DELAY / 2));
            assertNull(tick(rules, 20, RuleChooser.DELAY / 2));
        }
    }

    @Test
    void healthAroundTheThresholdKeepsTheSkinOn() {
        List<SkinRule> rules = List.of(HURT);
        assertEquals(HURT, tick(rules, 6, 1));
        for (int time = 0; time < 10; time++) {
            assertEquals(HURT, tick(rules, 7, RuleChooser.DELAY * 2));
            assertEquals(HURT, tick(rules, 6, RuleChooser.DELAY * 2));
        }
        tick(rules, 9, RuleChooser.DELAY);
        assertNull(tick(rules, 7, RuleChooser.DELAY * 2), "and once off, it takes the threshold again");
    }

    @Test
    void aSkinThatIsNotThereLeavesItsTurn() {
        List<SkinRule> rules = List.of(HURT, DAY);
        assertEquals(DAY, this.chooser.tick(rules, ConditionTest.at(4, 20), rule -> rule != HURT));
    }

    @Test
    void anotherWorldStartsAfresh() {
        tick(List.of(HURT), 4, 1);
        this.chooser.reset();
        assertNull(tick(List.of(HURT), 7, 1), "the margin of the other world is not carried over");
    }
}
