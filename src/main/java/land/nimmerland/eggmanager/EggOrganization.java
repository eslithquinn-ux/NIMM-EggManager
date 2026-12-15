package land.nimmerland.eggmanager;

import java.util.*;
import java.math.BigInteger;
import java.util.function.Predicate;

public final class EggOrganization {
    private EggOrganization() {}
    public enum Sort { SPECIES, CLASSIFICATION, TIMER, SLOT }
    public record Entry(int slot, long count, String species, EggReader.Kind kind, Integer ticks, Integer perfectIVs) {
        public Entry {
            if (count <= 0) throw new IllegalArgumentException("Expected a positive stack count");
        }
    }
    public record GroupKey(String species, EggReader.Kind kind) {}
    public record Group(GroupKey key, List<Entry> entries, BigInteger count) {}

    // Only sanitized entries may leave this projection. No item references or raw data.
    public static Entry project(int slot, long count, EggReader.Snapshot egg, Predicate<String> registered) {
        return entry(slot, count, egg.forViewer(registered), true, true);
    }

    static Entry entry(int slot, long count, EggReader.Snapshot visible, boolean timers, boolean ivs) {
        return new Entry(slot, count, visible.species(), visible.kind(), timers ? visible.ticks() : null,
            ivs && visible.ivs().size() == 6 ? (int) visible.perfectIVs() : null);
    }

    static BigInteger total(Collection<Entry> entries) {
        return entries.stream().map(e -> BigInteger.valueOf(e.count())).reduce(BigInteger.ZERO, BigInteger::add);
    }

    public static List<Entry> sorted(Collection<Entry> entries, Sort sort) {
        Comparator<Entry> order = switch (sort) {
            case SPECIES -> Comparator.comparing(Entry::species, String.CASE_INSENSITIVE_ORDER);
            case CLASSIFICATION -> Comparator.comparing(Entry::kind);
            case TIMER -> Comparator.comparing(Entry::ticks, Comparator.nullsLast(Comparator.naturalOrder()));
            case SLOT -> Comparator.comparingInt(Entry::slot);
        };
        return entries.stream().sorted(order.thenComparingInt(Entry::slot)).toList();
    }

    static List<Group> individual(List<Entry> entries) {
        return entries.stream().map(e -> new Group(new GroupKey(e.species(), e.kind()),
            List.of(e), BigInteger.valueOf(e.count()))).toList();
    }

    public static List<Group> groups(Collection<Entry> entries) {
        Map<GroupKey, List<Entry>> grouped = new LinkedHashMap<>();
        for (Entry entry : entries) {
            var key = new GroupKey(entry.species(), entry.kind());
            grouped.computeIfAbsent(key, ignored -> new ArrayList<>()).add(entry);
        }
        return grouped.entrySet().stream().map(e -> new Group(e.getKey(),
            List.copyOf(e.getValue()), total(e.getValue()))).toList();
    }
}
