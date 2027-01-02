/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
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
import net.minecraft.resources.Identifier;

/**
 * The accessories as the game draws them: a {@link ModelPart} for each bone, and a texture
 * of the mod's own.
 *
 * <p>The game's frame is the site's turned half round the x axis: y runs down and the
 * front is on -z. A point keeps its x and loses the sign of the two others, and so does a
 * rotation; the order of the three rotations is the same.
 */
public final class AccessoryModels {
    /** Colours being dragged make a texture each, so only the last few are kept. */
    private static final int TEXTURES = 16;

    /** A model's unit, in blocks. */
    private static final float TEXEL = 16.0F;

    /** Draws nothing: it puts a turn on a stack, the one way that is the same on every target. */
    private static final ModelPart JOINT = new ModelPart(List.of(), Map.of());

    private static final Map<Accessories.Bone, ModelPart> PARTS = new IdentityHashMap<>();
    private static final Map<WornAccessory, ManagedTexture> PAINTED = new LinkedHashMap<>(16, 0.75F, true);
    private static final Map<WornAccessory, ManagedTexture> PICTURES = new LinkedHashMap<>(16, 0.75F, true);

    private AccessoryModels() {
    }

    /** Draws one part where the pose stands. */
    @FunctionalInterface
    public interface Draw {
        void part(ModelPart part, RenderType material);
    }

    /**
     * Goes over what there is to draw, the pose at each bone in turn, and leaves the pose as
     * it was. Client thread only: it may upload a texture.
     *
     * <p>A bone is a part of its own and its turn is on the stack, never in the part: from
     * 1.21.9 a part is drawn after everybody has submitted theirs, and two characters in one
     * frame would both take the turn of the last.
     *
     * @param stack at the model's origin
     */
    public static void each(PoseStack stack, HumanoidModel<?> model, Outfit outfit, Draw draw) {
        double[] ears = null;
        for (WornAccessory one : outfit.worn()) {
            Accessories.Accessory accessory = Accessories.byId(one.id());
            if (accessory != null && one.visible() && accessory.ears() != null) {
                ears = accessory.ears();
            }
        }
        for (WornAccessory one : outfit.worn()) {
            Accessories.Accessory accessory = Accessories.byId(one.id());
            if (accessory == null || !one.visible()) {
                continue;
            }
            RenderType material = material(texture(accessory, one));
            stack.pushPose();
            if (accessory.onHead()) {
                model.head.translateAndRotate(stack);
            } else {
                model.body.translateAndRotate(stack);
                stack.translate(0.0F, 0.0F, outfit.behind() / TEXEL);
            }
            double[] push = Accessories.EARS.equals(accessory.slot()) ? ears : null;
            for (Accessories.Bone bone : accessory.bones()) {
                stack.pushPose();
                if (push != null) {
                    stack.translate((float) (Math.signum(bone.pivot()[0]) * push[0]) / TEXEL,
                            (float) -push[1] / TEXEL, (float) -push[2] / TEXEL);
                }
                bone(stack, bone, outfit.drive(), push != null, material, draw);
                stack.popPose();
            }
            stack.popPose();
        }
    }

    private static void bone(PoseStack stack, Accessories.Bone bone, Drive drive, boolean upright,
                             RenderType material, Draw draw) {
        double[] at = bone.pivot();
        double[] turn = bone.rotation(drive, upright);
        stack.pushPose();
        JOINT.setPos((float) at[0], (float) -at[1], (float) -at[2]);
        JOINT.setRotation((float) turn[0], (float) -turn[1], (float) -turn[2]);
        JOINT.translateAndRotate(stack);
        draw.part(PARTS.computeIfAbsent(bone, AccessoryModels::bake), material);
        for (Accessories.Bone child : bone.children()) {
            bone(stack, child, drive, upright, material, draw);
        }
        stack.popPose();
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

    /** What a texture depends on: neither which copy it is nor whether it is seen. */
    private static WornAccessory look(WornAccessory worn) {
        return new WornAccessory(worn.id(), worn.id(), true, worn.colors());
    }

    private static ManagedTexture texture(Accessories.Accessory accessory, WornAccessory one) {
        WornAccessory worn = look(one);
        ManagedTexture known = PAINTED.get(worn);
        if (known != null) {
            return known;
        }
        ManagedTexture texture = new ManagedTexture("accessory");
        texture.refresh(AccessoryPaint.rgba(accessory, worn.colors()), AccessoryPaint.SIZE, AccessoryPaint.SIZE);
        keep(PAINTED, worn, texture);
        return texture;
    }

    /** The accessory alone, as its row shows it. Client thread only: it may upload a texture. */
    public static Identifier picture(WornAccessory worn) {
        WornAccessory shown = look(worn);
        ManagedTexture known = PICTURES.get(shown);
        if (known == null) {
            known = new ManagedTexture("accessory_picture");
            known.refresh(AccessoryPicture.rgba(Accessories.byId(worn.id()), worn.colors()),
                    AccessoryPicture.SIZE, AccessoryPicture.SIZE);
            keep(PICTURES, shown, known);
        }
        return known.id();
    }

    /** Keeps a texture, and lets go of the one drawn the longest ago when there are too many. */
    private static void keep(Map<WornAccessory, ManagedTexture> textures, WornAccessory worn, ManagedTexture texture) {
        textures.put(worn, texture);
        if (textures.size() > TEXTURES) {
            Iterator<ManagedTexture> oldest = textures.values().iterator();
            oldest.next().close();
            oldest.remove();
        }
    }

    private static ModelPart bake(Accessories.Bone bone) {
        CubeListBuilder cubes = CubeListBuilder.create();
        for (Accessories.Box box : bone.boxes()) {
            cubes.texOffs(box.uv()[0], box.uv()[1]).addBox(
                    (float) box.at()[0],
                    (float) -(box.at()[1] + box.size()[1]),
                    (float) -(box.at()[2] + box.size()[2]),
                    box.size()[0], box.size()[1], box.size()[2],
                    new CubeDeformation((float) box.inflate()));
        }
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("bone", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, AccessoryPaint.SIZE, AccessoryPaint.SIZE).bakeRoot();
    }
}
