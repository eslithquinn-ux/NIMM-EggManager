package land.nimmerland.eggmanager;

import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import ludichat.cobbreeding.PokemonEgg;
import net.minecraft.world.item.ItemStack;

public final class EggReader {
    private EggReader() {}
    public enum Kind { REGULAR, SHINY, ASTRAL, LUCID, UNKNOWN }
    private static final Snapshot HIDDEN = new Snapshot("???", null, null, null, null, null, null, Kind.UNKNOWN, Map.of());
    public record Snapshot(String species, String form, Boolean shiny, Integer ticks,
                           String nature, String ability, String gender, Kind kind, Map<String,Integer> ivs) {
        public Snapshot { ivs = Map.copyOf(ivs); }
        public long perfectIVs() { return ivs.values().stream().filter(v -> v == 31).count(); }
        boolean hidden() { return "???".equals(species); }

        Snapshot forViewer(Predicate<String> registered) {
            if (species == null || species.isBlank() || hidden()) return HIDDEN;
            try {
                return registered.test(species) ? this : HIDDEN;
            } catch (RuntimeException unavailable) {
                return HIDDEN;
            }
        }

        Snapshot withTimer(Integer timer) {
            if (hidden() || timer == null || timer < 0) timer = null;
            return Objects.equals(ticks, timer) ? this :
                new Snapshot(species, form, shiny, timer, nature, ability, gender, kind, ivs);
        }
    }

    // One screen, client thread only. No stack, encrypted data, timer or dex decision is cached.
    static final class Cache {
        private final Map<String, Optional<Snapshot>> parsed = new LinkedHashMap<>(128, .75f, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<String, Optional<Snapshot>> eldest) {
                return size() > 512;
            }
        };
        boolean isEmpty() { return parsed.isEmpty(); }
        void clear() { parsed.clear(); }
    }

    static Optional<Snapshot> inspect(ItemStack stack, boolean authorized, Predicate<String> registered) {
        return inspect(stack, authorized, registered, null);
    }

    static Optional<Snapshot> inspect(ItemStack stack, boolean authorized, Predicate<String> registered, Cache cache) {
        if (!authorized || !EggStackSafety.isEgg(stack)) return Optional.empty();
        // 2.4.1 also writes EGG_INFO on plaintext eggs. Never read or decrypt that component.
        var components = PokemonEgg.Companion;
        String raw = stack.get(components.getPOKEMON_PROPERTIES());
        if (!validPlaintext(raw)) return Optional.empty();
        var parsed = cache == null ? parse(raw) : cache.parsed.computeIfAbsent(raw, EggReader::parse);
        return parsed.map(egg -> egg.forViewer(registered).withTimer(stack.get(components.getTIMER())));
    }

    static boolean validPlaintext(String raw) {
        return raw != null && raw.length() <= 32768 && !raw.isBlank();
    }

    private static Optional<Snapshot> parse(String raw) {
        try {
            var p = PokemonProperties.Companion.parse(raw);
            if (p.getSpecies() == null || p.getSpecies().isBlank()) return Optional.empty();
            boolean astral = isAstral(p.getForm()) || p.getAspects().stream().anyMatch(EggReader::isAstral)
                || p.getCustomProperties().stream().anyMatch(prop -> isAstral(prop.asString()));
            return Optional.of(new Snapshot(p.getSpecies(), p.getForm(), p.getShiny(), null,
                p.getNature(), p.getAbility(), p.getGender() == null ? null : p.getGender().name(),
                classify(p.getShiny(), astral), readIVs(raw, p)));
        } catch (RuntimeException invalidData) {
            return Optional.empty();
        }
    }

    static boolean isAstral(String value) {
        return "astral".equalsIgnoreCase(value) || "astral=true".equalsIgnoreCase(value);
    }

    // PokemonProperties.parse clamps invalid values. Require an explicit, unambiguous source value too.
    private static final Pattern IV = Pattern.compile(
        "(?:^|\\s)(hp|attack|defence|special_attack|special_defence|speed)_iv=(\\S*)", Pattern.CASE_INSENSITIVE);

    static Map<String,Integer> explicitIVs(String raw) {
        var result = new LinkedHashMap<String,Integer>();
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

    private static Map<String,Integer> readIVs(String raw, PokemonProperties p) {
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

    static long baseSeconds(int ticks) {
        return (ticks + 19L) / 20;
    }
}
