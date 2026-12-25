package land.nimmerland.eggmanager;

import com.cobblemon.mod.common.api.pokedex.AbstractPokedexManager;
import com.cobblemon.mod.common.api.pokedex.PokedexEntryProgress;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;

public final class DexVisibility {
    private DexVisibility() {}

    /** True once the player has owned this species. Hatching counts, and so does catching. */
    public static boolean canReveal(AbstractPokedexManager dex, String species) {
        if (dex == null || species == null || species.isBlank()) return false;
        try {
            species = species.toLowerCase(Locale.ROOT);
            var id = species.contains(":") ? ResourceLocation.tryParse(species) : null;
            // By name also finds species that other mods add under their own namespace.
            var resolved = id == null ? PokemonSpecies.getByName(species) : PokemonSpecies.getByIdentifier(id);
            return resolved != null
                && dex.getHighestKnowledgeForSpecies(resolved.getResourceIdentifier()) == PokedexEntryProgress.OWNED;
        } catch (RuntimeException unavailable) {
            return false;
        }
    }
}
