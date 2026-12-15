package land.nimmerland.eggmanager;

import java.util.*;
import java.util.function.Predicate;

public final class EggOrganization {
    private EggOrganization() {}
    public enum Sort { SPECIES, CLASSIFICATION, TIMER, SLOT }
    public record Entry(int slot, long count, String species, EggReader.Kind kind, Integer ticks, Integer perfectIVs) {}
    public record GroupKey(String species, EggReader.Kind kind) {}
    public record Group(GroupKey key, List<Entry> entries, long count) {}

    // Only sanitized entries may leave this projection. No item references or raw data.
    public static Entry project(int slot, long count, EggReader.Snapshot egg, Predicate<String> registered) {
        String species = egg.species();
        boolean known = false;
        if (species != null && !species.isBlank()) {
            try { known = registered.test(species); } catch (RuntimeException ignored) {}
        }
        return new Entry(slot, count, known ? species : "???", egg.kind(), egg.ticks(), known && egg.ivs().size() == 6 ? (int) egg.perfectIVs() : null);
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

    public static List<Group> groups(Collection<Entry> entries) {
        Map<GroupKey, List<Entry>> grouped = new LinkedHashMap<>();
        for (Entry entry : entries) {
            var key = new GroupKey(entry.species(), entry.kind());
            grouped.computeIfAbsent(key, ignored -> new ArrayList<>()).add(entry);
        }
        return grouped.entrySet().stream().map(e -> new Group(e.getKey(),
            List.copyOf(e.getValue()), e.getValue().stream().mapToLong(Entry::count).sum())).toList();
    }
}
