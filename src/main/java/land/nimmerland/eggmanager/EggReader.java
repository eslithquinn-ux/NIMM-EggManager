package land.nimmerland.eggmanager;

import java.util.Optional;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import ludichat.cobbreeding.Cobbreeding;
import ludichat.cobbreeding.PokemonEgg;
import net.minecraft.world.item.ItemStack;

public final class EggReader {
    private EggReader() {}
    public enum Kind { REGULAR, SHINY, ASTRAL, LUCID, UNKNOWN }
    public record Snapshot(String species, String form, Boolean shiny, Integer ticks,
                           String nature, String ability, String gender, Kind kind, java.util.Map<String,Integer> ivs) {
        public long perfectIVs() { return ivs.values().stream().filter(v -> v == 31).count(); }
    }
    // Server-only entry point. Caller must verify menu access and server policy.
    public static Optional<Snapshot> inspect(ItemStack stack, boolean authorized) {
        if (!authorized || stack.isEmpty() || !(stack.getItem() instanceof PokemonEgg)) return Optional.empty();
        try {
            if (Cobbreeding.INSTANCE.getConfig().getEggEncryptionEnabled()) return Optional.empty();
            var components = PokemonEgg.Companion;
            if (stack.has(components.getEGG_INFO())) return Optional.empty();
            String raw = stack.get(components.getPOKEMON_PROPERTIES());
            if (raw == null || raw.isBlank() || raw.length() > 32768) return Optional.empty();
            var p = PokemonProperties.Companion.parse(raw);
            boolean astral = p.getAspects().contains("astral") ||
                p.getCustomProperties().stream().anyMatch(prop -> "astral=true".equalsIgnoreCase(prop.asString()) || "astral".equalsIgnoreCase(prop.asString()));
            return Optional.of(new Snapshot(p.getSpecies(), p.getForm(), p.getShiny(),
                stack.get(components.getTIMER()), p.getNature(), p.getAbility(),
                p.getGender() == null ? null : p.getGender().name(), classify(p.getShiny(), astral), readIVs(p)));
        } catch (RuntimeException invalidData) {
            return Optional.empty();
        }
    }
    private static java.util.Map<String,Integer> readIVs(PokemonProperties p) {
        var result = new java.util.LinkedHashMap<String,Integer>();
        var ivs = p.getIvs();
        if (ivs != null) {
            for (var stat : com.cobblemon.mod.common.api.pokemon.stats.Stats.values()) {
                if (stat.name().equals("EVASION") || stat.name().equals("ACCURACY")) continue;
                Integer value = ivs.get(stat);
                if (value != null && value >= 0 && value <= 31) result.put(stat.name(),value);
            }
        }
        return java.util.Collections.unmodifiableMap(result);
    }
    static Kind classify(Boolean shiny, boolean astral) {
        if (shiny == null) return Kind.UNKNOWN;
        return astral ? (shiny ? Kind.LUCID : Kind.ASTRAL) : (shiny ? Kind.SHINY : Kind.REGULAR);
    }
}
