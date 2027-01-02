/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.suggestion.Suggestions;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.server.SkinRequest;
import fr.clixmods.mcsc.mod.ui.InterfaceSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
//? if >=26.4 {
/*import net.minecraft.commands.SuggestionBox;
*///?}
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;

/**
 * What the other players of this server wear on top of their skin, and telling it what this
 * one does - on a server that has the mod, and nowhere else. One without it does not list the
 * command, and is asked nothing.
 *
 * <p>Everything here belongs to one connection: on another one, or on none, nobody wears
 * anything. One question at a time, each waiting for its answer. The automatic skins ask
 * theirs the same way, in {@code looks/SkinExchange}: the two count their questions in ranges
 * of their own, apart from each other and from the game's, so each knows its answers.
 *
 * <p>The client thread's alone.
 */
public final class ClientSharing {
    /** More players than a server holds: one that names more is not telling the truth. */
    private static final int MAX_PLAYERS = 4096;
    /** Between two looks at what the others wear, in ticks: a second. */
    private static final int POLL = 20;
    /** After an answer that says to wait. */
    private static final int LATER = 6;
    /** How long an answer may take before the question is asked again: five seconds. */
    private static final int PATIENCE = 100;

    /** The numbers of the questions: below the game's, which count up from zero, and above SkinExchange's. */
    private static final int FIRST = Integer.MIN_VALUE / 2;
    private static final int LAST = -1_000;

    private enum Asked { WEAR, SEEN }

    private static ClientPacketListener connection;
    private static boolean offered;
    private static int number = FIRST;
    /** The question on its way, null for none, and how long ago it left. */
    private static Asked asked;
    private static int waited;
    private static int pause;

    /** Whether the server is still to be told what this player wears. */
    private static boolean untold;
    private static int seen;
    private static int sincePoll;
    private static final Map<UUID, SharedLook> LOOKS = new HashMap<>();

    private ClientSharing() {
    }

    /** Whether the server this player is on has the mod, and so shows them to the others. */
    public static boolean available() {
        return offered && connection == Minecraft.getInstance().getConnection();
    }

    /** What {@code player} wears, and nothing when this player would rather not see it. */
    public static SharedLook look(UUID player) {
        return !LOOKS.isEmpty() && available() && InterfaceSettings.get().showsOthers()
                ? LOOKS.getOrDefault(player, SharedLook.EMPTY) : SharedLook.EMPTY;
    }

    /** To call when what this player wears has changed for good. */
    public static void changed() {
        untold = true;
    }

    /** Once a tick of the player on this client. */
    public static void tick(LocalPlayer player) {
        ClientPacketListener server = player.connection;
        if (connection != server) {
            connection = server;
            offered = false;
            asked = null;
            pause = POLL;
            untold = true;
            forget();
        }
        boolean watching = InterfaceSettings.get().showsOthers();
        if (!watching && seen > 0) {
            // From the start again if the player changes their mind.
            forget();
        }
        sincePoll++;
        if (asked != null) {
            if (++waited < PATIENCE) {
                return;
            }
            untold |= asked == Asked.WEAR;
            asked = null;
        }
        if (pause > 0) {
            pause--;
        } else if (!offered) {
            offered = listens(server);
            pause = POLL;
        } else if (untold) {
            tell(server);
        } else if (watching && sincePoll >= POLL) {
            sincePoll = 0;
            LOOKS.keySet().removeIf(id -> server.getPlayerInfo(id) == null);
            ask(server, Asked.SEEN, SharingMessages.SEEN + seen);
        }
    }

    private static void tell(ClientPacketListener server) {
        untold = false;
        String wearing = SharingMessages.wearing(OwnLook.document());
        if (wearing.length() > SharingMessages.LONGEST_LOOK) {
            MCSkinCreatorClient.LOGGER.warn("What you wear is too large to show to other players: {} characters",
                    wearing.length());
            return;
        }
        ask(server, Asked.WEAR, SharingMessages.WEAR + wearing);
    }

    private static void ask(ClientPacketListener server, Asked what, String question) {
        asked = what;
        waited = 0;
        number = number >= LAST ? FIRST : number + 1;
        server.send(new ServerboundCommandSuggestionPacket(number,
                SkinRequest.COMMAND + " " + ServerSharing.WORD + " " + question));
    }

    /**
     * Completions have come in, on the client thread.
     *
     * @return whether they were an answer to this class, and so nobody else's
     */
    public static boolean answered(int id, Suggestions suggestions) {
        if (id < FIRST || id > LAST) {
            return false;
        }
        if (id == number && asked != null) {
            Asked what = asked;
            asked = null;
            String answer = suggestions.getList().isEmpty() ? "" : suggestions.getList().get(0).getText();
            if (answer.equals(SharingMessages.WAIT)) {
                pause = LATER;
                // What the player wears now, and not what they wore when it was asked.
                untold |= what == Asked.WEAR;
            } else if (what == Asked.SEEN) {
                take(answer);
            } else if (!answer.equals(SharingMessages.OK)) {
                MCSkinCreatorClient.LOGGER.warn("The server did not take what you wear");
            }
        }
        return true;
    }

    private static void take(String answer) {
        SharingMessages.News news = SharingMessages.news(answer);
        if (news == null) {
            return;
        }
        // More than an answer holds, when the number moved: the rest is asked for next time.
        seen = news.number();
        news.players().forEach((id, look) -> {
            if (look.isEmpty()) {
                LOOKS.remove(id);
            } else if (LOOKS.size() < MAX_PLAYERS || LOOKS.containsKey(id)) {
                LOOKS.put(id, look);
            }
        });
    }

    private static void forget() {
        seen = 0;
        LOOKS.clear();
    }

    private static boolean listens(ClientPacketListener server) {
        //? if >=26.4 {
        /*var context = server.getSuggestionsProvider();
        return server.commandSuggestions().verifyCommand(
                SkinRequest.COMMAND + " " + ServerSharing.WORD + " seen 0", context, context)
                == SuggestionBox.CommandCheckResult.NO_ISSUES;
        *///?} else {
        var command = server.getCommands().getRoot().getChild(SkinRequest.COMMAND);
        return command != null && command.getChild(ServerSharing.WORD) != null;
        //?}
    }
}
