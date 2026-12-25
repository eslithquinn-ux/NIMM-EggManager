package land.nimmerland.eggmanager;

import com.cobblemon.mod.common.Cobblemon;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(EggManager.ID)
public final class EggManager {
    public static final String ID = "nimmerland_egg_manager";

    private static final DeferredRegister.DataComponents COMPONENTS =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ID);
    public static final Supplier<DataComponentType<StackedEggs>> STACKED_EGGS =
        COMPONENTS.registerComponentType("stacked_eggs", b -> b.persistent(StackedEggs.CODEC)
            .networkSynchronized(StackedEggs.STREAM_CODEC).cacheEncoding());

    // Server settings are sent to every client, so both sides agree on what fits.
    private static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue MAX_EGGS, TOLERANCE;
    static {
        var b = new ModConfigSpec.Builder();
        MAX_EGGS = b.comment("How many eggs fit in one stack. 1 turns stacking off; stacks that exist keep their eggs.")
            .defineInRange("maxEggsPerStack", 16, 1, StackedEggs.HARD_LIMIT);
        TOLERANCE = b.comment("Eggs stack if their timers are at most this many seconds apart. The longer timer counts.")
            .defineInRange("timerToleranceSeconds", 60, 0, 3600);
        SPEC = b.build();
    }

    public EggManager(ModContainer container, IEventBus modBus) {
        COMPONENTS.register(modBus);
        modBus.addListener(EggInfoRequest::register);
        container.registerConfig(ModConfig.Type.SERVER, SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, EggDisplayConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(EggClicks::onClick);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> EggInfoRequest.forget(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> EggReader.clear());
    }

    static int maxEggs() { return SPEC.isLoaded() ? MAX_EGGS.get() : 1; }
    static int toleranceTicks() { return SPEC.isLoaded() ? TOLERANCE.get() * 20 : 0; }

    static boolean knows(net.minecraft.server.level.ServerPlayer player, String species) {
        return DexVisibility.canReveal(Cobblemon.INSTANCE.getPlayerDataManager().getPokedexData(player), species);
    }
}
