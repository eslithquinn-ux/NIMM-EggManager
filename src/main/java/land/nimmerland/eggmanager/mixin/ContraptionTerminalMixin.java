package land.nimmerland.eggmanager.mixin;

import com.tom.createterminal.menu.ITerminal;
import com.tom.storagemod.block.entity.StorageTerminalBlockEntity;
import com.tom.storagemod.inventory.StoredItemStack;
import land.nimmerland.eggmanager.EggStacks;
import land.nimmerland.eggmanager.EggTransfers;
import land.nimmerland.eggmanager.TomsEggs;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The same terminals on a moving Create contraption, where they use the storage on board. */
@Pseudo
@Mixin(targets = {"com.tom.createterminal.behaviour.StorageTerminalInstance",
    "com.tom.createterminal.behaviour.CraftingTerminalInstance"}, remap = false)
abstract class ContraptionTerminalMixin implements TomsEggs.Moving {
    @Unique private final TomsEggs nimm$onBoard = new TomsEggs();

    @Unique private CombinedInvWrapper nimm$slots() {
        return ((ITerminal) this).getContraption().getContraption().getStorage().getAllItems();
    }

    @Inject(require = 0, at = @At("HEAD"), cancellable = true,
        method = "pushStack(Lcom/tom/storagemod/inventory/StoredItemStack;)Lcom/tom/storagemod/inventory/StoredItemStack;")
    private void nimm$pileUp(StoredItemStack stack, CallbackInfoReturnable<StoredItemStack> cir) {
        if (stack == null || !EggStacks.isEgg(stack.getStack()) || stack.getQuantity() != 1) return;
        var slots = nimm$slots();
        if (slots != null && EggTransfers.intoHandler(slots, stack.getActualStack(), false)) cir.setReturnValue(null);
    }

    @Inject(require = 0, method = "setSorting", at = @At("HEAD"))
    private void nimm$sort(int order, CallbackInfo ci) {
        var terminal = (ITerminal) this;
        var level = terminal.getLevel0();
        if (level == null || level.isClientSide
            || !TomsEggs.sortsAnew(((StorageTerminalBlockEntity) terminal).getSorting(), order)) return;
        var slots = nimm$slots();
        if (slots != null) nimm$onBoard.sort(slots, egg -> ItemHandlerHelper.insertItemStacked(slots, egg, false),
            level.getGameTime(), terminal::dropItem);
    }
}
