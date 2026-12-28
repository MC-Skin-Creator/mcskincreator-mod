/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.scene;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

//? if >=1.21.11 {
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import org.joml.Quaternionf;
//?}
import net.minecraft.server.Bootstrap;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import fr.clixmods.mcsc.engine.Model;
import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.paint.SkinShell;
import fr.clixmods.mcsc.mod.skin.SkinLook;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/**
 * Which texel of the skin is under a point of the screen.
 *
 * <p>The figure is a 320 by 420 portrait: a scale of 200 pixels to the block, so a texel is
 * some twelve across, the feet at 390 and the middle at 160.
 */
class FigureAimTest {
    private static final int WIDTH = 320;
    private static final int HEIGHT = 420;
    /** Pixels to a texel: the renderer draws a player at fifteen sixteenths. */
    private static final double TEXEL = 200 / 16.0 * 0.9375;
    private static final double MIDDLE = WIDTH / 2.0;
    private static final double FEET = HEIGHT / 2.0 + 0.9 * 200;

    private static final FigureAim.Seen BODY = (shell, x, y) -> shell == SkinShell.INNER;
    private static final FigureAim.Seen CLOTHES = (shell, x, y) -> shell == SkinShell.OUTER;

    /**
     * A render state names items, and the game refuses to so much as declare its registries
     * before it has started. Saying that it has is enough here, where they are never read;
     * starting it for real takes a loader, which Forge and NeoForge do not have in a test.
     */
    @BeforeAll
    static void letTheRegistriesBeDeclared() throws ReflectiveOperationException {
        Field started = Bootstrap.class.getDeclaredField("isBootstrapped");
        started.setAccessible(true);
        started.setBoolean(null, true);
    }

    private static int[] aim(SkinModel model, ScenePose pose, SceneCamera camera, double x, double y,
                             FigureAim.Seen seen) {
        SkinLook look = new SkinLook(MCSkinCreatorClient.id("test"), null, model);
        return PosedPlayer.aim(look, pose, false, 0, camera, 0, 0, WIDTH, HEIGHT, 0, 0, WIDTH, HEIGHT,
                x, y, seen);
    }

    /** @param across texels to the right of the middle, on the screen; up from the feet */
    private static int[] standing(SkinModel model, SceneCamera camera, double across, double up,
                                  FigureAim.Seen seen) {
        return aim(model, ScenePose.IDLE, camera, MIDDLE + across * TEXEL, FEET - up * TEXEL, seen);
    }

    /** Every texel of the front of the head, and of the chest, from in front. */
    @ParameterizedTest
    @EnumSource(SkinModel.class)
    void fromInFrontEachTexelIsWhereItIsDrawn(SkinModel model) {
        SceneCamera camera = new SceneCamera();
        for (int row = 0; row < 8; row++) {
            for (int column = 0; column < 8; column++) {
                assertArrayEquals(new int[] {8 + column, 8 + row},
                        standing(model, camera, column - 3.5, 31.5 - row, BODY));
                assertArrayEquals(new int[] {20 + column, 20 + row},
                        standing(model, camera, column - 3.5, 23.5 - row, BODY));
            }
        }
    }

    /** From behind, the back is read the other way round. */
    @Test
    void halfATurnShowsTheBack() {
        SceneCamera camera = new SceneCamera();
        camera.turn(-Math.PI / 0.012, 0);
        assertArrayEquals(new int[] {24, 8}, standing(SkinModel.WIDE, camera, -3.5, 31.5, BODY));
        assertArrayEquals(new int[] {31, 15}, standing(SkinModel.WIDE, camera, 3.5, 24.5, BODY));
    }

    /** What is on the left of the screen is the character's right, and nothing past the arm. */
    @ParameterizedTest
    @CsvSource({"WIDE, 4", "SLIM, 3"})
    void theArmsAreAsWideAsTheModelSays(SkinModel model, int width) {
        SceneCamera camera = new SceneCamera();
        Set<Integer> columns = new HashSet<>();
        // Halfway down, where the arm has swayed off the body by less than a texel.
        for (double across = -10; across < -4; across += 0.05) {
            int[] texel = standing(model, camera, across, 20.5, BODY);
            if (texel != null) {
                Model.Texel at = Model.texelInfo(texel[0], texel[1], model == SkinModel.SLIM);
                assertEquals("armR", at.part());
                if ("front".equals(at.face())) {
                    columns.add(at.lx());
                }
            }
        }
        assertEquals(width, columns.size());
        assertEquals("armL", Model.texelInfo(standing(model, camera, 5.5, 20.5, BODY)[0],
                standing(model, camera, 5.5, 20.5, BODY)[1], model == SkinModel.SLIM).part());
    }

    @Test
    void besideTheCharacterThereIsNothing() {
        SceneCamera camera = new SceneCamera();
        assertNull(standing(SkinModel.WIDE, camera, 0, 34, BODY));
        assertNull(standing(SkinModel.WIDE, camera, 6, 28, BODY));
        assertNull(aim(SkinModel.WIDE, ScenePose.IDLE, camera, -1, 100, BODY));
    }

    /** The outer shell stops the line where there is something on it, or where it is asked for. */
    @Test
    void whatCannotBeSeenIsAimedThrough() {
        SceneCamera camera = new SceneCamera();
        assertArrayEquals(new int[] {44, 12}, standing(SkinModel.WIDE, camera, 0.5, 27.5, CLOTHES));
        assertArrayEquals(new int[] {44, 12}, standing(SkinModel.WIDE, camera, 0.5, 27.5, (shell, x, y) -> true));
        assertArrayEquals(new int[] {12, 12}, standing(SkinModel.WIDE, camera, 0.5, 27.5, BODY));
        // With the face itself rubbed out, it is the inside of the back of the head.
        int[] inside = standing(SkinModel.WIDE, camera, 0.5, 27.5,
                (shell, x, y) -> shell == SkinShell.INNER && x >= 24);
        assertArrayEquals(new int[] {27, 12}, inside);
    }

    /** Zoomed, panned and tilted, the same point of the character is the same texel. */
    @Test
    void theCameraIsFollowed() {
        SceneCamera camera = new SceneCamera();
        camera.pan(30, -20);
        assertArrayEquals(new int[] {12, 12}, aim(SkinModel.WIDE, ScenePose.IDLE, camera,
                MIDDLE + 0.5 * TEXEL + 30, FEET - 27.5 * TEXEL - 20, BODY));

        SceneCamera below = new SceneCamera();
        below.turn(0, 1.2 / 0.008);
        Set<String> faces = new HashSet<>();
        for (double up = 0; up < 40; up += 0.5) {
            int[] texel = standing(SkinModel.WIDE, below, 0.5, up, BODY);
            if (texel != null) {
                faces.add(Model.texelInfo(texel[0], texel[1], false).face());
            }
        }
        // Dragged down, the figure leans back and shows its soles, and the underside of its head.
        assertEquals(Set.of("front", "bottom"), faces);
    }

    /** Whatever the pose, there is somebody there to paint. */
    @ParameterizedTest
    @EnumSource(ScenePose.class)
    void everyPoseCanBeAimedAt(ScenePose pose) {
        Set<String> parts = new HashSet<>();
        for (int x = 0; x < WIDTH; x += 4) {
            for (int y = 0; y < HEIGHT; y += 4) {
                int[] texel = aim(SkinModel.WIDE, pose, new SceneCamera(), x, y, BODY);
                if (texel != null) {
                    parts.add(Model.texelInfo(texel[0], texel[1], false).part());
                }
            }
        }
        assertTrue(parts.size() >= 3, pose + " shows " + parts);
    }

    //? if >=1.21.11 {
    /**
     * Every texel of every face, against the game's own unfolding: each is looked at square
     * on, at the point where the game's vertices say it is.
     */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void theFacesAreUnfoldedAsTheGameDoes(boolean slim) {
        ModelPart root = LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, slim), 64, 64)
                .bakeRoot();
        List<Integer> checked = new java.util.ArrayList<>();
        root.visit(new com.mojang.blaze3d.vertex.PoseStack(), (pose, path, index, cube) -> {
            for (ModelPart.Polygon polygon : cube.polygons) {
                ModelPart.Vertex[] corners = polygon.vertices();
                float u0 = Math.min(corners[0].u(), corners[2].u()) * 64;
                float u1 = Math.max(corners[0].u(), corners[2].u()) * 64;
                float v0 = Math.min(corners[0].v(), corners[2].v()) * 64;
                float v1 = Math.max(corners[0].v(), corners[2].v()) * 64;
                for (int x = Math.round(u0); x < Math.round(u1); x++) {
                    for (int y = Math.round(v0); y < Math.round(v1); y++) {
                        Model.Texel wanted = Model.texelInfo(x, y, slim);
                        assertNotNull(wanted, path + " " + x + "," + y);
                        Vector3f point = between(corners, x + 0.5F, y + 0.5F);
                        Matrix4f facing = new Matrix4f().rotation(
                                new Quaternionf().rotationTo(new Vector3f(polygon.normal()), new Vector3f(0, 0, 1)));
                        Vector3f seen = facing.transformPosition(new Vector3f(point));
                        SkinShell shell = "over".equals(wanted.layer()) ? SkinShell.OUTER : SkinShell.INNER;
                        FigureAim.Box box = new FigureAim.Box(wanted.part(), shell,
                                new Vector3f(cube.minX, cube.minY, cube.minZ),
                                new Vector3f(cube.maxX, cube.maxY, cube.maxZ), facing);
                        assertArrayEquals(new int[] {x, y}, FigureAim.at(List.of(box), slim, seen.x, seen.y,
                                (any, column, row) -> true), path + " " + wanted);
                        checked.add(1);
                    }
                }
            }
        });
        // Both shells: a head, a body and four limbs, the arms a quarter narrower when slim.
        assertEquals(slim ? 3136 : 3264, checked.size());
    }

    /** The point of a face where the sheet is at u, v, in texels. */
    private static Vector3f between(ModelPart.Vertex[] corners, float u, float v) {
        ModelPart.Vertex origin = corners[1];
        ModelPart.Vertex across = corners[0];
        ModelPart.Vertex down = corners[2];
        float alongU = (u / 64 - origin.u()) / (across.u() - origin.u());
        float alongV = (v / 64 - origin.v()) / (down.v() - origin.v());
        Vector3f start = new Vector3f(origin.x(), origin.y(), origin.z());
        return new Vector3f(start)
                .add(new Vector3f(across.x(), across.y(), across.z()).sub(start).mul(alongU))
                .add(new Vector3f(down.x(), down.y(), down.z()).sub(start).mul(alongV));
    }
    //?}
}
