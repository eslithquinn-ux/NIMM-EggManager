package land.nimmerland.eggmanager.mixin;

import java.util.Objects;
import land.nimmerland.eggmanager.EggManager;
import ludichat.cobbreeding.EggUtilities;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cobbreeding treats eggs as unchanged if the first egg is. Without this, changes to a pile never reach the client. */
@Mixin(value = EggUtilities.class, remap = false)
abstract class EggUtilitiesMixin {
    @Inject(method = "areSameEgg", at = @At("RETURN"), cancellable = true)
    private static void nimm$comparePiles(ItemStack a, ItemStack b, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()
            && !Objects.equals(a.get(EggManager.STACKED_EGGS.get()), b.get(EggManager.STACKED_EGGS.get())))
            cir.setReturnValue(false);
    }
}
