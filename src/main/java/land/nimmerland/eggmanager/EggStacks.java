package land.nimmerland.eggmanager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import ludichat.cobbreeding.PokemonEgg;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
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

    /** An egg and the ticks it still needs. */
    record Timed(StackedEggs.Entry egg, int timer) {}

    /** All eggs of the pile, the next one to hatch first. */
    static List<Timed> timed(ItemStack egg) {
        var under = under(egg).eggs();
        int first = timer(egg);
        var all = new ArrayList<Timed>(under.size() + 1);
        all.add(new Timed(entry(egg), first));
        for (var next : under) all.add(new Timed(next.egg(), first + next.later()));
        return all;
    }

    static List<StackedEggs.Entry> entries(ItemStack egg) { return timed(egg).stream().map(Timed::egg).toList(); }

    /** One item holding these eggs. The one with the lowest timer comes up. */
    private static ItemStack with(ItemStack like, List<Timed> eggs) {
        if (eggs.isEmpty()) return ItemStack.EMPTY;
        var sorted = new ArrayList<>(eggs);
        sorted.sort(Comparator.comparingInt(Timed::timer));
        var first = sorted.getFirst();
        var under = new ArrayList<StackedEggs.Under>(sorted.size() - 1);
        for (var egg : sorted.subList(1, sorted.size()))
            under.add(new StackedEggs.Under(egg.egg(), egg.timer() - first.timer()));
        var result = like.copyWithCount(1);
        show(result, first.egg(), first.timer(), under);
        return result;
    }

    private static void show(ItemStack stack, StackedEggs.Entry first, int timer, List<StackedEggs.Under> under) {
        var c = PokemonEgg.Companion;
        set(stack, c.getEGG_INFO(), first.info().orElse(null));
        set(stack, c.getPOKEMON_PROPERTIES(), first.properties().orElse(null));
        set(stack, EggManager.STACKED_EGGS.get(), under.isEmpty() ? null : new StackedEggs(under));
        stack.set(c.getTIMER(), timer);
    }

    private static <T> void set(ItemStack stack, DataComponentType<T> type, T value) {
        if (value == null) stack.remove(type);
        else stack.set(type, value);
    }

    static int timer(ItemStack egg) {
        return egg.getOrDefault(PokemonEgg.Companion.getTIMER(), PokemonEgg.DEFAULT_TIMER);
    }

    /** What can be compared without reading the egg. Null if it has to stay alone. */
    private record Outside(Item item, String name, Object version) {}

    private static Outside outside(ItemStack egg) {
        // Storage upgrades can hold several identical eggs in a slot. Those are already stacked.
        if (!isEgg(egg) || egg.getCount() != 1) return null;
        var c = PokemonEgg.Companion;
        String name = egg.get(c.getNAME());
        return name == null || !onlyEggData(egg) ? null : new Outside(egg.getItem(), name, egg.get(c.getVERSION()));
    }

    /** Same species, form and rarity. Unreadable or altered eggs never match. */
    static boolean sameKind(ItemStack a, ItemStack b, Function<StackedEggs.Entry, EggReader.Kind> kinds) {
        if (a == b) return false;
        var outside = outside(a);
        if (outside == null || !outside.equals(outside(b))) return false;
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

    /** Moves up to {@code amount} eggs onto the pile. The caller has checked {@link #sameKind}. */
    static Merge merge(ItemStack pile, ItemStack from, int amount, int limit) {
        var target = timed(pile);
        var source = timed(from);
        int moved = Math.min(Math.min(amount, source.size()), limit - target.size());
        if (moved <= 0) return null;
        // Take from the end, so the next egg to hatch stays the same on the pile left behind.
        int keep = source.size() - moved;
        target.addAll(source.subList(keep, source.size()));
        return new Merge(with(pile, target), with(from, source.subList(0, keep)));
    }

    static Split split(ItemStack pile, int amount) {
        var eggs = timed(pile);
        int keep = eggs.size() - Math.max(0, Math.min(amount, eggs.size()));
        return new Split(with(pile, eggs.subList(0, keep)), with(pile, eggs.subList(keep, eggs.size())));
    }

    /** The first egg is gone (hatched). Brings up the next one in place; false if there is none. */
    public static boolean next(ItemStack pile) {
        if (pile.getCount() != 1) return false;
        var under = under(pile).eggs();
        if (under.isEmpty()) return false;
        var first = under.getFirst();
        var rest = new ArrayList<StackedEggs.Under>(under.size() - 1);
        for (var egg : under.subList(1, under.size()))
            rest.add(new StackedEggs.Under(egg.egg(), egg.later() - first.later()));
        show(pile, first.egg(), timer(pile) + first.later(), rest);
        return true;
    }

    /**
     * Finds the stacks that belong together, as lists of positions with at least two each. Eggs that no
     * other egg could match are not read. After the deadline (System.nanoTime) the rest is left out.
     */
    static List<List<Integer>> groups(List<ItemStack> stacks, Function<StackedEggs.Entry, EggReader.Kind> kinds,
                                      long deadline) {
        var byOutside = new LinkedHashMap<Outside, List<Integer>>();
        for (int i = 0; i < stacks.size(); i++) {
            var outside = outside(stacks.get(i));
            if (outside != null) byOutside.computeIfAbsent(outside, k -> new ArrayList<>()).add(i);
        }
        var groups = new ArrayList<List<Integer>>();
        for (var similar : byOutside.values()) {
            if (similar.size() < 2) continue;
            var byKind = new EnumMap<EggReader.Kind, List<Integer>>(EggReader.Kind.class);
            for (int i : similar) {
                if (System.nanoTime() - deadline > 0) break;
                var kind = kinds.apply(entry(stacks.get(i)));
                if (kind != null) byKind.computeIfAbsent(kind, k -> new ArrayList<>()).add(i);
            }
            for (var group : byKind.values()) if (group.size() > 1) groups.add(group);
        }
        return groups;
    }

    /** Puts eggs of one kind on as few piles as possible, lowest timers first. */
    static List<ItemStack> pileUp(List<ItemStack> sameKind, int limit) {
        var eggs = new ArrayList<Timed>();
        for (var stack : sameKind) eggs.addAll(timed(stack));
        // Nothing to win, or the limit was lowered and bigger piles exist. Leave them as they are.
        if ((eggs.size() + limit - 1) / limit >= sameKind.size()) return sameKind;
        eggs.sort(Comparator.comparingInt(Timed::timer));
        var piles = new ArrayList<ItemStack>();
        for (int i = 0; i < eggs.size(); i += limit)
            piles.add(with(sameKind.getFirst(), eggs.subList(i, Math.min(i + limit, eggs.size()))));
        return piles;
    }

    /** Piles up everything that belongs together. Returns a new list that is never longer. */
    static List<ItemStack> compact(List<ItemStack> stacks, int limit, Function<StackedEggs.Entry, EggReader.Kind> kinds) {
        var result = new ArrayList<>(stacks);
        for (var group : groups(stacks, kinds, System.nanoTime() + Long.MAX_VALUE / 2)) {
            var piles = pileUp(group.stream().map(stacks::get).toList(), limit);
            for (int i = 0; i < group.size(); i++)
                result.set(group.get(i), i < piles.size() ? piles.get(i) : ItemStack.EMPTY);
        }
        result.removeIf(ItemStack::isEmpty);
        return result;
    }
}
