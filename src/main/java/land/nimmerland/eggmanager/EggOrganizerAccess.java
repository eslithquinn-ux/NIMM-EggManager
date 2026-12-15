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
    private static String query = "";
    private static int rarity;
    private static int minIV;
    private static int timerFilter;
    private static final int[] TIMER_LIMITS = {0, 1200, 6000, 12000};
    private static boolean searching;
    private static long refreshedAt;
    private static java.util.List<EggOrganization.Entry> cached = java.util.List.of();
    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !EggManager.inspectionAllowed()) return;
        int key = event.getKeyCode();
        if (EggDisplayConfig.SPEC.isLoaded() && key == EggDisplayConfig.ORGANIZER_KEY.get() && (event.getModifiers() & 15) == EggDisplayConfig.ORGANIZER_MODIFIERS.get()) {
            active = new WeakReference<>(active.get() == screen ? null : screen);
            page = 0;
            cached = java.util.List.of(); refreshedAt = 0;
            query = ""; rarity = 0; minIV = 0; timerFilter = 0; searching = false;
            event.setCanceled(true);
        } else if (active.get() == screen) {
            if (searching) {
                if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) searching = false;
                else if (key == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) query = query.substring(0,query.offsetByCodePoints(query.length(),-1));
                page = 0; event.setCanceled(true); return;
            }
            if (key == GLFW.GLFW_KEY_ESCAPE) active.clear();
            else if (key == GLFW.GLFW_KEY_F) searching = true;
            else if (key == GLFW.GLFW_KEY_R) { rarity = (rarity+1) % (EggReader.Kind.values().length+1); page=0; }
            else if (key == GLFW.GLFW_KEY_I) { minIV = minIV == 0 ? 3 : minIV == 6 ? 0 : minIV+1; page=0; }
            else if (key == GLFW.GLFW_KEY_T) { timerFilter = (timerFilter+1)%TIMER_LIMITS.length; page=0; }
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
    public static void onChar(ScreenEvent.CharacterTyped.Pre event) {
        if (active.get() != event.getScreen() || !EggManager.inspectionAllowed()) return;
        if (searching && query.length() < 64 && !Character.isISOControl(event.getCodePoint())) {
            query += new String(Character.toChars(event.getCodePoint()));
            page = 0;
        }
        event.setCanceled(true);
    }
    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (active.get() == event.getScreen() && EggManager.inspectionAllowed()) event.setCanceled(true);
    }
    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || active.get() != screen) return;
        var mc = Minecraft.getInstance();
        if (!EggManager.inspectionAllowed() || mc.player == null || ludichat.cobbreeding.Cobbreeding.INSTANCE.getConfig().getEggEncryptionEnabled()) { active.clear(); cached = java.util.List.of(); refreshedAt = 0; return; }
        long now = System.nanoTime();
        if (refreshedAt == 0 || now - refreshedAt >= 250_000_000L) {
        var entries = new ArrayList<EggOrganization.Entry>();
        if (TomTerminalAdapter.isTerminal(screen.getMenu())) {
            entries.addAll(TomTerminalAdapter.read(screen.getMenu(), species ->
                DexVisibility.canReveal(com.cobblemon.mod.common.client.CobblemonClient.INSTANCE.getClientPokedexData(),species)).orElse(java.util.List.of()));
        } else for (var slot : screen.getMenu().slots) {
            if (!StorageSlotPolicy.includes(slot)) continue;
            EggReader.inspect(slot.getItem(), true).ifPresent(egg -> entries.add(
                EggOrganization.project(slot.index,slot.getItem().getCount(),egg,species ->
                    DexVisibility.canReveal(com.cobblemon.mod.common.client.CobblemonClient.INSTANCE.getClientPokedexData(),species))));
        }
        cached = java.util.List.copyOf(entries);
        refreshedAt = now;
        }
        String needle = query.toLowerCase(java.util.Locale.ROOT).strip();
        var filtered = cached.stream().filter(e -> e.species().toLowerCase(java.util.Locale.ROOT).contains(needle))
            .filter(e -> rarity == 0 || e.kind() == EggReader.Kind.values()[rarity-1])
            .filter(e -> minIV == 0 || (EggDisplayConfig.SPEC.isLoaded() && EggDisplayConfig.IVS.get() && e.perfectIVs() != null && e.perfectIVs() >= minIV))
            .filter(e -> timerFilter == 0 || (e.ticks() != null && e.ticks() >= 0 && e.ticks() <= TIMER_LIMITS[timerFilter])).toList();
        var groups = EggOrganization.groups(EggOrganization.sorted(filtered,sort));
        var g = event.getGuiGraphics();
        int w = screen.width, h = screen.height;
        int rows = Math.max(1,(h-118)/13);
        int pages = Math.max(1,(groups.size()+rows-1)/rows);
        page = Math.min(page,pages-1);
        g.pose().pushPose();
        g.pose().translate(0,0,500);
        g.fill(0,0,w,h,0xF0202028);
        g.drawCenteredString(mc.font,(TomTerminalAdapter.isTerminal(screen.getMenu())?"Network Eggs | ":"Egg Organizer | ")+sort,w/2,12,0xFFFFFFFF);
        g.drawCenteredString(mc.font,"Tab: sort | F: search | R: rarity | Arrows: page",w/2,27,0xFFAAAAAA);
        g.drawCenteredString(mc.font,"Search: "+query+(searching?"_":"")+" | "+(rarity==0?"All":EggReader.Kind.values()[rarity-1].name()),w/2,42,0xFFFFFFFF);
        g.drawCenteredString(mc.font,"I: IV "+(minIV==0?"Any":minIV+"+")+" | T: Timer "+(timerFilter==0?"Any":TIMER_LIMITS[timerFilter]/1200+"m max"),w/2,55,0xFFAAAAAA);
        if (groups.isEmpty()) g.drawCenteredString(mc.font,"No matching eggs",w/2,78,0xFFAAAAAA);
        for(int i=page*rows;i<Math.min(groups.size(),(page+1)*rows);i++) {
            var group = groups.get(i);
            int color = switch(group.key().kind()) {
                case SHINY -> 0xFFE5B83B;
                case ASTRAL -> 0xFFA78BFA;
                case LUCID -> 0xFFDC3545;
                default -> 0xFFFFFFFF;
            };
            g.drawCenteredString(mc.font,group.key().species()+" | "+group.key().kind()+" | x"+group.count(),w/2,72+(i-page*rows)*13,color);
        }
        g.drawCenteredString(mc.font,"Eggs: "+filtered.stream().mapToLong(EggOrganization.Entry::count).sum()+" | "+(page+1)+"/"+pages,w/2,h-18,0xFFAAAAAA);
        g.pose().popPose();
    }
}
