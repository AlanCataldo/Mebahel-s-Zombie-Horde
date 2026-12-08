package net.mebahel.zombiehorde.platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

/** Declenche les evenements de forme Fabric du paquet {@code platform} depuis ceux de Forge. */
public final class ForgeEventBridge {
    private static boolean registered = false;

    private ForgeEventBridge() {
    }

    public static synchronized void register() {
        if (registered) return;
        registered = true;

        // Fabric END_SERVER_TICK : fin du tick du serveur (Forge 52 publie des sous-classes Pre/Post)
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent.Post event) ->
                ServerTickEvents.END_SERVER_TICK.fire(l -> l.onEndTick(event.getServer())));

        // Fabric ServerWorldEvents.LOAD / UNLOAD : mondes du serveur seulement
        MinecraftForge.EVENT_BUS.addListener((LevelEvent.Load event) -> {
            if (event.getLevel() instanceof ServerLevel world) ServerWorldEvents.LOAD.fire(l -> l.onWorldLoad(world.getServer(), world));
        });
        MinecraftForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel() instanceof ServerLevel world) ServerWorldEvents.UNLOAD.fire(l -> l.onWorldUnload(world.getServer(), world));
        });

        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) ->
                ServerLifecycleEvents.SERVER_STARTED.fire(l -> l.onServerStarted(event.getServer())));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) ->
                ServerLifecycleEvents.SERVER_STOPPED.fire(l -> l.onServerStopped(event.getServer())));
    }
}
