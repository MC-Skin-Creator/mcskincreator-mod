/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//~ figure
package fr.clixmods.mcsc.mod.scene;

import fr.clixmods.mcsc.mod.accessory.WornAccessory;
import fr.clixmods.mcsc.mod.skin.GameSkins;
import fr.clixmods.mcsc.mod.skin.SkinLook;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import fr.clixmods.mcsc.mod.ui.Canvas;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Pose;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Hands the figure to the game to be drawn: a render state, and where to look at it from.
 *
 * <p>The state is built rather than taken off an entity, because there may be no entity:
 * the editor opens from the title screen, where no world is loaded. The in-game view is
 * a different thing entirely — there the game draws the real character itself, because
 * the level renderer will not draw the local player any other way.
 *
 * <p>That this works at all rests on one fact, read out of
 * {@code EntityRenderDispatcher.getRenderer}: an {@code AvatarRenderState} is dispatched
 * <strong>on its skin</strong>, not on an entity type, and the skin's model type is what
 * picks the classic or the slim renderer. So a state carrying a {@code PlayerSkin} is drawn
 * by the game's own player renderer, with its overlay layer, its animation and its
 * proportions, and the mod supplies nothing but a skin and a situation.
 *
 * <p>Every other field a plain {@code new AvatarRenderState()} needs, it already has:
 * full-bright light, scale one, standing pose, empty hands, every overlay shown. That
 * was checked against the constructors on both targets rather than assumed, and it is
 * why a fresh state is built every frame instead of one being kept and reset — a kept
 * state is a list of fields to remember to clear, and forgetting one leaves the last
 * pose's crouch on the next pose.
 *
 * <p>The camera numbers are vanilla's own, from
 * {@code InventoryScreen.renderEntityInInventoryFollowsMouse}: the figure's turn goes on
 * the state as {@code bodyRot} in degrees, the tilt into the rotation quaternion, the
 * zoom into the scale and the pan into the translation. Deriving them from vanilla
 * rather than from first principles is what settles the signs — every one of them is a
 * chance to send the figure off the side of the panel.
 *
 * <p>The figure on the vanilla menus also watches the pointer, through {@link Gaze}. The
 * editor's does not: there the player is turning the figure to look at a skin, and a
 * head that chased the mouse would move whatever they were trying to look at.
 *
 * <p>The state has had three names, and the figure marker at the top of this file swaps
 * them in: {@code AvatarRenderState} from 1.21.9, {@code PlayerRenderState} from 1.21.2
 * to 1.21.8, with the same fields, and before render states existed the mod's own
 * {@link FigureState}, from which the canvas bends and draws the player model itself. So
 * everything here, the camera numbers included, is the same code on every target.
 */
public final class PosedPlayer {
    /** A player is 1.8 blocks tall and 0.6 wide; the box is what centres the figure. */
    private static final float BOX_HEIGHT = 1.8F;
    private static final float BOX_WIDTH = 0.6F;

    /** Room the figure is fitted into, in blocks: tall enough to leave air over the head. */
    private static final float FIT_HEIGHT = 2.1F;

    /** The same under a hat, the tallest of which ends 2.5 blocks up; and how far down the
     * figure then goes, so that the room is shared between its feet and its hat. */
    private static final float FIT_HEIGHT_HAT = 2.8F;
    private static final float HAT_SHIFT = 0.3F;

    private static final float DEGREES = (float) (180 / Math.PI);

    private PosedPlayer() {
    }

    /**
     * Draws a figure built from a skin and a pose, its head riding its body.
     *
     * @param skin    what it wears, and so also which of the two player models it is
     * @param seconds how long the animation has been running
     * @param playing false leaves it standing rather than frozen mid-stride
     */
    public static void draw(Canvas canvas, SkinLook skin, ScenePose pose, boolean playing,
                            float seconds, SceneCamera camera,
                            int x, int y, int width, int height,
                            int stageX, int stageY, int stageWidth, int stageHeight) {
        submit(canvas, state(skin, pose, seconds, playing), pose.spread(), camera,
                false, 0, 0, x, y, width, height, stageX, stageY, stageWidth, stageHeight);
    }

    /**
     * Draws a standing figure that looks at the pointer, whichever way it has been turned.
     */
    public static void drawWatching(Canvas canvas, SkinLook skin, SceneCamera camera,
                                    int mouseX, int mouseY, int x, int y, int width, int height) {
        submit(canvas, state(skin, ScenePose.IDLE, 0, false), ScenePose.IDLE.spread(), camera,
                true, mouseX, mouseY, x, y, width, height, x, y, width, height);
    }

    private static AvatarRenderState state(SkinLook skin, ScenePose pose, float seconds,
                                           boolean playing) {
        PosedState state = new PosedState();
        state.accessories = skin.accessories();
        state.companion = skin.companion();
        state.skin = GameSkins.figureSkin(skin);
        state.boundingBoxHeight = BOX_HEIGHT;
        state.boundingBoxWidth = BOX_WIDTH;
        pose.apply(state, seconds, playing);
        return state;
    }

    /**
     * The texel of the skin under a point of the screen, on the figure {@link #draw} draws
     * with the same arguments; or null beside it.
     */
    public static int[] aim(SkinLook skin, ScenePose pose, boolean playing,
                            float seconds, SceneCamera camera,
                            int x, int y, int width, int height,
                            int stageX, int stageY, int stageWidth, int stageHeight,
                            double pointX, double pointY, FigureAim.Seen seen) {
        if (width <= 0 || height <= 0 || pointX < stageX || pointY < stageY
                || pointX >= stageX + stageWidth || pointY >= stageY + stageHeight) {
            return null;
        }
        AvatarRenderState state = state(skin, pose, seconds, playing);
        Placed placed = place(state, pose.spread(), camera, false, 0, 0, x, y, width, height,
                stageX, stageY, stageWidth, stageHeight);
        // What the canvas does with the same four: the middle of the stage is the figure's
        // origin, and its depth is turned over, so that what is nearer ends up higher.
        Matrix4f toScreen = new Matrix4f()
                .translate(stageX + stageWidth / 2.0F, stageY + stageHeight / 2.0F, 0)
                .scale(placed.scale(), placed.scale(), -placed.scale())
                .translate(placed.translation()).rotate(placed.rotation());
        boolean slim = skin.model() == SkinModel.SLIM;
        return FigureAim.at(FigureBoxes.of(state, slim, toScreen), slim, pointX, pointY, seen);
    }

    /** Where the figure is, in the terms {@link Canvas#entity} takes. */
    private record Placed(float scale, Vector3f translation, Quaternionf rotation, Quaternionf tilt) {
    }

    /**
     * The one call both figures end at: the camera, and the game's picture-in-picture
     * route.
     *
     * @param spread how wide the figure gets, in blocks, so it can be fitted whole
     */
    private static void submit(Canvas canvas, AvatarRenderState state, float spread,
                               SceneCamera camera, boolean watch, int mouseX, int mouseY,
                               int x, int y, int width, int height,
                               int stageX, int stageY, int stageWidth, int stageHeight) {
        if (width <= 0 || height <= 0 || stageWidth <= 0 || stageHeight <= 0) {
            return;
        }
        Placed placed = place(state, spread, camera, watch, mouseX, mouseY, x, y, width, height,
                stageX, stageY, stageWidth, stageHeight);
        canvas.entity(state, placed.scale(), placed.translation(), placed.rotation(), placed.tilt(),
                stageX, stageY, stageWidth, stageHeight);
    }

    /** Turns {@code state} to the camera, and works out where that puts the figure. */
    private static Placed place(AvatarRenderState state, float spread, SceneCamera camera,
                                boolean watch, int mouseX, int mouseY,
                                int x, int y, int width, int height,
                                int stageX, int stageY, int stageWidth, int stageHeight) {
        boolean hat = state instanceof PosedState posed
                && !WornAccessory.visible(posed.accessories).isEmpty();
        float shift = hat ? HAT_SHIFT : 0;
        float scale = Math.max(1.0F, Math.min(width / spread, height / (hat ? FIT_HEIGHT_HAT : FIT_HEIGHT))
                * camera.zoom());

        // A body at 180 degrees faces you; the game rotates by bodyRot - 180.
        float bodyTurn = camera.yaw() * DEGREES;
        state.bodyRot = 180 + bodyTurn;
        // The head, in degrees and relative to the body. It keeps facing you as the
        // view tilts, which is what vanilla's portrait does and what makes the tilt
        // read as moving around the figure rather than tipping it over.
        state.yRot = 0;
        float nod = 0;

        if (watch) {
            // Where the eyes have ended up, which is what the pointer is measured
            // against: the figure stands in the middle of its box with its feet half
            // a box below the centre, both moved by the pan, and the scale is pixels
            // per block — so the eyes stay on the face at every zoom.
            float centreX = x + width / 2.0F + camera.panX();
            float feetY = y + height / 2.0F + camera.panY()
                    + (state.boundingBoxHeight / 2 + shift) * scale;
            Gaze gaze = Gaze.towards(mouseX, mouseY, centreX, feetY, scale);
            state.yRot = gaze.headTurn(bodyTurn);
            nod = gaze.headNod();
        }

        // Vanilla leaves a gliding figure's head alone, because the glide already
        // owns its pitch; tilting it as well folds the neck.
        state.xRot = state.hasPose(Pose.FALL_FLYING) ? 0 : nod - camera.pitch() * DEGREES;

        // Vanilla's base orientation: the picture-in-picture space has y running down, so
        // a model built y-up is turned over to stand on its feet. The tilt is multiplied
        // in after it, and handed over a second time as the camera angle, which is what
        // the lighting follows.
        Quaternionf tilt = new Quaternionf().rotateX(camera.pitch());
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI).mul(tilt);

        // The rectangle handed over does two jobs at once in the game's picture-in-picture
        // path: it is the scissor, and its centre is where the figure is put. Only the
        // first of those is wanted from the stage — the figure's own box decides where it
        // stands — so the difference between the two centres is added back here, in
        // blocks, which is pixels over the scale.
        float offsetX = (x + width / 2.0F) - (stageX + stageWidth / 2.0F);
        float offsetY = (y + height / 2.0F) - (stageY + stageHeight / 2.0F);

        // Half the box down puts the feet below the middle, so the figure sits in the
        // rectangle rather than hanging from its top. The pan is in pixels, so it is
        // divided by the scale — which is pixels per block — and a drag of ten pixels
        // moves the figure ten pixels whatever the zoom.
        Vector3f translation = new Vector3f((camera.panX() + offsetX) / scale,
                state.boundingBoxHeight / 2 + shift + (camera.panY() + offsetY) / scale, 0);

        return new Placed(scale, translation, rotation, tilt);
    }
}
