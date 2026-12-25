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
    @Shadow private NetworkInventory itemCache;
    @Shadow private Map<StoredItemStack, TerminalItemStack> items;
    @Shadow private int sort;
    @Unique private final TomsEggs nimm$eggs = new TomsEggs();

    @Inject(require = 0, at = @At("HEAD"), cancellable = true,
        method = "pushStack(Lcom/tom/storagemod/inventory/StoredItemStack;)Lcom/tom/storagemod/inventory/StoredItemStack;")
    private void nimm$pileUp(StoredItemStack stack, CallbackInfoReturnable<StoredItemStack> cir) {
        if ((Object) this instanceof TomsEggs.Moving || stack == null || !EggStacks.isEgg(stack.getStack()) || stack.getQuantity() != 1) return;
        var here = (BlockEntity) (Object) this;
        var left = nimm$eggs.push(itemCache.getAccess(here.getLevel(), here.getBlockPos()), items.keySet(),
            stack.getActualStack(), here.getLevel().getGameTime(),
            egg -> ((StorageTerminalBlockEntity) here).dropItem(egg));
        if (left != null) cir.setReturnValue(left.isEmpty() ? null : new StoredItemStack(left));
    }

    @Inject(require = 0, method = "setSorting", at = @At("HEAD"))
    private void nimm$sort(int order, CallbackInfo ci) {
        if ((Object) this instanceof TomsEggs.Moving || !TomsEggs.sortsAnew(sort, order)) return;
        var here = (BlockEntity) (Object) this;
        if (here.getLevel() == null || here.getLevel().isClientSide) return;
        var network = itemCache.getAccess(here.getLevel(), here.getBlockPos());
        nimm$eggs.sort(network.getPlatformHandler(), network::pushStack, here.getLevel().getGameTime(),
            egg -> ((StorageTerminalBlockEntity) here).dropItem(egg));
    }
}
