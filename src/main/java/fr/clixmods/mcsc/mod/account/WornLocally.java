/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.account;

import java.io.IOException;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.project.CurrentProject;
import fr.clixmods.mcsc.mod.skin.AppliedSkin;
import fr.clixmods.mcsc.mod.skin.SkinModel;
import fr.clixmods.mcsc.mod.skin.SkinPixels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;

/**
 * What the game does on its own side with a skin that was sent to the account, whether the
 * player applied it or a server they joined asked for it.
 */
public final class WornLocally {
    private WornLocally() {
    }

    /**
     * Wears the sent skin, so the player sees it now rather than once Mojang has
     * handed it out.
     *
     * <p>A failure here costs the immediacy and nothing else: the account still gets the
     * skin, and the game will draw it on its own when it next starts.
     *
     * <p>Must run on the client thread: it uploads a texture.
     */
    public static void wear(Minecraft client, byte[] sheet, SkinModel model) {
        User user = client.getUser();
        if (user == null) {
            return;
        }
        try {
            AppliedSkin.wear(user.getProfileId(), sheet, model);
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Wearing the applied skin locally failed", cause);
        }
        // The account now wears what the mod sent, so the next opening must not take
        // it for a change made somewhere else.
        try {
            byte[] pixels = SkinPixels.rgba(sheet);
            if (pixels != null) {
                CurrentProject.markApplied(SkinPixels.fingerprint(pixels));
            }
        } catch (IOException | RuntimeException cause) {
            MCSkinCreatorClient.LOGGER.warn("Reading back the applied skin failed", cause);
        }
    }
}
