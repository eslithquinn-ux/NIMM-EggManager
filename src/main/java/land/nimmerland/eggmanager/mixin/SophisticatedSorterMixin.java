package land.nimmerland.eggmanager.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import land.nimmerland.eggmanager.EggStacks;
import land.nimmerland.eggmanager.EggTransfers;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.inventory.ItemStackKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Sort button of Sophisticated Backpacks and Storage. Optional: skipped if the mod is missing. */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.util.InventorySorter", remap = false)
abstract class SophisticatedSorterMixin {
    @ModifyExpressionValue(require = 0, at = @At(value = "INVOKE", target =
        "Lnet/p3pp3rf1y/sophisticatedcore/util/InventoryHelper;getCompactedStacks(Lnet/neoforged/neoforge/items/IItemHandler;Ljava/util/Set;Z)Ljava/util/Map;"),
        method = "sortHandler(Lnet/neoforged/neoforge/items/IItemHandlerModifiable;Ljava/util/Comparator;Ljava/util/Set;Ljava/util/Set;Ljava/util/function/BiPredicate;)V")
    private static Map<ItemStackKey, Integer> nimm$pileUp(Map<ItemStackKey, Integer> stacks) {
        // Only single eggs. A storage upgrade may hold many identical ones in one slot, and piling those
        // up could need more slots than before.
        var eggs = new ArrayList<ItemStack>();
        for (var entry : stacks.entrySet())
            if (entry.getValue() == 1 && EggStacks.isEgg(entry.getKey().getStack())) eggs.add(entry.getKey().getStack());
        if (eggs.size() < 2) return stacks;
        var piles = EggTransfers.compact(eggs);
        if (piles.size() == eggs.size()) return stacks;
        var result = new HashMap<>(stacks);
        for (var egg : eggs) result.remove(ItemStackKey.of(egg));
        for (var pile : piles) result.merge(ItemStackKey.of(pile), 1, Integer::sum);
        return result;
    }
}
