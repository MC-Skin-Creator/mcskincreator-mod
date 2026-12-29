/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.studio.Studio;
import fr.clixmods.mcsc.mod.studio.StudioActor;
import fr.clixmods.mcsc.mod.studio.StudioAim;
import fr.clixmods.mcsc.mod.studio.StudioCamera;
import fr.clixmods.mcsc.mod.studio.StudioScene;
import fr.clixmods.mcsc.mod.studio.StudioWardrobe;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.ui.panel.StudioBar;
import fr.clixmods.mcsc.mod.ui.panel.StudioPanel;
import fr.clixmods.mcsc.mod.ui.window.StudioSkinWindow;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.Screenshot;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/**
 * The studio: standing characters in the world around the player and taking their picture.
 *
 * <p>Everything is done in the picture itself. A character is chosen a skin and follows the
 * pointer until it is pressed down; pressing one selects it, dragging it moves it, the wheel
 * over it turns it. Everywhere else a drag looks around, and the game's own movement keys fly
 * the camera, {@link StudioCamera}. The column on the left holds what a pointer cannot say.
 *
 * <p>Leaving gives the player back their eyes. The characters stay where they are, and
 * {@link Studio} keeps them.
 */
public final class StudioScreen extends ElementScreen {
    /** The wheel turns a character by sixteenths of a turn, which lines them up with blocks. */
    private static final float DEGREES_PER_NOTCH = 22.5F;

    /**
     * How long a single-player game runs on before it is paused, in ticks. The view takes a
     * few to settle, out of a run or a bow, and it only settles while the game runs.
     */
    private static final int SETTLING = 12;

    /** How often a scene being worked on is written down, in ticks; it always is on the way out. */
    private static final int SAVE_EVERY = 100;

    /** How many frames go by with nothing on them before the picture is taken from one. */
    private static final int BARE_FRAMES = 3;

    private final StudioCamera camera;
    private final ClientLevel level;
    private final Set<KeyMapping> held = new HashSet<>();
    private final StudioWardrobe wardrobe = new StudioWardrobe(this::relayout);
    private final StudioPanel panel = new StudioPanel(new PanelHost());
    private StudioBar bar;

    private StudioSkinWindow.Search search = StudioSkinWindow.Search.NONE;
    /** Rises with every player looked for, so a late answer is dropped. */
    private int searches;

    /** The character following the pointer, where they would stand; null when none does. */
    private StudioActor placing;
    private boolean placeable;
    /** The character under the pointer, or null. */
    private String pointed;

    /** The character being dragged, and how far their feet are from the pointer. */
    private String dragged;
    private boolean moved;
    private double[] grip;
    private boolean looking;

    private int ticks;
    private long lastFrame = System.nanoTime();
    /** Bare frames left before the picture, or 0 when none is being taken. */
    private int bareFrames;

    private StudioScreen(Minecraft client) {
        super(Component.translatable("screen.mcskincreator.studio"));
        this.camera = new StudioCamera(client);
        this.level = client.level;
    }

    public static void open(Minecraft client) {
        StudioScreen studio = new StudioScreen(client);
        studio.camera.take();
        ScreenCompat.setScreen(client, studio);
    }

    // ------------------------------------------------------------------ what is on the screen

    @Override
    protected List<Element> controls() {
        List<Element> controls = new ArrayList<>();
        if (this.bar != null) {
            controls.addAll(this.bar.children());
            controls.add(this.bar);
            controls.addAll(this.panel.children());
            controls.add(this.panel);
        }
        return controls;
    }

    @Override
    protected void layoutControls(Canvas canvas) {
        if (this.bar == null) {
            this.bar = new StudioBar(Studio.scene(), this.camera::fov, this.camera::setFov, this::changed,
                    this::takePicture, this::openFolder, this::onClose);
        }
        this.bar.setBounds(0, 0, this.width, Metrics.TOP_BAR_HEIGHT);
        this.bar.layout(canvas);
        this.panel.setBounds(0, Metrics.TOP_BAR_HEIGHT, this.panel.widthIn(this.width),
                this.height - Metrics.TOP_BAR_HEIGHT);
        this.panel.layout(canvas);
    }

    @Override
    protected void drawControls(Paint paint) {
        this.bar.draw(paint);
        this.panel.draw(paint);
        drawHint(paint.canvas());
    }

    /** What can be done right now, low in the part of the picture nothing covers. */
    private void drawHint(Canvas canvas) {
        Component hint;
        if (this.placing != null) {
            hint = Component.translatable(this.placeable ? "studio.mcskincreator.hint.place"
                    : "studio.mcskincreator.hint.nowhere");
        } else {
            Options options = this.minecraft.options;
            Component keys = Component.empty().append(options.keyUp.getTranslatedKeyMessage())
                    .append(options.keyLeft.getTranslatedKeyMessage())
                    .append(options.keyDown.getTranslatedKeyMessage())
                    .append(options.keyRight.getTranslatedKeyMessage());
            hint = Component.translatable(this.pointed != null ? "studio.mcskincreator.hint.actor"
                    : "studio.mcskincreator.hint.look", keys);
        }
        int left = this.panel.x() + this.panel.width() + Metrics.PAD;
        int room = this.width - left - Metrics.PAD;
        List<String> rows = Prose.wrap(canvas, hint, room);
        int rowY = this.height - Metrics.PAD - rows.size() * (canvas.lineHeight() + 2);
        for (String row : rows) {
            canvas.textRinged(Component.literal(row), left + (room - canvas.textWidth(row)) / 2, rowY, Palette.INK);
            rowY += canvas.lineHeight() + 2;
        }
    }

    // ------------------------------------------------------------------ every frame

    @Override
    protected boolean bare() {
        return this.bareFrames > 0;
    }

    @Override
    protected void frame(int mouseX, int mouseY, boolean blocked) {
        long now = System.nanoTime();
        double seconds = (now - this.lastFrame) / 1e9;
        this.lastFrame = now;
        if (this.bareFrames > 1) {
            this.bareFrames--;
            return;
        }
        if (this.bareFrames > 0) {
            return;
        }
        fly(seconds);

        boolean free = !blocked && !this.looking && overWorld(mouseX, mouseY);
        if (this.dragged != null && this.moved) {
            drag(mouseX, mouseY);
        }
        if (this.placing != null) {
            Vec3 ground = free ? StudioAim.ground(this.minecraft, this.camera.position(), towards(mouseX, mouseY)) : null;
            this.placeable = ground != null;
            if (ground != null) {
                this.placing = this.placing.with(at(ground, this.placing.spot().yaw()));
            }
            Studio.ghost(ground == null ? null : this.placing, Palette.GOLD & 0xFFFFFF);
        }
        StudioActor under = free && this.placing == null && this.dragged == null
                ? StudioAim.actor(this.minecraft, this.camera.position(), towards(mouseX, mouseY), Studio.here()) : null;
        this.pointed = under == null ? null : under.id();
        StudioActor selected = Studio.scene().selected();
        for (StudioActor actor : Studio.here()) {
            Studio.outline(actor.id(), actor.equals(selected) ? Integer.valueOf(Palette.LIME & 0xFFFFFF)
                    : actor.id().equals(this.pointed) ? Integer.valueOf(Palette.INK & 0xFFFFFF) : null);
        }
        Studio.refresh();
    }

    private void fly(double seconds) {
        Options options = this.minecraft.options;
        this.camera.move(axis(options.keyUp, options.keyDown), axis(options.keyRight, options.keyLeft),
                axis(options.keyJump, options.keyShift), this.held.contains(options.keySprint), seconds);
        this.camera.follow();
    }

    private double axis(KeyMapping one, KeyMapping other) {
        return (this.held.contains(one) ? 1 : 0) - (this.held.contains(other) ? 1 : 0);
    }

    private Vec3 towards(double mouseX, double mouseY) {
        return this.camera.towards(mouseX / this.width, mouseY / this.height);
    }

    private static StudioActor.Spot at(Vec3 feet, float yaw) {
        return new StudioActor.Spot(Studio.dimension(), feet.x, feet.y, feet.z, yaw);
    }

    @Override
    public void tick() {
        super.tick();
        this.ticks++;
        LocalPlayer player = this.minecraft.player;
        // Somebody hit while they were looking elsewhere needs their own eyes back.
        if (player == null || !player.isAlive() || player.hurtTime > 0 || this.minecraft.level != this.level) {
            onClose();
            return;
        }
        if (this.ticks % SAVE_EVERY == 0) {
            Studio.save();
        }
        if (this.bareFrames == 1) {
            // Between two frames the last one is whole, and nothing of ours was on it.
            this.bareFrames = 0;
            Screenshot.grab(this.minecraft.gameDirectory, target(),
                    message -> this.minecraft.execute(() -> this.toasts.ok(message)));
        }
    }

    private RenderTarget target() {
        //? if >=26.2 {
        /*return this.minecraft.gameRenderer.mainRenderTarget();
        *///?} else {
        return this.minecraft.getMainRenderTarget();
        //?}
    }

    /**
     * True once the view has settled, so that a single-player world holds still for the
     * picture, and nobody sneaks up on a player who is looking elsewhere.
     */
    @Override
    public boolean isPauseScreen() {
        return this.ticks > SETTLING;
    }

    // ------------------------------------------------------------------ the picture

    private void takePicture() {
        stopPlacing();
        Studio.here().forEach(actor -> Studio.outline(actor.id(), null));
        this.bareFrames = BARE_FRAMES;
    }

    /** The game's own folder of screenshots, where its players look for theirs. */
    private void openFolder() {
        try {
            Path folder = this.minecraft.gameDirectory.toPath().resolve(Screenshot.SCREENSHOT_DIR);
            Files.createDirectories(folder);
            ScreenCompat.openPath(folder);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Could not open the screenshots folder", cause);
            this.toasts.error(Component.translatable("toast.mcskincreator.folder_failed"));
        }
    }

    // ------------------------------------------------------------------ choosing a skin

    /** @param then what to do with the skin: its name, its pixels and its arms */
    private void chooseSkin(Chosen then) {
        this.search = StudioSkinWindow.Search.NONE;
        int asked = ++this.searches;
        open(new StudioSkinWindow(this.wardrobe::stock, entry -> {
            closeWindow();
            then.skin(entry.name(), entry.pixels().unpack(), entry.slim());
        }, () -> this.search, query -> {
            this.search = new StudioSkinWindow.Search(true, null);
            relayout();
            CompletableFuture.supplyAsync(() -> SkinImporter.attempt(query)).thenAcceptAsync(found -> {
                if (asked != this.searches || !(window() instanceof StudioSkinWindow)) {
                    return;
                }
                this.search = new StudioSkinWindow.Search(false, found.refusal());
                if (found.choice() == null) {
                    relayout();
                    return;
                }
                closeWindow();
                then.skin(found.choice().name(), found.choice().texture().pixels(), found.choice().model().slim());
            }, task -> this.minecraft.execute(task));
        }, this::relayout));
    }

    private interface Chosen {
        void skin(String name, byte[] pixels, boolean slim);
    }

    // ------------------------------------------------------------------ placing, moving, turning

    /** The character follows the pointer from here on, facing whoever is looking. */
    private void place(StudioActor actor) {
        Studio.scene().select(null);
        this.placing = actor;
        relayout();
    }

    private void stopPlacing() {
        this.placing = null;
        Studio.ghost(null, null);
    }

    private void setDown() {
        if (this.placeable && Studio.scene().add(this.placing)) {
            stopPlacing();
            this.panel.reveal();
            changed();
        }
    }

    @Override
    protected void pressWorld(double mouseX, double mouseY, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && this.placing != null) {
            setDown();
            return;
        }
        if (button == InputConstants.MOUSE_BUTTON_LEFT && this.pointed != null) {
            StudioActor actor = Studio.scene().find(this.pointed);
            Studio.scene().select(this.pointed);
            this.dragged = this.pointed;
            this.moved = false;
            StudioActor.Spot spot = actor.spot();
            double[] feet = this.camera.across(new Vec3(spot.x(), spot.y(), spot.z()));
            this.grip = feet == null ? new double[2]
                    : new double[] {feet[0] - mouseX / this.width, feet[1] - mouseY / this.height};
            this.panel.reveal();
            relayout();
            return;
        }
        this.looking = true;
    }

    @Override
    protected void dragWorld(double mouseX, double mouseY, double dragX, double dragY, int button) {
        if (this.dragged != null) {
            if (!this.moved) {
                this.moved = true;
                Studio.scene().beginGesture();
            }
        } else if (this.looking) {
            this.camera.turn(dragX, dragY);
        }
    }

    /** Moves the character by the feet, which stay as far from the pointer as they were. */
    private void drag(double mouseX, double mouseY) {
        Vec3 direction = this.camera.towards(mouseX / this.width + this.grip[0], mouseY / this.height + this.grip[1]);
        Vec3 ground = StudioAim.ground(this.minecraft, this.camera.position(), direction);
        if (ground != null) {
            Studio.scene().change(this.dragged, actor -> actor.with(at(ground, actor.spot().yaw())));
        }
    }

    @Override
    protected void releaseWorld(double mouseX, double mouseY, int button) {
        this.looking = false;
        if (this.dragged != null) {
            Studio.scene().endGesture();
            this.dragged = null;
        }
    }

    @Override
    protected void scrollWorld(double mouseX, double mouseY, double amount) {
        float turn = (float) Math.signum(amount) * DEGREES_PER_NOTCH;
        StudioActor selected = Studio.scene().selected();
        if (this.placing != null) {
            this.placing = this.placing.with(this.placing.spot().turned(this.placing.spot().yaw() + turn));
        } else if (selected != null && selected.id().equals(this.pointed)) {
            Studio.scene().change(selected.id(), actor -> actor.with(actor.spot().turned(actor.spot().yaw() + turn)));
            changed();
        } else {
            this.camera.setFov(StudioBar.step(this.camera.fov(), amount));
        }
    }

    // ------------------------------------------------------------------ the keyboard

    @Override
    protected void gameKey(Predicate<KeyMapping> is, boolean down) {
        Options options = this.minecraft.options;
        for (KeyMapping mapping : List.of(options.keyUp, options.keyDown, options.keyLeft, options.keyRight,
                options.keyJump, options.keyShift, options.keySprint)) {
            if (is.test(mapping)) {
                if (down) {
                    this.held.add(mapping);
                } else {
                    this.held.remove(mapping);
                }
            }
        }
        if (down && is.test(Studio.key())) {
            onClose();
        }
    }

    @Override
    protected boolean shortcut(int key, boolean control, boolean shift) {
        StudioScene scene = Studio.scene();
        if (control && key == InputConstants.KEY_Z) {
            if (shift) {
                scene.redo();
            } else {
                scene.undo();
            }
            changed();
            return true;
        }
        if (control && key == InputConstants.KEY_Y) {
            scene.redo();
            changed();
            return true;
        }
        if (control && key == InputConstants.KEY_D) {
            duplicate();
            return true;
        }
        if (key == InputConstants.KEY_DELETE || key == InputConstants.KEY_BACKSPACE) {
            remove();
            return true;
        }
        return false;
    }

    @Override
    protected void escape() {
        if (this.placing != null) {
            stopPlacing();
        } else {
            onClose();
        }
    }

    // ------------------------------------------------------------------ the scene

    /** The scene has changed under the panel: what it lists and shows is read again. */
    private void changed() {
        Studio.refresh();
        relayout();
    }

    private void duplicate() {
        StudioActor selected = Studio.scene().selected();
        if (selected != null && !Studio.scene().isFull()) {
            place(selected.copy(StudioScene.newId()));
        }
    }

    private void remove() {
        StudioActor selected = Studio.scene().selected();
        if (selected != null) {
            Studio.scene().remove(selected.id());
            changed();
        }
    }

    /** What the panel asks of the studio. */
    private final class PanelHost implements StudioPanel.Host {
        @Override
        public StudioScene scene() {
            return Studio.scene();
        }

        @Override
        public List<StudioActor> here() {
            return Studio.here();
        }

        @Override
        public void add() {
            chooseSkin((name, pixels, slim) -> place(new StudioActor(StudioScene.newId(), name,
                    new StudioActor.Spot(Studio.dimension(), 0, 0, 0, 0)
                            .turned(StudioScreen.this.camera.yaw() + 180),
                    StudioActor.Stance.STANDING, new StudioActor.Look(Studio.skin(pixels), slim))));
        }

        @Override
        public void dress() {
            StudioActor selected = Studio.scene().selected();
            if (selected != null) {
                chooseSkin((name, pixels, slim) -> {
                    String skin = Studio.skin(pixels);
                    Studio.scene().change(selected.id(), actor -> actor.dressed(name, skin, slim));
                    changed();
                });
            }
        }

        @Override
        public void duplicate() {
            StudioScreen.this.duplicate();
        }

        @Override
        public void remove() {
            StudioScreen.this.remove();
        }

        @Override
        public boolean armed(boolean hands) {
            StudioActor selected = Studio.scene().selected();
            return selected != null && Studio.armed(selected, hands);
        }

        @Override
        public void arm(boolean hands, boolean equipped) {
            StudioActor selected = Studio.scene().selected();
            if (selected == null) {
                return;
            }
            Studio.arm(StudioScreen.this.minecraft.player, selected, hands, equipped);
            if (equipped && !armed(hands)) {
                StudioScreen.this.toasts.error(Component.translatable(hands
                        ? "studio.mcskincreator.hands.empty" : "studio.mcskincreator.armor.empty"));
            }
        }

        @Override
        public void relayout() {
            StudioScreen.this.relayout();
        }
    }

    // ------------------------------------------------------------------ leaving

    @Override
    public void removed() {
        super.removed();
        stopPlacing();
        Studio.scene().endGesture();
        Studio.here().forEach(actor -> Studio.outline(actor.id(), null));
        this.searches++;
        this.wardrobe.close();
        this.camera.release();
        Studio.save();
    }
}
