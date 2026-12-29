/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//~ figure
package fr.clixmods.mcsc.mod.studio;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import fr.clixmods.mcsc.mod.scene.ArmBend;
import fr.clixmods.mcsc.mod.scene.ScenePose;
import fr.clixmods.mcsc.mod.skin.GameSkins;
import fr.clixmods.mcsc.mod.skin.SkinLook;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
//? if >=1.21.9 {
import net.minecraft.world.entity.player.PlayerSkin;
//?} elif >=1.20.2 {
/*import net.minecraft.client.resources.PlayerSkin;
*///?} else {
/*import net.minecraft.resources.Identifier;
*///?}
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;

/**
 * A character of the studio, standing in this client's copy of the world.
 *
 * <p>It is a player entity like the one the game makes for everybody else on a server, put
 * in the client's level and nowhere else. That is what gives it the world's light, its
 * shadow, its place behind a block, the glow around a selected one, armour, held items and
 * whatever a shader pack does to a player, on every version: the game draws it with the
 * code it draws players with. The level of a client is never saved and its entities are
 * never sent, so neither the world nor the server ever hears of it.
 *
 * <p>Everything an entity does besides being drawn is turned off here: it does not tick,
 * is not pushed, is not aimed at, stops no block from being placed and no arrow from
 * flying. Its number is negative, where the server never counts.
 *
 * <p>The pose goes through the same mixins that pose the editor's in-game view. They ask
 * whether the entity is one of these, and {@link #pose} fills the state in.
 */
public final class StudioFigure extends RemotePlayer {
    /** Every figure in the level by its number: a render state knows its entity by that alone. */
    private static final Map<Integer, StudioFigure> LIVE = new HashMap<>();

    /** Far below anything the game or another mod counts down to. */
    private static final int FIRST_ID = -1_700_000_000;
    private static int nextId = FIRST_ID;

    /** How long a pose has been held before it is shown: a glide takes half a second to lie flat. */
    private static final float SETTLED = 1.0F;
    /** Characters placed one after the other do not all wave in step. */
    private static final int PHASES = 7;

    /** A team whose names are never shown, which is how the game is told to draw none. */
    private static final PlayerTeam NAMELESS = new PlayerTeam(new Scoreboard(), "mcskincreator_studio");

    static {
        NAMELESS.setNameTagVisibility(Team.Visibility.NEVER);
    }

    private StudioActor.Spot spot;
    private StudioActor.Stance stance = StudioActor.Stance.STANDING;
    private SkinLook look;
    private JsonObject worn = new JsonObject();
    private final float phase;
    /** The colour of the line around it, or null for none. */
    private Integer outline;

    StudioFigure(ClientLevel level, String id) {
        super(level, new GameProfile(UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8)),
                "studio"));
        setId(nextId++);
        this.phase = Math.floorMod(id.hashCode(), PHASES);
        // Or no block could be placed where it stands.
        this.blocksBuilding = false;
        this.noPhysics = true;
    }

    // ------------------------------------------------------------------ in the level

    void enter(ClientLevel level) {
        LIVE.put(getId(), this);
        //? if >=1.20.2 {
        level.addEntity(this);
        //?} else {
        /*level.addPlayer(getId(), this);
        *///?}
    }

    void leave() {
        LIVE.remove(getId());
        ((ClientLevel) level()).removeEntity(getId(), Entity.RemovalReason.DISCARDED);
    }

    void stand(StudioActor.Spot spot, StudioActor.Stance stance, SkinLook look) {
        this.spot = spot;
        this.stance = stance;
        this.look = look;
        // The game slides an entity from where it was to where it is, and lays it out by
        // where it was last: both are here at once.
        setPos(spot.x(), spot.y() + stance.lift() + settle(stance.pose()), spot.z());
        setYRot(spot.yaw());
        this.yBodyRot = spot.yaw();
        this.yHeadRot = spot.yaw();
        this.yBodyRotO = spot.yaw();
        this.yHeadRotO = spot.yaw();
        setOldPosAndRot();
        this.xOld = getX();
        this.yOld = getY();
        this.zOld = getZ();
        if (stance.pose().spread() > BODY_HEIGHT) {
            // What the game takes for out of sight is this box, and somebody lying down
            // is as long as they are tall.
            setBoundingBox(getBoundingBox().inflate(1));
        }
    }

    private static final float BODY_HEIGHT = 1.8F;

    /**
     * What puts a pose on the ground. The game sits a player on something and lays them in
     * a bed, and draws them from the seat or the mattress; here there is neither.
     */
    private static double settle(ScenePose pose) {
        return switch (pose) {
            case SIT -> -0.55;
            case SLEEP -> 0.125;
            case ELYTRA -> 0.4;
            default -> 0;
        };
    }

    StudioActor.Spot spot() {
        return this.spot;
    }

    /** Puts what the character holds and wears on them, when it is not what they have on. */
    void wear(JsonObject equipment, RegistryAccess registries) {
        if (equipment.equals(this.worn)) {
            return;
        }
        this.worn = equipment;
        for (List<EquipmentSlot> slots : List.of(StudioItems.HANDS, StudioItems.ARMOR)) {
            for (EquipmentSlot slot : slots) {
                setItemSlot(slot, StudioItems.read(equipment, slot, registries));
            }
        }
    }

    void outline(Integer color) {
        this.outline = color;
    }

    // ------------------------------------------------------------------ how it is drawn

    /** Puts the character's own pose on a state the game has just filled in from the entity. */
    public void pose(AvatarRenderState state) {
        ScenePose.reset(state);
        state.bodyRot = this.spot.yaw();
        state.yRot = this.stance.headYaw();
        state.xRot = this.stance.headPitch();
        this.stance.pose().apply(state, seconds(), true);
        if (this.stance.pose() == ScenePose.SLEEP) {
            // A bed only points four ways. Without one the game lays the body by its own
            // turn, which it counts from another side.
            state.bedOrientation = null;
            state.bodyRot = 90 - this.spot.yaw();
        }
    }

    private float seconds() {
        return SETTLED + (this.stance.animated() ? Studio.clock() + this.phase : this.stance.moment());
    }

    /** The arms of the figure with this number, when it is one and its pose holds them. */
    public static ArmBend armsOf(int entity) {
        StudioFigure figure = LIVE.isEmpty() ? null : LIVE.get(entity);
        return figure == null ? null : figure.stance.pose().arms(figure.seconds(), true);
    }

    //? if >=1.20.2 {
    @Override
    public PlayerSkin getSkin() {
        return GameSkins.wear(null, this.look);
    }
    //?} else {
    /*@Override
    public Identifier getSkinTextureLocation() {
        return this.look.texture();
    }

    @Override
    public String getModelName() {
        return GameSkins.modelName(this.look.model());
    }
    *///?}

    /** The outer layer is the player's to show or hide, and here it is always the skin's. */
    @Override
    public boolean isModelPartShown(PlayerModelPart part) {
        return true;
    }

    @Override
    public PlayerTeam getTeam() {
        return NAMELESS;
    }

    @Override
    public boolean isCurrentlyGlowing() {
        return this.outline != null;
    }

    @Override
    public int getTeamColor() {
        return this.outline == null ? 0xFFFFFF : this.outline;
    }

    // ------------------------------------------------------------------ what it does not do

    @Override
    public void tick() {
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }
}
