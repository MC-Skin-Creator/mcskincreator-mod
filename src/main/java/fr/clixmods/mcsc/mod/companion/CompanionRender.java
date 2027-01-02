/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.companion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import com.mojang.blaze3d.vertex.PoseStack;

import fr.clixmods.mcsc.mod.companion.CompanionLife.Posture;
import fr.clixmods.mcsc.mod.skin.ManagedTexture;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else {
/*import net.minecraft.client.renderer.RenderType;
*///?}
import org.joml.Matrix3f;
import org.joml.Quaternionf;

/**
 * Draws a companion on a bent player model.
 *
 * <p>Each bone is a {@link ModelPart} of its own that never changes, and is placed by the pose
 * stack: from 1.21.9 the game draws what it is handed later, all at once, and a part bent for
 * one character would be bent for the next.
 *
 * <p>The game's frame is the site's turned half round the x axis, from the neck: y runs down
 * and the front is on -z.
 */
public final class CompanionRender {
    /** The outer layer of a skin, and a chestplate's sleeves. */
    private static final double SLEEVES = 0.32;
    private static final double ARMOUR = 1;
    /** An elytra on the back: folded while swimming, open to the sides while gliding. */
    private static final double FOLDED_ELYTRA = 2.5;
    private static final double OPEN_ELYTRA = 1;

    /** Colours being dragged make a texture each, so only the last few are kept. */
    private static final int TEXTURES = 8;

    private static final Map<String, List<ModelPart>> PARTS = new HashMap<>();
    private static final Map<String, ManagedTexture> PAINTED = new LinkedHashMap<>(16, 0.75F, true);

    /**
     * What a character is doing, in the game's own terms.
     *
     * @param age   {@code ageInTicks}
     * @param speed {@code walkAnimationSpeed}
     */
    record Doing(float age, float speed, boolean asleep, boolean swimming, boolean gliding) {
    }

    private CompanionRender() {
    }

    /**
     * Hands over what there is to draw, a part and how to draw it, with {@code stack} where it
     * goes. The stack has to be at the model's origin and {@code model} already bent. Client
     * thread only: it may upload a texture.
     */
    static void each(CompanionWearer wearer, Doing doing, HumanoidModel<?> model, boolean slim,
                     PoseStack stack, BiConsumer<ModelPart, RenderType> draw) {
        CompanionModels.Model creature = wearer == null ? null : CompanionModels.byId(wearer.companion().id());
        if (creature == null) {
            return;
        }
        double seconds = doing.age() / 20.0;
        CompanionMotion motion = CompanionMotion.of(wearer.entity());
        motion.frame(seconds, wearer.airborne());
        CompanionLife life = life(wearer, doing, model, slim, seconds, motion.air());
        CompanionPose.Perch perch = motion.towards(CompanionPose.perch(creature, life));

        List<ModelPart> parts = PARTS.computeIfAbsent(creature.id(), id -> bake(creature));
        RenderType material = material(texture(creature, wearer.companion()));
        List<Placement> placed = CompanionPose.of(creature, life, perch);
        for (int index = 0; index < parts.size(); index++) {
            if (placed.get(index) == null || creature.bones().get(index).boxes().isEmpty()) {
                continue;
            }
            stack.pushPose();
            move(stack, placed.get(index), (float) creature.scale());
            draw.accept(parts.get(index), material);
            stack.popPose();
        }
    }

    /** The same for the editor's figure, where the mod bends the model itself: before 1.21.2. */
    public static void figure(Companion companion, boolean hat, float age, float speed, boolean asleep,
                              boolean swimming, boolean gliding, HumanoidModel<?> model, boolean slim,
                              PoseStack stack, BiConsumer<ModelPart, RenderType> draw) {
        each(CompanionWearer.figure(companion, hat), new Doing(age, speed, asleep, swimming, gliding),
                model, slim, stack, draw);
    }

    private static CompanionLife life(CompanionWearer wearer, Doing doing, HumanoidModel<?> model,
                                      boolean slim, double seconds, double air) {
        Posture posture = doing.asleep() ? Posture.SUPINE
                : doing.swimming() || doing.gliding() ? Posture.PRONE : Posture.UP;
        double elytra = !wearer.elytra() ? 0 : doing.gliding() ? OPEN_ELYTRA : FOLDED_ELYTRA;
        return new CompanionLife(wearer.companion().left(), seconds, 0, true, posture, pace(doing.speed()), air,
                new double[] {model.body.x, 24 - model.body.y, -model.body.z},
                -model.body.yRot, -model.head.yRot,
                arm(model.rightArm, slim ? -2 : -3, slim ? 3 : 4), arm(model.leftArm, -1, slim ? 3 : 4),
                wearer.armoured() ? ARMOUR : SLEEVES, elytra, wearer.hat(),
                wearer.leftFree(), wearer.rightFree());
    }

    /** A walk shakes the shoulder half as much as a run, though the game counts them close. */
    private static double pace(float speed) {
        double walk = 0.863;
        return speed <= walk ? Math.max(0, speed) * 0.45 / walk
                : Math.min(1, 0.45 + (speed - walk) / (1 - walk) * 0.55);
    }

    /** An arm as the game bent it, and its box around its pivot, both turned to the site's frame. */
    static CompanionLife.Arm arm(ModelPart part, double from, double width) {
        return new CompanionLife.Arm(
                Placement.at(part.x, 24 - part.y, -part.z).turned(part.xRot, -part.yRot, -part.zRot),
                new double[] {from, -10, -2, width, 12, 4});
    }

    static void move(PoseStack stack, Placement at, float scale) {
        stack.translate((float) at.get(12) / 16, (float) (24 - at.get(13)) / 16, (float) -at.get(14) / 16);
        // Half a turn about x on both sides of the matrix: the sign goes wherever one of the
        // row and the column, and not the other, is y or z.
        Matrix3f turn = new Matrix3f(
                (float) at.get(0) / scale, (float) -at.get(1) / scale, (float) -at.get(2) / scale,
                (float) -at.get(4) / scale, (float) at.get(5) / scale, (float) at.get(6) / scale,
                (float) -at.get(8) / scale, (float) at.get(9) / scale, (float) at.get(10) / scale);
        stack.mulPose(new Quaternionf().setFromNormalized(turn));
        stack.scale(scale, scale, scale);
    }

    private static RenderType material(ManagedTexture texture) {
        //? if >=26.1 {
        /*return RenderTypes.entityCutout(texture.id());
        *///?} elif >=1.21.11 {
        return RenderTypes.entityCutoutNoCull(texture.id());
        //?} else {
        /*return RenderType.entityCutoutNoCull(texture.id());
        *///?}
    }

    private static ManagedTexture texture(CompanionModels.Model creature, Companion companion) {
        StringBuilder key = new StringBuilder(creature.id());
        for (String color : Companion.KEYS) {
            key.append(' ').append(companion.colors().get(color));
        }
        ManagedTexture known = PAINTED.get(key.toString());
        if (known != null) {
            return known;
        }
        ManagedTexture texture = new ManagedTexture("companion");
        texture.refresh(CompanionPaint.rgba(creature, companion.colors()), CompanionPaint.SIZE, CompanionPaint.SIZE);
        PAINTED.put(key.toString(), texture);
        if (PAINTED.size() > TEXTURES) {
            Iterator<ManagedTexture> oldest = PAINTED.values().iterator();
            oldest.next().close();
            oldest.remove();
        }
        return texture;
    }

    static List<ModelPart> bake(CompanionModels.Model creature) {
        List<ModelPart> parts = new ArrayList<>();
        for (CompanionModels.Bone bone : creature.bones()) {
            CubeListBuilder cubes = CubeListBuilder.create();
            for (CompanionModels.Box box : bone.boxes()) {
                cubes.texOffs(box.uv()[0], box.uv()[1]).addBox(
                        (float) box.at()[0],
                        (float) -(box.at()[1] + box.size()[1]),
                        (float) -(box.at()[2] + box.size()[2]),
                        box.size()[0], box.size()[1], box.size()[2],
                        new CubeDeformation((float) box.inflate()));
            }
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("bone", cubes, PartPose.ZERO);
            parts.add(LayerDefinition.create(mesh, CompanionPaint.SIZE, CompanionPaint.SIZE).bakeRoot());
        }
        return parts;
    }
}
