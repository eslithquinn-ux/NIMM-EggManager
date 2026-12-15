package land.nimmerland.eggmanager;

import java.lang.ref.WeakReference;
import java.math.BigInteger;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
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
    private static int page, rarity, minIV, timerFilter;
    private static String query = "";
    private static final int[] TIMER_LIMITS = {0, 1200, 6000, 12000};
    private static final EggReader.Kind[] KINDS = EggReader.Kind.values();
    private static boolean searching, grouped, skipSearchChar, dirty;
    private static boolean timers, ivs;
    private static int stateId;
    private static long refreshedAt;
    private static WeakReference<List<?>> network = new WeakReference<>(null);
    private static List<EggOrganization.Entry> entries = List.of();
    private static List<EggOrganization.Group> groups = List.of();
    private static BigInteger total = BigInteger.ZERO;
    private static final Set<String> visibleSpecies = new HashSet<>();

    static boolean open(Screen screen) { return active.get() == screen; }

    static void close() {
        active.clear();
        discard();
        query = "";
        page = rarity = minIV = timerFilter = 0;
        searching = skipSearchChar = false;
        grouped = true;
    }

    private static void discard() {
        network.clear();
        visibleSpecies.clear();
        refreshedAt = 0;
        groups = List.of();
        entries = List.of();
        total = BigInteger.ZERO;
        dirty = true;
    }

    private static void changed() { page = 0; dirty = true; }

    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !ClientEggs.supports(screen)) return;
        int key = event.getKeyCode();
        boolean toggle = key == EggDisplayConfig.ORGANIZER_KEY.get()
            && (event.getModifiers() & 15) == EggDisplayConfig.ORGANIZER_MODIFIERS.get();
        if (!open(screen)) {
            if (!toggle || !screen.getMenu().getCarried().isEmpty() || screen.isDragging()) return;
            if (screen.children().stream().anyMatch(child -> child instanceof EditBox box && box.isFocused())) return;
            close();
            active = new WeakReference<>(screen);
            event.setCanceled(true);
            return;
        }
        event.setCanceled(true);
        skipSearchChar = false;
        if (searching) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) searching = false;
            else if (key == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
                query = query.substring(0,query.offsetByCodePoints(query.length(),-1));
                changed();
            }
            return;
        }
        if (toggle || key == GLFW.GLFW_KEY_ESCAPE) close();
        else if (key == GLFW.GLFW_KEY_F) searching = skipSearchChar = true;
        else if (key == GLFW.GLFW_KEY_R) { rarity = (rarity+1) % (KINDS.length+1); changed(); }
        else if (key == GLFW.GLFW_KEY_G) { grouped = !grouped; changed(); }
        else if (key == GLFW.GLFW_KEY_I && ivs) { minIV = minIV == 0 ? 3 : minIV == 6 ? 0 : minIV+1; changed(); }
        else if (key == GLFW.GLFW_KEY_T && timers) { timerFilter = (timerFilter+1)%TIMER_LIMITS.length; changed(); }
        else if (key == GLFW.GLFW_KEY_LEFT) page = Math.max(0,page-1);
        else if (key == GLFW.GLFW_KEY_RIGHT) page++;
        else if (key == GLFW.GLFW_KEY_TAB) {
            var values = EggOrganization.Sort.values();
            do { sort = values[(sort.ordinal()+1)%values.length]; }
            while (!timers && sort == EggOrganization.Sort.TIMER);
            changed();
        }
    }

    @SubscribeEvent
    public static void onChar(ScreenEvent.CharacterTyped.Pre event) {
        if (!open(event.getScreen())) return;
        event.setCanceled(true);
        char ch = event.getCodePoint();
        if (skipSearchChar) { skipSearchChar = false; return; }
        if (searching && query.length() < 64 && !Character.isISOControl(ch) && ch != '§') {
            query += ch;
            changed();
        }
    }

    @SubscribeEvent
    public static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (!open(event.getScreen())) return;
        if (event.getScrollDeltaY() != 0) page = Math.max(0, page + (event.getScrollDeltaY() < 0 ? 1 : -1));
        event.setCanceled(true);
    }

    @SubscribeEvent public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (open(event.getScreen())) event.setCanceled(true);
    }
    @SubscribeEvent public static void onRelease(ScreenEvent.MouseButtonReleased.Pre event) {
        if (open(event.getScreen())) event.setCanceled(true);
    }
    @SubscribeEvent public static void onDrag(ScreenEvent.MouseDragged.Pre event) {
        if (open(event.getScreen())) event.setCanceled(true);
    }

    private static void add(List<EggOrganization.Entry> list, int index, ItemStack stack, long count) {
        ClientEggs.inspect(stack).ifPresent(egg -> {
            if (!egg.hidden()) visibleSpecies.add(egg.species());
            list.add(EggOrganization.entry(index, count, egg, timers, ivs));
        });
    }

    private static boolean refresh(AbstractContainerScreen<?> screen, TomTerminalAdapter tom) {
        var menu = screen.getMenu();
        var items = tom.isTerminal() ? tom.items(menu, false) : null;
        if (tom.isTerminal() && items == null) { discard(); return false; }
        long now = System.nanoTime();
        boolean changedConfig = timers != EggDisplayConfig.TIMERS.get() || ivs != EggDisplayConfig.IVS.get();
        // Revoke immediately, including while a filtered page is open.
        if (changedConfig || refreshedAt == 0 || stateId != menu.getStateId() || network.get() != items
            || now - refreshedAt >= (tom.isTerminal() ? 1_000_000_000L : 250_000_000L)
            || !visibleSpecies.stream().allMatch(ClientEggs::registered)) {
            timers = EggDisplayConfig.TIMERS.get();
            ivs = EggDisplayConfig.IVS.get();
            if (!timers) {
                timerFilter = 0;
                if (sort == EggOrganization.Sort.TIMER) sort = EggOrganization.Sort.SPECIES;
            }
            if (!ivs) minIV = 0;
            visibleSpecies.clear();
            var next = new ArrayList<EggOrganization.Entry>();
            if (tom.isTerminal()) {
                if (!tom.visit(items, false, (index, stack, count, x, y) -> add(next, index, stack, count))) {
                    discard();
                    return false;
                }
                network = new WeakReference<>(items);
            } else {
                for (var slot : menu.slots) {
                    if (!StorageSlotPolicy.includes(slot)) continue;
                    var stack = slot.getItem();
                    if (EggStackSafety.isEgg(stack)) add(next, slot.index, stack, stack.getCount());
                }
            }
            if (!entries.equals(next)) { entries = next; dirty = true; }
            stateId = menu.getStateId();
            refreshedAt = now;
        }
        if (dirty) {
            String needle = query.toLowerCase(Locale.ROOT).strip();
            var filtered = entries.stream().filter(e -> e.species().toLowerCase(Locale.ROOT).contains(needle))
                .filter(e -> rarity == 0 || e.kind() == KINDS[rarity-1])
                .filter(e -> minIV == 0 || (e.perfectIVs() != null && e.perfectIVs() >= minIV))
                .filter(e -> timerFilter == 0 || (e.ticks() != null && e.ticks() <= TIMER_LIMITS[timerFilter])).toList();
            var sorted = EggOrganization.sorted(filtered, sort);
            groups = grouped ? EggOrganization.groups(sorted) : EggOrganization.individual(sorted);
            total = EggOrganization.total(filtered);
            dirty = false;
        }
        return true;
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !open(screen)) return;
        if (!ClientEggs.supports(screen)) { close(); return; }
        var tom = TomTerminalAdapter.forMenu(screen.getMenu());
        boolean loaded = refresh(screen, tom);
        var font = Minecraft.getInstance().font;
        var g = event.getGuiGraphics();
        int w = screen.width, h = screen.height;
        int rows = Math.max(1,(h-100)/13);
        int pages = Math.max(1,(groups.size()+rows-1)/rows);
        page = Math.min(page,pages-1);
        g.pose().pushPose();
        try {
            g.pose().translate(0,0,500);
            g.fill(0,0,w,h,0xFF202028);
            g.drawCenteredString(font,(tom.isTerminal()?"Network Eggs | ":"Egg Organizer | ")+sort,w/2,10,0xFFFFFFFF);
            g.drawCenteredString(font,"Tab: sort | F: search | R: rarity | G: group | ← →: page",w/2,24,0xFFAAAAAA);
            String search = "Search: "+query+(searching?"_":"")+" | "+(rarity==0?"All":KINDS[rarity-1].name());
            g.drawCenteredString(font,font.plainSubstrByWidth(search,w-8),w/2,38,0xFFFFFFFF);
            g.drawCenteredString(font,(ivs?"I: IV "+(minIV==0?"Any":minIV+"+"):"")+
                (timers?"  T: Timer "+(timerFilter==0?"Any":TIMER_LIMITS[timerFilter]/1200+"m max"):""),w/2,52,0xFFAAAAAA);
            if (groups.isEmpty()) g.drawCenteredString(font, loaded ? "No matching eggs" :
                tom.supported() ? "Loading terminal" : "Unsupported terminal",w/2,78,0xFFAAAAAA);
            for (int i=page*rows; i<Math.min(groups.size(),(page+1)*rows); i++) {
                var group = groups.get(i);
                int color = EggSlotOverlay.color(group.key().kind());
                String label = group.key().species()+" | "+group.key().kind()+" | x"+group.count();
                Integer ticks = group.entries().getFirst().ticks();
                if (!grouped && ticks != null) label += " | "+EggReader.baseSeconds(ticks)+"s";
                g.drawCenteredString(font,font.plainSubstrByWidth(label,w-8),w/2,70+(i-page*rows)*13,color==0?0xFFFFFFFF:color);
            }
            if (loaded) g.drawCenteredString(font,"Eggs: "+total+" | "+(page+1)+"/"+pages,w/2,h-18,0xFFAAAAAA);
        } finally { g.pose().popPose(); }
    }
}
