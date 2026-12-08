package net.mebahel.zombiehorde.command;

import com.mojang.brigadier.CommandDispatcher;
import net.mebahel.zombiehorde.util.ZombieHordeManager;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class HordeInfoCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mebahelzombiehorde")
                .requires(source -> source.hasPermission(2)) // ✅ opérateurs uniquement
                .then(Commands.literal("nextspawn")
                        .executes(ctx -> {
                            CommandSourceStack source = ctx.getSource();
                            if (!(source.getEntity() instanceof ServerPlayer player)) {
                                source.sendSuccess(() -> Component.literal("This command must be run by a player."), false);
                                return 1;
                            }

                            ServerLevel world = player.serverLevel();
                            long currentTick = world.getGameTime();

                            // ✅ On récupère directement le tick planifié
                            Long scheduledTick = ZombieHordeManager.getNextScheduledHordeTick(world);

                            if (scheduledTick == null) {
                                player.displayClientMessage(Component.literal("[Mebahel's Zombie Horde] No horde spawn is currently scheduled."), false);
                                return 1;
                            }

                            long ticksRemaining = Math.max(0, scheduledTick - currentTick);
                            long secondsRemaining = ticksRemaining / 20;
                            long minutes = secondsRemaining / 60;
                            long seconds = secondsRemaining % 60;

                            player.displayClientMessage(Component.literal("[Mebahel's Zombie Horde] Next horde spawn in: ")
                                    .append(Component.literal(minutes + "m " + seconds + "s").withStyle(ChatFormatting.GOLD)), false);

                            return 1;
                        })
                )
        );
    }
}
