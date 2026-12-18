package com.leclowndu93150.boids;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import static net.minecraft.commands.Commands.literal;

public final class BoidsCommands {
    private BoidsCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            literal("boids")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(literal("config").then(literal("reload").executes(BoidsCommands::reload)))
        );
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        if (!Boids.loadConfig()) {
            context.getSource().sendFailure(Component.translatableWithFallback(
                "commands.boids.config.reload.failed",
                "Could not read config/boids.json5, keeping the previous settings. Check the server log for the error."
            ));
            return 0;
        }

        context.getSource().sendSuccess(() -> Component.translatableWithFallback("commands.boids.config.reload", "Boids config reloaded."), true);
        return 1;
    }
}
