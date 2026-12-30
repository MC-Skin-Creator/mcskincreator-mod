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
 * What has to be true for a rule's skin to be worn.
 *
 * <p>One kind, and the few details some kinds take. The details a kind does not take are at
 * their defaults, see {@link #of}, so two conditions that mean the same are equal.
 *
 * @param amount   the hearts or the drumsticks of a threshold, from {@link #LEAST} to
 *                 {@link #MOST}
 * @param piece    where the equipment is worn
 * @param material what it is made of
 */
public record Condition(Kind kind, int amount, Piece piece, Material material) {
    /** Ten hearts would always hold, so nine is the most a threshold can ask for. */
    public static final int LEAST = 1;
    public static final int MOST = 9;
    private static final int USUAL_AMOUNT = 3;

    private static final int POINTS = 2;
    /**
     * How far above its threshold a health or a food rule goes on holding, in points. A
     * skin put on at three hearts is taken off above four, not at three and a half and back.
     */
    private static final int MARGIN = 2;

    public enum Kind {
        HEALTH, FOOD, NIGHT, DAY, ARMOR, NO_ARMOR, WEARING, RAIN, UNDER_WATER, ON_FIRE, NETHER, END;

        /** The name it is stored and translated under. */
        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public boolean hasAmount() {
            return this == HEALTH || this == FOOD;
        }
    }

    /** A place equipment is worn, in the order of {@link Situation#equipment()}. */
    public enum Piece {
        ANY, HEAD, CHEST, LEGS, FEET;

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        private boolean covers(int slot) {
            return this == ANY || ordinal() - 1 == slot;
        }
    }

    /** What equipment is made of, told from the name of the item. */
    public enum Material {
        ANY(""), LEATHER("leather_"), CHAINMAIL("chainmail_"), COPPER("copper_"), IRON("iron_"),
        GOLD("golden_"), DIAMOND("diamond_"), NETHERITE("netherite_"), TURTLE("turtle_"), ELYTRA("elytra");

        private final String prefix;

        Material(String prefix) {
            this.prefix = prefix;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        private boolean makes(String item) {
            return !item.isEmpty() && item.startsWith(this.prefix);
        }
    }

    /** Keeps only the details {@code kind} takes. */
    public Condition {
        amount = kind.hasAmount() ? Math.max(LEAST, Math.min(MOST, amount)) : USUAL_AMOUNT;
        if (kind != Kind.WEARING) {
            piece = Piece.ANY;
            material = Material.ANY;
        }
    }

    public static Condition of(Kind kind) {
        return new Condition(kind, USUAL_AMOUNT, Piece.ANY, Material.ANY);
    }

    public Condition withAmount(int amount) {
        return new Condition(this.kind, amount, this.piece, this.material);
    }

    public Condition withPiece(Piece piece) {
        return new Condition(this.kind, this.amount, piece, this.material);
    }

    public Condition withMaterial(Material material) {
        return new Condition(this.kind, this.amount, this.piece, material);
    }

    /** @param held whether it held a moment ago, which is what gives a threshold its margin */
    public boolean holds(Situation now, boolean held) {
        return switch (this.kind) {
            case HEALTH -> low(now.health(), now.maxHealth(), held);
            case FOOD -> low(now.food(), Situation.FULL_FOOD, held);
            case NIGHT -> now.sky() == Situation.Sky.NIGHT;
            case DAY -> now.sky() == Situation.Sky.DAY;
            case ARMOR -> now.armored();
            case NO_ARMOR -> !now.armored();
            case WEARING -> wearing(now.equipment());
            case RAIN -> now.raining();
            case UNDER_WATER -> now.underWater();
            case ON_FIRE -> now.onFire();
            case NETHER -> now.place() == Situation.Place.NETHER;
            case END -> now.place() == Situation.Place.END;
        };
    }

    /** A full bar is never low, even when the margin would reach past its end. */
    private boolean low(float value, float full, boolean held) {
        return value < full && value <= this.amount * POINTS + (held ? MARGIN : 0);
    }

    private boolean wearing(List<String> equipment) {
        for (int slot = 0; slot < equipment.size(); slot++) {
            if (this.piece.covers(slot) && this.material.makes(equipment.get(slot))) {
                return true;
            }
        }
        return false;
    }
}
