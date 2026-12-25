package land.nimmerland.eggmanager.mixin;

import land.nimmerland.eggmanager.EggTransfers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
abstract class InventoryMixin {
    @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void nimm$pileUp(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (EggTransfers.intoInventory((Inventory) (Object) this, stack)) cir.setReturnValue(true);
    }
}
