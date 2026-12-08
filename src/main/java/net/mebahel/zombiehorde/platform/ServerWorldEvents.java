package net.mebahel.zombiehorde.platform;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** Meme forme que {@code net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents}. */
public final class ServerWorldEvents {
    public static final Event<Load> LOAD = new Event<>();
    public static final Event<Unload> UNLOAD = new Event<>();

    private ServerWorldEvents() {
    }

    @FunctionalInterface
    public interface Load {
        void onWorldLoad(MinecraftServer server, ServerLevel world);
    }

    @FunctionalInterface
    public interface Unload {
        void onWorldUnload(MinecraftServer server, ServerLevel world);
    }
}
