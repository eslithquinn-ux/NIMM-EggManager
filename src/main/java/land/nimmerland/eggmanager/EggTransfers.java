package land.nimmerland.eggmanager;

import java.util.List;
import java.util.function.Function;
import java.util.function.IntFunction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.util.thread.EffectiveSide;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/** Entry points for the mixins: whole eggs or piles that are being moved look for a pile first. */
public final class EggTransfers {
    private EggTransfers() {}

    /** The client only knows a rarity after the server told it. Until then it waits for the server. */
    static Function<StackedEggs.Entry, EggReader.Kind> kinds() {
        return EffectiveSide.get().isClient() ? ClientEggs::kind : EggReader::serverKind;
    }

    /** Both on one pile, or null if they don't belong together or don't fit completely. */
    static ItemStack joined(ItemStack pile, ItemStack moving) {
        int limit = EggManager.maxEggs();
        // All or nothing: a caller must never have to deal with a half moved item.
        if (!EggStacks.isEgg(pile) || EggStacks.eggs(pile) + EggStacks.eggs(moving) > limit
            || !EggStacks.sameKind(pile, moving, kinds())) return null;
        var merge = EggStacks.merge(pile, moving, Integer.MAX_VALUE, limit);
        return merge != null && merge.rest().isEmpty() ? merge.pile() : null;
    }

    /** Puts the whole item onto a pile in one of the slots. The caller then removes the source. */
    public static boolean intoSlots(ItemStack moving, IntFunction<Slot> slots, int start, int end, boolean reverse) {
        if (!EggStacks.isEgg(moving) || moving.getCount() != 1) return false;
        for (int n = 0; n < end - start; n++) {
            var slot = slots.apply(reverse ? end - 1 - n : start + n);
            if (slot == null || !slot.hasItem() || slot.getItem() == moving || !slot.mayPlace(moving)) continue;
            var pile = joined(slot.getItem(), moving);
            if (pile == null) continue;
            slot.set(pile);
            slot.setChanged();
            return true;
        }
        return false;
    }

    /** Picked up, or handed out by a pasture or a command. */
    public static boolean intoInventory(Inventory inventory, ItemStack moving) {
        if (!joinInventory(inventory, moving, 0)) return false;
        moving.setCount(0);
        return true;
    }

    /** Like {@link #intoInventory}, but the caller removes the source. */
    public static boolean joinInventory(Inventory inventory, ItemStack moving, int start) {
        if (!EggStacks.isEgg(moving) || moving.getCount() != 1 || inventory.player.level().isClientSide) return false;
        for (int i = start; i < inventory.items.size(); i++) {
            var pile = joined(inventory.items.get(i), moving);
            if (pile == null) continue;
            inventory.setItem(i, pile);
            return true;
        }
        return false;
    }

    /** For mods that move items between storages. The caller removes the source. */
    public static boolean intoHandler(IItemHandlerModifiable handler, ItemStack moving, boolean simulate) {
        if (!EggStacks.isEgg(moving) || moving.getCount() != 1) return false;
        for (int i = 0; i < handler.getSlots(); i++) {
            var pile = joined(handler.getStackInSlot(i), moving);
            if (pile == null || !handler.isItemValid(i, pile)) continue;
            if (!simulate) handler.setStackInSlot(i, pile);
            return true;
        }
        return false;
    }

    /** For sort buttons. */
    public static List<ItemStack> compact(List<ItemStack> stacks) {
        int limit = EggManager.maxEggs(), eggs = 0;
        for (var stack : stacks) if (EggStacks.isEgg(stack)) eggs++;
        if (limit < 2 || eggs < 2) return stacks;
        return EggStacks.compact(stacks, limit, kinds());
    }
}
