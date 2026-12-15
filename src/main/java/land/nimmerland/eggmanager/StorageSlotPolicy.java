package land.nimmerland.eggmanager;

import net.minecraft.world.inventory.Slot;

public final class StorageSlotPolicy {
    private StorageSlotPolicy() {}
    public static boolean includes(Slot slot) {
        if (!slot.isActive() || !slot.hasItem()) return false;
        for (Class<?> type = slot.getClass(); type != null; type = type.getSuperclass()) {
            String name = type.getName();
            if (name.startsWith("net.p3pp3rf1y.sophisticated")) {
                if (name.contains("ViewOnly") || name.contains("Dummy") || name.contains("Filter") || name.contains("Upgrade")) return false;
                if (name.equals("net.p3pp3rf1y.sophisticatedcore.common.gui.StorageInventorySlot")) return true;
                if (type == slot.getClass()) continue;
                if (name.endsWith("SlotSuppliedHandler")) return false;
            }
            if (name.startsWith("com.tom.storagemod.") &&
                (name.contains("FilterSlot") || name.contains("PhantomSlot") || name.contains("FakeSlot"))) return false;
        }
        return !slot.getClass().getName().startsWith("net.p3pp3rf1y.sophisticated");
    }
    public static boolean visible(Slot slot, int width, int height) {
        return slot.x >= 0 && slot.y >= 0 && slot.x <= width - 16 && slot.y <= height - 16;
    }
}
