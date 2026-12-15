package land.nimmerland.eggmanager;
import java.util.Optional;
import ludichat.cobbreeding.PokemonEgg;
import ludichat.cobbreeding.EggUtilities;
import net.minecraft.world.item.ItemStack;

public final class EggReader {
    private EggReader() {}
    public record Snapshot(String species, String form, Boolean shiny, Integer ticks) {}
    // Caller must obtain server authorization before exposing plaintext attributes.
    public static Optional<Snapshot> inspect(ItemStack stack, boolean authorized) {
        if (!authorized || !(stack.getItem() instanceof PokemonEgg)) return Optional.empty();
        var components = PokemonEgg.Companion;
        if (stack.has(components.getEGG_INFO()) || !stack.has(components.getPOKEMON_PROPERTIES())) return Optional.empty();
        try {
            var properties = EggUtilities.extractProperties(stack);
            if (properties == null) return Optional.empty();
            return Optional.of(new Snapshot(properties.getSpecies(), properties.getForm(),
                properties.getShiny(), stack.get(components.getTIMER())));
        } catch (RuntimeException invalidData) {
            return Optional.empty();
        }
    }
}
