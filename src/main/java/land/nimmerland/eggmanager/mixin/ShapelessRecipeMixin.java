package land.nimmerland.eggmanager.mixin;

import land.nimmerland.eggmanager.EggStacks;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shapeless recipes compare item types without asking the ingredient. */
@Mixin(ShapelessRecipe.class)
abstract class ShapelessRecipeMixin {
    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z",
        at = @At("RETURN"), cancellable = true)
    private void nimm$refusePiles(CraftingInput input, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;
        for (var stack : input.items()) {
            if (EggStacks.isPile(stack)) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
