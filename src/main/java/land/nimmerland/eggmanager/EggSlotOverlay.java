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

    @SubscribeEvent
    public static void render(ContainerScreenEvent.Render.Foreground event) {
        var screen = event.getContainerScreen();
        if (!ClientEggs.supports(screen) || EggOrganizerAccess.open(screen)) return;
        boolean counters = EggDisplayConfig.COUNTERS.get();
        boolean overlay = EggDisplayConfig.BORDERS.get() || EggDisplayConfig.TIMERS.get()
            || (EggDisplayConfig.IVS.get() && EggDisplayConfig.IV_BADGES.get());
        if (!counters && !overlay) return;

        var g = event.getGuiGraphics();
        var menu = screen.getMenu();
        long[] counts = new long[EggReader.Kind.values().length];
        long total = 0;
        for (var slot : menu.slots) {
            if (!StorageSlotPolicy.includes(slot)) continue;
            boolean draw = overlay && visible(screen, slot.x, slot.y);
            if (!draw && !counters) continue;
            var stack = slot.getItem();
            if (!EggStackSafety.isEgg(stack)) continue;
            var egg = ClientEggs.inspect(stack).orElse(null);
            if (egg == null) continue;
            if (counters) {
                total += stack.getCount();
                counts[egg.kind().ordinal()] += stack.getCount();
            }
            if (draw) draw(g, egg, slot.x, slot.y, stack.getCount());
        }
        var tom = TomTerminalAdapter.forMenu(menu);
        if (overlay && tom.isTerminal()) {
            tom.visit(tom.items(menu, true), true, (index, stack, count, x, y) -> {
                if (visible(screen, x, y)) ClientEggs.inspect(stack).ifPresent(egg -> draw(g, egg, x, y, count));
            });
        }
        if (total > 0 && screen.getGuiTop() >= 11) {
            String label = "Eggs: " + total + " | S: " + counts[EggReader.Kind.SHINY.ordinal()]
                + " | A: " + counts[EggReader.Kind.ASTRAL.ordinal()] + " | L: " + counts[EggReader.Kind.LUCID.ordinal()]
                + " | ?: " + counts[EggReader.Kind.UNKNOWN.ordinal()];
            var font = Minecraft.getInstance().font;
            int x = Math.max(0, Math.min(screen.getGuiLeft(), screen.width - font.width(label)));
            g.drawString(font, font.plainSubstrByWidth(label, screen.width), x - screen.getGuiLeft(), -11, 0xFFFFFFFF, true);
        }
    }

    private static boolean visible(AbstractContainerScreen<?> screen, int x, int y) {
        return StorageSlotPolicy.visible(x, y, screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(),
            screen.getYSize(), screen.width, screen.height);
    }

    static int color(EggReader.Kind kind) {
        return switch (kind) {
            case SHINY -> 0xFF000000 | EggDisplayConfig.SHINY_COLOR.get();
            case ASTRAL -> 0xFF000000 | EggDisplayConfig.ASTRAL_COLOR.get();
            case LUCID -> 0xFF000000 | EggDisplayConfig.LUCID_COLOR.get();
            default -> 0;
        };
    }

    private static void draw(GuiGraphics g, EggReader.Snapshot egg, int x, int y, long count) {
        if (egg.hidden()) return;
        int color = color(egg.kind());
        if (color != 0 && EggDisplayConfig.BORDERS.get()) {
            g.fill(x-1,y-1,x+17,y,color);
            g.fill(x-1,y+16,x+17,y+17,color);
            g.fill(x-1,y,x,y+16,color);
            g.fill(x+16,y,x+17,y+16,color);
        }
        if (EggDisplayConfig.IVS.get() && EggDisplayConfig.IV_BADGES.get() && egg.ivs().size() == 6) {
            long perfect = egg.perfectIVs();
            if (perfect >= EggDisplayConfig.MIN_PERFECT_IVS.get()) {
                int ivColor = perfect == 6 ? 0xFFFFAA00 : perfect == 5 ? 0xFFFF55FF :
                    perfect == 4 ? 0xFF55FFFF : 0xFF55FF55;
                label(g, x+1, y+1, perfect+"V", ivColor);
            }
        }
        // Keep the native quantity legible on stacked items.
        if (count == 1 && EggDisplayConfig.TIMERS.get() && egg.ticks() != null) {
            long seconds = EggReader.baseSeconds(egg.ticks());
            label(g, x, y+10, seconds >= 60 ? ((seconds+59)/60)+"m" : seconds+"s", 0xFFFFFFFF);
        }
    }

    private static void label(GuiGraphics g, int x, int y, String text, int color) {
        var font = Minecraft.getInstance().font;
        float scale = Math.min(.65f, 15f / font.width(text));
        g.pose().pushPose();
        try {
            g.pose().translate(x,y,210);
            g.pose().scale(scale,scale,1);
            g.drawString(font,text,0,0,color,true);
        } finally { g.pose().popPose(); }
    }
}
