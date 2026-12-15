package land.nimmerland.eggmanager;

import java.util.ArrayList;
import java.lang.ref.WeakReference;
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
    private static WeakReference<AbstractContainerScreen<?>> active = new WeakReference<>(null);
    private static EggOrganization.Sort sort = EggOrganization.Sort.SPECIES;
    private static int page;
    private static long refreshedAt;
    private static java.util.List<EggOrganization.Entry> cached = java.util.List.of();
    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !EggManager.inspectionAllowed()) return;
        int key = event.getKeyCode();
        if (key == GLFW.GLFW_KEY_O && (event.getModifiers() & GLFW.GLFW_MOD_ALT) != 0) {
            active = new WeakReference<>(active.get() == screen ? null : screen);
            page = 0;
            cached = java.util.List.of(); refreshedAt = 0;
            event.setCanceled(true);
        } else if (active.get() == screen) {
            if (key == GLFW.GLFW_KEY_ESCAPE) active.clear();
            else if (key == GLFW.GLFW_KEY_LEFT) page = Math.max(0,page-1);
            else if (key == GLFW.GLFW_KEY_RIGHT) page = Math.min(100000,page+1);
            else if (key == GLFW.GLFW_KEY_TAB) {
                var values = EggOrganization.Sort.values();
                sort = values[(sort.ordinal()+1)%values.length]; page=0;
            }
            event.setCanceled(true);
        }
    }
    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (active.get() == event.getScreen() && EggManager.inspectionAllowed()) event.setCanceled(true);
    }
    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || active.get() != screen) return;
        var mc = Minecraft.getInstance();
        if (!EggManager.inspectionAllowed() || mc.player == null) { active.clear(); return; }
        long now = System.nanoTime();
        if (refreshedAt == 0 || now - refreshedAt >= 250_000_000L) {
        var entries = new ArrayList<EggOrganization.Entry>();
        for (var slot : screen.getMenu().slots) {
            if (!slot.isActive() || !slot.hasItem()) continue;
            EggReader.inspect(slot.getItem(), true).ifPresent(egg -> entries.add(
                EggOrganization.project(slot.index,slot.getItem().getCount(),egg,species ->
                    DexVisibility.canReveal(com.cobblemon.mod.common.client.CobblemonClient.INSTANCE.getClientPokedexData(),species))));
        }
        cached = java.util.List.copyOf(entries);
        refreshedAt = now;
        }
        var groups = EggOrganization.groups(EggOrganization.sorted(cached,sort));
        var g = event.getGuiGraphics();
        int w = screen.width, h = screen.height;
        int rows = Math.max(1,(h-80)/13);
        int pages = Math.max(1,(groups.size()+rows-1)/rows);
        page = Math.min(page,pages-1);
        g.pose().pushPose();
        g.pose().translate(0,0,500);
        g.fill(0,0,w,h,0xF0202028);
        g.drawCenteredString(mc.font,"Egg Organizer | "+sort,w/2,12,0xFFFFFFFF);
        g.drawCenteredString(mc.font,"Tab: sort | Arrows: page | Alt+O / Esc: close",w/2,27,0xFFAAAAAA);
        for(int i=page*rows;i<Math.min(groups.size(),(page+1)*rows);i++) {
            var group = groups.get(i);
            int color = switch(group.key().kind()) {
                case SHINY -> 0xFFE5B83B;
                case ASTRAL -> 0xFFA78BFA;
                case LUCID -> 0xFFDC3545;
                default -> 0xFFFFFFFF;
            };
            g.drawCenteredString(mc.font,group.key().species()+" | "+group.key().kind()+" | x"+group.count(),w/2,44+(i-page*rows)*13,color);
        }
        g.drawCenteredString(mc.font,"Read-only | "+(page+1)+"/"+pages,w/2,h-18,0xFFAAAAAA);
        g.pose().popPose();
    }
}
