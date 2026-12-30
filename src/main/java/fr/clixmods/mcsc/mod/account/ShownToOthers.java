/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.account;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import fr.clixmods.mcsc.mod.server.SkinParts;
import fr.clixmods.mcsc.mod.server.SkinRequest;
import fr.clixmods.mcsc.mod.skin.GameSkins;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
//? if >=26.4 {
/*import net.minecraft.commands.SuggestionBox;
*///?}

/**
 * Tells a server that has the mod which of the player's signed skins to show the others.
 *
 * <p>Each skin is brought to the server once, ahead of time, in a few commands spaced out so
 * the game never takes them for spam; a change is then one short command. A server without
 * the mod, or that refuses automatic skins, does not list the command and is sent nothing.
 *
 * <p>Nothing of the session is sent, only what Mojang's public profile said, see
 * {@link SignedSkins}. The client thread's alone.
 */
public final class ShownToOthers {
    /** Between two commands. The game counts 20 for each and takes one off a tick. */
    private static final int PAUSE = 25;

    private static WeakReference<ClientPacketListener> connection = new WeakReference<>(null);
    private static boolean offered;
    private static int pause;

    /** The skins this server has, those on their way included. */
    private static final Set<SkinRequest> BROUGHT = new HashSet<>();
    private static final Deque<String> OUTGOING = new ArrayDeque<>();
    /** What the server was last told to show; null for the usual skin. */
    private static SkinRequest told;

    private ShownToOthers() {
    }

    /** Whether a server is showing one of these skins, which has to be taken back. */
    public static boolean showing() {
        return told != null;
    }

    /**
     * Once a tick.
     *
     * @param worn  how the skin worn now looks, see {@link SkinPreparation#look}, or null for the usual one
     * @param looks every skin that may be worn, to bring them before they are needed
     */
    public static void tick(LocalPlayer player, String worn, Collection<String> looks) {
        if (connection.get() != player.connection) {
            connection = new WeakReference<>(player.connection);
            offered = false;
            BROUGHT.clear();
            OUTGOING.clear();
            told = null;
            // The commands are listed just after joining.
            pause = PAUSE;
        }
        if (pause > 0) {
            pause--;
            return;
        }
        pause = PAUSE;
        if (!offered) {
            offered = listens(player.connection);
            if (!offered) {
                return;
            }
        }

        SignedSkins.Entry wanted = entry(worn);
        SkinRequest name = wanted == null ? null : wanted.name();
        if (!Objects.equals(name, told) && (name == null || BROUGHT.contains(name) && OUTGOING.isEmpty())) {
            player.connection.sendCommand(name == null ? SkinRequest.wearUsualCommand() : name.wearCommand());
            told = name;
            return;
        }
        if (OUTGOING.isEmpty() && !bring(wanted)) {
            for (String look : looks) {
                if (bring(entry(look))) {
                    break;
                }
            }
        }
        if (!OUTGOING.isEmpty()) {
            player.connection.sendCommand(OUTGOING.remove());
        }
    }

    private static SignedSkins.Entry entry(String look) {
        return look == null ? null : SignedSkins.get().of(GameSkins.localId(Minecraft.getInstance()), look);
    }

    /** Puts a skin on its way, unless the server has it. */
    private static boolean bring(SignedSkins.Entry skin) {
        if (skin == null || !BROUGHT.add(skin.name())) {
            return false;
        }
        List<String> parts = SkinParts.split(skin.signed());
        for (int index = 0; index < parts.size(); index++) {
            OUTGOING.add(SkinRequest.keepCommand(index, parts.size(), parts.get(index)));
        }
        return true;
    }

    private static boolean listens(ClientPacketListener server) {
        //? if >=26.4 {
        /*var context = server.getSuggestionsProvider();
        return server.commandSuggestions().verifyCommand(SkinRequest.wearUsualCommand(), context, context)
                == SuggestionBox.CommandCheckResult.NO_ISSUES;
        *///?} else {
        var command = server.getCommands().getRoot().getChild(SkinRequest.COMMAND);
        return command != null && command.getChild(SkinRequest.WEAR) != null;
        //?}
    }
}
