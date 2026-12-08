package net.mebahel.zombiehorde;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.mebahel.zombiehorde.config.HordeConfigEditor;
import net.mebahel.zombiehorde.config.HordeConfigSync;
import net.mebahel.zombiehorde.client.HordeConfigScreen;
import net.mebahelsapi.client.config.MebahelConfigRegistry;

public class MebahelZombieHordeClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        MebahelConfigRegistry.register(MebahelZombieHorde.MOD_ID,HordeConfigScreen::new,HordeConfigEditor.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(HordeConfigSync.SYNC,(client,handler,packet,sender) -> {
            String json=packet.readString(HordeConfigSync.MAX_LENGTH);
            client.execute(() -> HordeConfigEditor.serverSnapshot=json);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client) -> client.execute(() -> HordeConfigEditor.serverSnapshot=null));
    }
}
