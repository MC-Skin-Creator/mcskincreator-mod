/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.rules;

import java.util.UUID;

/**
 * One line of the player's list: while {@code condition} holds, wear the saved skin
 * {@code skinId}. The skin is named and not copied, so one edited later is worn as it is now.
 */
public record SkinRule(String id, Condition condition, String skinId) {
    public static SkinRule create(Condition condition, String skinId) {
        return new SkinRule(UUID.randomUUID().toString(), condition, skinId);
    }
}
