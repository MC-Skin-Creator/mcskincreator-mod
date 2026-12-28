/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

/** A file that is not a project the editor can open, and what is wrong with it. */
public final class ProjectFileException extends Exception {
    private static final long serialVersionUID = 1L;

    public enum Reason {
        /** Not JSON, cut short, or nested past all reason. */
        UNREADABLE,
        /** Too many bytes for a project: refused without being read. */
        TOO_HEAVY,
        /** JSON, and something else than a project. */
        NOT_A_PROJECT,
        /** A project in a format newer than this one. */
        VERSION,
        /** A project with no layer in it. */
        EMPTY,
        /** More layers than a project may hold. {@link #number()} says how many. */
        TOO_MANY_LAYERS,
        /** A layer breaks the rules: {@link #number()} from the bottom, at {@link #field()}. */
        LAYER
    }

    private final Reason reason;
    private final int number;
    private final String field;

    ProjectFileException(Reason reason, Throwable cause) {
        this(reason, 0, "", cause);
    }

    private ProjectFileException(Reason reason, int number, String field, Throwable cause) {
        super(reason + (number > 0 ? " " + number : "") + (field.isEmpty() ? "" : " " + field), cause);
        this.reason = reason;
        this.number = number;
        this.field = field;
    }

    static ProjectFileException tooManyLayers(int count) {
        return new ProjectFileException(Reason.TOO_MANY_LAYERS, count, "", null);
    }

    static ProjectFileException layer(int number, String field) {
        return new ProjectFileException(Reason.LAYER, number, field, null);
    }

    public Reason reason() {
        return this.reason;
    }

    public int number() {
        return this.number;
    }

    /** The field as the file spells it. */
    public String field() {
        return this.field;
    }
}
