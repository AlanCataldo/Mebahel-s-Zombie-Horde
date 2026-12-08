package net.mebahel.zombiehorde.config;

import net.mebahel.zombiehorde.platform.ServerLifecycleEvents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.mebahel.zombiehorde.MebahelZombieHorde;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Envoie la configuration du serveur aux clients (a la connexion et apres un rechargement). Meme paquet que sur Fabric :
 * {@code mebahel-zombie-horde:config_snapshot}.
 * <p>
 * Le paquet est obligatoire des deux cotes (pas d'{@code optional()}) : le mod ajoute des donnees synchronisees a toutes les entites
 * vivantes, un client sans le mod (ou d'une autre version) serait desynchronise. NeoForge le refuse donc a la connexion.
 */
public final class HordeConfigSync {
    public static final String PROTOCOL_VERSION = "1";
    public static final int MAX_LENGTH = 1000000;
    static MinecraftServer server;

    public record Snapshot(String json) implements CustomPacketPayload {
        public static final Type<Snapshot> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MebahelZombieHorde.MOD_ID,"config_snapshot"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Snapshot> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(MAX_LENGTH), Snapshot::json, Snapshot::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> server=s);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> server=null);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if(event.getEntity() instanceof ServerPlayer player)send(player);
        });
    }
    /** Bus du mod : declare le paquet a NeoForge. Recu sur le client, la valeur est rangee sur le thread du jeu (Fabric : context.client().execute). */
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToClient(Snapshot.TYPE,Snapshot.CODEC,(packet,context) ->
                context.enqueueWork(() -> HordeConfigEditor.serverSnapshot=packet.json()));
    }
    private static void send(ServerPlayer player) {
        if(player.connection==null||!player.connection.hasChannel(Snapshot.TYPE))return;
        PacketDistributor.sendToPlayer(player,new Snapshot(new HordeConfigEditor().current()));
    }
    public static void syncAll(MinecraftServer server) {
        for(ServerPlayer player:server.getPlayerList().getPlayers())send(player);
    }
}
