package net.mebahel.zombiehorde;

import net.mebahel.zombiehorde.config.HordeConfigEditor;
import net.mebahel.zombiehorde.client.HordeConfigScreen;
import net.mebahelsapi.client.config.MebahelConfigRegistry;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;

public final class MebahelZombieHordeClient {
    private MebahelZombieHordeClient() {}

    public static void onInitializeClient() {
        MebahelConfigRegistry.register(MebahelZombieHorde.LOADER_ID,HordeConfigScreen::new,HordeConfigEditor.CODEC);
        // le paquet de configuration est recu par HordeConfigSync (canal Forge) ; Fabric : ClientPlayConnectionEvents.DISCONNECT
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) ->
                Minecraft.getInstance().execute(() -> HordeConfigEditor.serverSnapshot=null));
    }
}
