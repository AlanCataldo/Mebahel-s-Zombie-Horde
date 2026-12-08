package net.mebahel.zombiehorde.command;

import com.mojang.brigadier.CommandDispatcher;
import net.mebahel.zombiehorde.platform.Platform;
import net.mebahel.zombiehorde.MebahelZombieHorde;
import net.mebahel.zombiehorde.config.HordeMemberModConfig;
import net.mebahel.zombiehorde.config.ZombieHordeModConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import java.io.File;

import static net.minecraft.commands.Commands.literal;

public class ReloadConfigCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                literal("mebahelzombiehorde")
                        .requires(source -> source.hasPermission(2)) // opérateurs uniquement
                        .then(literal("reloadconfig")
                                .executes(context -> {
                                    File configDir = new File(Platform.configDir().toFile(), MebahelZombieHorde.MOD_ID);

                                    ZombieHordeModConfig.loadConfig(configDir);
                                    HordeMemberModConfig.loadConfig(configDir);
                                    net.mebahel.zombiehorde.config.HordeConfigSync.syncAll(context.getSource().getServer());

                                    context.getSource().sendSuccess(() ->
                                            Component.literal("[Mebahel's Zombie Horde] Configuration successfully reloaded."), true);

                                    return 1;
                                })
                        )
        );
    }
}
