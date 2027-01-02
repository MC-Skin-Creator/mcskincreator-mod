/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.skin;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.NativeImage;

import fr.clixmods.mcsc.mod.accessory.PlayerAccessories;
import fr.clixmods.mcsc.mod.motion.WornMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * The skin this client wears for the player who just applied one, until the game is
 * next started.
 *
 * <p>Uploading to Mojang changes the account, and the account is not what a running
 * client draws. The profile the client was handed when it joined still carries the old
 * {@code textures} property, and Minecraft's own caches sit on top of that, so the new
 * skin only appears on a restart — a minute in which the upload looks exactly like a
 * failure.
 *
 * <p>This closes that minute without pretending to. It is a local override on the
 * rendering, nothing more: the pixels are the ones that were just sent, so what the
 * player sees is what their account now holds. It is set only once Mojang has accepted
 * the upload, never before — a client wearing a skin that failed to send would be the
 * one lie worse than the wait.
 *
 * <p>It lasts the session. There is no reliable moment at which the real profile can be
 * seen to have caught up — the client is not told, and the property it holds is not
 * refreshed until it reconnects — so rather than guess at one, the override simply
 * stands. It cannot drift: the only thing that replaces it is another upload, which
 * replaces the account skin in the same breath.
 *
 * <p>Other players are a different question, and not one a client-side mod can answer:
 * their clients read the profile from the server. They see the change when the profile
 * CDN hands it out, which is what the interface warns about before the upload.
 */
public final class AppliedSkin {
    /** One texture for the session: applying again replaces its pixels in place. */
    private static final ManagedTexture TEXTURE = new ManagedTexture("applied");
    /** The same skin, for one that moves. */
    private static final LiveSkin LIVE = new LiveSkin("applied_live");

    /** Whose skin this is. Null until something is applied, and the switch for the lot. */
    private static volatile UUID profileId;
    private static volatile SkinModel model = SkinModel.WIDE;

    /**
     * The other override: what is being edited right now, on the person editing it.
     *
     * <p>It exists for the editor's two in-game cameras. Looking at your own character
     * in the world is only worth doing if the character is wearing the thing you are
     * drawing, and nothing else can put it there — the profile the client joined with
     * still describes the old skin.
     *
     * <p>It is deliberately the <em>narrowest</em> override that answers that: one
     * player, this client only, and only while the editor is open. It is not the fitting
     * room of issue #11 and must not grow into it by accident. Nothing is sent anywhere,
     * nobody else sees it, and {@link #stopPreviewing()} takes it off — which the editor
     * calls from its own teardown, so closing the window ends it even if the editor was
     * closed by the game rather than by the player.
     */
    private static final ManagedTexture PREVIEW = new ManagedTexture("editing");
    private static final LiveSkin LIVE_PREVIEW = new LiveSkin("editing_live");

    private static volatile UUID previewId;
    private static volatile SkinModel previewModel = SkinModel.WIDE;

    private AppliedSkin() {
    }

    /**
     * Puts {@code sheet} on {@code profileId} from now on.
     *
     * <p>{@code sheet} is what went to Mojang, in either of the two shapes the composer
     * answers with. Must run on the client thread: it uploads a texture.
     *
     * @param painters what moves the skin, none for a still one
     */
    public static void wear(UUID profileId, byte[] sheet, SkinModel model,
                            List<LiveSkin.Painter> painters) throws IOException {
        NativeImage image = PreviewSkin.decode(sheet);
        try {
            TEXTURE.upload(image);
        } catch (RuntimeException | Error failure) {
            image.close();
            throw failure;
        }
        LIVE.set(painters.isEmpty() ? null : SkinPixels.rgba(sheet), painters);
        AppliedSkin.model = model;
        // Set last: it is what makes the override live, and it must not go live over a
        // texture that is not there yet.
        AppliedSkin.profileId = profileId;
    }

    /**
     * Wraps a skin lookup so it answers the applied skin for {@code id}.
     *
     * <p>The mixin covers what is drawn from a player <em>entity</em>, and the menus
     * have none: the panel on the title screen asks {@code SkinManager} for a lookup of
     * the profile, which resolves the account's skin and so goes on showing the old one
     * until its cache and the profile behind it are rebuilt — that is, until the game
     * restarts. This is the same override, at the other door.
     *
     * <p>Wrapping the supplier rather than the result is what keeps it live:
     * {@code MenuFigure} keeps the supplier and calls it as it draws, on both
     * targets, so a panel built before the upload shows the new skin the moment it
     * lands, without being rebuilt.
     */
    public static Supplier<SkinLook> over(UUID id, Supplier<SkinLook> lookup) {
        return () -> {
            SkinLook resolved = lookup.get();
            SkinLook applied = worn(id);
            SkinLook look = applied == null ? resolved : new SkinLook(applied.texture(),
                    resolved == null ? null : resolved.cape(), applied.model());
            return look == null ? null : look.wearing(PlayerAccessories.of(id));
        };
    }

    /**
     * Shows {@code sheet} on {@code profileId} for as long as the editor is open.
     *
     * <p>Takes precedence over an applied skin, because an edit in progress is newer
     * than the last upload and is the thing the player is looking at.
     *
     * <p>Must run on the client thread: it uploads a texture.
     *
     * @param painters what moves the skin, none for a still one
     */
    public static void preview(UUID profileId, byte[] sheet, SkinModel model,
                               List<LiveSkin.Painter> painters) throws IOException {
        NativeImage image = PreviewSkin.decode(sheet);
        try {
            PREVIEW.upload(image);
        } catch (RuntimeException | Error failure) {
            image.close();
            throw failure;
        }
        LIVE_PREVIEW.set(painters.isEmpty() ? null : SkinPixels.rgba(sheet), painters);
        AppliedSkin.previewModel = model;
        AppliedSkin.previewId = profileId;
    }

    /** Whether a skin was put on the player since the game started. */
    public static boolean isWorn() {
        return profileId != null;
    }

    /** Takes the edit back off. Idempotent, and cheap when nothing was being previewed. */
    public static void stopPreviewing() {
        if (AppliedSkin.previewId == null) {
            return;
        }
        AppliedSkin.previewId = null;
        PREVIEW.close();
        LIVE_PREVIEW.close();
    }

    /**
     * The skin to draw {@code id} with, or null to leave the game's own answer alone.
     *
     * <p>Called for every player on every frame, so the miss — which is every player on
     * nearly every frame — is a volatile read and a comparison.
     *
     * <p>Only the body and the model are answered. The cape and the elytra stay the ones
     * the game resolved, because they belong to the account and this mod has not touched
     * them; an override that dropped them would take a player's cape off to show them a
     * skin. The skin mixin is where the two are put together.
     */
    public static SkinLook worn(UUID id) {
        WornMotion.restore(id);
        UUID editor = previewId;
        if (editor != null && editor.equals(id) && PREVIEW.isUploaded()) {
            return new SkinLook(texture(PREVIEW, LIVE_PREVIEW), null, previewModel);
        }
        UUID wearer = profileId;
        if (wearer == null || !wearer.equals(id) || !TEXTURE.isUploaded()) {
            return null;
        }
        return new SkinLook(texture(TEXTURE, LIVE), null, model);
    }

    /**
     * The texture to draw now. A moving skin is painted here, as it is asked for, so one
     * nobody is looking at is not painted at all. Off the client thread, where no texture
     * may be written, the skin is shown at rest.
     */
    private static Identifier texture(ManagedTexture still, LiveSkin live) {
        return live.moves() && Minecraft.getInstance().isSameThread()
                ? live.texture(System.currentTimeMillis()) : still.id();
    }
}
