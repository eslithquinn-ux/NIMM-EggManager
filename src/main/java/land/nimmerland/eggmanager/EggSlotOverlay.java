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
        if (!EggManager.inspectionAllowed() || Minecraft.getInstance().player == null) return;
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        GuiGraphics graphics = event.getGuiGraphics();
        for (var slot : screen.getMenu().slots) {
            if (!slot.isActive() || !slot.hasItem()) continue;
            EggReader.inspect(slot.getItem(), true).ifPresent(egg -> {
                int color = switch (egg.kind()) {
                    case SHINY -> 0xFFE5B83B;
                    case ASTRAL -> 0xFFA78BFA;
                    case LUCID -> 0xFFDC3545;
                    default -> 0;
                };
                int x = slot.x, y = slot.y;
                if (color != 0) {
                    graphics.fill(x-1,y-1,x+17,y,color);
                    graphics.fill(x-1,y+16,x+17,y+17,color);
                    graphics.fill(x-1,y,x,y+16,color);
                    graphics.fill(x+16,y,x+17,y+16,color);
                }
                if (egg.ticks() != null && egg.ticks() >= 0) {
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
    }
}
