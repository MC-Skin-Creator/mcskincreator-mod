/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.panel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.paint.PaintTool;
import fr.clixmods.mcsc.mod.scene.BackdropSettings;
import fr.clixmods.mcsc.mod.scene.CameraMode;
import fr.clixmods.mcsc.mod.scene.GameCamera;
import fr.clixmods.mcsc.mod.scene.SceneBackdrop;
import fr.clixmods.mcsc.mod.scene.SceneCamera;
import fr.clixmods.mcsc.mod.scene.SceneShot;
import fr.clixmods.mcsc.mod.scene.ScenePose;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.Figure;
import fr.clixmods.mcsc.mod.ui.Flow;
import fr.clixmods.mcsc.mod.ui.Landscape;
import fr.clixmods.mcsc.mod.ui.Marquee;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.Painting;
import fr.clixmods.mcsc.mod.ui.ScreenCompat;
import fr.clixmods.mcsc.mod.ui.widget.ColorSwatch;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import net.minecraft.network.chat.Component;

/**
 * The middle column: the player, and the few controls that belong on top of them.
 *
 * <p>This is the one panel that never goes away. Two other arrangements were tried on
 * the site and dropped — stacking the three panels left the preview 21 pixels, and
 * swapping them through a single slot made the model vanish the moment the library
 * opened. Whatever the width, the scene shrinks and stays.
 *
 * <p>The figure itself is not this panel's: it is handed one, and only works out how much
 * room it may have and what it should be doing. What <em>is</em> this panel's is the
 * camera — the turn, the tilt, the zoom and the pan — because two of the three cameras do
 * not draw a figure at all. They let the game draw the real character, in the real world,
 * and the panel's whole job under those is to keep out of the way.
 *
 * <p>There is no bar: the view takes the whole panel, and the settings float over it —
 * the view on the left of the top edge, the camera and the backdrop on the right, what the
 * figure is doing along the bottom. A scene too narrow for one line of them gets two
 * ({@link Flow}): none is left out for want of width.
 */
public class ScenePanel extends Element {
    /** How the middle column is showing the skin. */
    public enum View {
        MODEL("model"),
        TEXTURE("texture"),
        BOTH("both");

        private final String id;

        View(String id) {
            this.id = id;
        }

        public String labelKey() {
            return "view.mcskincreator." + this.id;
        }

        public String tooltipKey() {
            return labelKey() + ".tooltip";
        }
    }

    /** Vanilla's proportions for a player portrait, from the skin customisation screen. */
    private static final int PORTRAIT_WIDTH = 85;
    private static final int PORTRAIT_HEIGHT = 120;

    /** How far the pointer goes, in pixels, between two looks at what it is over. */
    private static final double PAINT_STEP = 1.5;

    private final Figure figure;
    private final TextureEditor texture;
    private final GameCamera gameCamera;
    private final Landscape landscape;
    private final BackdropSettings settings;
    private final Runnable chooseColor;
    private final SceneCamera camera = new SceneCamera();
    private final Runnable relayout;
    private final Supplier<Component> hoveredLabel;
    private final List<Element> controls = new ArrayList<>();

    private View view = View.MODEL;
    private CameraMode cameraMode = CameraMode.WORKSHOP;
    /**
     * What is behind the figure now. The one the player chose, which the settings keep,
     * except where that is a world and there is none to show.
     */
    private SceneBackdrop backdrop;
    private ScenePose pose = ScenePose.IDLE;
    private boolean playing;

    /** The animation clock: only what has been played counts, so stopping holds it. */
    private long playedMillis;
    private long playingSince;

    /** The gesture in progress: whether it is a pan rather than a turn. */
    private boolean dragging;
    private boolean panning;
    /** Or, on the character, a stroke - and where it has got to. */
    private boolean painted;
    private int dragButton;
    private double paintX;
    private double paintY;

    private int[] viewport = {0, 0, 0, 0};
    /** Where the controls along the foot of the scene start, for what shares it with them. */
    private int footLeft;

    /** Whether the corner has room for the gestures beside the controls at the foot. */
    private boolean remindGestures;
    /** Whether they were asked for with the question mark that stands in for them. */
    private boolean gesturesOpen;
    private int footTop;

    /** Everything below the top bar: how far the figure may paint, columns included. */
    private int[] stage = {0, 0, 0, 0};

    /** @param chooseColor asked to open the window that edits the settings' colour */
    public ScenePanel(TextureEditor texture, Figure figure, GameCamera gameCamera,
                      Landscape landscape, BackdropSettings settings, Runnable chooseColor,
                      Runnable relayout, Supplier<Component> hoveredLabel) {
        this.texture = texture;
        this.figure = figure;
        this.gameCamera = gameCamera;
        this.relayout = relayout;
        this.hoveredLabel = hoveredLabel;
        this.landscape = landscape;
        this.settings = settings;
        this.chooseColor = chooseColor;
        this.backdrop = offered(settings.backdrop()) ? settings.backdrop() : SceneBackdrop.PANEL;
        gameCamera.take(this.cameraMode, this.backdrop.needsWorld());
    }

    /** Whether there is anything to show for this backdrop: a world is not always there. */
    private boolean offered(SceneBackdrop candidate) {
        return !candidate.needsWorld() || this.gameCamera.available();
    }

    public View view() {
        return this.view;
    }

    public void show(View view) {
        // The choosers come and go with the view, and a stroke does not outlive its sheet.
        painting().finish();
        this.view = view;
        if (view != View.MODEL && this.cameraMode.overlaysGame()) {
            // The game centres the character in the window, under the texture.
            this.cameraMode = CameraMode.WORKSHOP;
            this.gameCamera.take(this.cameraMode, this.backdrop.needsWorld());
        }
        this.relayout.run();
    }

    /** Brings the texture beside the character, unless it is on screen already. */
    public void showTexture() {
        if (this.view == View.MODEL) {
            show(View.BOTH);
        }
    }

    /** The texture editor, when the view shows it; or null. */
    public TextureEditor texture() {
        return this.view == View.MODEL ? null : this.texture;
    }

    /** What the figure is doing, moving or not. */
    public ScenePose pose() {
        return this.pose;
    }

    /** How far round the figure has been turned, in radians. */
    public float turn() {
        return this.camera.yaw();
    }

    /**
     * Where the figure is allowed to paint, which is not where it stands.
     *
     * <p>Set by the chrome, because only the chrome knows the window. See
     * {@link Figure#stage}.
     */
    public void setStage(int x, int y, int width, int height) {
        this.stage = new int[] {x, y, width, height};
    }

    public List<Element> controls() {
        return this.controls;
    }

    /**
     * Whether nothing may paint over the world.
     *
     * <p>True under a camera that shows it, and true for a game backdrop behind the
     * workshop figure. The screen asks before it lays down its own backdrop.
     */
    public boolean showsWorld() {
        return this.cameraMode.overlaysGame()
                || this.backdrop.needsWorld() && this.gameCamera.available();
    }

    /**
     * Whether the game is drawing the character itself, and so needs the window.
     *
     * <p>Narrower than {@link #showsWorld()} on purpose: a game <em>backdrop</em> behind
     * the workshop figure is a change of scenery, and folding the library away for it
     * would take the catalogue off the screen in the middle of picking from it.
     */
    public boolean overlaysGame() {
        return this.cameraMode.overlaysGame();
    }

    /**
     * Keeps the camera honest between ticks.
     *
     * <p>The world can disappear from under a camera that needs one — a disconnect with
     * the editor open — and a camera showing a world that is gone shows nothing at all.
     */
    public void tick() {
        if (this.cameraMode.needsWorld() && !this.gameCamera.available()) {
            chooseCamera(CameraMode.WORKSHOP);
            return;
        }
        if (!offered(this.backdrop)) {
            // Not written down: the choice still stands for the next world.
            this.backdrop = SceneBackdrop.PANEL;
            this.gameCamera.take(this.cameraMode, false);
            this.relayout.run();
        }
    }

    /**
     * Gives the game its camera back, and the character their own movements; lets go of
     * the landscape and writes the backdrop down.
     */
    public void release() {
        this.settings.save();
        this.landscape.release();
        this.gameCamera.release();
    }

    public void layout(Canvas canvas) {
        this.controls.clear();

        this.viewport = new int[] {this.x, this.y, this.width, this.height};
        // The foot first: what is left above it is what the top may use.
        this.footTop = this.view == View.TEXTURE ? this.y + this.height : layoutFoot(canvas);
        int headBottom = layoutHead(canvas, this.footTop - Metrics.PAD_TIGHT);
        layoutModel(this.y, this.height);
        if (this.view != View.MODEL) {
            int texture = this.x + figureWidth();
            int top = headBottom + Metrics.PAD_TIGHT;
            this.texture.layout(canvas, texture, top, this.x + this.width - texture,
                    this.y + this.height - top, this.view == View.BOTH);
            this.controls.addAll(this.texture.controls());
        }
    }

    /** How much of the panel the character has: half of it beside the texture. */
    private int figureWidth() {
        return switch (this.view) {
            case MODEL -> this.width;
            case BOTH -> this.width / 2;
            case TEXTURE -> 0;
        };
    }

    private int left() {
        return this.x + Metrics.PAD_TIGHT;
    }

    private int right() {
        return this.x + this.width - Metrics.PAD_TIGHT;
    }

    /** Where the character's part of the panel ends, which is what the foot has to itself. */
    private int figureRight() {
        return this.x + figureWidth() - Metrics.PAD_TIGHT;
    }

    /** The cameras this screen can offer: the workshop always, the world ones in one. */
    private List<CameraMode> availableCameras() {
        List<CameraMode> cameras = new ArrayList<>();
        for (CameraMode mode : CameraMode.values()) {
            if (!mode.needsWorld() || this.gameCamera.available()) {
                cameras.add(mode);
            }
        }
        return cameras;
    }

    /**
     * One of the scene's settings: a named dropdown, sized to its longest option.
     *
     * <p>Every control on this scene is one of these, and each says what it decides
     * before it says what it holds. Three unlabelled dropdowns reading "Atelier",
     * "Panneau" and "Debout" are three words with no question attached to them.
     */
    private <T> Dropdown<T> chooser(Canvas canvas, String labelKey, List<T> options,
                                    java.util.function.Function<T, Component> naming,
                                    Supplier<T> read, java.util.function.Consumer<T> write) {
        Dropdown<T> dropdown = new Dropdown<>(options, naming, read, write, candidate -> true);
        dropdown.withLabel(Component.translatable(labelKey));
        dropdown.setBounds(0, 0, Metrics.ui(96), Metrics.TAB_HEIGHT);
        dropdown.fit(canvas);
        dropdown.inScreen(this.y + this.height);
        return dropdown;
    }

    /**
     * What the scene is looked at <em>with</em>, along the top: the view on the left, the
     * camera and the backdrop on the right. On a scene too narrow for that they start from
     * the left, over as many lines as they take.
     *
     * @param limit how far down they may go
     * @return the foot of the last line
     */
    private int layoutHead(Canvas canvas, int limit) {
        // A dropdown and not a row of tabs. Three buttons reading "3D", "Texture" and
        // "Les deux" say what each of them shows and never say that together they are
        // the choice of what this panel displays — which is the one thing a stranger to
        // the screen needs to know about them. Named, it says so before it is opened,
        // and it is the same control as every other setting on this scene.
        Dropdown<View> chooser = chooser(canvas, "gui.mcskincreator.view",
                List.of(View.values()),
                candidate -> Component.translatable(candidate.labelKey()),
                () -> this.view,
                this::show);
        List<Element> docked = new ArrayList<>();

        List<CameraMode> cameras = availableCameras();
        if (cameras.size() > 1) {
            docked.add(chooser(canvas, "gui.mcskincreator.camera", cameras,
                    mode -> Component.translatable(mode.labelKey()),
                    () -> this.cameraMode, this::chooseCamera));
        }

        if (this.cameraMode == CameraMode.WORKSHOP) {
            docked.add(chooser(canvas, "gui.mcskincreator.backdrop",
                    Stream.of(SceneBackdrop.values()).filter(this::offered).toList(),
                    candidate -> Component.translatable(candidate.labelKey()),
                    () -> this.backdrop, this::chooseBackdrop));

            if (this.backdrop == SceneBackdrop.PANEL) {
                // The flat one's colour, beside it.
                docked.add(new ColorSwatch(
                        Component.translatable("window.mcskincreator.backdrop_color"),
                        this.settings::color, this.chooseColor));
            }
        }

        int room = right() - left();
        int top = this.y + Metrics.PAD_TIGHT;
        if (docked.isEmpty()
                || chooser.width() + Metrics.PAD + Flow.width(docked) <= room) {
            place(List.of(chooser), Flow.From.LEFT, right(), top, limit);
            place(docked, Flow.From.RIGHT, right(), top, limit);
            return top + Metrics.TAB_HEIGHT;
        }
        docked.add(0, chooser);
        int half = (room - Metrics.SEGMENT_GAP) / 2;
        if (half >= Metrics.MIN_SCENE_CONTROL) {
            // Two to a line, whatever the language makes of their names: a third line
            // starts to cover the figure. A value too long for its half is cut there and
            // whole in the menu.
            for (Element control : docked) {
                control.setBounds(0, 0, Math.min(control.width(), half), Metrics.TAB_HEIGHT);
            }
        }
        for (List<Element> line : Flow.lines(docked, room)) {
            place(line, Flow.From.LEFT, right(), top, limit);
            top += Metrics.TAB_HEIGHT + Metrics.SEGMENT_GAP;
        }
        return top - Metrics.SEGMENT_GAP;
    }

    /** Places one line of controls, unless it would come down onto the ones at the foot. */
    private void place(List<Element> line, Flow.From from, int right, int top, int limit) {
        if (line.isEmpty() || top + Metrics.TAB_HEIGHT > limit) {
            return;
        }
        Flow.place(line, from, left(), right, top, Metrics.TAB_HEIGHT);
        this.controls.addAll(line);
    }

    /**
     * What the figure is <em>doing</em>, in the bottom right corner of the picture.
     *
     * <p>The pose, play, and recentre. They belong together and they belong on the
     * picture they act on: play alone in one corner while the pose that decides what it
     * plays sat in the strip at the top was two halves of one control at opposite ends
     * of the scene. The strip above keeps what you are looking <em>with</em> — the view,
     * the camera, the backdrop — and this keeps what you are looking <em>at</em>.
     *
     * <p>The reminder of the gestures sits in the other corner while there is room for it
     * beside these. When there is not it folds into a question mark, which opens it above
     * them; it used to be drawn there regardless, half hidden under the controls.
     *
     * @return the top of what was placed
     */
    private int layoutFoot(Canvas canvas) {
        List<Element> staged = new ArrayList<>();

        if (this.cameraMode != CameraMode.FIRST_PERSON) {
            staged.add(chooser(canvas, "gui.mcskincreator.pose", List.of(ScenePose.values()),
                    candidate -> Component.translatable(candidate.labelKey()),
                    () -> this.pose, this::choosePose));

            PixelButton play = new PixelButton(
                    Component.translatable(this.playing
                            ? "gui.mcskincreator.stop" : "gui.mcskincreator.play"),
                    PixelButton.Style.NORMAL, this::togglePlaying);
            play.withGlyph(this.playing ? PixelButton.Glyph.PAUSE : PixelButton.Glyph.PLAY);
            play.setBounds(0, 0, Metrics.TAB_HEIGHT, Metrics.TAB_HEIGHT);
            play.withTooltip(Component.translatable(this.playing
                    ? "gui.mcskincreator.stop.tooltip" : "gui.mcskincreator.play.tooltip"));
            staged.add(play);
        }

        PixelButton recentre = new PixelButton(
                Component.translatable("gui.mcskincreator.recentre"),
                PixelButton.Style.NORMAL, this::recentre);
        recentre.fit(canvas);
        recentre.withTooltip(Component.translatable("gui.mcskincreator.recentre.tooltip"));
        staged.add(recentre);

        this.remindGestures = left() + reminderWidth(canvas) + Metrics.PAD + Flow.width(staged)
                <= figureRight() && this.height >= Metrics.MIN_HEIGHT_WITH_REMINDER;
        if (!this.remindGestures) {
            PixelButton help = new PixelButton(Component.translatable("gui.mcskincreator.gestures"),
                    PixelButton.Style.NORMAL, () -> this.gesturesOpen = !this.gesturesOpen);
            help.withGlyph(PixelButton.Glyph.QUESTION);
            help.setBounds(0, 0, Metrics.TAB_HEIGHT, Metrics.TAB_HEIGHT);
            help.withTooltip(gestures());
            staged.add(0, help);
        }

        List<List<Element>> lines = Flow.lines(staged, figureRight() - left());
        int bottom = this.y + this.height - Metrics.PAD_TIGHT;
        int top = bottom - Flow.height(lines.size(), Metrics.TAB_HEIGHT);
        for (List<Element> line : lines) {
            if (top >= this.y) {
                place(line, Flow.From.RIGHT, figureRight(), top, bottom);
            }
            top += Metrics.TAB_HEIGHT + Metrics.SEGMENT_GAP;
        }
        return bottom - Flow.height(lines.size(), Metrics.TAB_HEIGHT);
    }

    private void layoutModel(int viewTop, int viewHeight) {
        int space = figureWidth();
        int inset = Metrics.PAD;
        int usableWidth = Math.max(0, space - inset * 2);
        int usableHeight = (int) Math.max(0, (viewHeight - inset * 2) * Metrics.SCENE_MODEL_SHARE);

        int height = Math.min(usableHeight, usableWidth * PORTRAIT_HEIGHT / Math.max(1, PORTRAIT_WIDTH));
        int width = height * PORTRAIT_WIDTH / PORTRAIT_HEIGHT;
        if (width <= 0 || height <= 0) {
            this.figure.place(this.x, viewTop, 0, 0);
            this.figure.stage(this.stage[0], this.stage[1], this.stage[2], this.stage[3]);
            return;
        }
        this.figure.place(this.x + (space - width) / 2, viewTop + (viewHeight - height) / 2,
                width, height);
        this.figure.stage(this.stage[0], this.stage[1], this.stage[2], this.stage[3]);
    }

    private void chooseBackdrop(SceneBackdrop backdrop) {
        if (this.backdrop == backdrop) {
            return;
        }
        this.backdrop = backdrop;
        this.settings.setBackdrop(backdrop);
        this.settings.save();
        // The world backdrop needs the game's camera too: first person so the level
        // renderer leaves the real character out, and no HUD — which takes the hand with
        // it. What should be behind the figure is the world and nothing else.
        this.gameCamera.take(this.cameraMode, backdrop.needsWorld());
        this.relayout.run();
    }

    /** Looks through another camera. One that shows the world needs the window to itself. */
    public void chooseCamera(CameraMode mode) {
        if (this.cameraMode == mode) {
            return;
        }
        if (mode.overlaysGame()) {
            show(View.MODEL);
        }
        this.cameraMode = mode;
        this.gameCamera.take(mode, this.backdrop.needsWorld());
        this.relayout.run();
    }

    private void choosePose(ScenePose pose) {
        if (this.pose == pose) {
            return;
        }
        this.pose = pose;
        // A new animation starts at its beginning: picking "walk" halfway through a
        // swim cycle would land the figure mid-stride for no reason anybody could see.
        this.playedMillis = 0;
        this.playingSince = 0;
        this.relayout.run();
    }

    /**
     * Starts or stops the animation.
     *
     * <p>Stops rather than pauses, like the site: the figure goes back to standing
     * instead of freezing mid-step, because a frozen half-stride reads as a bug.
     */
    private void togglePlaying() {
        this.playing = !this.playing;
        if (!this.playing) {
            this.playedMillis = 0;
            this.playingSince = 0;
        }
        this.relayout.run();
    }

    /** Puts the view back where it started, whichever camera is looking. */
    private void recentre() {
        this.camera.recentre();
        this.gameCamera.recentre();
        this.relayout.run();
    }

    @Override
    public void draw(Paint paint) {
        draw(paint, 0.0F);
    }

    public void draw(Paint paint, float delta) {
        Canvas canvas = paint.canvas();
        this.gameCamera.poseInWorld(this.pose, this.playing, animationSeconds(paint.time()));
        SceneShot shot = shot(paint.time());

        // The one place in the editor that paints its own ground, and only because the
        // player asked for it: the backdrop chooser says a colour, a landscape or the
        // world, and a colour that let the world through would not be one.
        boolean landscaped = !showsWorld() && this.backdrop.isLandscape();
        if (!showsWorld()) {
            Surface.flat(canvas, this.x, this.viewport[1], this.width, this.viewport[3],
                    landscaped ? Palette.VOID : Rgb.argb(this.settings.color()));
        }
        if (landscaped) {
            this.landscape.draw(canvas, this.backdrop,
                    this.x, this.viewport[1], this.width, this.viewport[3]);
        } else {
            this.landscape.release();
        }

        // A menu open over the screen owns the pointer, so the figure is handed one far
        // enough away to look ahead: a model following a cursor that is aiming at a
        // dropdown is the same fall-through bug as a row lighting up underneath it.
        int gazeX = paint.blocked() ? Integer.MIN_VALUE / 2 : paint.mouseX();
        int gazeY = paint.blocked() ? Integer.MIN_VALUE / 2 : paint.mouseY();
        if (this.view != View.TEXTURE) {
            this.figure.draw(canvas, shot, gazeX, gazeY, delta);
            // The corner box is a backdrop, so it goes down before what sits on it.
            drawCorner(canvas);
        }
        if (this.view != View.MODEL) {
            // After the figure: zoomed in it spills over the texture's half, which covers it.
            painting().hover(paint.blocked() ? null : hovered(paint.mouseX(), paint.mouseY()));
            this.texture.draw(paint);
            canvas.fill(this.x + figureWidth(), this.texture.top(), 1,
                    this.y + this.height - this.texture.top(), Palette.OUTLINE);
        }

        for (Element control : this.controls) {
            control.draw(paint);
        }
    }

    private SceneShot shot(long now) {
        return new SceneShot(this.cameraMode, this.pose, this.playing, animationSeconds(now),
                this.camera);
    }

    /**
     * Whether shift is down, which is the keyboard's way of asking to pan.
     *
     * <p>The one thing here that has to ask the game directly: a modifier is not part of
     * a mouse event. It tolerates there being no game, because the preview tool lays this
     * panel out without one — and a drag it never sends cannot want shift.
     */
    private boolean shiftHeld() {
        return ScreenCompat.hasShiftDown();
    }

    /** How far into the animation we are: time spent playing, and none spent stopped. */
    private float animationSeconds(long now) {
        long played = this.playedMillis;
        if (this.playing) {
            if (this.playingSince == 0) {
                this.playingSince = now;
            }
            played += now - this.playingSince;
        }
        return played / 1000.0F;
    }

    private Painting painting() {
        return this.texture.painting();
    }

    /** The texel under the pointer, wherever it is shown; or null. */
    private int[] hovered(double mouseX, double mouseY) {
        return overTexture(mouseX, mouseY) ? this.texture.view().texelAt(mouseX, mouseY)
                : aim(mouseX, mouseY);
    }

    /**
     * The texel of the character a press here would act on; or null when it would turn the
     * character instead. The eyedropper reads the character whether or not it is painted:
     * copying a colour is not painting.
     */
    private int[] aim(double mouseX, double mouseY) {
        if (painting().suspended() || this.view == View.TEXTURE || !contains(mouseX, mouseY) || overTexture(mouseX, mouseY)
                || !(paintsFigure() || painting().brush().tool() == PaintTool.PICKER)) {
            return null;
        }
        return this.figure.aim(shot(System.currentTimeMillis()), mouseX, mouseY, painting().aim());
    }

    /** Whether the character is painted: only beside the texture, where the tools are. */
    private boolean paintsFigure() {
        return this.view == View.BOTH && this.cameraMode == CameraMode.WORKSHOP && painting().onFigure();
    }

    /**
     * Carries the stroke on the character to here, texel by texel: the pointer can cross
     * several between two frames, and the character has no straight line to join them by.
     */
    private void paintTowards(double mouseX, double mouseY) {
        double dragX = mouseX - this.paintX;
        double dragY = mouseY - this.paintY;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dragX), Math.abs(dragY)) / PAINT_STEP));
        for (int step = 1; step <= steps; step++) {
            int[] texel = aim(this.paintX + dragX * step / steps, this.paintY + dragY * step / steps);
            if (texel != null) {
                painting().moveTo(texel[0], texel[1]);
            }
        }
        this.paintX = mouseX;
        this.paintY = mouseY;
    }

    /**
     * Bottom left: the preview label above the reminder of what the gestures are.
     *
     * <p>Both are laid straight on the scene, so the text is ringed in black on all
     * four sides. A shadow is enough over a flat panel and not enough over a figure.
     */
    private void drawCorner(Canvas canvas) {
        if (!this.remindGestures && !this.gesturesOpen) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        Component hovered = this.hoveredLabel.get();
        if (hovered != null) {
            lines.add(Component.literal(Marquee.cut(canvas, hovered.getString(),
                    reminderWidth(canvas) - Metrics.PANEL_INSET * 2)));
        }
        lines.addAll(gestures());

        int lineHeight = canvas.lineHeight() + 1;
        int boxHeight = lines.size() * lineHeight + Metrics.PANEL_INSET * 2 - 1;
        int boxWidth = reminderWidth(canvas);

        int boxX = left();
        int boxY = (this.remindGestures ? this.y + this.height : this.footTop)
                - Metrics.PAD_TIGHT - boxHeight;
        Surface.panel(canvas, boxX, boxY, boxWidth, boxHeight);

        for (int index = 0; index < lines.size(); index++) {
            boolean isLabel = hovered != null && index == 0;
            canvas.textRinged(lines.get(index), boxX + Metrics.PANEL_INSET,
                    boxY + Metrics.PANEL_INSET + index * lineHeight,
                    isLabel ? Palette.INK_HOVERED : Palette.INK_MUTED);
        }
    }

    /** How wide the box of the corner is: what its longest gesture takes, and its frame. */
    private int reminderWidth(Canvas canvas) {
        int widest = 0;
        for (Component line : gestures()) {
            widest = Math.max(widest, canvas.textWidth(line));
        }
        return widest + Metrics.PANEL_INSET * 2;
    }

    private List<Component> gestures() {
        List<Component> lines = new ArrayList<>();
        for (String key : gestureKeys()) {
            lines.add(Component.translatable(key));
        }
        return lines;
    }

    /**
     * What the gestures are, for the camera that is looking.
     *
     * <p>The first-person view has none, and says so by listing none: the arm is fixed
     * to the camera, so turning the view would move the landscape behind it and not the
     * arm — the one thing being looked at.
     */
    private List<String> gestureKeys() {
        return switch (this.cameraMode) {
            case WORKSHOP -> paintsFigure()
                    ? List.of("gesture.mcskincreator.paint", "gesture.mcskincreator.turn_beside",
                            "gesture.mcskincreator.pan", "gesture.mcskincreator.zoom")
                    : List.of("gesture.mcskincreator.turn", "gesture.mcskincreator.pan",
                            "gesture.mcskincreator.zoom");
            case IN_GAME -> List.of("gesture.mcskincreator.orbit");
            case FIRST_PERSON -> List.of("gesture.mcskincreator.first_person");
        };
    }

    private boolean overTexture(double mouseX, double mouseY) {
        return this.view != View.MODEL && this.texture.contains(mouseX, mouseY);
    }

    @Override
    public boolean mouseDown(double mouseX, double mouseY, int button) {
        if (!contains(mouseX, mouseY)) {
            return false;
        }
        if (this.texture.dragging() || overTexture(mouseX, mouseY)) {
            // A second button pressed during a stroke belongs to nobody.
            this.texture.mouseDown(mouseX, mouseY, button);
            return true;
        }
        if (this.cameraMode == CameraMode.FIRST_PERSON) {
            return false;
        }
        if (button != InputConstants.MOUSE_BUTTON_LEFT
                && button != InputConstants.MOUSE_BUTTON_RIGHT) {
            return false;
        }
        if (this.dragging) {
            // A second button pressed on the way changes nothing about the gesture.
            return true;
        }
        this.dragging = true;
        this.dragButton = button;
        int[] texel = button == InputConstants.MOUSE_BUTTON_LEFT && !shiftHeld() ? aim(mouseX, mouseY) : null;
        if (texel != null) {
            this.paintX = mouseX;
            this.paintY = mouseY;
            this.painted = true;
            painting().press(texel[0], texel[1], true);
            return true;
        }
        // The right button pans, and so does shift with the left: the site offers both
        // because a trackpad has no comfortable right-drag.
        this.panning = button == InputConstants.MOUSE_BUTTON_RIGHT || shiftHeld();
        return true;
    }

    @Override
    public void mouseDrag(double mouseX, double mouseY, double dragX, double dragY, int button) {
        if (this.texture.dragging()) {
            this.texture.mouseDrag(mouseX, mouseY, dragX, dragY);
            return;
        }
        if (!this.dragging) {
            return;
        }
        if (this.painted) {
            paintTowards(mouseX, mouseY);
            return;
        }
        // The figure turns by how far the mouse moved, so the deltas are what matter
        // here rather than where the pointer ended up.
        if (this.cameraMode == CameraMode.IN_GAME) {
            // Turning the character, not a camera: see GameCamera for why that is the
            // only way round them.
            this.gameCamera.turn(this.cameraMode, dragX, dragY);
        } else if (this.panning) {
            this.camera.pan(dragX, dragY);
        } else {
            this.camera.turn(dragX, dragY);
        }
    }

    @Override
    public void mouseUp(double mouseX, double mouseY, int button) {
        this.texture.mouseUp(mouseX, mouseY, button);
        if (!this.dragging || button != this.dragButton) {
            return;
        }
        if (this.painted) {
            paintTowards(mouseX, mouseY);
            painting().finish();
        }
        this.painted = false;
        this.dragging = false;
        this.panning = false;
    }

    @Override
    public boolean scroll(double mouseX, double mouseY, double amount) {
        if (overTexture(mouseX, mouseY)) {
            this.texture.scroll(mouseX, mouseY, amount);
            return true;
        }
        // The game fixes its own third-person distance, so there is nothing to zoom
        // under either camera that lets the game draw.
        if (!contains(mouseX, mouseY) || this.cameraMode.overlaysGame()) {
            return false;
        }
        this.camera.zoom(amount);
        return true;
    }
}
