/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

/**
 * A signed {@code textures} property cut to fit in commands, and put back together.
 *
 * <p>It is about 1200 characters, and up to 1.20.4 a command holds 256. The two base64 texts
 * are sent in the alphabet a command takes as a word, joined by a dot. What is signed is the
 * base64 text itself, so they have to come back character for character: {@link #split}
 * refuses one that would not.
 *
 * <p>One of these is one player's skin on its way in. The parts have to come in order, which
 * is the order the network keeps; anything else starts over.
 */
public final class SkinParts {
    /** The words before a part, the longest numbers included, leave more than this. */
    static final int PART = 190;
    /** Four times what a property takes: past that it is not one. */
    static final int MOST = 24;

    /** The property's two texts, as Mojang wrote them. */
    public record Signed(String value, String signature) {
    }

    private final StringBuilder text = new StringBuilder();
    private int next;
    private int count;

    /** @throws IllegalArgumentException for texts that are not Mojang's base64, or are too long */
    public static List<String> split(Signed signed) {
        String text = word(signed.value()) + "." + word(signed.signature());
        List<String> parts = new ArrayList<>();
        for (int from = 0; from < text.length(); from += PART) {
            parts.add(text.substring(from, Math.min(text.length(), from + PART)));
        }
        if (parts.size() > MOST) {
            throw new IllegalArgumentException("too long for a signed skin");
        }
        return parts;
    }

    /** Takes a part in, and answers the property once it was the last. */
    Optional<Signed> add(int index, int count, String part) {
        if (index == 0) {
            this.text.setLength(0);
            this.next = 0;
            this.count = count;
        }
        if (index != this.next || count != this.count || count < 1 || count > MOST || part.length() > PART) {
            this.next = -1;
            this.text.setLength(0);
            return Optional.empty();
        }
        this.text.append(part);
        this.next++;
        if (this.next < count) {
            return Optional.empty();
        }
        String whole = this.text.toString();
        this.next = -1;
        this.text.setLength(0);
        int dot = whole.indexOf('.');
        try {
            return dot < 0 ? Optional.empty()
                    : Optional.of(new Signed(base64(whole.substring(0, dot)), base64(whole.substring(dot + 1))));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }

    private static String word(String base64) {
        byte[] bytes = Base64.getDecoder().decode(base64);
        if (!Base64.getEncoder().encodeToString(bytes).equals(base64)) {
            throw new IllegalArgumentException("not written the way it would be read back");
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String base64(String word) {
        return Base64.getEncoder().encodeToString(Base64.getUrlDecoder().decode(word));
    }
}
