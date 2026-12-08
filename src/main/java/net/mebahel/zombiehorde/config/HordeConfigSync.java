package net.mebahel.zombiehorde.config;

import net.mebahel.zombiehorde.platform.ServerLifecycleEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.mebahel.zombiehorde.MebahelZombieHorde;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Envoie la configuration du serveur aux clients (a la connexion et apres un rechargement). Sur Forge, le paquet Fabric
 * {@code mebahel-zombie-horde:config_snapshot} passe par un SimpleChannel du meme nom.
 * <p>
 * Le canal est obligatoire des deux cotes : le mod ajoute des donnees synchronisees a toutes les entites vivantes, un client sans le
 * mod (ou d'une autre version) serait desynchronise. Forge le refuse donc a la connexion, comme Fabric quand le mod manque.
 */
public final class HordeConfigSync {
    public static final ResourceLocation SYNC = new ResourceLocation(MebahelZombieHorde.MOD_ID,"config_snapshot");
    public static final int MAX_LENGTH = 1000000;
    private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder.named(SYNC)
            .networkProtocolVersion(() -> PROTOCOL_VERSION)
            .clientAcceptedVersions(PROTOCOL_VERSION::equals)
            .serverAcceptedVersions(PROTOCOL_VERSION::equals)
            .simpleChannel();
    static MinecraftServer server;

    record Snapshot(String json) {
        void write(FriendlyByteBuf out) {out.writeUtf(json,MAX_LENGTH);}
        static Snapshot read(FriendlyByteBuf in) {return new Snapshot(in.readUtf(MAX_LENGTH));}
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> server=s);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> server=null);
        // recu sur le client : la valeur est rangee sur le thread du jeu (Fabric : client.execute)
        CHANNEL.messageBuilder(Snapshot.class,0,NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Snapshot::write)
                .decoder(Snapshot::read)
                .consumerMainThread((packet,context) -> HordeConfigEditor.serverSnapshot=packet.json())
                .add();
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if(event.getEntity() instanceof ServerPlayer player)send(player);
        });
    }
    private static void send(ServerPlayer player) {
        if(player.connection==null||!CHANNEL.isRemotePresent(player.connection.connection))return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),new Snapshot(new HordeConfigEditor().current()));
    }
    public static void syncAll(MinecraftServer server) {
        for(ServerPlayer player:server.getPlayerList().getPlayers())send(player);
    }
}
