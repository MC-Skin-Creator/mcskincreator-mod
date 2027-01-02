/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import java.lang.ref.WeakReference;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
//? if >=26.4 {
/*import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
*///?}
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The way the players' mods talk to {@link SharingRoom}: the completions of
 * {@code /mcskincreator extras}, as {@code server/LookExchange} does for the automatic skins
 * and for the same reasons. It is the game's own question and answer, the same on every
 * version and every loader, with nothing to negotiate on joining; and a server that lists the
 * word is a server that has the mod.
 *
 * <p>The command itself does nothing, and somebody typing it is offered nothing.
 */
public final class ServerSharing {
    /** The word after the command. */
    static final String WORD = "extras";

    /** The server they belong to: a game that hosts its own worlds runs several in turn. */
    private static WeakReference<MinecraftServer> current = new WeakReference<>(null);
    private static SharingRoom room = new SharingRoom();

    private ServerSharing() {
    }

    /** Adds the word to the mod's command. */
    public static void addTo(LiteralArgumentBuilder<CommandSourceStack> command) {
        //? if >=26.4 {
        /*SuggestionProvider<CommandSourceStack> answers = SuggestionProviders.serverOnly((server, context, builder) ->
                answer(server, context.getSource().entity() instanceof ServerPlayer player ? player : null, builder));
        var question = StringArgument.greedyString();
        *///?} else {
        SuggestionProvider<CommandSourceStack> answers = (context, builder) ->
                answer(context.getSource().getServer(), context.getSource().getPlayer(), builder);
        var question = StringArgumentType.greedyString();
        //?}
        command.then(Commands.literal(WORD)
                .then(Commands.argument("question", question).suggests(answers).executes(context -> 0)));
    }

    private static CompletableFuture<Suggestions> answer(MinecraftServer server, ServerPlayer player,
                                                         SuggestionsBuilder builder) {
        if (player == null) {
            return Suggestions.empty();
        }
        if (current.get() != server) {
            current = new WeakReference<>(server);
            room = new SharingRoom();
        }
        long now = System.currentTimeMillis();
        room.keepOnly(id -> {
            ServerPlayer here = server.getPlayerList().getPlayer(id);
            return here == null ? null : here.connection;
        }, now);
        Optional<String> answer = room.answer(player.getUUID(), player.connection, builder.getRemaining(), now);
        answer.ifPresent(builder::suggest);
        return builder.buildFuture();
    }
}
