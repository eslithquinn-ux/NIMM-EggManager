package land.nimmerland.eggmanager;

import com.cobblemon.mod.common.api.pokedex.AbstractPokedexManager;
import com.cobblemon.mod.common.api.pokedex.PokedexEntryProgress;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import net.minecraft.resources.ResourceLocation;

public final class DexVisibility {
    private DexVisibility() {}
    public static boolean canReveal(AbstractPokedexManager dex, String species) {
        if (dex == null || species == null || species.isBlank()) return false;
        try {
            species = species.toLowerCase(java.util.Locale.ROOT);
            var id = ResourceLocation.tryParse(species.contains(":") ? species : "cobblemon:" + species);
            if (id == null) return false;
            var resolved = PokemonSpecies.getByIdentifier(id);
            if (resolved == null) return false;
            return dex.getHighestKnowledgeForSpecies(resolved.getResourceIdentifier()) == PokedexEntryProgress.OWNED;
        } catch (RuntimeException unavailable) {
            return false;
        }
    }
}
