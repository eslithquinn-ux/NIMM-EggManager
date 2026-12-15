package land.nimmerland.eggmanager;

import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = EggManager.ID, value = Dist.CLIENT)
public final class EggOrganizerAccess {
    private EggOrganizerAccess() {}
    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (event.getKeyCode() != GLFW.GLFW_KEY_O || (event.getModifiers() & GLFW.GLFW_MOD_ALT) == 0) return;
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !EggManager.inspectionAllowed()) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var entries = new ArrayList<EggOrganization.Entry>();
        for (var slot : screen.getMenu().slots) {
            if (!slot.isActive() || !slot.hasItem()) continue;
            EggReader.inspect(slot.getItem(), true).ifPresent(egg -> entries.add(
                EggOrganization.project(slot.index,slot.getItem().getCount(),egg,species ->
                    DexVisibility.canReveal(com.cobblemon.mod.common.client.CobblemonClient.INSTANCE.getClientPokedexData(),species))));
        }
        // Keep the existing container screen active; a separate Screen would close its menu.
        // Show a bounded local preview until an in-container panel is implemented.
        mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal("Egg Organizer: "+entries.size()+" inspectable slots. Grouped preview:"),false);
        EggOrganization.groups(EggOrganization.sorted(entries,EggOrganization.Sort.SPECIES)).stream().limit(12).forEach(group ->
            mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(group.key().species()+" | "+group.key().kind()+" | x"+group.count()),false));
        event.setCanceled(true);
    }
}
