package land.nimmerland.eggmanager.mixin;

import java.util.List;
import land.nimmerland.eggmanager.EggTransfers;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sort and move-all buttons that Sophisticated Inventory Interactions adds to other screens. */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedinventoryinteractions.common.actions.ContainerActionExecutor", remap = false)
abstract class SophisticatedInteractionsMixin {
    @ModifyVariable(require = 0, method = "mergeAndSortStacks", at = @At("HEAD"), argsOnly = true)
    private List<ItemStack> nimm$pileUp(List<ItemStack> stacks) { return EggTransfers.compact(stacks); }

    @Inject(require = 0, method = "moveStackToTargets", at = @At("HEAD"), cancellable = true)
    private void nimm$moveToPile(Slot source, ItemStack stack, AbstractContainerMenu menu, List<Integer> targets,
                                 CallbackInfoReturnable<Boolean> cir) {
        if (EggTransfers.intoSlots(stack, i -> menu.getSlot(targets.get(i)), 0, targets.size(), false)) {
            source.set(ItemStack.EMPTY);
            cir.setReturnValue(true);
        }
    }
}
