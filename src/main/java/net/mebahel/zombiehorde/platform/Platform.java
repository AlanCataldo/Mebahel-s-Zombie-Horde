package net.mebahel.zombiehorde.platform;

import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Path;

/** Ce que le mod demandait a {@code FabricLoader}. */
public final class Platform {
    private Platform() {
    }

    /** Le dossier config/ de l'instance, comme {@code FabricLoader.getInstance().getConfigDir()}. */
    public static Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }
}
