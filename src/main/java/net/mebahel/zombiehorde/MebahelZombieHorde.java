package net.mebahel.zombiehorde;

import net.mebahel.zombiehorde.command.HordeInfoCommand;
import net.mebahel.zombiehorde.command.ReloadConfigCommand;
import net.mebahel.zombiehorde.command.SpawnHordeCommand;
import net.mebahel.zombiehorde.config.HordeExampleConfigGenerator;
import net.mebahel.zombiehorde.config.HordeMemberModConfig;
import net.mebahel.zombiehorde.config.ZombieHordeConfigReadmeGenerator;
import net.mebahel.zombiehorde.platform.ForgeEventBridge;
import net.mebahel.zombiehorde.platform.Platform;
import net.mebahel.zombiehorde.util.ZombieHordeManager;
import net.mebahel.zombiehorde.config.ZombieHordeModConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

@Mod(MebahelZombieHorde.LOADER_ID)
public class MebahelZombieHorde {
	/** Identifiant Fabric : dossier et fichiers de config, identifiants reseau. Garde tel quel pour partager la config avec Fabric. */
	public static final String MOD_ID = "mebahel-zombie-horde";
	/** Identifiant du mod pour NeoForge (sans tirets) et pour Mebahel's API, qui retrouve le mod dans la liste du chargeur. */
	public static final String LOADER_ID = "mebahelzombiehorde";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public MebahelZombieHorde(IEventBus modEventBus) {
		ForgeEventBridge.register();
		modEventBus.addListener(net.mebahel.zombiehorde.config.HordeConfigSync::registerPayloads);
		onInitialize();
		// les classes client (ecrans) ne sont chargees que sur le client
		if (FMLEnvironment.dist == Dist.CLIENT) MebahelZombieHordeClient.onInitializeClient();
	}

	private static void onInitialize() {
		File configDir = new File(Platform.configDir().toFile(), MebahelZombieHorde.MOD_ID);
		ZombieHordeModConfig.loadConfig(configDir);
		HordeMemberModConfig.loadConfig(configDir);
		net.mebahel.zombiehorde.config.HordeConfigSync.register();
		net.mebahelsapi.config.MebahelServerConfigRegistry.register(LOADER_ID,
				net.mebahel.zombiehorde.config.HordeConfigEditor.CODEC,
				new net.mebahel.zombiehorde.config.HordeConfigEditor());
		HordeExampleConfigGenerator.generate(configDir);
		ZombieHordeConfigReadmeGenerator.generate(configDir);
		ZombieHordeManager.register();

		NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> {
			SpawnHordeCommand.register(event.getDispatcher());
			ReloadConfigCommand.register(event.getDispatcher());
			HordeInfoCommand.register(event.getDispatcher());
		});
		LOGGER.info("[Mebahel's Zombie Horde] Initialization complete.");
	}
}
