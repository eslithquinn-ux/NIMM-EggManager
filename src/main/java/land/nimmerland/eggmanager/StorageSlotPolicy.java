package land.nimmerland.eggmanager;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.player.Inventory;

public final class StorageSlotPolicy {
    private StorageSlotPolicy() {}
    public static boolean includes(Slot slot) {
        if (!slot.isActive() || !slot.hasItem()) return false;
        for (Class<?> type = slot.getClass(); type != null; type = type.getSuperclass()) {
            String name = type.getName();
            if (name.startsWith("net.p3pp3rf1y.sophisticated")) {
                return name.equals("net.p3pp3rf1y.sophisticatedcore.common.gui.StorageInventorySlot");
            }
            if (name.startsWith("com.tom.storagemod.") &&
                (name.contains("FilterSlot") || name.contains("PhantomSlot") || name.contains("FakeSlot"))) return false;
        }
        return true;
    }
}
