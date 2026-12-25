package land.nimmerland.eggmanager;

import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.ItemStackedOnOtherEvent;

/** Clicking works like any normal stack: left puts all down, right puts one down or takes half. */
final class EggClicks {
    private EggClicks() {}

    static void onClick(ItemStackedOnOtherEvent event) {
        var cursor = event.getCarriedSlotAccess().get();
        var there = event.getSlot().getItem();
        if (!EggStacks.isEgg(cursor) && !EggStacks.isEgg(there)) return;
        if (event.getPlayer().level().isClientSide && ClientEggs.inCreativeMenu()) return;
        if (click(cursor, there, event.getSlot(), event.getClickAction(), event)) event.setCanceled(true);
    }

    private static boolean click(ItemStack cursor, ItemStack there, Slot slot, ClickAction action,
                                 ItemStackedOnOtherEvent event) {
        var player = event.getPlayer();
        SlotAccess hand = event.getCarriedSlotAccess();
        boolean right = action == ClickAction.SECONDARY;
        if (cursor.isEmpty()) {
            if (!right || !EggStacks.isPile(there) || there.getCount() != 1 || !slot.allowModification(player)) return false;
            var split = EggStacks.split(there, (EggStacks.eggs(there) + 1) / 2);
            slot.set(split.pile());
            hand.set(split.taken());
            return true;
        }
        if (there.isEmpty()) {
            if (!right || !EggStacks.isPile(cursor) || cursor.getCount() != 1 || !slot.mayPlace(cursor)) return false;
            var split = EggStacks.split(cursor, 1);
            slot.set(split.taken());
            hand.set(split.pile());
            return true;
        }
        if (!slot.allowModification(player) || !slot.mayPlace(cursor)
            || !EggStacks.sameKind(there, cursor, EggManager.toleranceTicks(), EggTransfers.kinds())) return false;
        var merge = EggStacks.merge(there, cursor, right ? 1 : Integer.MAX_VALUE, EggManager.maxEggs());
        if (merge == null) return false;
        slot.set(merge.pile());
        hand.set(merge.rest());
        return true;
    }
}
