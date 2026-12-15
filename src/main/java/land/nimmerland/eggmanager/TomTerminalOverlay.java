package land.nimmerland.eggmanager;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;

@EventBusSubscriber(modid=EggManager.ID,value=Dist.CLIENT)
public final class TomTerminalOverlay {
    private TomTerminalOverlay() {}
    @SubscribeEvent
    public static void render(ContainerScreenEvent.Render.Foreground event) {
        var screen = event.getContainerScreen();
        var menu = screen.getMenu();
        var mc = Minecraft.getInstance();
        if (!TomTerminalAdapter.isTerminal(menu) || mc.player == null || !EggManager.inspectionAllowed()
            || !EggDisplayConfig.SPEC.isLoaded()) return;
        try {
            if (!menu.getClass().getField("itemsLoaded").getBoolean(menu)) return;
            Object raw = menu.getClass().getField("storageSlotList").get(menu);
            if (!(raw instanceof java.util.List<?> slots)) return;
            var g = event.getGuiGraphics();
            for (Object slot : slots) {
                if (slot == null) continue;
                Object item = slot.getClass().getField("stack").get(slot);
                if (item == null) continue;
                Object value = item.getClass().getMethod("getStack").invoke(item);
                if (!(value instanceof ItemStack stack) || !EggStackSafety.isEgg(stack)) continue;
                int x = slot.getClass().getField("xDisplayPosition").getInt(slot);
                int y = slot.getClass().getField("yDisplayPosition").getInt(slot);
                if (x < 0 || y < 0 || x > screen.width-16 || y > screen.height-16) continue;
                var snapshot = EggReader.inspect(stack,true);
                if (snapshot.isEmpty()) continue;
                var egg = snapshot.get();
                int color = switch (egg.kind()) {
                    case SHINY -> 0xFF000000 | EggDisplayConfig.SHINY_COLOR.get();
                    case ASTRAL -> 0xFF000000 | EggDisplayConfig.ASTRAL_COLOR.get();
                    case LUCID -> 0xFF000000 | EggDisplayConfig.LUCID_COLOR.get();
                    default -> 0;
                };
                if (color != 0 && EggDisplayConfig.BORDERS.get()) {
                    g.fill(x-1,y-1,x+17,y,color);
                    g.fill(x-1,y+16,x+17,y+17,color);
                    g.fill(x-1,y,x,y+16,color);
                    g.fill(x+16,y,x+17,y+16,color);
                }
                if (EggDisplayConfig.IVS.get() && EggDisplayConfig.IV_BADGES.get()
                    && egg.ivs().size()==6 && egg.perfectIVs()>=EggDisplayConfig.MIN_PERFECT_IVS.get()
                    && DexVisibility.canReveal(com.cobblemon.mod.common.client.CobblemonClient.INSTANCE.getClientPokedexData(),egg.species())) {
                    g.pose().pushPose();
                    try {
                        g.pose().translate(x+1,y+1,210);
                        g.pose().scale(.7f,.7f,1);
                        g.drawString(mc.font,egg.perfectIVs()+"V",0,0,0xFFFFAA00,true);
                    } finally { g.pose().popPose(); }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            // Optional adapter fails closed on incompatible terminal implementations.
        }
    }
}
