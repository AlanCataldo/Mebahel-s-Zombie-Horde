package net.mebahel.zombiehorde.config;

import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.mebahel.zombiehorde.MebahelZombieHorde;

public final class HordeConfigSync {
    public static final Identifier SYNC = new Identifier(MebahelZombieHorde.MOD_ID,"config_snapshot");
    public static final int MAX_LENGTH = 1000000;
    static MinecraftServer server;
    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> server=s);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> server=null);
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server) -> send(handler.player));
    }
    private static void send(ServerPlayerEntity player) {
        if(!ServerPlayNetworking.canSend(player,SYNC))return;
        var packet=PacketByteBufs.create();
        packet.writeString(new HordeConfigEditor().current(),MAX_LENGTH);
        ServerPlayNetworking.send(player,SYNC,packet);
    }
    public static void syncAll(MinecraftServer server) {
        for(ServerPlayerEntity player:server.getPlayerManager().getPlayerList())send(player);
    }
}
