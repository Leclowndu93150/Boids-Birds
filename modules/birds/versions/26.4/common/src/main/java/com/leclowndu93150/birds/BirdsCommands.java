package com.leclowndu93150.birds;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import static net.minecraft.commands.Commands.literal;

public final class BirdsCommands {
    private BirdsCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            literal("birds")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(literal("config").then(literal("reload").executes(BirdsCommands::reload)))
        );
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        if (!Birds.loadConfig()) {
            context.getSource().sendFailure(Component.translatableWithFallback(
                "commands.birds.config.reload.failed",
                "Could not read config/birds.json5, keeping the previous settings. Check the server log for the error."
            ));
            return 0;
        }

        context.getSource().sendSuccess(() -> Component.translatableWithFallback("commands.birds.config.reload", "Birds config reloaded."), true);
        return 1;
    }
}
