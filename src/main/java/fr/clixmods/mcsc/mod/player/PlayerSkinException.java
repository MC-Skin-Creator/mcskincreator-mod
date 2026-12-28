/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.player;

/** A skin that could not be found, and why. */
public final class PlayerSkinException extends Exception {
    private static final long serialVersionUID = 1L;

    public enum Reason {
        /** Neither a name, nor a UUID, nor an address. */
        QUERY,
        /** Mojang knows nobody by that name or UUID. */
        UNKNOWN_PLAYER,
        /** The player wears one of the game's default skins, which have no address. */
        NO_SKIN,
        /** Mojang asked for fewer requests. */
        RATE_LIMITED,
        /** Mojang could not be reached at all, which is most often the player's own network. */
        OFFLINE,
        /** Mojang answered, but with nothing that can be used. */
        UNAVAILABLE,
        /** An address that is not https, or that leads into a private network. */
        ADDRESS_REFUSED,
        /** An address that answered with no image, or did not answer. */
        ADDRESS_UNREACHABLE
    }

    private final Reason reason;

    PlayerSkinException(Reason reason) {
        this(reason, null);
    }

    PlayerSkinException(Reason reason, Throwable cause) {
        super(reason.name(), cause);
        this.reason = reason;
    }

    public Reason reason() {
        return this.reason;
    }
}
