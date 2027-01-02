/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.accessory;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import fr.clixmods.mcsc.mod.skin.ManagedTexture;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else {
/*import net.minecraft.client.renderer.RenderType;
*///?}

/**
 * The accessories as the game draws them: a {@link ModelPart} hung on the head, and a
 * texture of the mod's own.
 *
 * <p>The game's frame is the site's turned half round the x axis: y runs down and the
 * front is on -z. A point keeps its x and loses the sign of the two others, and so does a
 * rotation; the order of the three rotations is the same.
 */
public final class AccessoryModels {
    /**
     * Colours being dragged make a texture each, so only the last ones are kept: enough for
     * a crowd where nobody wears the same. Sixteen kilobytes a piece.
     */
    private static final int TEXTURES = 256;

    private static final Map<String, ModelPart> PARTS = new HashMap<>();
    private static final Map<WornAccessory, ManagedTexture> PAINTED = new LinkedHashMap<>(16, 0.75F, true);

    private AccessoryModels() {
    }

    /**
     * Hands over what there is to draw, each part with how to draw it. The pose has to be
     * at the head already. Client thread only: it may upload a texture.
     */
    public static void each(List<WornAccessory> worn, BiConsumer<ModelPart, RenderType> draw) {
        for (WornAccessory one : worn) {
            Accessories.Accessory accessory = Accessories.byId(one.id());
            if (accessory != null && one.visible()) {
                ModelPart part = PARTS.computeIfAbsent(one.id(), id -> bake(accessory));
                draw.accept(part, material(texture(accessory, one)));
            }
        }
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

    private static ManagedTexture texture(Accessories.Accessory accessory, WornAccessory worn) {
        ManagedTexture known = PAINTED.get(worn);
        if (known != null) {
            return known;
        }
        ManagedTexture texture = new ManagedTexture("accessory");
        texture.refresh(AccessoryPaint.rgba(accessory, worn.colors()), AccessoryPaint.SIZE, AccessoryPaint.SIZE);
        PAINTED.put(worn, texture);
        if (PAINTED.size() > TEXTURES) {
            Iterator<ManagedTexture> oldest = PAINTED.values().iterator();
            oldest.next().close();
            oldest.remove();
        }
        return texture;
    }

    static ModelPart bake(Accessories.Accessory accessory) {
        MeshDefinition mesh = new MeshDefinition();
        add(mesh.getRoot(), accessory.bones());
        return LayerDefinition.create(mesh, AccessoryPaint.SIZE, AccessoryPaint.SIZE).bakeRoot();
    }

    private static void add(PartDefinition parent, List<Accessories.Bone> bones) {
        for (int index = 0; index < bones.size(); index++) {
            Accessories.Bone bone = bones.get(index);
            CubeListBuilder cubes = CubeListBuilder.create();
            for (Accessories.Box box : bone.boxes()) {
                cubes.texOffs(box.uv()[0], box.uv()[1]).addBox(
                        (float) box.at()[0],
                        (float) -(box.at()[1] + box.size()[1]),
                        (float) -(box.at()[2] + box.size()[2]),
                        box.size()[0], box.size()[1], box.size()[2],
                        new CubeDeformation((float) box.inflate()));
            }
            PartDefinition part = parent.addOrReplaceChild("bone" + index, cubes, PartPose.offsetAndRotation(
                    (float) bone.pivot()[0], (float) -bone.pivot()[1], (float) -bone.pivot()[2],
                    (float) bone.rot()[0], (float) -bone.rot()[1], (float) -bone.rot()[2]));
            add(part, bone.children());
        }
    }
}
