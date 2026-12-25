package land.nimmerland.eggmanager.mixin;

import land.nimmerland.eggmanager.EggStacks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cobbreeding eggs work in cakes and furnaces. A pile must not vanish as one ingredient. */
@Mixin(Ingredient.class)
abstract class IngredientMixin {
    @Inject(method = "test(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true)
    private void nimm$refusePiles(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && stack != null && EggStacks.isPile(stack)) cir.setReturnValue(false);
    }
}
