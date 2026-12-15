package land.nimmerland.eggmanager;

import com.cobblemon.mod.common.client.CobblemonClient;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = EggManager.ID, value = Dist.CLIENT)
public final class ClientEggs {
    private static final EggReader.Cache CACHE = new EggReader.Cache();
    private ClientEggs() {}

    static boolean allowed() {
        var mc = Minecraft.getInstance();
        if (!mc.isSameThread()) return false;
        if (mc.player != null && mc.getConnection() != null && EggDisplayConfig.SPEC.isLoaded()
            && InspectionPolicy.allows(mc.getConnection().getConnection())) return true;
        clear();
        return false;
    }

    static boolean supports(AbstractContainerScreen<?> screen) {
        return !(screen instanceof CreativeModeInventoryScreen) && allowed()
            && screen.getMenu() == Minecraft.getInstance().player.containerMenu;
    }

    static boolean registered(String species) {
        return DexVisibility.canReveal(CobblemonClient.INSTANCE.getClientPokedexData(), species);
    }

    static Optional<EggReader.Snapshot> inspect(ItemStack stack) {
        return EggReader.inspect(stack, allowed(), ClientEggs::registered, CACHE);
    }

    @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        // Policy can be revoked while the player is not hovering or rendering a container.
        if (!CACHE.isEmpty()) allowed();
    }

    @SubscribeEvent public static void close(ScreenEvent.Closing event) { clear(); }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        InspectionPolicy.disconnect();
        clear();
    }

    private static void clear() {
        CACHE.clear();
        EggOrganizerAccess.close();
    }
}
