/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.studio;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

import fr.clixmods.mcsc.mod.style.Metrics;

/**
 * The characters placed in one world, which of them is selected, and the way back.
 *
 * <p>A step of the history is the whole list: a character is never changed in place, so
 * keeping the list keeps everything. A drag or a slider is one step however many times it
 * moves, between {@link #beginGesture} and {@link #endGesture}.
 */
public final class StudioScene {
    /** Enough for a crowd, and few enough that a picture is still drawn in one go. */
    public static final int MAX_ACTORS = 64;

    private List<StudioActor> actors = List.of();
    private String selected;
    private int revision;

    private final Deque<List<StudioActor>> past = new ArrayDeque<>();
    private final Deque<List<StudioActor>> future = new ArrayDeque<>();
    /** What the list was when the gesture under way began, or null outside of one. */
    private List<StudioActor> before;

    public StudioScene() {
    }

    public StudioScene(List<StudioActor> actors) {
        this.actors = List.copyOf(actors.size() > MAX_ACTORS ? actors.subList(0, MAX_ACTORS) : actors);
    }

    /** Everybody, in the order they were placed. */
    public List<StudioActor> actors() {
        return this.actors;
    }

    public List<StudioActor> in(String dimension) {
        return this.actors.stream().filter(actor -> actor.spot().dimension().equals(dimension)).toList();
    }

    public boolean isFull() {
        return this.actors.size() >= MAX_ACTORS;
    }

    /** Moves with every change of the list, so what follows it knows when to look again. */
    public int revision() {
        return this.revision;
    }

    // ------------------------------------------------------------------ the selection

    public StudioActor selected() {
        return this.selected == null ? null : find(this.selected);
    }

    /** @param id the character to select, or null for none. No step of the history. */
    public void select(String id) {
        this.selected = id;
    }

    public StudioActor find(String id) {
        for (StudioActor actor : this.actors) {
            if (actor.id().equals(id)) {
                return actor;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ changes

    public static String newId() {
        return UUID.randomUUID().toString();
    }

    /** Adds a character and selects them. @return false when the scene is full */
    public boolean add(StudioActor actor) {
        if (isFull()) {
            return false;
        }
        List<StudioActor> changed = new ArrayList<>(this.actors);
        changed.add(actor);
        become(changed);
        this.selected = actor.id();
        return true;
    }

    public void remove(String id) {
        become(this.actors.stream().filter(actor -> !actor.id().equals(id)).toList());
        if (id.equals(this.selected)) {
            this.selected = null;
        }
    }

    /** Changes one character. Does nothing when they are gone, or come out the same. */
    public void change(String id, UnaryOperator<StudioActor> change) {
        become(this.actors.stream().map(actor -> actor.id().equals(id) ? change.apply(actor) : actor).toList());
    }

    private void become(List<StudioActor> changed) {
        if (changed.equals(this.actors)) {
            return;
        }
        if (this.before == null) {
            remember(this.actors);
        }
        this.actors = List.copyOf(changed);
        this.revision++;
    }

    private void remember(List<StudioActor> step) {
        this.past.push(step);
        while (this.past.size() > Metrics.HISTORY_DEPTH) {
            this.past.removeLast();
        }
        this.future.clear();
    }

    // ------------------------------------------------------------------ the history

    /** Everything until {@link #endGesture} is one step. */
    public void beginGesture() {
        if (this.before == null) {
            this.before = this.actors;
        }
    }

    public void endGesture() {
        List<StudioActor> began = this.before;
        this.before = null;
        if (began != null && !began.equals(this.actors)) {
            remember(began);
        }
    }

    public boolean canUndo() {
        return !this.past.isEmpty();
    }

    public boolean canRedo() {
        return !this.future.isEmpty();
    }

    public void undo() {
        endGesture();
        travel(this.past, this.future);
    }

    public void redo() {
        endGesture();
        travel(this.future, this.past);
    }

    private void travel(Deque<List<StudioActor>> from, Deque<List<StudioActor>> to) {
        if (from.isEmpty()) {
            return;
        }
        to.push(this.actors);
        this.actors = from.pop();
        this.revision++;
        if (selected() == null) {
            this.selected = null;
        }
    }
}
