/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.lang.ref.WeakReference;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import fr.clixmods.mcsc.mod.Platform;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
//? if >=26.4 {
/*import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
*///?}
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The way the players' mods talk to {@link SharedLooks}: the completions of a command.
 *
 * <p>When somebody types a command, their game asks the server how it could go on, and the
 * server answers with a list. That is a question and an answer, up to 32500 characters each
 * way, in every version of the game, on every loader, and through a proxy: what a packet of
 * the mod's own would be, with nothing to negotiate on joining. So the question is what
 * follows {@code /mcskincreator look}, and the answer is the one completion offered.
 *
 * <p>The command itself does nothing, and somebody typing it is offered nothing.
 */
final class LookExchange {
    /** The server they belong to: a game that hosts its own worlds runs several in turn. */
    private static WeakReference<MinecraftServer> current = new WeakReference<>(null);
    private static SharedLooks looks = new SharedLooks();

    private LookExchange() {
    }

    /** Adds the word, unless the server refuses, see {@link ServerSettings}: then no client says anything. */
    static void addTo(LiteralArgumentBuilder<CommandSourceStack> command) {
        if (!ServerSettings.at(Platform.configDir().resolve("mcskincreator").resolve(ServerSettings.FILE_NAME))
                .automaticSkins()) {
            return;
        }
        //? if >=26.4 {
        /*SuggestionProvider<CommandSourceStack> answers = SuggestionProviders.serverOnly((server, context, builder) ->
                answer(context.getSource().entity() instanceof ServerPlayer player ? player : null, builder));
        var question = StringArgument.greedyString();
        *///?} else {
        SuggestionProvider<CommandSourceStack> answers = (context, builder) ->
                answer(context.getSource().getPlayer(), builder);
        var question = StringArgumentType.greedyString();
        //?}
        command.then(Commands.literal(SkinRequest.LOOK)
                .then(Commands.argument("question", question).suggests(answers).executes(context -> 0)));
    }

    private static CompletableFuture<Suggestions> answer(ServerPlayer player, SuggestionsBuilder builder) {
        if (player == null) {
            return Suggestions.empty();
        }
        MinecraftServer server = SkinChange.level(player).getServer();
        if (current.get() != server) {
            current = new WeakReference<>(server);
            looks = new SharedLooks();
        }
        long now = System.currentTimeMillis();
        looks.keepOnly(id -> {
            ServerPlayer here = server.getPlayerList().getPlayer(id);
            return here == null ? null : here.connection;
        }, now);
        Optional<String> answer = looks.answer(player.getUUID(), player.connection, builder.getRemaining(), now);
        answer.ifPresent(builder::suggest);
        return builder.buildFuture();
    }
}
