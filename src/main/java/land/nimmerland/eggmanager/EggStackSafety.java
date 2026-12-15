package land.nimmerland.eggmanager;

import it.unimi.dsi.fastutil.objects.Object2LongOpenCustomHashMap;
import net.minecraft.world.item.ItemStackLinkedSet;
import java.util.Collection;
import java.util.function.Predicate;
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
    public static boolean preservesEggs(Collection<ItemStack> before, Collection<ItemStack> after) {
        return preservesQuantities(before, after, EggStackSafety::isEgg);
    }

    static boolean preservesQuantities(Collection<ItemStack> before, Collection<ItemStack> after,
                                       Predicate<ItemStack> include) {
        var remaining = new Object2LongOpenCustomHashMap<ItemStack>(ItemStackLinkedSet.TYPE_AND_TAG);
        for (var stack : before) {
            if (include.test(stack)) remaining.addTo(stack, stack.getCount());
        }
        for (var stack : after) {
            if (!include.test(stack)) continue;
            long previous = remaining.addTo(stack, -stack.getCount());
            if (previous < stack.getCount()) return false;
            if (previous == stack.getCount()) remaining.removeLong(stack);
        }
        return remaining.isEmpty();
    }
    public static boolean preservesStack(ItemStack before, ItemStack after) {
        return before.getCount() == after.getCount()
            && ItemStack.isSameItemSameComponents(before, after);
    }
}
