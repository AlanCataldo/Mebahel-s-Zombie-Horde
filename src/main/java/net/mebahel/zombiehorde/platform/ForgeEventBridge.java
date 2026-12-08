package net.mebahel.zombiehorde.platform;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Declenche les evenements de forme Fabric du paquet {@code platform} depuis ceux de NeoForge. */
public final class ForgeEventBridge {
    private static boolean registered = false;

    private ForgeEventBridge() {
    }

    public static synchronized void register() {
        if (registered) return;
        registered = true;

        // Fabric END_SERVER_TICK : fin du tick du serveur (NeoForge publie des sous-classes Pre/Post)
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) ->
                ServerTickEvents.END_SERVER_TICK.fire(l -> l.onEndTick(event.getServer())));

        // Fabric ServerWorldEvents.LOAD / UNLOAD : mondes du serveur seulement
        NeoForge.EVENT_BUS.addListener((LevelEvent.Load event) -> {
            if (event.getLevel() instanceof ServerLevel world) ServerWorldEvents.LOAD.fire(l -> l.onWorldLoad(world.getServer(), world));
        });
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel() instanceof ServerLevel world) ServerWorldEvents.UNLOAD.fire(l -> l.onWorldUnload(world.getServer(), world));
        });

        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) ->
                ServerLifecycleEvents.SERVER_STARTED.fire(l -> l.onServerStarted(event.getServer())));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) ->
                ServerLifecycleEvents.SERVER_STOPPED.fire(l -> l.onServerStopped(event.getServer())));
    }
}
