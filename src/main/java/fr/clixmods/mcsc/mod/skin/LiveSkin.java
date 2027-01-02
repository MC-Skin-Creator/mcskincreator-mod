/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import java.util.Arrays;
import java.util.List;

import net.minecraft.resources.Identifier;

/**
 * A skin that moves: the one place where a texture on a character is painted again from
 * one moment to the next.
 *
 * <p>Whatever makes a skin move - an effect running over a layer, a face that blinks - is a
 * {@link Painter}. They paint in order on a copy of the skin at rest, and only this class
 * writes the result, in a texture of its own: two features each rewriting the same texture
 * would undo one another. The skin at rest is never touched, which is what gets exported,
 * shown flat and sent to Mojang.
 *
 * <p>Nothing runs on its own. A picture is made when somebody asks for the texture, which
 * the game does as it draws the character, and only if a painter has something new to show:
 * a character out of sight costs nothing.
 *
 * <p>Everything here must run on the client thread: it writes a texture.
 */
public final class LiveSkin implements AutoCloseable {
    /** Something that changes a skin over time. */
    public interface Painter {
        /**
         * The number of the picture to show at {@code millis}. It is asked on every frame, so
         * it must be cheap, and must only change when the picture does.
         *
         * @param millis the computer's clock, {@link System#currentTimeMillis()}
         */
        long frame(long millis);

        /**
         * Paints the picture of {@code millis}.
         *
         * @param rgba the skin so far, 64 by 64 straight-alpha RGBA, to be changed in place
         */
        void paint(byte[] rgba, long millis);
    }

    private final ManagedTexture texture;

    private byte[] rest;
    private List<Painter> painters = List.of();
    /** The pictures last painted, one per painter; null when there is none yet. */
    private long[] frames;

    /** @param purpose a word naming what the texture is for, as for {@link ManagedTexture} */
    public LiveSkin(String purpose) {
        this.texture = new ManagedTexture(purpose);
    }

    /**
     * Starts again from another skin.
     *
     * @param rest     the skin at rest, 64 by 64 RGBA; not kept in step with later changes,
     *                 and never written into
     * @param painters what moves it, the first one underneath; none leaves it still
     */
    public void set(byte[] rest, List<Painter> painters) {
        this.painters = rest == null ? List.of() : List.copyOf(painters);
        this.rest = this.painters.isEmpty() ? null : rest.clone();
        this.frames = null;
    }

    /** Whether anything moves. When not, the skin at rest is the one to draw. */
    public boolean moves() {
        return !this.painters.isEmpty();
    }

    /** The texture, up to date for {@code millis}. Only when {@link #moves()}. */
    public Identifier texture(long millis) {
        long[] now = new long[this.painters.size()];
        for (int index = 0; index < now.length; index++) {
            now[index] = this.painters.get(index).frame(millis);
        }
        if (!Arrays.equals(now, this.frames)) {
            this.texture.refresh(picture(this.rest, this.painters, millis),
                    FrontSprite.SKIN_SIZE, FrontSprite.SKIN_SIZE);
            this.frames = now;
        }
        return this.texture.id();
    }

    /** The whole skin as it is at {@code millis}, in a fresh buffer. */
    static byte[] picture(byte[] rest, List<Painter> painters, long millis) {
        byte[] picture = rest.clone();
        for (Painter painter : painters) {
            painter.paint(picture, millis);
        }
        return picture;
    }

    @Override
    public void close() {
        set(null, List.of());
        this.texture.close();
    }
}
