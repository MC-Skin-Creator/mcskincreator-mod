/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.particle;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.clixmods.mcsc.mod.skin.ManagedTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else {
/*import net.minecraft.client.renderer.RenderType;
*///?}
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The particles of one frame, as squares that face whoever looks: worked out at once from
 * the pose of the player model, drawn whenever the game gets to it.
 *
 * <p>They are not the game's particles. Those belong to the world, are ticked one by one and
 * come from a registry a client-side mod would have to add to on four loaders; these are one
 * batch of the player's own drawing, cut out like a skin, with nothing to sort.
 *
 * @param corners x, y, z, u, v of each corner, four by four, in the frame of the pose stack
 * @param normal  which way they are lit from: up, for all of them alike
 */
public record ParticleCloud(RenderType material, float[] corners, Vector3f normal, boolean glows) {
    private static final int FULL_BRIGHT = 15728880;
    private static final int TEXTURES = 16;

    /** On a screen a block is dozens of units wide; in the world, one, sixteen at the most. */
    private static final float SCREEN_SCALE = 17;

    private record Painted(String effect, int color) {
    }

    private static final Map<Painted, ManagedTexture> TEXTURE = new LinkedHashMap<>(16, 0.75F, true);

    /**
     * Client thread only: it may upload a texture.
     *
     * @return one batch per effect that has something to draw
     */
    public static List<ParticleCloud> of(PoseStack stack, List<Particles> all, float ageInTicks, float speed,
                                         boolean figure) {
        if (all.isEmpty()) {
            return List.of();
        }
        List<ParticleCloud> clouds = new ArrayList<>();
        int[] shares = ParticleMotion.shares(all);
        for (int index = 0; index < shares.length; index++) {
            ParticleCloud cloud = of(stack, all.get(index), shares[index], ageInTicks, speed, figure);
            if (cloud != null) {
                clouds.add(cloud);
            }
        }
        return clouds;
    }

    /**
     * @param stack  at the player model: a unit per block, y down from the neck
     * @param figure whether this is the editor's own figure, which the game's particle
     *               setting does not concern
     * @return null when there is nothing to draw
     */
    private static ParticleCloud of(PoseStack stack, Particles particles, int share, float ageInTicks,
                                    float speed, boolean figure) {
        ParticleEffects.Effect effect = ParticleEffects.byId(particles.id());
        if (effect == null || !particles.visible()) {
            return null;
        }
        Matrix4f pose = new Matrix4f(stack.last().pose());
        float scale = pose.transformDirection(new Vector3f(1, 0, 0)).length();
        boolean onScreen = figure || scale > SCREEN_SCALE;

        Minecraft game = Minecraft.getInstance();
        // The world is drawn from the camera: where the stack stands is how far the player is.
        // The three values of the setting have kept their order since the game has them.
        double distance = onScreen ? 0 : pose.getTranslation(new Vector3f()).length();
        int count = figure ? share : ParticleMotion.inWorld(share, game.options.particles().get().ordinal(), distance);
        // Seen from their own eyes, the player has nothing in the way, even with a mod
        // that draws their body there. Their portrait on a screen is another matter.
        if (count == 0 || !onScreen && game.options.getCameraType().isFirstPerson()) {
            return null;
        }
        List<ParticleMotion.Point> points = ParticleMotion.at(particles, ageInTicks / 20.0, speed, count);
        if (points.isEmpty()) {
            return null;
        }

        Vector3f normal = pose.transformDirection(new Vector3f(0, -1, 0)).normalize();
        Vector3f right = new Vector3f(1, 0, 0);
        Vector3f up = new Vector3f(0, 1, 0);
        if (onScreen) {
            // A screen may have its y either way; the figure's head says which way is up.
            up.y = normal.y < 0 ? -1 : 1;
        } else {
            //? if >=26.2 {
            /*game.gameRenderer.mainCamera().rotation().transform(right);
            game.gameRenderer.mainCamera().rotation().transform(up);
            *///?} elif >=1.20.5 {
            game.gameRenderer.getMainCamera().rotation().transform(right);
            game.gameRenderer.getMainCamera().rotation().transform(up);
            //?}
            // Before 1.20.5 the pose stack carries the camera's turn already.
        }
        return new ParticleCloud(material(texture(effect, particles.color())),
                corners(points, pose, scale / 16, right, up), normal, effect.glows());
    }

    private static float[] corners(List<ParticleMotion.Point> points, Matrix4f pose, float pixel,
                                   Vector3f right, Vector3f up) {
        float[] corners = new float[points.size() * 20];
        int at = 0;
        Vector3f centre = new Vector3f();
        for (ParticleMotion.Point point : points) {
            // The model's frame is the site's turned half round the x axis, from the neck.
            pose.transformPosition(centre.set((float) point.x() / 16, (float) (24 - point.y()) / 16,
                    (float) -point.z() / 16));
            float half = (float) point.size() * pixel / 2;
            float cos = (float) Math.cos(point.angle()) * half;
            float sin = (float) Math.sin(point.angle()) * half;
            for (int corner = 0; corner < 4; corner++) {
                int i = corner == 0 || corner == 3 ? -1 : 1;
                int j = corner < 2 ? 1 : -1;
                float across = i * cos - j * sin;
                float above = i * sin + j * cos;
                corners[at++] = centre.x + right.x * across + up.x * above;
                corners[at++] = centre.y + right.y * across + up.y * above;
                corners[at++] = centre.z + right.z * across + up.z * above;
                corners[at++] = (point.art() + (i > 0 ? 1 : 0)) / 2.0F;
                corners[at++] = j > 0 ? 0 : 1;
            }
        }
        return corners;
    }

    /** @param light the one the player stands in, which an ember does without */
    public void draw(VertexConsumer buffer, int light) {
        int lit = this.glows ? FULL_BRIGHT : light;
        for (int at = 0; at < this.corners.length; at += 5) {
            //? if >=1.21 {
            buffer.addVertex(this.corners[at], this.corners[at + 1], this.corners[at + 2])
                    .setColor(0xFFFFFFFF)
                    .setUv(this.corners[at + 3], this.corners[at + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(lit)
                    .setNormal(this.normal.x, this.normal.y, this.normal.z);
            //?} else {
            /*buffer.vertex((double) this.corners[at], (double) this.corners[at + 1], (double) this.corners[at + 2])
                    .color(255, 255, 255, 255)
                    .uv(this.corners[at + 3], this.corners[at + 4])
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(lit)
                    .normal(this.normal.x, this.normal.y, this.normal.z)
                    .endVertex();
            *///?}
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

    /** Colours being dragged make a texture each, so only the last few are kept. */
    private static ManagedTexture texture(ParticleEffects.Effect effect, int color) {
        Painted key = new Painted(effect.id(), color);
        ManagedTexture known = TEXTURE.get(key);
        if (known != null) {
            return known;
        }
        ManagedTexture texture = new ManagedTexture("particles");
        texture.refresh(ParticleEffects.rgba(effect, color), ParticleEffects.ART * 2, ParticleEffects.ART);
        TEXTURE.put(key, texture);
        if (TEXTURE.size() > TEXTURES) {
            Iterator<ManagedTexture> oldest = TEXTURE.values().iterator();
            oldest.next().close();
            oldest.remove();
        }
        return texture;
    }
}
