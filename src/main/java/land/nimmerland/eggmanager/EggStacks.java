package land.nimmerland.eggmanager;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import ludichat.cobbreeding.PokemonEgg;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;

/**
 * Puts eggs on one pile and takes them off again. Nothing here changes a stack it was given: callers
 * get new stacks and write them back, so a slot always sees a proper change.
 */
public final class EggStacks {
    private EggStacks() {}

    /** The first egg of the pile to keep, and what did not fit (empty if everything did). */
    record Merge(ItemStack pile, ItemStack rest) {}
    record Split(ItemStack pile, ItemStack taken) {}

    public static boolean isEgg(ItemStack stack) {
        return stack.getItem() instanceof PokemonEgg && !stack.isEmpty();
    }

    static StackedEggs under(ItemStack egg) {
        return egg.getOrDefault(EggManager.STACKED_EGGS.get(), StackedEggs.NONE);
    }

    public static boolean isPile(ItemStack stack) {
        return stack.getItem() instanceof PokemonEgg && under(stack).size() > 0;
    }

    /** Eggs in one item of this stack. */
    static int eggs(ItemStack egg) { return 1 + under(egg).size(); }

    static StackedEggs.Entry entry(ItemStack egg) {
        var c = PokemonEgg.Companion;
        return new StackedEggs.Entry(Optional.ofNullable(egg.get(c.getEGG_INFO())),
            Optional.ofNullable(egg.get(c.getPOKEMON_PROPERTIES())));
    }

    /** All eggs of the pile, the next one to hatch first. */
    static List<StackedEggs.Entry> entries(ItemStack egg) {
        var under = under(egg).eggs();
        var all = new ArrayList<StackedEggs.Entry>(under.size() + 1);
        all.add(entry(egg));
        all.addAll(under);
        return all;
    }

    private static ItemStack with(ItemStack like, List<StackedEggs.Entry> eggs, Integer timer) {
        if (eggs.isEmpty()) return ItemStack.EMPTY;
        var c = PokemonEgg.Companion;
        var result = like.copyWithCount(1);
        set(result, c.getEGG_INFO(), eggs.getFirst().info().orElse(null));
        set(result, c.getPOKEMON_PROPERTIES(), eggs.getFirst().properties().orElse(null));
        set(result, EggManager.STACKED_EGGS.get(),
            eggs.size() == 1 ? null : new StackedEggs(eggs.subList(1, eggs.size())));
        if (timer != null) result.set(c.getTIMER(), timer);
        return result;
    }

    private static <T> void set(ItemStack stack, DataComponentType<T> type, T value) {
        if (value == null) stack.remove(type);
        else stack.set(type, value);
    }

    static int timer(ItemStack egg) {
        return egg.getOrDefault(PokemonEgg.Companion.getTIMER(), PokemonEgg.DEFAULT_TIMER);
    }

    /** Same species, form, rarity and (nearly) the same timer. Unreadable or altered eggs never match. */
    static boolean sameKind(ItemStack a, ItemStack b, int toleranceTicks,
                            Function<StackedEggs.Entry, EggReader.Kind> kinds) {
        if (a == b || !isEgg(a) || !isEgg(b) || a.getItem() != b.getItem()) return false;
        // Storage upgrades can hold several identical eggs in a slot. Those are already stacked.
        if (a.getCount() != 1 || b.getCount() != 1) return false;
        var c = PokemonEgg.Companion;
        String name = a.get(c.getNAME());
        if (name == null || !name.equals(b.get(c.getNAME()))) return false;
        if (!java.util.Objects.equals(a.get(c.getVERSION()), b.get(c.getVERSION()))) return false;
        if (Math.abs((long) timer(a) - timer(b)) > toleranceTicks) return false;
        if (!onlyEggData(a) || !onlyEggData(b)) return false;
        var kind = kinds.apply(entry(a));
        return kind != null && kind == kinds.apply(entry(b));
    }

    /** A renamed or otherwise marked egg stays on its own, or its mark would be lost. */
    private static boolean onlyEggData(ItemStack egg) {
        var c = PokemonEgg.Companion;
        var known = Set.<DataComponentType<?>>of(c.getNAME(), c.getTIMER(), c.getSECOND(), c.getEGG_INFO(),
            c.getPOKEMON_PROPERTIES(), c.getVERSION(), EggManager.STACKED_EGGS.get());
        for (var changed : egg.getComponentsPatch().entrySet())
            if (!known.contains(changed.getKey())) return false;
        return true;
    }

    /**
     * Moves up to {@code amount} eggs onto the pile. The caller has checked {@link #sameKind}.
     * The longer timer counts, so stacking never speeds up hatching.
     */
    static Merge merge(ItemStack pile, ItemStack from, int amount, int limit) {
        var target = entries(pile);
        var source = entries(from);
        int moved = Math.min(Math.min(amount, source.size()), limit - target.size());
        if (moved <= 0) return null;
        // Take from the end, so the next egg to hatch stays the same on the pile left behind.
        int keep = source.size() - moved;
        target.addAll(source.subList(keep, source.size()));
        return new Merge(with(pile, target, Math.max(timer(pile), timer(from))),
            with(from, source.subList(0, keep), null));
    }

    static Split split(ItemStack pile, int amount) {
        var eggs = entries(pile);
        int keep = eggs.size() - Math.max(0, Math.min(amount, eggs.size()));
        return new Split(with(pile, eggs.subList(0, keep), null), with(pile, eggs.subList(keep, eggs.size()), null));
    }

    /** The first egg is gone (hatched). Brings up the next one in place; false if there is none. */
    public static boolean next(ItemStack pile) {
        if (pile.getCount() != 1) return false;
        var under = under(pile).eggs();
        if (under.isEmpty()) return false;
        var c = PokemonEgg.Companion;
        set(pile, c.getEGG_INFO(), under.getFirst().info().orElse(null));
        set(pile, c.getPOKEMON_PROPERTIES(), under.getFirst().properties().orElse(null));
        set(pile, EggManager.STACKED_EGGS.get(),
            under.size() == 1 ? null : new StackedEggs(under.subList(1, under.size())));
        return true;
    }

    /** Piles up everything that belongs together. Returns a new list that is never longer. */
    static List<ItemStack> compact(List<ItemStack> stacks, int toleranceTicks, int limit,
                                   Function<StackedEggs.Entry, EggReader.Kind> kinds) {
        var result = new ArrayList<ItemStack>(stacks.size());
        for (var stack : stacks) {
            var left = stack;
            if (isEgg(stack) && stack.getCount() == 1) {
                for (int i = 0; i < result.size() && !left.isEmpty(); i++) {
                    var pile = result.get(i);
                    if (pile.getItem() != left.getItem() || eggs(pile) >= limit
                        || !sameKind(pile, left, toleranceTicks, kinds)) continue;
                    var merge = merge(pile, left, Integer.MAX_VALUE, limit);
                    if (merge == null) continue;
                    result.set(i, merge.pile());
                    left = merge.rest();
                }
            }
            if (!left.isEmpty()) result.add(left);
        }
        return result;
    }
}
