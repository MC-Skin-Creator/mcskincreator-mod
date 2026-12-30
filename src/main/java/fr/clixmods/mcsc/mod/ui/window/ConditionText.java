/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import fr.clixmods.mcsc.mod.rules.Condition;
import net.minecraft.network.chat.Component;

/** The words for a rule's condition, the same in the list and in the window that sets it. */
final class ConditionText {
    private ConditionText() {
    }

    /** The whole condition, such as "Health at 3 hearts or less" or "Head: diamond". */
    static Component of(Condition condition) {
        if (condition.kind().hasAmount()) {
            return Component.translatable("automatic.mcskincreator.when." + condition.kind().id() + ".at",
                    condition.amount());
        }
        if (condition.kind() == Condition.Kind.WEARING) {
            return Component.translatable("automatic.mcskincreator.when.wearing.what",
                    piece(condition.piece()), material(condition.material()));
        }
        return kind(condition.kind());
    }

    static Component kind(Condition.Kind kind) {
        return Component.translatable("automatic.mcskincreator.when." + kind.id());
    }

    static Component piece(Condition.Piece piece) {
        return Component.translatable("automatic.mcskincreator.piece." + piece.id());
    }

    static Component material(Condition.Material material) {
        return Component.translatable("automatic.mcskincreator.material." + material.id());
    }
}
