/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import java.util.function.Function;
import java.util.function.UnaryOperator;

import com.google.gson.JsonElement;

/**
 * One thing a player wears on top of their skin, as the players of a server tell each other
 * about it: one field of the document of {@link SharedLook}. Declared in {@link LookFields}.
 *
 * <p>Both functions run on a dedicated server as well as on a client, so neither they nor
 * {@code T} may name a class of the game's client. What they are handed comes from a stranger:
 * see {@link SharedJson} for reading it.
 *
 * @param name      the field in the document, never renamed once released
 * @param maxLength how long it may be, in characters of JSON; a longer one is left out
 * @param check     a clean copy of what was sent, built from what was recognised and nothing
 *                  else, or null for nothing worth passing on. It checks the shape and not
 *                  the meaning: an identifier this version does not know is passed on, since
 *                  the server may be older than the players
 * @param read      what the mod draws, from what {@code check} answered
 * @param none      what a player who sent no such field wears
 */
public record LookField<T>(String name, int maxLength, UnaryOperator<JsonElement> check,
                           Function<JsonElement, T> read, T none) {
}
