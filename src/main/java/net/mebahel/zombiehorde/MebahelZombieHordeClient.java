package net.mebahel.zombiehorde;

import net.mebahel.zombiehorde.config.HordeConfigEditor;
import net.mebahel.zombiehorde.client.HordeConfigScreen;
import net.mebahelsapi.client.config.MebahelConfigRegistry;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class MebahelZombieHordeClient {
    private MebahelZombieHordeClient() {}

    public static void onInitializeClient() {
        MebahelConfigRegistry.register(MebahelZombieHorde.LOADER_ID,HordeConfigScreen::new,HordeConfigEditor.CODEC);
        // le paquet de configuration est recu par HordeConfigSync (paquet NeoForge) ; Fabric : ClientPlayConnectionEvents.DISCONNECT
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) ->
                Minecraft.getInstance().execute(() -> HordeConfigEditor.serverSnapshot=null));
    }
}
