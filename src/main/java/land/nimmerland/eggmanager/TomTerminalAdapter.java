package land.nimmerland.eggmanager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Tom's Storage 2.4.2. No optional classes are loaded for other menus. */
final class TomTerminalAdapter {
    private static final String MENU = "com.tom.storagemod.menu.StorageTerminalMenu";
    private static final AtomicBoolean WARNED = new AtomicBoolean();
    private static final ClassValue<TomTerminalAdapter> TYPES = new ClassValue<>() {
        @Override protected TomTerminalAdapter computeValue(Class<?> type) {
            for (; type != null; type = type.getSuperclass()) {
                if (MENU.equals(type.getName())) return new TomTerminalAdapter(type);
            }
            return new TomTerminalAdapter(null);
        }
    };
    private record Api(Field loaded, Field items, Field slots, Field item, Field x, Field y,
                       Method stack, Method quantity) {
        static Api resolve(Class<?> menu) throws ReflectiveOperationException {
            var slot = Class.forName(MENU + "$SlotStorage", false, menu.getClassLoader());
            var item = slot.getField("stack");
            var terminalItem = item.getType();
            var api = new Api(menu.getField("itemsLoaded"), menu.getField("itemList"),
                menu.getField("storageSlotList"), item, slot.getField("xDisplayPosition"),
                slot.getField("yDisplayPosition"), terminalItem.getMethod("getStack"),
                terminalItem.getMethod("getQuantity"));
            if (api.loaded.getType() != boolean.class || api.items.getType() != List.class ||
                api.slots.getType() != List.class || api.x.getType() != int.class || api.y.getType() != int.class ||
                api.stack.getReturnType() != ItemStack.class || api.quantity.getReturnType() != long.class)
                throw new NoSuchMethodException("Unexpected terminal API");
            return api;
        }
    }

    private final boolean terminal;
    private Api api;

    private TomTerminalAdapter(Class<?> menu) {
        terminal = menu != null;
        if (terminal) {
            try {
                api = Api.resolve(menu);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
                disable(failure);
            }
        }
    }

    static TomTerminalAdapter forMenu(AbstractContainerMenu menu) { return forType(menu.getClass()); }
    static TomTerminalAdapter forType(Class<?> type) { return TYPES.get(type); }
    boolean isTerminal() { return terminal; }
    boolean supported() { return api != null; }

    private void disable(Throwable failure) {
        api = null;
        if (WARNED.compareAndSet(false, true))
            com.mojang.logging.LogUtils.getLogger().warn("Tom's egg view disabled. Incompatible terminal API ({})",
                failure.getClass().getSimpleName());
    }

    // The sync manager replaces itemList on each update. itemListClient can be frozen during noSort.
    List<?> items(AbstractContainerMenu menu, boolean visible) {
        try {
            if (api == null || !api.loaded.getBoolean(menu)) return null;
            return (List<?>) (visible ? api.slots : api.items).get(menu);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            disable(failure);
            return null;
        }
    }

    interface Visitor { void accept(int index, ItemStack stack, long count, int x, int y); }

    boolean visit(List<?> items, boolean visible, Visitor visitor) {
        if (api == null || items == null) return false;
        int index = -1;
        for (Object element : items) {
            index++;
            if (element == null) continue;
            ItemStack stack;
            long count;
            int x, y;
            try {
                var item = visible ? api.item.get(element) : element;
                if (item == null) continue;
                stack = (ItemStack) api.stack.invoke(item);
                if (stack == null || !EggStackSafety.isEgg(stack)) continue;
                count = (long) api.quantity.invoke(item);
                if (count <= 0) continue;
                x = visible ? api.x.getInt(element) : 0;
                y = visible ? api.y.getInt(element) : 0;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
                disable(failure);
                return false;
            }
            visitor.accept(index, stack, count, x, y);
        }
        return true;
    }
}
