package land.nimmerland.eggmanager;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;

@EventBusSubscriber(modid = EggManager.ID, value = Dist.CLIENT)
public final class EggSlotOverlay {
    private EggSlotOverlay() {}
    private record Cached(net.minecraft.world.item.ItemStack stack, java.util.Optional<EggReader.Snapshot> snapshot) {}
    private static java.lang.ref.WeakReference<AbstractContainerScreen<?>> lastScreen = new java.lang.ref.WeakReference<>(null);
    private static final java.util.Map<Integer,Cached> cache = new java.util.HashMap<>();
    private static java.util.Optional<EggReader.Snapshot> inspect(net.minecraft.world.inventory.Slot slot) {
        var stack = slot.getItem();
        var previous = cache.get(slot.index);
        if (previous != null && net.minecraft.world.item.ItemStack.isSameItemSameComponents(previous.stack(),stack))
            return previous.snapshot();
        var result = EggReader.inspect(stack,true);
        cache.put(slot.index,new Cached(stack.copy(),result));
        return result;
    }
    @SubscribeEvent
    public static void render(ContainerScreenEvent.Render.Foreground event) {
        if (!EggDisplayConfig.SPEC.isLoaded() || !EggManager.inspectionAllowed() || Minecraft.getInstance().player == null
            || ludichat.cobbreeding.Cobbreeding.INSTANCE.getConfig().getEggEncryptionEnabled()) {
            cache.clear(); lastScreen.clear(); return;
        }
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        if (lastScreen.get() != screen) {
            cache.clear();
            lastScreen = new java.lang.ref.WeakReference<>(screen);
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int[] counts = new int[5];
        for (var slot : screen.getMenu().slots) {
            if (!StorageSlotPolicy.includes(slot) || !EggStackSafety.isEgg(slot.getItem())) { cache.remove(slot.index); continue; }
            inspect(slot).ifPresent(egg -> {
                counts[0] += slot.getItem().getCount();
                switch (egg.kind()) {
                    case SHINY -> counts[1] += slot.getItem().getCount();
                    case ASTRAL -> counts[2] += slot.getItem().getCount();
                    case LUCID -> counts[3] += slot.getItem().getCount();
                    case UNKNOWN -> counts[4] += slot.getItem().getCount();
                    default -> {}
                }
                int color = switch (egg.kind()) {
                    case SHINY -> 0xFF000000 | EggDisplayConfig.SHINY_COLOR.get();
                    case ASTRAL -> 0xFF000000 | EggDisplayConfig.ASTRAL_COLOR.get();
                    case LUCID -> 0xFF000000 | EggDisplayConfig.LUCID_COLOR.get();
                    default -> 0;
                };
                int x = slot.x, y = slot.y;
                if (!StorageSlotPolicy.visible(slot, screen.width, screen.height)) return;
                if (color != 0 && EggDisplayConfig.BORDERS.get()) {
                    graphics.fill(x-1,y-1,x+17,y,color);
                    graphics.fill(x-1,y+16,x+17,y+17,color);
                    graphics.fill(x-1,y,x,y+16,color);
                    graphics.fill(x+16,y,x+17,y+16,color);
                }
                if (EggDisplayConfig.IVS.get() && EggDisplayConfig.IV_BADGES.get()
                    && egg.ivs().size() == 6 && egg.perfectIVs() >= EggDisplayConfig.MIN_PERFECT_IVS.get()
                    && DexVisibility.canReveal(com.cobblemon.mod.common.client.CobblemonClient.INSTANCE.getClientPokedexData(), egg.species())) {
                    long perfect = egg.perfectIVs();
                    int ivColor = perfect == 6 ? 0xFFFFAA00 : perfect == 5 ? 0xFFFF55FF :
                        perfect == 4 ? 0xFF55FFFF : 0xFF55FF55;
                    graphics.pose().pushPose();
                    graphics.pose().translate(x+1,y+1,210);
                    graphics.pose().scale(0.7f,0.7f,1);
                    graphics.drawString(Minecraft.getInstance().font,perfect+"V",0,0,ivColor,true);
                    graphics.pose().popPose();
                }
                if (EggDisplayConfig.TIMERS.get() && egg.ticks() != null && egg.ticks() >= 0) {
                    long seconds = (egg.ticks().longValue()+19)/20;
                    String label = seconds >= 60 ? ((seconds+59)/60)+"m" : seconds+"s";
                    var font = Minecraft.getInstance().font;
                    graphics.pose().pushPose();
                    graphics.pose().translate(x,y+10,200);
                    graphics.pose().scale(0.65f,0.65f,1);
                    graphics.drawString(font,label,0,0,0xFFFFFFFF,true);
                    graphics.pose().popPose();
                }
            });
        }
        if (EggDisplayConfig.COUNTERS.get() && counts[0] > 0) {
            String label = "Eggs: " + counts[0] + " | S: " + counts[1] + " | A: " + counts[2] + " | L: " + counts[3] + " | ?: " + counts[4];
            graphics.drawString(Minecraft.getInstance().font, label, 0, -11, 0xFFFFFFFF, true);
        }
    }
}
