/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//~ figure
package fr.clixmods.mcsc.mod.scene;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import fr.clixmods.mcsc.mod.paint.SkinShell;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
//? if >=1.21.11 {
import net.minecraft.client.model.player.PlayerModel;
//?} else {
/*import net.minecraft.client.model.PlayerModel;
*///?}
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Pose;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Where each box of the figure is on the screen, for aiming at it.
 *
 * <p>The game bends the model here exactly as it does to draw it: a model of the mod's own,
 * built from the game's definition, goes through the same {@code setupAnim}, so a pose is
 * never described twice. What is written out is the little the renderer does around the
 * model - laying it down, turning it, standing it on its feet - since that is private to it;
 * the numbers are the ones {@code ModelFigure} draws the older versions with.
 */
final class FigureBoxes {
    /** The size of the sheet the model is unfolded on. */
    private static final int SHEET = 64;
    private static final float TEXELS_PER_BLOCK = 16;

    /** How far the outer shell stands off the body: the hat's, and everything else's. */
    private static final float HAT = 0.5F;
    private static final float CLOTHES = 0.25F;

    private static Bent wide;
    private static Bent slim;

    /** The game's model, and the root its parts hang from. */
    //? if >=1.21.2 {
    private record Bent(ModelPart root, PlayerModel model) {
    }
    //?} else {
    /*private record Bent(ModelPart root, PlayerModel<?> model) {
    }
    *///?}

    private FigureBoxes() {
    }

    /**
     * @param placed from the figure's own space, in blocks with the feet at the origin, to
     *               the screen: what the canvas is asked to draw it with
     */
    static List<FigureAim.Box> of(AvatarRenderState state, boolean slim, Matrix4f placed) {
        Bent bent = bent(slim);
        //? if >=1.21.2 {
        bent.model().setupAnim(state);
        //?} else {
        /*ModelFigure.pose(bent.model(), state);
        *///?}
        Matrix4f standing = stand(new Matrix4f(placed), state);

        List<FigureAim.Box> boxes = new ArrayList<>();
        bent.root().visit(new PoseStack(), (pose, path, index, cube) -> {
            String name = path.substring(path.lastIndexOf('/') + 1);
            String part = part(name);
            if (part == null) {
                return;
            }
            SkinShell shell = isOuter(name) ? SkinShell.OUTER : SkinShell.INNER;
            float grown = shell == SkinShell.INNER ? 0 : "hat".equals(name) ? HAT : CLOTHES;
            boxes.add(new FigureAim.Box(part, shell,
                    new Vector3f(cube.minX - grown, cube.minY - grown, cube.minZ - grown),
                    new Vector3f(cube.maxX + grown, cube.maxY + grown, cube.maxZ + grown),
                    new Matrix4f(standing).mul(pose.pose()).scale(1 / TEXELS_PER_BLOCK)));
        });
        return boxes;
    }

    private static Bent bent(boolean narrow) {
        Bent kept = narrow ? slim : wide;
        if (kept == null) {
            ModelPart root = LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, narrow),
                    SHEET, SHEET).bakeRoot();
            //? if >=1.21.2 {
            kept = new Bent(root, new PlayerModel(root, narrow));
            //?} else {
            /*kept = new Bent(root, new PlayerModel<>(root, narrow));
            *///?}
            if (narrow) {
                slim = kept;
            } else {
                wide = kept;
            }
        }
        return kept;
    }

    /** What the engine calls a part of the game's model; null for the ears and the cape. */
    private static String part(String name) {
        return switch (name) {
            case "head", "hat" -> "head";
            case "body", "jacket" -> "body";
            case "right_arm", "right_sleeve" -> "armR";
            case "left_arm", "left_sleeve" -> "armL";
            case "right_leg", "right_pants" -> "legR";
            case "left_leg", "left_pants" -> "legL";
            default -> null;
        };
    }

    private static boolean isOuter(String name) {
        return switch (name) {
            case "hat", "jacket", "right_sleeve", "left_sleeve", "right_pants", "left_pants" -> true;
            default -> false;
        };
    }

    /** Everything the player renderer does between placing the figure and drawing the model. */
    private static Matrix4f stand(Matrix4f matrix, AvatarRenderState state) {
        if (state.isCrouching) {
            matrix.translate(0, -2 / TEXELS_PER_BLOCK, 0);
        }
        boolean lying = state.hasPose(Pose.SLEEPING);
        if (lying && state.bedOrientation != null) {
            float shift = -0.1F;
            matrix.translate(-state.bedOrientation.getStepX() * shift, 0, -state.bedOrientation.getStepZ() * shift);
        }
        if (lying) {
            matrix.rotateY(radians(state.bedOrientation == null ? state.bodyRot : bedTurn(state.bedOrientation)));
            matrix.rotateZ(radians(90));
            matrix.rotateY(radians(270));
        } else {
            matrix.rotateY(radians(180 - state.bodyRot));
            if (state.isFallFlying) {
                float flight = Math.min(1, state.fallFlyingTimeInTicks * state.fallFlyingTimeInTicks / 100);
                matrix.rotateX(radians(flight * (-90 - state.xRot)));
            } else if (state.swimAmount > 0) {
                matrix.rotateX(radians(state.swimAmount * (state.isInWater ? -90 - state.xRot : -90)));
                if (state.isVisuallySwimming) {
                    matrix.translate(0, -1, 0.3F);
                }
            }
        }
        return matrix.scale(-1, -1, 1).scale(0.9375F).translate(0, -1.501F, 0);
    }

    private static float bedTurn(Direction facing) {
        return switch (facing) {
            case SOUTH -> 90;
            case NORTH -> 270;
            case EAST -> 180;
            default -> 0;
        };
    }

    private static float radians(float degrees) {
        return (float) Math.toRadians(degrees);
    }
}
