package land.nimmerland.eggmanager;

import ludichat.cobbreeding.PokemonEgg;
import net.minecraft.world.item.ItemStack;

/** Advisory contract for optional inventory adapters, not a global mixin. */
public final class EggStackSafety {
    private EggStackSafety() {}
    public static boolean isEgg(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof PokemonEgg;
    }
    public static boolean mayMerge(ItemStack first, ItemStack second) {
        // Even identical eggs require verified multi-count incubation semantics.
        if (isEgg(first) || isEgg(second)) return false;
        return ItemStack.isSameItemSameComponents(first, second);
    }
    /** Compare egg multisets without modifying stacks; caller supplies stable before/after snapshots. */
    public static boolean preservesEggs(java.util.Collection<ItemStack> before, java.util.Collection<ItemStack> after) {
        var remaining = new java.util.ArrayList<ItemStack>();
        var quantities = new java.util.ArrayList<Long>();
        for (ItemStack stack : before) {
            if (!isEgg(stack)) continue;
            remaining.add(stack.copy());
            quantities.add((long) stack.getCount());
        }
        for (ItemStack stack : after) {
            if (!isEgg(stack)) continue;
            long needed = stack.getCount();
            for (int i=0; i<remaining.size() && needed>0; i++) {
                if (!ItemStack.isSameItemSameComponents(remaining.get(i),stack)) continue;
                long used = Math.min(needed, quantities.get(i));
                quantities.set(i, quantities.get(i)-used);
                needed -= used;
            }
            if (needed != 0) return false;
        }
        return quantities.stream().allMatch(n -> n == 0L);
    }
    public static boolean preservesStack(ItemStack before, ItemStack after) {
        return before.getCount() == after.getCount()
            && ItemStack.isSameItemSameComponents(before, after);
    }
}
