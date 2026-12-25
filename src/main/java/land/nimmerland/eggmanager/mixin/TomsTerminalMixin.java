package land.nimmerland.eggmanager.mixin;

import com.tom.storagemod.inventory.NetworkInventory;
import com.tom.storagemod.inventory.StoredItemStack;
import com.tom.storagemod.block.entity.StorageTerminalBlockEntity;
import com.tom.storagemod.inventory.TerminalItemStack;
import java.util.Map;
import land.nimmerland.eggmanager.EggStacks;
import land.nimmerland.eggmanager.TomsEggs;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Putting eggs into a Tom's Simple Storage terminal, and its sort button. */
@Pseudo
@Mixin(targets = "com.tom.storagemod.block.entity.StorageTerminalBlockEntity", remap = false)
abstract class TomsTerminalMixin {
    /** The bits of the setting that say how to sort. The one left out hides empty entries. */
    @Unique private static final int NIMM$ORDER = 0x1FF;

    @Shadow private NetworkInventory itemCache;
    @Shadow private Map<StoredItemStack, TerminalItemStack> items;
    @Shadow private int sort;
    @Unique private final TomsEggs nimm$eggs = new TomsEggs();

    @Inject(require = 0, at = @At("HEAD"), cancellable = true,
        method = "pushStack(Lcom/tom/storagemod/inventory/StoredItemStack;)Lcom/tom/storagemod/inventory/StoredItemStack;")
    private void nimm$pileUp(StoredItemStack stack, CallbackInfoReturnable<StoredItemStack> cir) {
        if (stack == null || !EggStacks.isEgg(stack.getStack()) || stack.getQuantity() != 1) return;
        var here = (BlockEntity) (Object) this;
        var left = nimm$eggs.push(itemCache.getAccess(here.getLevel(), here.getBlockPos()), items.keySet(),
            stack.getActualStack(), here.getLevel().getGameTime(),
            egg -> ((StorageTerminalBlockEntity) here).dropItem(egg));
        if (left != null) cir.setReturnValue(left.isEmpty() ? null : new StoredItemStack(left));
    }

    @Inject(require = 0, method = "setSorting", at = @At("HEAD"))
    private void nimm$sort(int order, CallbackInfo ci) {
        if (((order ^ sort) & NIMM$ORDER) == 0) return;
        var here = (BlockEntity) (Object) this;
        if (here.getLevel() == null || here.getLevel().isClientSide) return;
        nimm$eggs.sort(itemCache.getAccess(here.getLevel(), here.getBlockPos()), here.getLevel().getGameTime(),
            egg -> ((StorageTerminalBlockEntity) here).dropItem(egg));
    }
}
