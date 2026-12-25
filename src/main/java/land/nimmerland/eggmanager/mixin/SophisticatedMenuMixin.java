package land.nimmerland.eggmanager.mixin;

import land.nimmerland.eggmanager.EggTransfers;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shift-click in Sophisticated Backpacks and Storage. The caller empties the source slot. */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase", remap = false)
abstract class SophisticatedMenuMixin {
    @Inject(require = 0, at = @At("HEAD"), cancellable = true,
        method = "mergeItemStack(Lnet/minecraft/world/item/ItemStack;IIZZZ)Lnet/minecraft/world/item/ItemStack;")
    private void nimm$pileUp(ItemStack stack, int start, int end, boolean reverse, boolean maxFromSource,
                             boolean overflow, CallbackInfoReturnable<ItemStack> cir) {
        var menu = (AbstractContainerMenu) (Object) this;
        if (EggTransfers.intoSlots(stack, menu::getSlot, start, end, reverse)) cir.setReturnValue(ItemStack.EMPTY);
    }
}
