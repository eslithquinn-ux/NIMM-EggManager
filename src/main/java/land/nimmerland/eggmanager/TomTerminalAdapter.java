package land.nimmerland.eggmanager;

import java.util.*;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;

public final class TomTerminalAdapter {
    private TomTerminalAdapter() {}
    public static boolean isTerminal(AbstractContainerMenu menu) {
        for (Class<?> c = menu.getClass(); c != null; c = c.getSuperclass())
            if (c.getName().equals("com.tom.storagemod.menu.StorageTerminalMenu")) return true;
        return false;
    }
    public static Optional<List<EggOrganization.Entry>> read(AbstractContainerMenu menu, Predicate<String> registered) {
        if (!isTerminal(menu)) return Optional.empty();
        try {
            if (!menu.getClass().getField("itemsLoaded").getBoolean(menu)) return Optional.empty();
            Object raw = menu.getClass().getField("itemListClient").get(menu);
            if (!(raw instanceof List<?> list)) return Optional.empty();
            var entries = new ArrayList<EggOrganization.Entry>();
            int index = 0;
            for (Object item : list) {
                if (item == null) continue;
                Object stack = item.getClass().getMethod("getStack").invoke(item);
                Object count = item.getClass().getMethod("getQuantity").invoke(item);
                if (!(stack instanceof ItemStack s) || !(count instanceof Number n) || n.longValue() <= 0) continue;
                int id = index++;
                EggReader.inspect(s,true).ifPresent(egg -> entries.add(EggOrganization.project(id,n.longValue(),egg,registered)));
            }
            return Optional.of(List.copyOf(entries));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            return Optional.empty();
        }
    }
}
