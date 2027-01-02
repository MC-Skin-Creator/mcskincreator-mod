/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import java.util.List;

import fr.clixmods.mcsc.mod.accessory.WornAccessory;

/**
 * Everything the players of a server can show each other beyond their skin.
 *
 * <p>To share something more:
 * <ol>
 *   <li>declare its {@link LookField} here and add it to {@link #ALL}: the server then checks
 *       it, keeps it and passes it on;</li>
 *   <li>add what this player wears of it to {@link OwnLook#document()}, which is sent on
 *       joining a server and each time a skin is applied;</li>
 *   <li>where another player is drawn, read it with
 *       {@code ClientSharing.look(uuid).get(LookFields.X)}: the answer is {@code none} when
 *       there is nothing, or when this player chose not to see it.</li>
 * </ol>
 * The protocol does not change for that. A server or a player with an older version of the
 * mod passes over a field it does not know, and the others still arrive.
 */
public final class LookFields {
    /** The 3D accessories, as a project writes them, without the hidden ones. */
    public static final LookField<List<WornAccessory>> ACCESSORIES = new LookField<>(
            WornAccessory.FIELD, 4096, WornAccessory::checkShared, WornAccessory::readShared, List.of());

    public static final List<LookField<?>> ALL = List.of(ACCESSORIES);

    private LookFields() {
    }
}
