package land.nimmerland.eggmanager;

import ludichat.cobbreeding.PokemonEgg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;

/** Border, timer and number on the egg itself, so every screen that shows items shows them. */
@EventBusSubscriber(modid = EggManager.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class EggDecorator implements IItemDecorator {
    @SubscribeEvent public static void register(RegisterItemDecorationsEvent event) {
        var decorator = new EggDecorator();
        for (var item : BuiltInRegistries.ITEM) if (item instanceof PokemonEgg) event.register(item, decorator);
    }

    @Override public boolean render(GuiGraphics g, Font font, ItemStack stack, int x, int y) {
        if (!EggDisplayConfig.SPEC.isLoaded()) return false;
        var first = EggStacks.entry(stack);
        var kind = ClientEggs.kind(first);
        int eggs = EggStacks.eggs(stack);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        if (kind != null && EggDisplayConfig.BORDERS.get())
            g.renderOutline(x, y, 16, 16, 0xFF000000 | EggDisplayConfig.color(kind));
        if (EggDisplayConfig.TIMERS.get()) small(g, font, time(EggStacks.timer(stack)), x + 1, y + 1, 0xFFFFFFFF);
        if (eggs > 1) {
            String text = Integer.toString(eggs);
            // Tom's terminals write their own number into the bottom corner.
            boolean tom = TOM.get(Minecraft.getInstance().screen == null ? Object.class : Minecraft.getInstance().screen.getClass());
            g.drawString(font, text, x + 16 - font.width(text), tom ? y + 1 : y + 8, 0xFFFFFFFF, true);
        } else if (EggDisplayConfig.IVS.get() && EggDisplayConfig.IV_BADGES.get()) {
            var info = ClientEggs.info(first);
            if (info != null && info.details().isPresent()) {
                var egg = info.details().get();
                if (egg.ivs().size() == 6 && egg.perfectIVs() >= EggDisplayConfig.MIN_PERFECT_IVS.get()
                    && ClientEggs.owns(egg.species()))
                    small(g, font, egg.perfectIVs() + "V", x + 1, y + 10, EggTooltips.quality(egg.perfectIVs()));
            }
        }
        g.pose().popPose();
        return true;
    }

    private static final ClassValue<Boolean> TOM = new ClassValue<>() {
        @Override protected Boolean computeValue(Class<?> screen) {
            for (; screen != null; screen = screen.getSuperclass())
                if (screen.getName().startsWith("com.tom.storagemod.")) return true;
            return false;
        }
    };

    static String time(int ticks) {
        long seconds = EggReader.seconds(ticks);
        return seconds >= 60 ? (seconds + 59) / 60 + "m" : seconds + "s";
    }

    private static void small(GuiGraphics g, Font font, String text, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(.6f, .6f, 1);
        g.drawString(font, text, 0, 0, color, true);
        g.pose().popPose();
    }
}
