/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import com.google.gson.JsonObject;

import fr.clixmods.mcsc.mod.scene.ScenePose;

/**
 * One character of a scene: where they stand, how they hold themselves and what they wear.
 *
 * <p>Only a description. {@link StudioFigure} is what the game draws from it, and it is made
 * again each time the world is. Never changed in place, so a list of these is a step of the
 * history as it is.
 *
 * @param id   what tells this character from another, for as long as they exist
 * @param name what the list calls them, which is the name of the skin they were placed with
 */
public record StudioActor(String id, String name, Spot spot, Stance stance, Look look) {
    /**
     * A place in the world.
     *
     * @param dimension the world's own name for it, {@code minecraft:overworld}
     * @param yaw       which way the body faces, in the game's degrees: 0 is south
     */
    public record Spot(String dimension, double x, double y, double z, float yaw) {
        public Spot turned(float yaw) {
            return new Spot(this.dimension, this.x, this.y, this.z, wrap(yaw));
        }
    }

    /**
     * How the character holds themselves.
     *
     * @param animated  whether the pose moves
     * @param moment    the instant of the movement it is stopped at when it does not, in seconds
     * @param headYaw   the head's turn from the body, in degrees
     * @param headPitch its nod, in degrees, down being positive
     * @param lift      how far off the ground they are, in blocks
     */
    public record Stance(ScenePose pose, boolean animated, float moment, float headYaw,
                         float headPitch, float lift) {
        private static final float BLOW = 0.3F;

        public static final Stance STANDING = new Stance(ScenePose.IDLE, false, 0, 0, 0, 0);

        /** Another pose, stopped where it can be told: a blow is only one while it lands. */
        public Stance posed(ScenePose pose) {
            return new Stance(pose, this.animated, pose == ScenePose.ATTACK ? BLOW : this.moment,
                    this.headYaw, this.headPitch, this.lift);
        }

        public Stance animated(boolean animated) {
            return new Stance(this.pose, animated, this.moment, this.headYaw, this.headPitch, this.lift);
        }

        public Stance at(float moment) {
            return new Stance(this.pose, this.animated, moment, this.headYaw, this.headPitch, this.lift);
        }

        public Stance looking(float headYaw, float headPitch) {
            return new Stance(this.pose, this.animated, this.moment, headYaw, headPitch, this.lift);
        }

        public Stance lifted(float lift) {
            return new Stance(this.pose, this.animated, this.moment, this.headYaw, this.headPitch, lift);
        }
    }

    /**
     * What the character wears.
     *
     * @param skin      the skin's fingerprint, which {@link StudioSkins} finds the pixels by
     * @param slim      whether their arms are the slim ones
     * @param equipment what they hold and wear, by slot, as {@link StudioItems} writes it. Never
     *                  written to once here
     */
    public record Look(String skin, boolean slim, JsonObject equipment) {
        public Look(String skin, boolean slim) {
            this(skin, slim, new JsonObject());
        }

        public Look equipped(JsonObject equipment) {
            return new Look(this.skin, this.slim, equipment);
        }

        public Look slim(boolean slim) {
            return new Look(this.skin, slim, this.equipment);
        }
    }

    public StudioActor with(Spot spot) {
        return new StudioActor(this.id, this.name, spot, this.stance, this.look);
    }

    public StudioActor with(Stance stance) {
        return new StudioActor(this.id, this.name, this.spot, stance, this.look);
    }

    public StudioActor with(Look look) {
        return new StudioActor(this.id, this.name, this.spot, this.stance, look);
    }

    /** The same character in another skin, which keeps what they hold and wear. */
    public StudioActor dressed(String name, String skin, boolean slim) {
        return new StudioActor(this.id, name, this.spot, this.stance,
                new Look(skin, slim, this.look.equipment()));
    }

    /** Somebody else, exactly like this one. */
    public StudioActor copy(String id) {
        return new StudioActor(id, this.name, this.spot, this.stance, this.look);
    }

    /** An angle brought back between -180 and 180. */
    static float wrap(float degrees) {
        float turned = degrees % 360;
        if (turned >= 180) {
            return turned - 360;
        }
        return turned < -180 ? turned + 360 : turned;
    }
}
