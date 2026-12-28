/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.export;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import fr.clixmods.mcsc.mod.export.SkinSheet.Part;

/**
 * The avatars the site offers, in its order: ten drawn flat, texel by texel, and six
 * drawn from the character in three dimensions.
 */
public enum AvatarStyle {
    DROPS(0, 0, Facing.LEFT, Facing.RIGHT),
    PIXEL(0, 0, Facing.RIGHT, Facing.LEFT),
    CHEST(0, 0, Facing.RIGHT, Facing.LEFT),
    MASCOT(8, 80, Facing.RIGHT, Facing.LEFT),
    WALK(14, 70, Facing.LEFT, Facing.RIGHT),
    OUTLINE(-45, 30, new Solid(EnumSet.allOf(Part.class), null, 1, 1)),
    // As wide as the head alone: the shoulders run over, and the ring cuts them.
    MEDAL(20, 5, new Solid(upper(), new double[] {-4.5, 19, -4.5, 4.5, 32.5, 4.5}, 1, 1)),
    CARTOON(0, 0),
    FACE(0, 0),
    BUST(0, 0),
    BODY(0, 0),
    CHIBI(0, 0),
    HEAD3D(30, 15, new Solid(EnumSet.of(Part.HEAD), new double[] {-4.5, 23.5, -4.5, 4.5, 32.5, 4.5}, 1, 1)),
    // Stops halfway down the torso: what is below falls off the picture.
    BUST3D(30, 15, new Solid(upper(), new double[] {-8.5, 17, -4.5, 8.5, 32.5, 4.5}, 1, 1)),
    BODY3D(30, 15, new Solid(EnumSet.allOf(Part.class), new double[] {-8.5, -0.5, -4.5, 8.5, 32.5, 4.5}, 1, 1)),
    FIGURINE3D(30, 15, new Solid(EnumSet.allOf(Part.class),
            new double[] {-8.5, 5.5, -7.6, 8.5, 38.6, 7.6}, 1.75, 0.5));

    /** Which edge of the picture a flat figure looks at. */
    public enum Facing {
        LEFT, RIGHT;

        public String labelKey() {
            return "export.mcskincreator.facing." + name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * @param box  the box the framing holds, corner to corner, or null when the style
     *             frames itself
     * @param head how much larger the head is, from the neck
     * @param legs how much of the legs' height is left, from the hip
     */
    record Solid(Set<Part> parts, double[] box, double head, double legs) {
        /** Where each part drawn goes: standing, with the head and legs resized. */
        Map<Part, Transform> placed() {
            Map<Part, Transform> placed = new java.util.EnumMap<>(Part.class);
            for (Part part : this.parts) {
                placed.put(part, switch (part) {
                    case HEAD -> Transform.scale(this.head, this.head, this.head).around(FigureShape.joint(part));
                    case LEG_R, LEG_L -> Transform.scale(1, this.legs, 1).around(FigureShape.joint(part));
                    default -> Transform.NONE;
                });
            }
            return placed;
        }
    }

    private final int frames;
    private final int delay;
    private final List<Facing> facings;
    private final Solid solid;
    private final int yaw;
    private final int pitch;

    AvatarStyle(int frames, int delay, Facing... facings) {
        this.frames = Math.max(1, frames);
        this.delay = delay;
        this.facings = List.of(facings);
        this.solid = null;
        this.yaw = 0;
        this.pitch = 0;
    }

    AvatarStyle(int yaw, int pitch, Solid solid) {
        this.frames = 1;
        this.delay = 0;
        this.facings = List.of();
        this.solid = solid;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    private static Set<Part> upper() {
        return EnumSet.of(Part.HEAD, Part.BODY, Part.ARM_R, Part.ARM_L);
    }

    public String labelKey() {
        return "avatar.mcskincreator." + name().toLowerCase(Locale.ROOT);
    }

    /** How many pictures it is made of: one for a style that does not move. */
    public int frames() {
        return this.frames;
    }

    /** How long each of them stays, in milliseconds. */
    public int delay() {
        return this.delay;
    }

    public boolean moves() {
        return this.frames > 1;
    }

    /** The ways it can look, the first being the one it was drawn for; none for most. */
    public List<Facing> facings() {
        return this.facings;
    }

    /** Whether it is seen from an angle, and so can be turned. */
    public boolean turns() {
        return this.solid != null;
    }

    Solid solid() {
        return this.solid;
    }

    /** The angle it is first seen from, in degrees. */
    public int yaw() {
        return this.yaw;
    }

    public int pitch() {
        return this.pitch;
    }

    /** Whether the bottom of the picture cuts it off, like a bust. */
    boolean seated() {
        return this == MEDAL || this == BUST || this == BUST3D;
    }
}
