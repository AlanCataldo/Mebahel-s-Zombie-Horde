package net.mebahel.zombiehorde.platform;

import net.minecraft.server.MinecraftServer;

/** Meme forme que {@code net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents}. */
public final class ServerTickEvents {
    public static final Event<EndTick> END_SERVER_TICK = new Event<>();

    private ServerTickEvents() {
    }

    @FunctionalInterface
    public interface EndTick {
        void onEndTick(MinecraftServer server);
    }
}
