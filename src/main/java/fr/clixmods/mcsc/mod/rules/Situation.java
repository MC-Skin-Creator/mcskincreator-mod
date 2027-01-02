/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.rules;

import java.util.List;

/**
 * What is happening to the player, as far as a rule can ask: read from the game once a
 * tick by {@link SituationReader}, and holding nothing of the game's.
 *
 * @param health    in points, two to a heart, as is {@code maxHealth}
 * @param food      in points, two to a drumstick, out of {@link #FULL_FOOD}
 * @param sky       day or night, or neither where the time never moves
 * @param armored   whether the armour bar shows anything
 * @param equipment the names of the items worn, head, chest, legs then feet, such as
 *                  {@code diamond_helmet}; empty for a slot with nothing in it
 */
public record Situation(float health, float maxHealth, int food, Sky sky, boolean armored,
                        List<String> equipment, boolean raining, Place place,
                        boolean underWater, boolean onFire) {
    public static final int FULL_FOOD = 20;

    public enum Sky { DAY, NIGHT, NONE }

    public enum Place { NETHER, END, ELSEWHERE }

    private static final long DAY_LENGTH = 24_000L;
    private static final long NIGHTFALL = 13_000L;
    private static final long SUNRISE = 23_000L;

    /**
     * Day or night at {@code time}, which counts from the world's first morning. Night runs
     * from {@code /time set night} to the first light, rain or not: the game's own idea of
     * the dark also depends on the weather.
     */
    public static Sky skyAt(long time) {
        long hour = Math.floorMod(time, DAY_LENGTH);
        return hour >= NIGHTFALL && hour < SUNRISE ? Sky.NIGHT : Sky.DAY;
    }
}
