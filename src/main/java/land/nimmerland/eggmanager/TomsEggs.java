package land.nimmerland.eggmanager;

import com.tom.storagemod.inventory.IInventoryAccess;
import com.tom.storagemod.inventory.StoredItemStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Eggs in the network of a Tom's Simple Storage terminal. Only loaded if that mod is there. */
public final class TomsEggs {
    /** The hooks into the terminal block skip its version on a moving contraption, which has no network. */
    public interface Moving {}

    /** The bits of the terminal's setting that say how to sort. The one left out hides empty entries. */
    private static final int ORDER = 0x1FF;

    public static boolean sortsAnew(int before, int now) { return ((before ^ now) & ORDER) != 0; }

    /** Longest time one click on the sort button may spend on reading new eggs. The next click goes on. */
    private static final long READ_NANOS = 10_000_000;

    private final List<ItemStack> recent = new ArrayList<>();
    private long recentTick = -1, sortedTick = -10;

    /**
     * Puts an egg or pile onto a matching pile in the network. Returns what did not fit, or null if there
     * is no matching pile. {@code known} is the terminal's own list, up to a tick old, so eggs that came in
     * during this tick are remembered here.
     */
    public ItemStack push(IInventoryAccess network, Collection<StoredItemStack> known, ItemStack moving, long tick,
                          Consumer<ItemStack> drop) {
        if (!EggStacks.isEgg(moving) || moving.getCount() != 1) return null;
        if (recentTick != tick) {
            recent.clear();
            recentTick = tick;
        }
        for (var pile : List.copyOf(recent)) {
            var left = join(network, pile, moving, drop);
            if (left != null) return left;
        }
        for (var stored : known) {
            var left = join(network, stored.getStack(), moving, drop);
            if (left != null) return left;
        }
        recent.add(moving.copy());
        return null;
    }

    private ItemStack join(IInventoryAccess network, ItemStack pile, ItemStack moving,
                           Consumer<ItemStack> drop) {
        if (EggTransfers.joined(pile, moving) == null) return null;
        var pulled = network.pullMatchingStack(pile, 1);
        if (pulled.isEmpty()) return null;
        var both = EggTransfers.joined(pulled, moving);
        if (both == null) {
            // The list was out of date and something else came out. Put it back.
            var left = network.pushStack(pulled);
            if (!left.isEmpty()) drop.accept(left);
            return null;
        }
        recent.add(both.copy());
        return network.pushStack(both);
    }

    /**
     * For the sort button: one look at every slot, then only the slots with eggs to combine are touched.
     * {@code push} puts an item anywhere into the storage and returns what is left.
     */
    public void sort(IItemHandler slots, UnaryOperator<ItemStack> push, long tick, Consumer<ItemStack> drop) {
        int limit = EggManager.maxEggs();
        if (limit < 2 || tick - sortedTick < 10 && tick >= sortedTick) return;
        sortedTick = tick;
        var where = new ArrayList<Integer>();
        var eggs = new ArrayList<ItemStack>();
        for (int i = 0, n = slots.getSlots(); i < n; i++) {
            var stack = slots.getStackInSlot(i);
            if (!EggStacks.isEgg(stack)) continue;
            where.add(i);
            eggs.add(stack);
        }
        for (var group : EggStacks.groups(eggs, EggReader::serverKind, System.nanoTime() + READ_NANOS)) {
            if (EggStacks.pileUp(group.stream().map(eggs::get).toList(), limit).size() >= group.size()) continue;
            // Only what really came out is put back, whatever the inventories do.
            var taken = new ArrayList<ItemStack>();
            for (int i : group) {
                var egg = slots.extractItem(where.get(i), 1, false);
                if (!egg.isEmpty()) taken.add(egg);
            }
            var piles = EggStacks.compact(taken, limit, EggReader::serverKind);
            for (int i = 0; i < piles.size(); i++) {
                var left = i < group.size() ? slots.insertItem(where.get(group.get(i)), piles.get(i), false) : piles.get(i);
                if (!left.isEmpty()) left = push.apply(left);
                if (!left.isEmpty()) drop.accept(left);
            }
        }
    }
}
