/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.looks;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import fr.clixmods.mcsc.mod.server.WornLook;
import fr.clixmods.mcsc.mod.skin.ManagedTexture;
import fr.clixmods.mcsc.mod.skin.SkinLook;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/**
 * The skins the server says the other players wear, and their pictures.
 *
 * <p>A player keeps the skin they had until the picture of the new one is here. A picture is
 * kept for as long as its player is on the server, so one they put on again is not asked for
 * again, and it goes with them. The client thread's alone.
 */
public final class ReceivedLooks {
    /** How many pictures of one player are kept, which is as many as the server keeps. */
    private static final int KEPT = 16;

    /** What the server said last. */
    private static final Map<UUID, WornLook> SAID = new HashMap<>();
    /** What is drawn, whose pictures are all here. */
    private static final Map<UUID, WornLook> DRAWN = new HashMap<>();
    /** The pictures each player has worn, the first first. */
    private static final Map<UUID, Set<String>> WORN = new HashMap<>();
    private static final Map<String, ManagedTexture> PICTURES = new HashMap<>();

    private ReceivedLooks() {
    }

    /** What to draw {@code id} with, or null. Asked for every player on every frame. */
    public static SkinLook worn(UUID id) {
        if (DRAWN.isEmpty()) {
            return null;
        }
        WornLook look = DRAWN.get(id);
        ManagedTexture picture = look == null ? null : PICTURES.get(look.image());
        return picture == null ? null
                : new SkinLook(picture.id(), null, look.slim() ? SkinModel.SLIM : SkinModel.WIDE);
    }

    /** The server says {@code id} wears {@code look}, or their usual skin with null. */
    static void say(UUID id, WornLook look) {
        if (look == null) {
            SAID.remove(id);
            DRAWN.remove(id);
            return;
        }
        SAID.put(id, look);
        draw(id, look);
    }

    /** A picture that is needed and not here, if there is one. */
    static Optional<String> missing() {
        return SAID.values().stream().map(WornLook::image).filter(image -> !PICTURES.containsKey(image)).findFirst();
    }

    /** The server has no such picture any more: its player has changed since, and it will say so. */
    static void gone(String image) {
        SAID.values().removeIf(look -> look.image().equals(image));
    }

    /** @param rgba the 64 by 64 pixels called {@code image} */
    static void picture(String image, byte[] rgba) {
        ManagedTexture texture = new ManagedTexture("received");
        texture.upload(ManagedTexture.fromRgba(opaque(rgba), 64, 64));
        ManagedTexture before = PICTURES.put(image, texture);
        if (before != null) {
            before.close();
        }
        for (Map.Entry<UUID, WornLook> said : List.copyOf(SAID.entrySet())) {
            draw(said.getKey(), said.getValue());
        }
        release();
    }

    private static void draw(UUID id, WornLook look) {
        if (!PICTURES.containsKey(look.image())) {
            return;
        }
        DRAWN.put(id, look);
        Set<String> worn = WORN.computeIfAbsent(id, player -> new LinkedHashSet<>());
        worn.remove(look.image());
        worn.add(look.image());
        if (worn.size() > KEPT) {
            Iterator<String> oldest = worn.iterator();
            oldest.next();
            oldest.remove();
        }
    }

    /**
     * The body made solid, as the game does with every skin it downloads: a skin cannot be a
     * way of not being seen.
     */
    static byte[] opaque(byte[] rgba) {
        byte[] solid = rgba.clone();
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                boolean body = y < 16 ? x < 32 : y < 32 || y >= 48 && x >= 16 && x < 48;
                if (body) {
                    solid[(y * 64 + x) * 4 + 3] = (byte) 0xFF;
                }
            }
        }
        return solid;
    }

    /** Forgets the players who left. */
    static void keepOnly(Predicate<UUID> here) {
        boolean left = SAID.keySet().removeIf(id -> !here.test(id));
        left |= DRAWN.keySet().removeIf(id -> !here.test(id));
        left |= WORN.keySet().removeIf(id -> !here.test(id));
        if (left) {
            release();
        }
    }

    static void clear() {
        keepOnly(id -> false);
    }

    /** Lets go of the pictures nobody here has worn. */
    private static void release() {
        Collection<Set<String>> worn = WORN.values();
        PICTURES.entrySet().removeIf(picture -> {
            if (worn.stream().anyMatch(images -> images.contains(picture.getKey()))) {
                return false;
            }
            picture.getValue().close();
            return true;
        });
    }
}
