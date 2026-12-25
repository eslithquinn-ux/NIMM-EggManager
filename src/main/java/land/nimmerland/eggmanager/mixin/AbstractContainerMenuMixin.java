package land.nimmerland.eggmanager.mixin;

import land.nimmerland.eggmanager.EggTransfers;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shift-click. */
@Mixin(AbstractContainerMenu.class)
abstract class AbstractContainerMenuMixin {
    @Inject(method = "moveItemStackTo", at = @At("HEAD"), cancellable = true)
    private void nimm$pileUp(ItemStack stack, int start, int end, boolean reverse, CallbackInfoReturnable<Boolean> cir) {
        var menu = (AbstractContainerMenu) (Object) this;
        if (EggTransfers.intoSlots(stack, menu::getSlot, start, end, reverse)) {
            stack.setCount(0);
            cir.setReturnValue(true);
        }
    }
}
