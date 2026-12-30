/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.looks;

import java.lang.ref.WeakReference;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.mojang.brigadier.suggestion.Suggestions;

import fr.clixmods.mcsc.mod.rules.RuleWardrobe;
import fr.clixmods.mcsc.mod.rules.SkinRules;
import fr.clixmods.mcsc.mod.server.SkinImage;
import fr.clixmods.mcsc.mod.server.SkinRequest;
import fr.clixmods.mcsc.mod.server.WornLook;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
//? if >=26.4 {
/*import net.minecraft.commands.SuggestionBox;
*///?}
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;

/**
 * The player's side of {@code server/SharedLooks}: says what the rules have put on, when the
 * player wants it shown, and asks what the others wear, when they want to see it.
 *
 * <p>One question at a time, each waiting for its answer, through the completions of a
 * command; see {@code server/LookExchange} for why. The numbers these carry are far below
 * the game's own, which count up from zero, so neither takes the other's answers. A server
 * without the mod, or that refuses, does not list the command and is asked nothing.
 *
 * <p>The client thread's alone.
 */
public final class SkinExchange {
    /** Between two looks at what the others wear: a second. */
    private static final int POLL = 20;
    /** After an answer that says to wait. */
    private static final int LATER = 6;
    /** How long an answer may take before the question is asked again: five seconds. */
    private static final int PATIENCE = 100;

    private enum Asked { WEAR, PUT, IMAGE, SEEN }

    /** What the player wears for the others: the look, and the image it takes. */
    public record Shared(WornLook look, SkinImage image) {
        public static Shared of(SkinImage image, boolean slim) {
            return new Shared(new WornLook(image.name(), slim), image);
        }
    }

    private static WeakReference<ClientPacketListener> connection = new WeakReference<>(null);
    private static boolean offered;
    private static int number = Integer.MIN_VALUE;

    /** The question on its way, null for none; what it was about; and how long ago. */
    private static Asked asked;
    private static String about;
    private static int waited;
    private static int pause;

    /** What the server was last told the player wears, null for the usual skin. */
    private static WornLook told;
    /** An image the server asked for. */
    private static boolean wanted;
    /** The images it would not take, which are not offered again. */
    private static final Set<String> REFUSED = new HashSet<>();
    private static long seen;
    private static int sincePoll;

    private SkinExchange() {
    }

    /** Once a tick of the player on this client. */
    public static void tick(LocalPlayer player) {
        ClientPacketListener server = player.connection;
        if (connection.get() != server) {
            connection = new WeakReference<>(server);
            offered = false;
            asked = null;
            told = null;
            wanted = false;
            seen = 0;
            pause = POLL;
            REFUSED.clear();
            ReceivedLooks.clear();
        }
        Shared shared = RuleWardrobe.shared();
        boolean receiving = SkinRules.get().received();
        if (!receiving && seen > 0) {
            // From the start again if the player changes their mind.
            seen = 0;
            ReceivedLooks.clear();
        }
        if (shared == null && told == null && !receiving) {
            return;
        }
        sincePoll++;
        if (asked != null) {
            if (++waited < PATIENCE) {
                return;
            }
            asked = null;
        }
        if (pause > 0) {
            pause--;
            return;
        }
        if (!offered) {
            offered = listens(server);
            pause = POLL;
            return;
        }
        next(server, shared, receiving);
    }

    private static void next(ClientPacketListener server, Shared shared, boolean receiving) {
        WornLook look = shared == null || REFUSED.contains(shared.look().image()) ? null : shared.look();
        if (!Objects.equals(look, told)) {
            if (wanted && look != null) {
                ask(server, Asked.PUT, look.image(), "put " + shared.image().packed());
            } else {
                String word = look == null ? "usual" : look.word();
                ask(server, Asked.WEAR, word, "wear " + word);
            }
            return;
        }
        if (!receiving) {
            return;
        }
        String missing = ReceivedLooks.missing().orElse(null);
        if (missing != null) {
            ask(server, Asked.IMAGE, missing, "image " + missing);
        } else if (sincePoll >= POLL) {
            sincePoll = 0;
            ReceivedLooks.keepOnly(id -> server.getPlayerInfo(id) != null);
            ask(server, Asked.SEEN, "", "seen " + seen);
        }
    }

    private static void ask(ClientPacketListener server, Asked what, String subject, String question) {
        asked = what;
        about = subject;
        waited = 0;
        number++;
        server.send(new ServerboundCommandSuggestionPacket(number,
                SkinRequest.COMMAND + " " + SkinRequest.LOOK + " " + question));
    }

    /**
     * Completions have come in, on the client thread.
     *
     * @return whether they were an answer to this class, and so nobody else's
     */
    public static boolean answered(int id, Suggestions suggestions) {
        if (id >= 0) {
            return false;
        }
        if (id == number && asked != null) {
            Asked what = asked;
            asked = null;
            String answer = suggestions.getList().isEmpty() ? "" : suggestions.getList().get(0).getText();
            if (answer.equals("wait")) {
                pause = LATER;
            } else {
                take(what, answer);
            }
        }
        return id < Integer.MIN_VALUE / 2;
    }

    private static void take(Asked what, String answer) {
        switch (what) {
            case WEAR -> {
                if (answer.equals("ok")) {
                    told = WornLook.parse(about).orElse(null);
                } else if (answer.equals("send")) {
                    wanted = true;
                } else {
                    pause = POLL;
                }
            }
            case PUT -> {
                wanted = false;
                if (!answer.equals("ok")) {
                    REFUSED.add(about);
                }
            }
            case IMAGE -> {
                byte[] pixels = SkinImage.unpack(answer);
                // The name is the pixels' own: what does not match is not what was asked for.
                if (pixels != null && SkinImage.of(pixels).name().equals(about)) {
                    ReceivedLooks.picture(about, pixels);
                } else {
                    ReceivedLooks.gone(about);
                }
            }
            case SEEN -> changes(answer);
        }
    }

    /** Reads {@code NUMBER PLAYER=LOOK ...}, and stops at what it does not understand. */
    private static void changes(String answer) {
        String[] words = answer.split(" ");
        try {
            long now = Long.parseLong(words[0]);
            for (int index = 1; index < words.length; index++) {
                String[] change = words[index].split("=", 2);
                ReceivedLooks.say(UUID.fromString(change[0]), WornLook.parse(change[1]).orElse(null));
            }
            seen = now;
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException malformed) {
            pause = POLL;
        }
    }

    private static boolean listens(ClientPacketListener server) {
        //? if >=26.4 {
        /*var context = server.getSuggestionsProvider();
        return server.commandSuggestions().verifyCommand(
                SkinRequest.COMMAND + " " + SkinRequest.LOOK + " seen 0", context, context)
                == SuggestionBox.CommandCheckResult.NO_ISSUES;
        *///?} else {
        var command = server.getCommands().getRoot().getChild(SkinRequest.COMMAND);
        return command != null && command.getChild(SkinRequest.LOOK) != null;
        //?}
    }
}
