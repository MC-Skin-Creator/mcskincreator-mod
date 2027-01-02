/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

import fr.clixmods.mcsc.mod.motion.MovingSheet;
import fr.clixmods.mcsc.mod.project.ElementLayer;
import fr.clixmods.mcsc.mod.project.Layer;
import fr.clixmods.mcsc.mod.project.SkinProject;
import net.minecraft.network.chat.Component;

/**
 * A whole skin shown in the project's place while it is pointed at: a starter model, or a
 * saved skin.
 *
 * <p>It is stacked in a project of its own. The one being edited is not lent, not even for
 * a frame: neither its layers nor its history nor what gets saved can keep a trace of a
 * skin somebody only looked at.
 *
 * <p>Pointing only says what is wanted; {@link #update} does the work, once a tick. A
 * pointer crossing a dozen tiles between two ticks composes one skin rather than twelve,
 * and the gap between two tiles does not flash the project's own.
 */
public final class StackPreview {
    private final Composite.Pixels pixels;
    private final Predicate<String> here;
    private final SkinProject stack = new SkinProject();

    private Object wanted;
    private Component wantedTitle;
    private Consumer<SkinProject> fill;

    private Object shown;
    private Component title;
    private byte[] sheet;
    private MovingSheet moving;

    /**
     * @param pixels where an element's pixels come from
     * @param here   whether a category's pixels have arrived
     */
    public StackPreview(Composite.Pixels pixels, Predicate<String> here) {
        this.pixels = pixels;
        this.here = here;
    }

    /**
     * Asks for a skin to be shown.
     *
     * @param key  what tells this skin from another
     * @param fill stacks it into the project it is handed
     */
    public void point(Object key, Component title, Consumer<SkinProject> fill) {
        this.wanted = key;
        this.wantedTitle = title;
        this.fill = fill;
    }

    /** Asks for the project back. */
    public void leave() {
        this.wanted = null;
        this.wantedTitle = null;
        this.fill = null;
    }

    /**
     * Catches up with what is pointed at.
     *
     * <p>A skin whose pixels have not all arrived is not shown until they have, like its
     * picture in the list: half-dressed, it would look like a skin that comes that way.
     *
     * @param covered whether the project has just been drawn over what was shown
     * @return true when the figure has to be given its skin again
     */
    public boolean update(boolean covered) {
        if (Objects.equals(this.wanted, this.shown)) {
            return covered && showing();
        }
        boolean showed = showing();
        this.shown = null;
        this.title = null;
        this.sheet = null;
        this.moving = null;
        if (this.wanted == null) {
            return showed;
        }
        this.fill.accept(this.stack);
        this.stack.select(null);
        if (!complete()) {
            return showed;
        }
        this.shown = this.wanted;
        this.title = this.wantedTitle;
        this.sheet = Composite.of(this.stack, this.pixels);
        this.moving = Composite.moving(this.stack, this.pixels);
        return true;
    }

    private boolean complete() {
        for (Layer layer : this.stack.layers()) {
            // A drawing layer carries its own pixels: there is nothing to wait for.
            if (layer instanceof ElementLayer element && !this.here.test(element.categoryId())) {
                return false;
            }
        }
        return !this.stack.isEmpty();
    }

    /** Whether a skin is standing in for the project. */
    public boolean showing() {
        return this.shown != null;
    }

    /** What the skin shown is called, or null while there is none. */
    public Component title() {
        return this.title;
    }

    /** The composed skin, or null while there is none. */
    public byte[] sheet() {
        return this.sheet;
    }

    /** The same skin with its effects, or null when it has none. */
    public MovingSheet moving() {
        return this.moving;
    }

    /** The project the skin is stacked in: always the same one, never the one being edited. */
    public SkinProject stack() {
        return this.stack;
    }
}
