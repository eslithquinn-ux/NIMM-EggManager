package land.nimmerland.eggmanager.mixin;

import land.nimmerland.eggmanager.EggTransfers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.p3pp3rf1y.sophisticatedcore.inventory.FilteredItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The two "move all" buttons of Sophisticated Backpacks and Storage, and emptying a backpack into a chest. */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper", remap = false)
abstract class SophisticatedHelperMixin {
    @Inject(require = 0, at = @At("HEAD"), cancellable = true,
        method = "insertIntoInventory(Lnet/minecraft/world/item/ItemStack;Lnet/neoforged/neoforge/items/IItemHandler;Z)Lnet/minecraft/world/item/ItemStack;")
    private static void nimm$pileUp(ItemStack stack, IItemHandler target, boolean simulate,
                                    CallbackInfoReturnable<ItemStack> cir) {
        // A filter comes back here with the inventory behind it once the item has passed.
        if (target instanceof IItemHandlerModifiable slots && !(target instanceof FilteredItemHandler<?>)
            && EggTransfers.intoHandler(slots, stack, simulate)) cir.setReturnValue(ItemStack.EMPTY);
    }

    @Inject(require = 0, at = @At("HEAD"), cancellable = true,
        method = "mergeIntoPlayerInventory(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;I)Lnet/minecraft/world/item/ItemStack;")
    private static void nimm$pileUpInPlayer(Player player, ItemStack stack, int start,
                                            CallbackInfoReturnable<ItemStack> cir) {
        if (EggTransfers.joinInventory(player.getInventory(), stack, start)) cir.setReturnValue(ItemStack.EMPTY);
    }
}
