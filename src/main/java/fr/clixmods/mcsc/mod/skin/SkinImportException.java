/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

/** A file that is not a skin, and what is wrong with it. */
public final class SkinImportException extends Exception {
    private static final long serialVersionUID = 1L;

    public enum Reason {
        /** Not an image, or not one that can be decoded. */
        UNREADABLE,
        /** An image whose size is not a skin's. {@link #width()} and {@link #height()} say which. */
        SIZE,
        /** Too many bytes for a skin: refused without being read. */
        TOO_HEAVY
    }

    private final Reason reason;
    private final int width;
    private final int height;

    private SkinImportException(Reason reason, int width, int height, Throwable cause) {
        super(reason + (width > 0 ? " " + width + "x" + height : ""), cause);
        this.reason = reason;
        this.width = width;
        this.height = height;
    }

    static SkinImportException unreadable(Throwable cause) {
        return new SkinImportException(Reason.UNREADABLE, 0, 0, cause);
    }

    static SkinImportException size(int width, int height) {
        return new SkinImportException(Reason.SIZE, width, height, null);
    }

    static SkinImportException tooHeavy() {
        return new SkinImportException(Reason.TOO_HEAVY, 0, 0, null);
    }

    public Reason reason() {
        return this.reason;
    }

    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }
}
