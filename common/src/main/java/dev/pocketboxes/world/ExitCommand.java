package dev.pocketboxes.world;

import com.mojang.brigadier.CommandDispatcher;
import dev.pocketboxes.PocketBoxes;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public final class ExitCommand {
    private ExitCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pocketboxes").then(Commands.literal("exit").executes(context -> {
            var player = context.getSource().getPlayerOrException();
            if (player.level().dimension() != PocketBoxes.POCKETS) return 0;
            Travel.exit(player);
            return 1;
        })));
    }
}
