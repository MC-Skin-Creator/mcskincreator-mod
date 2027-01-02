/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The server's side of it, without a server: who is in, who has the mod, what each of them
 * wears, for as long as they are connected and no longer.
 *
 * <p>Nobody's word is taken. Whose look it is comes from the connection it arrived on. Each
 * player has a few messages in hand and earns another every {@link #REFILL_TICKS}; past that
 * only the last one is kept, unread, until its turn comes, so a flood costs a reference and
 * the others still end up seeing what the player wears.
 *
 * <p>Server thread only.
 *
 * @param <P> a connection, compared by identity: the player behind it is another object after
 *            each death
 */
final class SharingRoom<P> {
    static final int BURST = 4;
    static final int REFILL_TICKS = 100;

    /** How the room talks to a connection. */
    interface Wire<P> {
        /** Whether that player can be greeted at all. Asked again every tick until it is so. */
        boolean reaches(P player);

        void greet(P player, byte[] message);

        /** Only ever called for a player who has spoken first, and so has the mod. */
        void send(P player, byte[] message);
    }

    private static final class Seat {
        private final UUID id;
        private boolean greeted;
        private boolean speaks;
        private SharedLook look = SharedLook.EMPTY;
        private byte[] waiting;
        private int allowance = BURST;
        private int refill;
        private boolean present;

        private Seat(UUID id) {
            this.id = id;
        }
    }

    private final Wire<P> wire;
    private final Map<P, Seat> seats = new IdentityHashMap<>();

    SharingRoom(Wire<P> wire) {
        this.wire = wire;
    }

    /** Somebody is connected. Called for everybody, every tick, before {@link #endTick}. */
    void present(P player, UUID id) {
        Seat seat = this.seats.computeIfAbsent(player, key -> new Seat(id));
        seat.present = true;
        if (!seat.greeted && this.wire.reaches(player)) {
            seat.greeted = true;
            this.wire.greet(player, SharingMessages.greeting());
        }
        if (seat.allowance < BURST && ++seat.refill >= REFILL_TICKS) {
            seat.refill = 0;
            seat.allowance++;
        }
        if (seat.waiting != null) {
            serve(player, seat);
        }
    }

    /** Whoever was not {@link #present} since the last one has left, and is forgotten. */
    void endTick() {
        if (this.seats.values().stream().anyMatch(seat -> !seat.present)) {
            leave();
        }
        for (Seat seat : this.seats.values()) {
            seat.present = false;
        }
    }

    void receive(P player, UUID id, byte[] data) {
        Seat seat = this.seats.computeIfAbsent(player, key -> new Seat(id));
        seat.present = true;
        seat.waiting = data;
        serve(player, seat);
    }

    private void serve(P player, Seat seat) {
        if (seat.allowance == 0) {
            return;
        }
        seat.allowance--;
        SharedLook look = SharingMessages.fromPlayer(seat.waiting);
        seat.waiting = null;
        if (look == null) {
            return;
        }
        if (!seat.speaks) {
            seat.speaks = true;
            this.seats.forEach((other, theirs) -> {
                if (other != player && !theirs.look.isEmpty()) {
                    this.wire.send(player, SharingMessages.of(theirs.id, theirs.look));
                }
            });
        }
        if (!look.isEmpty() || !seat.look.isEmpty()) {
            seat.look = look;
            tellOthers(player, seat);
        }
    }

    private void leave() {
        Map<P, Seat> left = new IdentityHashMap<>();
        this.seats.forEach((player, seat) -> {
            if (!seat.present) {
                left.put(player, seat);
            }
        });
        left.keySet().forEach(this.seats::remove);
        left.forEach((player, seat) -> {
            // Somebody back before the tick that noticed they had gone sits elsewhere already.
            if (!seat.look.isEmpty() && this.seats.values().stream().noneMatch(other -> other.id.equals(seat.id))) {
                seat.look = SharedLook.EMPTY;
                tellOthers(player, seat);
            }
        });
    }

    private void tellOthers(P player, Seat seat) {
        byte[] message = SharingMessages.of(seat.id, seat.look);
        this.seats.forEach((other, theirs) -> {
            if (other != player && theirs.speaks) {
                this.wire.send(other, message);
            }
        });
    }
}
