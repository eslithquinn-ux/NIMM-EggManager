package land.nimmerland.eggmanager.mixin;

import land.nimmerland.eggmanager.EggTransfers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * "Move only what the inventory already holds". No two eggs are equal to that button, so eggs with a
 * matching pile in the inventory are moved here.
 */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.network.TransferItemsPayload", remap = false)
abstract class SophisticatedTransferMixin {
    @Inject(require = 0, method = "mergeToPlayersInventoryFiltered", at = @At("HEAD"))
    private static void nimm$pileUp(Player player, IStorageWrapper storage, CallbackInfo ci) {
        var slots = storage.getInventoryHandler();
        for (int i = 0; i < slots.getSlots(); i++)
            if (EggTransfers.joinInventory(player.getInventory(), slots.getStackInSlot(i), 0))
                slots.setStackInSlot(i, ItemStack.EMPTY);
    }
}
