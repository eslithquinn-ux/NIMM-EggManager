package land.nimmerland.eggmanager;

import java.lang.ref.WeakReference;
import ludichat.cobbreeding.Cobbreeding;
import net.minecraft.network.Connection;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

// Cobbreeding loads its config on SERVER_DATA reload. Remote clients cannot
// infer that policy from a local file or the presence of old plaintext.
record InspectionPolicy(boolean allowed) implements CustomPacketPayload {
    private static final Type<InspectionPolicy> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EggManager.ID, "inspection"));
    private static boolean lastBroadcast;
    private static WeakReference<Connection> authorized = new WeakReference<>(null);

    @Override public Type<InspectionPolicy> type() { return TYPE; }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE,
            StreamCodec.composite(ByteBufCodecs.BOOL, InspectionPolicy::allowed, InspectionPolicy::new),
            (message, context) -> authorized = new WeakReference<>(message.allowed ? context.connection() : null));
    }

    static void disconnect() { authorized.clear(); }

    static boolean allows(Connection connection) {
        return connection != null && authorized.get() == connection && EggManager.inspectionAllowed();
    }

    static boolean serverAllows() {
        try {
            return EggManager.inspectionAllowed() && !Cobbreeding.INSTANCE.getConfig().getEggEncryptionEnabled();
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            PacketDistributor.sendToPlayer(player, new InspectionPolicy(serverAllows()));
    }

    static void tick(ServerTickEvent.Post event) {
        boolean allowed = serverAllows();
        if (allowed != lastBroadcast) {
            lastBroadcast = allowed;
            var policy = new InspectionPolicy(allowed);
            for (var player : event.getServer().getPlayerList().getPlayers())
                PacketDistributor.sendToPlayer(player, policy);
        }
    }
}
