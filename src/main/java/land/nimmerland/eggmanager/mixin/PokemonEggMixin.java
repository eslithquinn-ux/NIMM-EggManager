package land.nimmerland.eggmanager.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import land.nimmerland.eggmanager.EggStacks;
import ludichat.cobbreeding.PokemonEgg;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** After hatching, the next egg of the pile comes up. It hatches when its own time is up. */
@Mixin(PokemonEgg.class)
abstract class PokemonEggMixin {
    @WrapOperation(method = "inventoryTick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private void nimm$nextEgg(ItemStack stack, int amount, Operation<Void> shrink) {
        if (!EggStacks.next(stack)) shrink.call(stack, amount);
    }
}
