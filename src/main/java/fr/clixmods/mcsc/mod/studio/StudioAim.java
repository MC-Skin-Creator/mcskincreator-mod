/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import java.util.List;
import java.util.Optional;

import fr.clixmods.mcsc.mod.scene.ScenePose;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What the pointer is on in the world: a character, or a place where one could stand. */
public final class StudioAim {
    /** How far a character can be placed or picked from the camera, in blocks. */
    private static final double REACH = 48;

    /** Half a player's width: what keeps a character out of the wall they are placed against. */
    private static final double HALF_WIDTH = 0.3;
    private static final double HEIGHT = 1.8;
    /** How long the body of somebody lying down gets each way, whichever way it lies. */
    private static final double LYING = 0.9;

    /** How far under a point on a wall the ground is looked for. */
    private static final double DROP = 6;

    private StudioAim() {
    }

    /** The character the pointer is on, or null: the nearest, and not one behind a block. */
    public static StudioActor actor(Minecraft client, Vec3 from, Vec3 direction, List<StudioActor> actors) {
        Vec3 to = from.add(direction.scale(REACH));
        HitResult block = clip(client, from, to);
        double nearest = block.getType() == HitResult.Type.MISS
                ? REACH * REACH : block.getLocation().distanceToSqr(from);
        StudioActor found = null;
        for (StudioActor actor : actors) {
            Optional<Vec3> hit = box(actor).clip(from, to);
            if (hit.isPresent() && hit.get().distanceToSqr(from) < nearest) {
                nearest = hit.get().distanceToSqr(from);
                found = actor;
            }
        }
        return found;
    }

    /** The room a character takes, roughly, for the pointer. */
    static AABB box(StudioActor actor) {
        StudioActor.Spot spot = actor.spot();
        double y = spot.y() + actor.stance().lift();
        return switch (actor.stance().pose()) {
            case SLEEP, SWIM, ELYTRA -> new AABB(spot.x() - LYING, y, spot.z() - LYING,
                    spot.x() + LYING, y + HALF_WIDTH * 2, spot.z() + LYING);
            default -> new AABB(spot.x() - HALF_WIDTH, y, spot.z() - HALF_WIDTH, spot.x() + HALF_WIDTH,
                    y + (actor.stance().pose() == ScenePose.SIT ? HEIGHT - 0.55 : HEIGHT), spot.z() + HALF_WIDTH);
        };
    }

    /**
     * Where somebody placed under the pointer would have their feet, or null when it is on
     * the sky or under a ceiling. On a wall, that is the ground at the foot of it.
     */
    public static Vec3 ground(Minecraft client, Vec3 from, Vec3 direction) {
        BlockHitResult hit = clip(client, from, from.add(direction.scale(REACH)));
        if (hit.getType() == HitResult.Type.MISS || hit.getDirection() == Direction.DOWN) {
            return null;
        }
        Vec3 point = hit.getLocation();
        if (hit.getDirection() == Direction.UP) {
            return point;
        }
        Vec3 clear = point.add(hit.getDirection().getStepX() * HALF_WIDTH, 0, hit.getDirection().getStepZ() * HALF_WIDTH);
        BlockHitResult under = clip(client, clear, clear.add(0, -DROP, 0));
        return under.getType() == HitResult.Type.MISS || under.getDirection() != Direction.UP
                ? null : under.getLocation();
    }

    /** What stops a body stops the pointer: it goes through grass and flowers, and not glass. */
    private static BlockHitResult clip(Minecraft client, Vec3 from, Vec3 to) {
        return client.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, client.player));
    }
}
