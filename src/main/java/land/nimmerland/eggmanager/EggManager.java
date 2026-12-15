package land.nimmerland.eggmanager;

import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

@Mod(EggManager.ID)
public final class EggManager {
    public static final String ID = "nimmerland_egg_manager";
    private static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ALLOW_INSPECTION;
    static {
        var builder = new ModConfigSpec.Builder();
        ALLOW_INSPECTION = builder.comment("Allow authorized plaintext egg inspection. Encrypted eggs are always rejected.")
            .define("allowInspection", false);
        SPEC = builder.build();
    }
    public EggManager(ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, EggDisplayConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(EggManager::registerCommands);
    }
    public static boolean inspectionAllowed() {
        return SPEC.isLoaded() && ALLOW_INSPECTION.get();
    }
    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("eggmanager")
            .requires(source -> source.hasPermission(2))
            .then(Commands.literal("inspect").executes(context -> {
                var source = context.getSource();
                var player = source.getPlayerOrException();
                var snapshot = EggReader.inspect(player.getMainHandItem(), ALLOW_INSPECTION.get());
                if (snapshot.isEmpty()) {
                    source.sendFailure(Component.literal("No inspectable egg in main hand, or inspection is disabled."));
                    return 0;
                }
                var egg = snapshot.get();
                boolean known = DexVisibility.canReveal(
                    com.cobblemon.mod.common.Cobblemon.INSTANCE.getPlayerDataManager().getPokedexData(player), egg.species());
                source.sendSuccess(() -> Component.literal("Egg: " + (known ? egg.species() : "???")
                    + " | classification: " + egg.kind() + " | remaining ticks: " + egg.ticks()
                    + (known ? " | form: " + egg.form() + " | nature: " + egg.nature()
                    + " | ability: " + egg.ability() + " | gender: " + egg.gender() : "")), false);
                return 1;
            })));
    }
}
