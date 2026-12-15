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
    public static boolean preservesStack(ItemStack before, ItemStack after) {
        return before.getCount() == after.getCount()
            && ItemStack.isSameItemSameComponents(before, after);
    }
}
