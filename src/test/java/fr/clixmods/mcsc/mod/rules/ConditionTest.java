/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.clixmods.mcsc.mod.rules.Condition.Kind;
import fr.clixmods.mcsc.mod.rules.Condition.Material;
import fr.clixmods.mcsc.mod.rules.Condition.Piece;

class ConditionTest {
    static final List<String> BARE = List.of("", "", "", "");

    /** Someone well, by day, with nothing on. */
    static Situation at(float health, int food) {
        return new Situation(health, 20, food, Situation.Sky.DAY, false, BARE, false,
                Situation.Place.ELSEWHERE, false, false);
    }

    private static Situation wearing(String head, String chest, String legs, String feet) {
        return new Situation(20, 20, 20, Situation.Sky.DAY, true, List.of(head, chest, legs, feet), false,
                Situation.Place.ELSEWHERE, false, false);
    }

    @Test
    void lowHealthIsLeftHigherThanItIsEntered() {
        Condition low = Condition.of(Kind.HEALTH).withAmount(3);
        assertFalse(low.holds(at(6.5F, 20), false));
        assertTrue(low.holds(at(6, 20), false));
        assertTrue(low.holds(at(8, 20), true), "still on at four hearts");
        assertFalse(low.holds(at(8.5F, 20), true));
    }

    @Test
    void lowFoodHasTheSameMargin() {
        Condition low = Condition.of(Kind.FOOD).withAmount(3);
        assertFalse(low.holds(at(20, 7), false));
        assertTrue(low.holds(at(20, 6), false));
        assertTrue(low.holds(at(20, 8), true));
        assertFalse(low.holds(at(20, 9), true));
    }

    @Test
    void aFullBarIsNeverLow() {
        Condition low = Condition.of(Kind.HEALTH).withAmount(Condition.MOST);
        assertTrue(low.holds(at(18, 20), false));
        assertTrue(low.holds(at(19.5F, 20), true));
        assertFalse(low.holds(at(20, 20), true));
        Situation tenPoints = new Situation(10, 10, 20, Situation.Sky.DAY, false, BARE, false,
                Situation.Place.ELSEWHERE, false, false);
        assertFalse(low.holds(tenPoints, false), "all the health they can have");
    }

    @Test
    void nightRunsFromTheCommandToTheFirstLight() {
        assertEquals(Situation.Sky.DAY, Situation.skyAt(0));
        assertEquals(Situation.Sky.DAY, Situation.skyAt(12_999));
        assertEquals(Situation.Sky.NIGHT, Situation.skyAt(13_000));
        assertEquals(Situation.Sky.NIGHT, Situation.skyAt(24_000 * 5 + 18_000));
        assertEquals(Situation.Sky.DAY, Situation.skyAt(23_000));
    }

    @Test
    void whereTimeStandsStillItIsNeitherDayNorNight() {
        Situation nether = new Situation(20, 20, 20, Situation.Sky.NONE, false, BARE, false,
                Situation.Place.NETHER, false, false);
        assertFalse(Condition.of(Kind.DAY).holds(nether, true));
        assertFalse(Condition.of(Kind.NIGHT).holds(nether, true));
        assertTrue(Condition.of(Kind.NETHER).holds(nether, false));
        assertFalse(Condition.of(Kind.END).holds(nether, false));
    }

    @Test
    void equipmentIsToldByItsPlaceAndItsMaterial() {
        Situation mixed = wearing("golden_helmet", "elytra", "", "iron_boots");
        Condition any = Condition.of(Kind.WEARING);
        assertTrue(any.holds(mixed, false));
        assertFalse(any.holds(at(20, 20), false));
        assertTrue(any.withMaterial(Material.IRON).holds(mixed, false));
        assertTrue(any.withMaterial(Material.ELYTRA).holds(mixed, false));
        assertFalse(any.withMaterial(Material.DIAMOND).holds(mixed, false));
        assertTrue(any.withPiece(Piece.HEAD).withMaterial(Material.GOLD).holds(mixed, false));
        assertFalse(any.withPiece(Piece.FEET).withMaterial(Material.GOLD).holds(mixed, false));
        assertFalse(any.withPiece(Piece.LEGS).holds(mixed, false));
    }

    @Test
    void armourIsWhatTheArmourBarShows() {
        assertTrue(Condition.of(Kind.ARMOR).holds(wearing("", "iron_chestplate", "", ""), false));
        assertTrue(Condition.of(Kind.NO_ARMOR).holds(at(20, 20), false));
        assertFalse(Condition.of(Kind.NO_ARMOR).holds(wearing("", "iron_chestplate", "", ""), true));
    }

    @Test
    void aConditionKeepsOnlyTheDetailsItTakes() {
        assertEquals(Condition.of(Kind.NIGHT), new Condition(Kind.NIGHT, 7, Piece.HEAD, Material.IRON));
        assertEquals(Condition.MOST, Condition.of(Kind.HEALTH).withAmount(40).amount());
    }
}
