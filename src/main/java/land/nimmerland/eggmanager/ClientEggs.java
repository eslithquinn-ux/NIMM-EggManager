package land.nimmerland.eggmanager;

import com.cobblemon.mod.common.client.CobblemonClient;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** What this client knows about eggs. Client thread only. */
@EventBusSubscriber(modid = EggManager.ID, value = Dist.CLIENT)
public final class ClientEggs {
    private ClientEggs() {}

    private static final int CACHE_SIZE = 4096;
    private static final long RETRY_MILLIS = 5000;

    private static final class Known {
        EggInfoRequest.Info info;
        long asked;
    }
    private static final Map<String, Known> KNOWN = new LinkedHashMap<>(256, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Known> eldest) { return size() > CACHE_SIZE; }
    };
    private static final LinkedHashSet<String> TO_ASK = new LinkedHashSet<>();

    private static int ticks;

    static boolean inCreativeMenu() { return Minecraft.getInstance().screen instanceof CreativeModeInventoryScreen; }

    static boolean owns(String species) {
        return DexVisibility.canReveal(CobblemonClient.INSTANCE.getClientPokedexData(), species);
    }

    /** Null while the server has not answered yet. */
    static EggInfoRequest.Info info(StackedEggs.Entry egg) {
        String key = egg.properties().orElseGet(() -> egg.info().orElse(""));
        if (!EggReader.valid(key)) return EggInfoRequest.Info.UNREADABLE;
        var known = KNOWN.computeIfAbsent(key, k -> new Known());
        if (known.info != null) return known.info;
        if (egg.properties().isPresent()) {
            // The server runs without encryption, so the client can read the egg itself.
            known.info = EggReader.parse(key).map(s -> new EggInfoRequest.Info(Optional.of(s.kind()), Optional.of(s)))
                .orElse(EggInfoRequest.Info.UNREADABLE);
            return known.info;
        }
        ask(key, known);
        return null;
    }

    /** For the tooltip. Asks again if the species was registered after the first answer. */
    static Optional<EggReader.Snapshot> details(StackedEggs.Entry egg, boolean owned) {
        var info = info(egg);
        if (info == null || !owned) return Optional.empty();
        if (info.details().isEmpty() && info.kind().isPresent() && egg.info().isPresent()) {
            var known = KNOWN.get(egg.info().get());
            if (known != null) ask(egg.info().get(), known);
        }
        return info.details();
    }

    private static void ask(String key, Known known) {
        long now = System.currentTimeMillis();
        if (now - known.asked < RETRY_MILLIS) return;
        known.asked = now;
        TO_ASK.add(key);
    }

    static EggReader.Kind kind(StackedEggs.Entry egg) {
        if (!Minecraft.getInstance().isSameThread()) return null;
        var info = info(egg);
        return info == null ? null : info.kind().orElse(null);
    }

    static void receive(EggInfoRequest.Reply reply) {
        reply.infos().forEach((key, info) -> {
            var known = KNOWN.get(key);
            if (known != null) known.info = info;
        });
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (++ticks % 5 != 0 || TO_ASK.isEmpty() || mc.getConnection() == null || mc.level == null) return;
        var batch = new ArrayList<String>(EggInfoRequest.BATCH);
        for (var it = TO_ASK.iterator(); it.hasNext() && batch.size() < EggInfoRequest.BATCH; it.remove()) batch.add(it.next());
        PacketDistributor.sendToServer(new EggInfoRequest(batch));
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        KNOWN.clear();
        TO_ASK.clear();
    }
}
