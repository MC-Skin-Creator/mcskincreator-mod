/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;

/**
 * Who wears what on this server, and the images it takes: what the players with the mod say,
 * and what they are told of the others.
 *
 * <p>Every exchange is a question a client asks and the answer to it, all of them words:
 *
 * <pre>
 * wear LOOK        ok, or send when the server has not got that image, or wait
 * wear usual       ok, or wait
 * put IMAGE        ok, or no
 * seen NUMBER      NUMBER PLAYER=LOOK PLAYER=usual ...   what changed since that number,
 *                  up to the one answered: with too much for one answer, the rest is next
 * image NAME       the image, or wait, or nothing
 * </pre>
 *
 * <p>An image is sent once by its player and once to each of the others, however often it is
 * put on: past that, a change is a name. A player speaks for themselves alone, since the
 * server knows who is asking. The skins are checked for their size and not for what they
 * show; that is why a player can refuse to see them, and a server to carry them.
 *
 * <p>Plain bookkeeping over a clock passed in, used by the server's thread alone.
 */
final class SharedLooks {
    /** The words after the command. */
    static final String WEAR = "wear";
    static final String USUAL = "usual";
    static final String PUT = "put";
    static final String SEEN = "seen";
    static final String IMAGE = "image";

    static final String OK = "ok";
    static final String SEND = "send";
    static final String WAIT = "wait";
    static final String NO = "no";
    static final String NOTHING = "-";

    /** The least time between two changes of one player. */
    static final long BETWEEN_CHANGES = 1_000;
    /** How many images are kept for a player, and so how many of their skins cost nothing to put on. */
    static final int KEPT = 16;
    /** The least time between two images from one player, and between two to one player. */
    static final long BETWEEN_IMAGES = 250;

    /**
     * The longest an answer may be. The game writes a completion of 32767 characters at most,
     * and a longer one would disconnect whoever asked.
     */
    static final int LONGEST = 30_000;
    /** How long the others are told of somebody who left: far more than between two of their questions. */
    static final long REMEMBERED = 60_000;

    /** Somebody who left with a skin on, to be drawn as usual if they come back. */
    private record Gone(long changed, long when) {
    }

    private static final class Wearer {
        /** The connection they are on: another one is somebody who left and came back. */
        private final Object session;
        /** Images by name, the first in first. */
        private final Map<String, String> images = new LinkedHashMap<>();
        private WornLook look;
        /** The number of the last change, 0 for somebody who never changed. */
        private long changed;
        private long nextChange;
        private long nextPut;
        private long nextImage;

        private Wearer(Object session) {
            this.session = session;
        }
    }

    private final Map<UUID, Wearer> wearers = new HashMap<>();
    private final Map<UUID, Gone> gone = new HashMap<>();
    private long changes;

    /**
     * Answers {@code question}, asked by {@code player} on {@code session}, their connection.
     * Empty for one that means nothing.
     */
    Optional<String> answer(UUID player, Object session, String question, long now) {
        int space = question.indexOf(' ');
        if (space < 0) {
            return Optional.empty();
        }
        String rest = question.substring(space + 1);
        Wearer wearer = this.wearers.computeIfAbsent(player, id -> new Wearer(session));
        return switch (question.substring(0, space)) {
            case WEAR -> wear(wearer, rest, now);
            case PUT -> Optional.of(put(wearer, rest, now));
            case SEEN -> seen(player, rest);
            case IMAGE -> Optional.of(image(wearer, rest, now));
            default -> Optional.empty();
        };
    }

    private Optional<String> wear(Wearer wearer, String word, long now) {
        WornLook look = USUAL.equals(word) ? null : WornLook.parse(word).orElse(null);
        if (look == null && !USUAL.equals(word)) {
            return Optional.empty();
        }
        if (look != null && !wearer.images.containsKey(look.image())) {
            return Optional.of(SEND);
        }
        if (look == null ? wearer.look == null : look.equals(wearer.look)) {
            return Optional.of(OK);
        }
        if (early(now, wearer.nextChange, BETWEEN_CHANGES)) {
            return Optional.of(WAIT);
        }
        wearer.nextChange = now + BETWEEN_CHANGES;
        wearer.look = look;
        wearer.changed = ++this.changes;
        return Optional.of(OK);
    }

    private static String put(Wearer wearer, String packed, long now) {
        if (early(now, wearer.nextPut, BETWEEN_IMAGES)) {
            return WAIT;
        }
        wearer.nextPut = now + BETWEEN_IMAGES;
        byte[] pixels = SkinImage.unpack(packed);
        if (pixels == null) {
            return NO;
        }
        // Packed again here: what the others get was written by the server.
        SkinImage image = SkinImage.of(pixels);
        if (!wearer.images.containsKey(image.name()) && wearer.images.size() >= KEPT) {
            Iterator<String> names = wearer.images.keySet().iterator();
            String oldest = names.next();
            if (wearer.look != null && wearer.look.image().equals(oldest)) {
                oldest = names.next();
            }
            wearer.images.remove(oldest);
        }
        wearer.images.put(image.name(), image.packed());
        return OK;
    }

    private Optional<String> seen(UUID player, String number) {
        long since;
        try {
            since = Long.parseLong(number);
        } catch (NumberFormatException malformed) {
            return Optional.empty();
        }
        // A number from the future is one of another run of the server: everything is new.
        long from = since > this.changes ? 0 : since;
        // By their number, so that an answer cut short says where the next one starts.
        TreeMap<Long, String> news = new TreeMap<>();
        this.gone.forEach((id, left) -> {
            if (left.changed() > from && !id.equals(player)) {
                news.put(left.changed(), id + "=" + USUAL);
            }
        });
        this.wearers.forEach((id, wearer) -> {
            if (wearer.changed > from && !id.equals(player)) {
                news.put(wearer.changed, id + "=" + (wearer.look == null ? USUAL : wearer.look.word()));
            }
        });
        long upTo = this.changes;
        StringBuilder said = new StringBuilder();
        for (Map.Entry<Long, String> change : news.entrySet()) {
            if (said.length() + change.getValue().length() > LONGEST) {
                upTo = news.lowerKey(change.getKey());
                break;
            }
            said.append(' ').append(change.getValue());
        }
        return Optional.of(upTo + said.toString());
    }

    private String image(Wearer asking, String name, long now) {
        if (early(now, asking.nextImage, BETWEEN_IMAGES)) {
            return WAIT;
        }
        asking.nextImage = now + BETWEEN_IMAGES;
        for (Wearer wearer : this.wearers.values()) {
            // Only what somebody wears: the rest of what a player keeps here is not for show.
            if (wearer.look != null && wearer.look.image().equals(name)) {
                return wearer.images.get(name);
            }
        }
        return NOTHING;
    }

    /** Never longer than the gap itself, even if the machine's clock was set back. */
    private static boolean early(long now, long next, long gap) {
        return now < next && next - now <= gap;
    }

    /**
     * Forgets the players who left, and their images with them. One who is back already counts
     * as well: they start again with their usual skin, and the others are told so.
     *
     * @param sessions the connection a player is on now, null for one who is not here
     */
    void keepOnly(Function<UUID, Object> sessions, long now) {
        this.wearers.entrySet().removeIf(entry -> {
            Wearer wearer = entry.getValue();
            if (wearer.session == sessions.apply(entry.getKey())) {
                return false;
            }
            if (wearer.look != null) {
                this.gone.put(entry.getKey(), new Gone(++this.changes, now));
            }
            return true;
        });
        this.gone.values().removeIf(left -> now - left.when() > REMEMBERED);
    }
}
