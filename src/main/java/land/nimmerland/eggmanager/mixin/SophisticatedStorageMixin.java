package land.nimmerland.eggmanager.mixin;

import land.nimmerland.eggmanager.EggTransfers;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Items put into a backpack or storage without a chosen slot, for example by a pickup upgrade. */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler", remap = false)
abstract class SophisticatedStorageMixin {
    @Inject(require = 0, at = @At("HEAD"), cancellable = true,
        method = "insertItem(Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;")
    private void nimm$pileUp(ItemStack stack, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        if (EggTransfers.intoHandler((IItemHandlerModifiable) this, stack, simulate)) cir.setReturnValue(ItemStack.EMPTY);
    }
}
