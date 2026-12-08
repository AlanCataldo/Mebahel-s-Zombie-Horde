package net.mebahel.zombiehorde.platform;

import net.minecraft.server.MinecraftServer;

/** Meme forme que {@code net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents}. */
public final class ServerLifecycleEvents {
    public static final Event<ServerStarted> SERVER_STARTED = new Event<>();
    public static final Event<ServerStopped> SERVER_STOPPED = new Event<>();

    private ServerLifecycleEvents() {
    }

    @FunctionalInterface
    public interface ServerStarted {
        void onServerStarted(MinecraftServer server);
    }

    @FunctionalInterface
    public interface ServerStopped {
        void onServerStopped(MinecraftServer server);
    }
}
