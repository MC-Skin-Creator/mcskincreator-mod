/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import fr.clixmods.mcsc.mod.scene.GameCamera;
import fr.clixmods.mcsc.mod.scene.HiddenHud;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The studio's free camera.
 *
 * <p>The game looks through an entity, and which one is public: a spectator looks through
 * others the same way. So the camera is an entity of its own, in no level at all, moved by
 * hand. The player stays where they are and stops being controlled, which the game does by
 * itself for as long as they are not the one looked through. They are not drawn either, see
 * {@link #hides}.
 *
 * <p><strong>It gives no advantage over anybody.</strong> It starts at the player's eyes and
 * is stopped by blocks as they are, so it never looks through a wall nor waits inside one. On
 * a server it also stays near them, in plain sight of their eyes, and no higher than the third
 * person view already goes: it cannot be sent up, over a wall or round a corner to see who is
 * there. In a world of their own there is nobody to see, and it goes further. {@link Studio}
 * also refuses a blinded player.
 *
 * <p>The game's own flag hides its interface here, and rightly takes the held hand with it.
 */
public final class StudioCamera {
    /** How far from the player's eyes the camera goes, in blocks. */
    static final double REACH_ON_A_SERVER = 8;
    static final double REACH_AT_HOME = 64;

    /** How far above their eyes on a server: what the third person view gives. */
    static final double RISE_ON_A_SERVER = 4;

    private static final float DEGREES_PER_PIXEL = 0.3F;
    private static final float PITCH_LIMIT = 90.0F;
    private static final double BLOCKS_PER_SECOND = 6;
    private static final double HURRY = 3;

    /** Half the camera's own size: enough to keep what it is clipped by out of a wall. */
    private static final double HALF = 0.17;

    /** Whether the game is looking through a studio's camera right now. */
    private static boolean away;

    private final Minecraft client;
    private Eye eye;
    private Vec3 position;

    private CameraType borrowedType;
    private Entity borrowedEntity;
    private boolean borrowedHud;
    private int borrowedFov;
    private boolean holding;

    public StudioCamera(Minecraft client) {
        this.client = client;
    }

    // ------------------------------------------------------------------ taking it and giving it back

    /** Leaves the player's eyes, from where they are looking. */
    public void take() {
        LocalPlayer player = this.client.player;
        if (this.holding || player == null || this.client.level == null) {
            return;
        }
        this.borrowedType = this.client.options.getCameraType();
        this.borrowedEntity = this.client.getCameraEntity();
        this.borrowedHud = GameCamera.hudHidden(this.client);
        this.borrowedFov = this.client.options.fov().get();
        this.holding = true;

        // Somebody who was walking would go on: their keys are no longer listened to.
        player.xxa = 0;
        player.zza = 0;

        this.eye = new Eye(this.client.level);
        this.position = Studio.anchor(this.client);
        this.eye.look(player.getYRot(), player.getXRot());
        this.eye.stay(this.position);
        this.client.options.setCameraType(CameraType.FIRST_PERSON);
        this.client.setCameraEntity(this.eye);
        GameCamera.hideHud(this.client, true);
        // That flag gives way to an open screen for part of it, the chat for one.
        HiddenHud.hide(true);
        away = true;
    }

    /**
     * Whether {@code entity} is the player, who is not in their own picture. The game leaves
     * them out by itself, but Forge and NeoForge draw them whenever they are not the camera,
     * and it starts inside their head.
     */
    public static boolean hides(Entity entity) {
        return away && entity == Minecraft.getInstance().player;
    }

    /** Gives everything back. Safe to call when nothing was taken, and to call twice. */
    public void release() {
        if (!this.holding) {
            return;
        }
        this.holding = false;
        away = false;
        this.client.options.setCameraType(this.borrowedType);
        // Null is the game's own way of saying "the player", and after a death or a change of
        // world whoever was looked through is no longer there.
        boolean there = this.borrowedEntity != null && this.client.level != null
                && this.borrowedEntity.level() == this.client.level;
        this.client.setCameraEntity(there ? this.borrowedEntity : this.client.player);
        GameCamera.hideHud(this.client, this.borrowedHud);
        HiddenHud.hide(false);
        if (this.client.options.fov().get() != this.borrowedFov) {
            this.client.options.fov().set(this.borrowedFov);
        }
        this.borrowedEntity = null;
        this.eye = null;
    }

    // ------------------------------------------------------------------ moving it

    /** Turns the camera by a drag of the pointer, which carries the world along with it. */
    public void turn(double dragX, double dragY) {
        if (this.eye != null) {
            this.eye.look(this.eye.getYRot() - (float) dragX * DEGREES_PER_PIXEL * zoomed(),
                    Math.max(-PITCH_LIMIT, Math.min(PITCH_LIMIT,
                            this.eye.getXRot() - (float) dragY * DEGREES_PER_PIXEL * zoomed())));
        }
    }

    /** A narrow view crosses the screen in fewer degrees, and a drag has to follow. */
    private float zoomed() {
        return this.client.options.fov().get() / 70.0F;
    }

    /**
     * Moves the camera, along the ground for the first two; {@code aside} is to the right.
     *
     * @param seconds how long it has been moving since the last call
     */
    public void move(double ahead, double aside, double up, boolean hurry, double seconds) {
        if (this.eye == null || ahead == 0 && aside == 0 && up == 0) {
            return;
        }
        double turn = Math.toRadians(this.eye.getYRot());
        Vec3 wish = new Vec3(-Math.sin(turn) * ahead - Math.cos(turn) * aside, up,
                Math.cos(turn) * ahead - Math.sin(turn) * aside);
        double pace = BLOCKS_PER_SECOND * (hurry ? HURRY : 1) * Math.min(seconds, 0.25);
        go(this.position.add(wish.normalize().scale(pace)));
    }

    /** Goes towards {@code target}, as far as the blocks and the player's reach allow. */
    private void go(Vec3 target) {
        Vec3 anchor = Studio.anchor(this.client);
        Vec3 away = target.subtract(anchor);
        double reach = atHome() ? REACH_AT_HOME : REACH_ON_A_SERVER;
        Vec3 wanted = away.length() > reach ? anchor.add(away.normalize().scale(reach)) : target;
        if (!atHome() && wanted.y > anchor.y + RISE_ON_A_SERVER) {
            wanted = new Vec3(wanted.x, anchor.y + RISE_ON_A_SERVER, wanted.z);
        }
        AABB box = new AABB(this.position.x - HALF, this.position.y - HALF, this.position.z - HALF,
                this.position.x + HALF, this.position.y + HALF, this.position.z + HALF);
        Vec3 reached = this.position.add(Entity.collideBoundingBox((Entity) this.eye,
                wanted.subtract(this.position), box, this.client.level, List.of()));
        if (inSight(anchor, reached)) {
            this.position = reached;
        } else if (!inSight(anchor, this.position)) {
            // It is the player who has moved, or a door that has shut: back to their eyes.
            this.position = anchor;
        }
        this.eye.stay(this.position);
    }

    private boolean atHome() {
        return this.client.getSingleplayerServer() != null;
    }

    /** Whether the player could see the camera there. Always, in a world of their own. */
    private boolean inSight(Vec3 anchor, Vec3 place) {
        return atHome() || this.client.level.clip(new ClipContext(anchor, place, ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE, this.client.player)).getType() == HitResult.Type.MISS;
    }

    /** Once a frame: puts the camera back within reach when the player has been moved. */
    public void follow() {
        if (this.eye != null) {
            go(this.position);
        }
    }

    // ------------------------------------------------------------------ what it sees

    /** The angle of the view, which is the zoom: the player's own setting, given back after. */
    public int fov() {
        return this.client.options.fov().get();
    }

    public void setFov(int fov) {
        this.client.options.fov().set(fov);
    }

    public float yaw() {
        return this.eye == null ? 0 : this.eye.getYRot();
    }

    /** Where the camera really is, which the game may still be easing towards. */
    public Vec3 position() {
        //? if >=1.21.11 {
        return camera().position();
        //?} else {
        /*return camera().getPosition();
        *///?}
    }

    private Camera camera() {
        //? if >=26.2 {
        /*return this.client.gameRenderer.mainCamera();
        *///?} else {
        return this.client.gameRenderer.getMainCamera();
        //?}
    }

    /** The direction a point of the window looks in, given as shares of its width and height. */
    public Vec3 towards(double acrossX, double downY) {
        double[] ray = ViewRay.towards(yaw(), pitch(), angle(), aspect(), acrossX, downY);
        return new Vec3(ray[0], ray[1], ray[2]);
    }

    /** Where in the window that place is, in the same shares, or null when it is behind. */
    public double[] across(Vec3 place) {
        Vec3 away = place.subtract(position());
        return ViewRay.across(yaw(), pitch(), angle(), aspect(), new double[] {away.x, away.y, away.z});
    }

    private float pitch() {
        return this.eye == null ? 0 : this.eye.getXRot();
    }

    private double aspect() {
        return (double) this.client.getWindow().getWidth() / Math.max(1, this.client.getWindow().getHeight());
    }

    private double angle() {
        //? if >=26.1 {
        /*return camera().getFov();
        *///?} else {
        // The one thing left that bends it, since the camera neither runs nor aims a bow.
        FogType inside = camera().getFluidInCamera();
        double bend = inside == FogType.WATER || inside == FogType.LAVA
                ? 1 - this.client.options.fovEffectScale().get() / 7 : 1;
        return fov() * bend;
        //?}
    }

    /** What the game looks through: a player, so that its eyes are where a player's are. */
    private static final class Eye extends RemotePlayer {
        private Eye(ClientLevel level) {
            super(level, new GameProfile(UUID.randomUUID(), "studio"));
        }

        private void look(float yaw, float pitch) {
            setYRot(yaw);
            setXRot(pitch);
            this.yHeadRot = yaw;
            this.yHeadRotO = yaw;
            setOldPosAndRot();
        }

        private void stay(Vec3 eyes) {
            setPos(eyes.x, eyes.y - getEyeHeight(), eyes.z);
            setOldPosAndRot();
            this.xOld = getX();
            this.yOld = getY();
            this.zOld = getZ();
        }
    }
}
