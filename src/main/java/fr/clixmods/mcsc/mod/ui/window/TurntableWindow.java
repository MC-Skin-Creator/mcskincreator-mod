/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import fr.clixmods.mcsc.mod.export.Backdrop;
import fr.clixmods.mcsc.mod.export.FigurePose;
import fr.clixmods.mcsc.mod.export.SkinSheet;
import fr.clixmods.mcsc.mod.export.Turntable;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Element;
import fr.clixmods.mcsc.mod.ui.LivePicture;
import fr.clixmods.mcsc.mod.ui.widget.Checkbox;
import net.minecraft.network.chat.Component;

/**
 * The character as a picture, as a GIF that turns, or as a sheet of the frames of the
 * turn: one window, with more settings for the two that move, as on the site.
 */
public class TurntableWindow extends PictureWindow {
    /** What the window writes. */
    public enum Kind {
        RENDER("render", List.of(256, 512, 1024, 2048), 1024),
        GIF("gif", List.of(256, 384, 512, 768), 384),
        SHEET("sheet", List.of(128, 256, 384, 512, 768), 256);

        private final String id;
        private final List<Integer> heights;
        private final int height;

        Kind(String id, List<Integer> heights, int height) {
            this.id = id;
            this.heights = heights;
            this.height = height;
        }
    }

    /** What was set: the shot, how tall a picture is, and how fast they follow. */
    public record Choice(Kind kind, Turntable.Shot shot, int height, int framesPerSecond) {
    }

    /** What the preview is a picture of. */
    private record Seen(Turntable.Shot shot, int frame) {
    }

    private static final List<Integer> FRAMES = List.of(16, 24, 32, 48);
    private static final List<Integer> SPEEDS = List.of(10, 15, 20, 24);
    /** The colour the site's own window starts from. */
    private static final Backdrop CLEAR = new Backdrop(Backdrop.Kind.NONE, 0x12151C);
    private static final int PREVIEW_PIXELS = 384;

    private final Kind kind;
    private final SkinSheet skin;
    private final Consumer<Choice> onAccept;
    private FigurePose pose;
    private int yaw;
    private int pitch = 10;
    private int height;
    private int frames = 24;
    private int speed = 15;
    private boolean animated = true;

    /**
     * @param pose what the character does in the scene, so the picture starts from it
     * @param yaw  how far round they are turned there, in degrees
     */
    public TurntableWindow(Kind kind, SkinSheet skin, FigurePose pose, int yaw, LivePicture preview,
                           Runnable relayout, Consumer<Choice> onAccept, ModalWindow returnsTo) {
        super("export.mcskincreator." + kind.id, preview, CLEAR, relayout, returnsTo);
        this.kind = kind;
        this.skin = skin;
        this.pose = pose;
        this.yaw = yaw;
        this.height = kind.height;
        this.onAccept = onAccept;
    }

    private boolean turning() {
        return this.kind != Kind.RENDER;
    }

    private Turntable.Shot shot() {
        return new Turntable.Shot(this.skin, this.pose, Math.toRadians(this.yaw),
                Math.toRadians(this.pitch), backdrop(), this.frames, this.animated);
    }

    @Override
    protected List<Element> settings(Canvas canvas) {
        List<Element> settings = new ArrayList<>();
        settings.add(choice("export.mcskincreator.size", this.kind.heights,
                size -> Component.literal(Turntable.width(size) + " x " + size),
                () -> this.height, size -> this.height = size));
        settings.add(choice("export.mcskincreator.pose", List.of(FigurePose.values()),
                pose -> Component.translatable(pose.labelKey()), () -> this.pose, pose -> this.pose = pose));
        if (turning()) {
            settings.add(choice("export.mcskincreator.frames", FRAMES,
                    count -> Component.literal(String.valueOf(count)),
                    () -> this.frames, count -> this.frames = count));
        }
        if (this.kind == Kind.GIF) {
            settings.add(choice("export.mcskincreator.speed", SPEEDS,
                    count -> Component.translatable("export.mcskincreator.per_second", count),
                    () -> this.speed, count -> this.speed = count));
        }
        if (turning()) {
            settings.add(new Checkbox(Component.translatable("export.mcskincreator.animated"),
                    () -> this.animated, ticked -> this.animated = ticked));
        } else {
            settings.add(slider(canvas, "export.mcskincreator.turn", -180, 180,
                    () -> this.yaw, value -> this.yaw = value, value -> value + "°"));
        }
        settings.add(slider(canvas, "export.mcskincreator.tilt", -30, 45,
                () -> this.pitch, value -> this.pitch = value, value -> value + "°"));
        settings.addAll(backdropSettings(canvas, Backdrop.Kind.NONE, Backdrop.Kind.COLOR));
        return settings;
    }

    @Override
    protected int previewWidth(int width) {
        return width * 2 / 5;
    }

    @Override
    protected int previewHeight(int width) {
        int frame = Metrics.SLOT_INSET * 2;
        return (previewWidth(width) - frame) * PREVIEW_PIXELS / Turntable.width(PREVIEW_PIXELS) + frame;
    }

    @Override
    protected void request(LivePicture preview, long time) {
        Turntable.Shot shot = shot();
        if (!turning()) {
            preview.want(shot, () -> Turntable.still(shot, PREVIEW_PIXELS));
            return;
        }
        // The turn plays at its own pace. A frame the worker is too slow for is skipped.
        int frame = (int) (time * this.speed / 1000 % this.frames);
        preview.want(new Seen(shot, frame), () -> Turntable.turning(shot).frame(frame, PREVIEW_PIXELS));
    }

    @Override
    protected void accept() {
        this.onAccept.accept(new Choice(this.kind, shot(), this.height, this.speed));
    }
}
