package land.nimmerland.eggmanager;

import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.MerchantResultSlot;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.ResultContainer;

public final class StorageSlotPolicy {
    private StorageSlotPolicy() {}
    private static final ClassValue<Boolean> INCLUDED = new ClassValue<>() {
        @Override protected Boolean computeValue(Class<?> type) {
            boolean sophisticated = false;
            for (; type != null; type = type.getSuperclass()) {
                String name = type.getName();
                if (name.startsWith("net.p3pp3rf1y.sophisticated")) {
                    sophisticated = true;
                    if (name.contains("ViewOnly") || name.contains("Dummy") || name.contains("Filter")
                        || name.contains("Upgrade")) return false;
                    if (name.equals("net.p3pp3rf1y.sophisticatedcore.common.gui.StorageInventorySlot")) return true;
                }
                if (name.startsWith("com.tom.storagemod.") &&
                    (name.contains("FilterSlot") || name.contains("PhantomSlot") || name.contains("FakeSlot"))) return false;
            }
            return !sophisticated;
        }
    };

    static boolean includesType(Class<?> type) { return INCLUDED.get(type); }

    static boolean includes(Slot slot) {
        return slot.isActive() && !(slot instanceof ResultSlot || slot instanceof MerchantResultSlot
            || slot instanceof FurnaceResultSlot || slot.container instanceof ResultContainer) && includesType(slot.getClass());
    }

    static boolean visible(int x, int y, int left, int top, int width, int height, int screenWidth, int screenHeight) {
        return x >= 0 && y >= 0 && x <= width - 16 && y <= height - 16 &&
            x + left >= 0 && y + top >= 0 && x + left <= screenWidth - 16 && y + top <= screenHeight - 16;
    }
}
