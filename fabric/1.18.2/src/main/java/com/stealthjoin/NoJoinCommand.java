package com.stealthjoin;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;

import java.util.Collection;
import java.util.List;

public final class NoJoinCommand {
    private NoJoinCommand() {}

    private static Component lit(String s) {
        return new TextComponent(s);
    }

    private static void ok(CommandContext<CommandSourceStack> ctx, String s, boolean log) {
        ctx.getSource().sendSuccess(lit(s), log);
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("nojoin")
                .requires(src -> src.hasPermission(2)) // OP level 2+

                .then(Commands.literal("add")
                        .then(Commands.argument("players", GameProfileArgument.gameProfile())
                                .executes(ctx -> {
                                    Collection<GameProfile> profiles =
                                            GameProfileArgument.getGameProfiles(ctx, "players");
                                    int count = 0;
                                    for (GameProfile p : profiles) {
                                        if (HiddenPlayers.add(p.getId(), p.getName())) count++;
                                    }
                                    ok(ctx, count + " player(s) added to the hidden list.", true);
                                    return count;
                                })))

                .then(Commands.literal("remove")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((ctx, builder) ->
                                        SharedSuggestionProvider.suggest(HiddenPlayers.names(), builder))
                                .executes(ctx -> {
                                    String name = StringArgumentType.getString(ctx, "name");
                                    if (HiddenPlayers.removeByName(name)) {
                                        ok(ctx, name + " removed from the hidden list.", true);
                                        return 1;
                                    }
                                    ctx.getSource().sendFailure(lit(name + " is not on the hidden list."));
                                    return 0;
                                })))

                .then(Commands.literal("list")
                        .executes(ctx -> {
                            List<String> names = HiddenPlayers.names();
                            if (names.isEmpty()) {
                                ok(ctx, "No players on the hidden list.", false);
                            } else {
                                ok(ctx, "Hidden players (" + names.size() + "): "
                                        + String.join(", ", names), false);
                            }
                            return names.size();
                        }))

                .then(Commands.literal("reload")
                        .executes(ctx -> {
                            HiddenPlayers.load();
                            ok(ctx, "Configuration reloaded.", true);
                            return 1;
                        })));
    }
}
