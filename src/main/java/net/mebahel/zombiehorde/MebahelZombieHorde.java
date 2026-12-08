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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

@Mod(MebahelZombieHorde.LOADER_ID)
public class MebahelZombieHorde {
	/** Identifiant Fabric : dossier et fichiers de config, identifiants reseau. Garde tel quel pour partager la config avec Fabric. */
	public static final String MOD_ID = "mebahel-zombie-horde";
	/** Identifiant du mod pour Forge (sans tirets) et pour Mebahel's API, qui retrouve le mod dans la liste du chargeur. */
	public static final String LOADER_ID = "mebahelzombiehorde";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public MebahelZombieHorde() {
		ForgeEventBridge.register();
		onInitialize();
		// les classes client (ecrans) ne sont chargees que sur le client
		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> MebahelZombieHordeClient::onInitializeClient);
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

		MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> {
			SpawnHordeCommand.register(event.getDispatcher());
			ReloadConfigCommand.register(event.getDispatcher());
			HordeInfoCommand.register(event.getDispatcher());
		});
		LOGGER.info("[Mebahel's Zombie Horde] Initialization complete.");
	}
}
