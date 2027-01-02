/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;

import com.google.gson.JsonObject;

/**
 * The server's side of it, without a server: what each player who has the mod wears, for as
 * long as they are connected and no longer. It answers the questions of
 * {@link SharingMessages}.
 *
 * <p>Nobody's word is taken: whose look it is comes from who is asking, and a player who asks
 * too often is told to wait before anything they sent is read.
 *
 * <p>Plain bookkeeping over a clock passed in, used by the server's thread alone.
 */
final class SharingRoom {
    /** The least time between two changes of one player. */
    static final long BETWEEN_CHANGES = 1_000;
    /** The least time between two looks of one player at the others. */
    static final long BETWEEN_QUESTIONS = 250;
    /** How long the others are told of somebody who left: far more than between two of their questions. */
    static final long REMEMBERED = 60_000;

    private record Gone(int changed, long when) {
    }

    private static final class Seat {
        /** The connection they are on: another one is somebody who left and came back. */
        private final Object session;
        private SharedLook look = SharedLook.EMPTY;
        /** The number of the last change, 0 for somebody who never wore anything. */
        private int changed;
        private long nextChange;
        private long nextQuestion;

        private Seat(Object session) {
            this.session = session;
        }
    }

    private final Map<UUID, Seat> seats = new HashMap<>();
    private final Map<UUID, Gone> gone = new HashMap<>();
    private int changes;

    /**
     * Answers {@code question}, asked by {@code player} on {@code session}, their connection.
     * Empty for one that means nothing.
     */
    Optional<String> answer(UUID player, Object session, String question, long now) {
        Seat seat = this.seats.computeIfAbsent(player, id -> new Seat(session));
        if (question.startsWith(SharingMessages.WEAR)) {
            return Optional.of(wear(seat, question.substring(SharingMessages.WEAR.length()), now));
        }
        if (question.startsWith(SharingMessages.SEEN)) {
            return seen(player, seat, question.substring(SharingMessages.SEEN.length()), now);
        }
        return Optional.empty();
    }

    private String wear(Seat seat, String sent, long now) {
        if (early(now, seat.nextChange, BETWEEN_CHANGES)) {
            return SharingMessages.WAIT;
        }
        seat.nextChange = now + BETWEEN_CHANGES;
        SharedLook look = SharingMessages.worn(sent);
        // Measured again: it is the clean copy that has to fit in an answer.
        if (look == null || look.document().toString().length() > SharingMessages.LONGEST_LOOK) {
            return SharingMessages.NO;
        }
        if (!look.document().equals(seat.look.document())) {
            seat.look = look;
            seat.changed = ++this.changes;
        }
        return SharingMessages.OK;
    }

    private Optional<String> seen(UUID player, Seat seat, String number, long now) {
        int since;
        try {
            since = Integer.parseInt(number);
        } catch (NumberFormatException malformed) {
            return Optional.empty();
        }
        if (early(now, seat.nextQuestion, BETWEEN_QUESTIONS)) {
            return Optional.of(SharingMessages.WAIT);
        }
        seat.nextQuestion = now + BETWEEN_QUESTIONS;
        // A number from the future is one of another run of the server: everything is new.
        int from = since > this.changes ? 0 : since;
        // By their number, so that an answer cut short says where the next one starts.
        TreeMap<Integer, Map.Entry<UUID, SharedLook>> news = new TreeMap<>();
        this.gone.forEach((id, left) -> {
            if (left.changed() > from && !id.equals(player)) {
                news.put(left.changed(), Map.entry(id, SharedLook.EMPTY));
            }
        });
        this.seats.forEach((id, other) -> {
            if (other.changed > from && !id.equals(player)) {
                news.put(other.changed, Map.entry(id, other.look));
            }
        });
        int upTo = this.changes;
        int length = 0;
        JsonObject players = new JsonObject();
        for (Map.Entry<Integer, Map.Entry<UUID, SharedLook>> change : news.entrySet()) {
            JsonObject look = change.getValue().getValue().document();
            // The player's name, and the signs around the two.
            length += look.toString().length() + 40;
            if (length > SharingMessages.LONGEST_ANSWER - 100) {
                upTo = news.lowerKey(change.getKey());
                break;
            }
            // Somebody back within the minute is in both lists: the later one is the truth.
            players.add(change.getValue().getKey().toString(), look);
        }
        return Optional.of(SharingMessages.news(upTo, players));
    }

    /** Never longer than the gap itself, even if the machine's clock was set back. */
    private static boolean early(long now, long next, long gap) {
        return now < next && next - now <= gap;
    }

    /**
     * Forgets the players who left. One who is back already counts as well: they start again
     * with nothing on, and the others are told so.
     *
     * @param sessions the connection a player is on now, null for one who is not here
     */
    void keepOnly(Function<UUID, Object> sessions, long now) {
        this.seats.entrySet().removeIf(entry -> {
            Seat seat = entry.getValue();
            if (seat.session == sessions.apply(entry.getKey())) {
                return false;
            }
            if (!seat.look.isEmpty()) {
                this.gone.put(entry.getKey(), new Gone(++this.changes, now));
            }
            return true;
        });
        this.gone.values().removeIf(left -> now - left.when() > REMEMBERED);
    }
}
