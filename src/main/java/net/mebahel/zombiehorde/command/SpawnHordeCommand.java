package net.mebahel.zombiehorde.command;

import com.mojang.brigadier.CommandDispatcher;
import net.mebahel.zombiehorde.util.ZombieHordeManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import java.util.UUID;

import static net.minecraft.commands.Commands.literal;

public class SpawnHordeCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                literal("mebahelzombiehorde")
                        .requires(source -> source.hasPermission(2)) // opérateurs uniquement
                        .then(literal("spawnhorde")
                                .executes(context -> {
                                    CommandSourceStack source = context.getSource();
                                    if (source.getEntity() instanceof ServerPlayer player) {
                                        BlockPos playerPos = player.blockPosition();
                                        ZombieHordeManager.forceSpawnPatrol(player.serverLevel(), playerPos, UUID.randomUUID());
                                        source.sendSuccess(() -> Component.literal("[Mebahel's Zombie Horde] Horde spawned near you!"), true);
                                        return 1;
                                    } else {
                                        source.sendFailure(Component.literal("Only players can use this command."));
                                        return 0;
                                    }
                                })
                        )
        );
    }
}
