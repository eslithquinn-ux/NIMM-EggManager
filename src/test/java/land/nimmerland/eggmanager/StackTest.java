package land.nimmerland.eggmanager;

import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StackTest {
    @BeforeAll static void bootstrapRegistries() {
        // Vanilla registry bootstrap in the test JVM, without starting a game or server.
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test void preservesComponentsAndCount() {
        var original = new ItemStack(Items.EGG, 2);
        var copy = original.copy();
        assertTrue(EggStackSafety.preservesStack(original, copy));
        copy.set(DataComponents.CUSTOM_NAME,Component.literal("changed"));
        assertFalse(EggStackSafety.preservesStack(original, copy));
        assertFalse(EggStackSafety.preservesStack(original, original.copyWithCount(1)));
    }

    private boolean conserved(List<ItemStack> before, List<ItemStack> after) {
        return EggStackSafety.preservesQuantities(before, after, stack -> stack.is(Items.EGG));
    }

    @Test void componentQuantitiesAreConservedAcrossReorderingAndSplits() {
        var first = new ItemStack(Items.EGG);
        first.set(DataComponents.CUSTOM_NAME, Component.literal("one"));
        var second = first.copy();
        second.set(DataComponents.CUSTOM_NAME, Component.literal("two"));
        assertFalse(EggStackSafety.mayMerge(first, second));
        assertTrue(conserved(List.of(first.copyWithCount(2)), List.of(first, first.copy())));
        var before = List.of(first, second, first.copy());
        assertTrue(conserved(before, List.of(second.copy(), first.copy(), first.copy())));
        assertFalse(conserved(before, List.of(first, second)));
        assertFalse(conserved(before, List.of(first, second, first, first)));
        assertFalse(conserved(before, List.of(second, second, first)));
        assertEquals(1, first.getCount());
        assertEquals("one",first.get(DataComponents.CUSTOM_NAME).getString());
    }
}
