package land.nimmerland.eggmanager;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AdapterTest {
    private static Class<?> load(String name) throws Exception {
        return Class.forName(name, false, AdapterTest.class.getClassLoader());
    }

    @Test void tom() throws Exception {
        var adapter = TomTerminalAdapter.forType(load("com.tom.storagemod.menu.StorageTerminalMenu"));
        assertTrue(adapter.isTerminal());
        assertTrue(adapter.supported());
        assertFalse(StorageSlotPolicy.includesType(load("com.tom.storagemod.menu.slot.PhantomSlot")));
        assertFalse(StorageSlotPolicy.includesType(load("com.tom.storagemod.menu.slot.ItemFilterSlot")));
        assertFalse(StorageSlotPolicy.includesType(load("com.tom.storagemod.screen.AbstractStorageTerminalScreen$FakeSlot")));
    }

    @Test void sophisticated() throws Exception {
        String prefix = "net.p3pp3rf1y.sophisticated";
        String core = prefix + "core.common.gui.";
        Class<?> menu = load(core+"StorageContainerMenuBase");
        assertTrue(menu.isAssignableFrom(load(prefix+"storage.common.gui.StorageContainerMenu")));
        assertTrue(menu.isAssignableFrom(load(prefix+"backpacks.common.gui.BackpackContainer")));
        assertTrue(StorageSlotPolicy.includesType(load(core+"StorageContainerMenuBase$1")));
        assertFalse(StorageSlotPolicy.includesType(load(core+"SettingsContainerMenu$ViewOnlyStorageInventorySlot")));
        assertFalse(StorageSlotPolicy.includesType(load(core+"StorageContainerMenuBase$StorageUpgradeSlot")));
        assertFalse(StorageSlotPolicy.includesType(load(prefix+"core.upgrades.FilterLogicContainer$FilterLogicSlot")));
    }
}
