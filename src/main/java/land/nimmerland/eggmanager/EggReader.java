package land.nimmerland.eggmanager;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import ludichat.cobbreeding.EggUtilities;

/** Reads what Cobbreeding stored in an egg. Decrypting works on the server only, which has the key. */
public final class EggReader {
    private EggReader() {}

    public enum Kind { REGULAR, SHINY, ASTRAL, LUCID, UNKNOWN }

    /** Everything about one egg. IVs only hold values that are really stored. */
    public record Snapshot(String species, String form, String nature, String ability, String gender,
                           Kind kind, Map<String, Integer> ivs) {
        public Snapshot { ivs = Map.copyOf(ivs); }
        public long perfectIVs() { return ivs.values().stream().filter(v -> v == 31).count(); }
    }

    static final java.util.List<String> STATS =
        java.util.List.of("HP", "ATTACK", "DEFENCE", "SPECIAL_ATTACK", "SPECIAL_DEFENCE", "SPEED");
    static final int MAX_LENGTH = 8192;
    private static final int CACHE_SIZE = 4096;

    // Server thread only. An egg's stored text never changes, so a result stays valid. Saves reading
    // the key file and decrypting again on every click.
    private static final Map<StackedEggs.Entry, Optional<Snapshot>> SERVER = new LinkedHashMap<>(256, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<StackedEggs.Entry, Optional<Snapshot>> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    static Optional<Snapshot> server(StackedEggs.Entry egg) {
        var cached = SERVER.get(egg);
        if (cached == null) {
            cached = read(egg);
            SERVER.put(egg, cached);
        }
        return cached;
    }

    static Kind serverKind(StackedEggs.Entry egg) { return server(egg).map(Snapshot::kind).orElse(null); }

    static void clear() { SERVER.clear(); }

    private static Optional<Snapshot> read(StackedEggs.Entry egg) {
        // Same order as Cobbreeding: readable data first, then the encrypted one.
        if (egg.properties().isPresent()) return parse(egg.properties().get());
        String info = egg.info().orElse("");
        if (!valid(info)) return Optional.empty();
        try {
            var properties = EggUtilities.decrypt(info);
            return snapshot(properties.asString(" "), properties);
        } catch (Exception unreadable) {
            // Kotlin code throws checked exceptions too (wrong key, damaged data).
            return Optional.empty();
        }
    }

    static boolean valid(String raw) { return raw != null && !raw.isBlank() && raw.length() <= MAX_LENGTH; }

    static Optional<Snapshot> parse(String raw) {
        if (!valid(raw)) return Optional.empty();
        try {
            return snapshot(raw, PokemonProperties.Companion.parse(raw));
        } catch (RuntimeException invalidData) {
            return Optional.empty();
        }
    }

    private static Optional<Snapshot> snapshot(String raw, PokemonProperties p) {
        if (p.getSpecies() == null || p.getSpecies().isBlank()) return Optional.empty();
        boolean astral = isAstral(p.getForm()) || p.getAspects().stream().anyMatch(EggReader::isAstral)
            || p.getCustomProperties().stream().anyMatch(prop -> isAstral(prop.asString()));
        return Optional.of(new Snapshot(p.getSpecies(), p.getForm(), p.getNature(), p.getAbility(),
            p.getGender() == null ? null : p.getGender().name(), classify(p.getShiny(), astral), readIVs(raw, p)));
    }

    static boolean isAstral(String value) {
        return "astral".equalsIgnoreCase(value) || "astral=true".equalsIgnoreCase(value);
    }

    // PokemonProperties.parse clamps invalid values. Require an explicit, unambiguous source value too.
    private static final Pattern IV = Pattern.compile(
        "(?:^|\\s)(hp|attack|defence|special_attack|special_defence|speed)_iv=(\\S*)", Pattern.CASE_INSENSITIVE);

    static Map<String, Integer> explicitIVs(String raw) {
        var result = new LinkedHashMap<String, Integer>();
        var seen = new HashSet<String>();
        var matcher = IV.matcher(raw);
        while (matcher.find()) {
            String name = matcher.group(1).toUpperCase(Locale.ROOT);
            if (!seen.add(name)) {
                result.remove(name);
                continue;
            }
            try {
                int value = Integer.parseInt(matcher.group(2));
                if (value >= 0 && value <= 31) result.put(name, value);
            } catch (NumberFormatException malformed) {
                // Missing information is not a zero or a perfect IV.
            }
        }
        return result;
    }

    private static Map<String, Integer> readIVs(String raw, PokemonProperties p) {
        var ivs = p.getIvs();
        if (ivs == null) return Map.of();
        var result = explicitIVs(raw);
        result.entrySet().removeIf(e -> !e.getValue().equals(ivs.get(Stats.valueOf(e.getKey()))));
        return result;
    }

    static Kind classify(Boolean shiny, boolean astral) {
        if (shiny == null) return Kind.UNKNOWN;
        return astral ? (shiny ? Kind.LUCID : Kind.ASTRAL) : (shiny ? Kind.SHINY : Kind.REGULAR);
    }

    static long seconds(int ticks) { return Math.max(0, (ticks + 19L) / 20); }
}
