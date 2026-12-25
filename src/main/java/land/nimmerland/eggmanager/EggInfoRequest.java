package land.nimmerland.eggmanager;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A client shows the server the encrypted text of eggs it can see. The server answers with the rarity,
 * and with the details only if that player owns the species in the Pokédex.
 */
record EggInfoRequest(List<String> eggs) implements CustomPacketPayload {
    static final int BATCH = 32;
    /** Per player and second. A double chest full of single eggs takes one second. */
    private static final int PER_SECOND = 128;
    static final Type<EggInfoRequest> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EggManager.ID, "request"));
    static final StreamCodec<ByteBuf, EggInfoRequest> CODEC = ByteBufCodecs.stringUtf8(EggReader.MAX_LENGTH)
        .apply(ByteBufCodecs.list(BATCH)).map(EggInfoRequest::new, EggInfoRequest::eggs);

    private static final class Budget { long second; int used; }
    private static final Map<UUID, Budget> BUDGETS = new HashMap<>();

    /** An empty kind means the egg is unreadable. */
    record Info(Optional<EggReader.Kind> kind, Optional<EggReader.Snapshot> details) {
        static final Info UNREADABLE = new Info(Optional.empty(), Optional.empty());
    }

    record Reply(Map<String, Info> infos) implements CustomPacketPayload {
        static final Type<Reply> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EggManager.ID, "reply"));
        static final StreamCodec<FriendlyByteBuf, Reply> CODEC = StreamCodec.of(Reply::write, Reply::read);
        @Override public Type<Reply> type() { return TYPE; }

        private static void write(FriendlyByteBuf buf, Reply reply) {
            buf.writeMap(reply.infos, FriendlyByteBuf::writeUtf, (b, info) -> {
                b.writeOptional(info.kind, FriendlyByteBuf::writeEnum);
                b.writeOptional(info.details, (x, egg) -> {
                    var out = (FriendlyByteBuf) x;
                    out.writeUtf(egg.species());
                    for (var text : new String[] {egg.form(), egg.nature(), egg.ability(), egg.gender()})
                        out.writeNullable(text, FriendlyByteBuf::writeUtf);
                    out.writeMap(egg.ivs(), FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeVarInt);
                });
            });
        }

        private static Reply read(FriendlyByteBuf buf) {
            return new Reply(buf.readMap(FriendlyByteBuf::readUtf, b -> {
                var kind = b.readOptional(x -> ((FriendlyByteBuf) x).readEnum(EggReader.Kind.class));
                var details = b.readOptional(x -> {
                    var in = (FriendlyByteBuf) x;
                    return new EggReader.Snapshot(in.readUtf(), in.readNullable(FriendlyByteBuf::readUtf),
                        in.readNullable(FriendlyByteBuf::readUtf), in.readNullable(FriendlyByteBuf::readUtf),
                        in.readNullable(FriendlyByteBuf::readUtf), kind.orElse(EggReader.Kind.UNKNOWN),
                        in.readMap(FriendlyByteBuf::readUtf, FriendlyByteBuf::readVarInt));
                });
                return new Info(kind, details);
            }));
        }
    }

    @Override public Type<EggInfoRequest> type() { return TYPE; }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("3")
            .playToServer(TYPE, CODEC, EggInfoRequest::answer)
            .playToClient(Reply.TYPE, Reply.CODEC, (reply, context) -> ClientEggs.receive(reply));
    }

    static void forget(Player player) { BUDGETS.remove(player.getUUID()); }

    private static void answer(EggInfoRequest request, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        var allowed = new ArrayList<String>();
        var budget = BUDGETS.computeIfAbsent(player.getUUID(), id -> new Budget());
        long second = System.nanoTime() / 1_000_000_000L;
        if (budget.second != second) {
            budget.second = second;
            budget.used = 0;
        }
        for (var egg : request.eggs)
            if (budget.used++ < PER_SECOND) allowed.add(egg);
        // Eggs over the budget get no answer. The client asks again a few seconds later.
        if (!allowed.isEmpty()) context.reply(new Reply(infos(player, allowed)));
    }

    static Map<String, Info> infos(ServerPlayer player, List<String> eggs) {
        var infos = new HashMap<String, Info>();
        for (var egg : eggs)
            infos.put(egg, EggReader.server(new StackedEggs.Entry(Optional.of(egg), Optional.empty()))
                .map(s -> new Info(Optional.of(s.kind()),
                    EggManager.knows(player, s.species()) ? Optional.of(s) : Optional.empty()))
                .orElse(Info.UNREADABLE));
        return infos;
    }
}
