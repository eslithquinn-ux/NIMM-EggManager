package land.nimmerland.eggmanager;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = EggManager.ID, value = Dist.CLIENT)
public final class EggTooltips {
    private EggTooltips() {}
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!EggDisplayConfig.SPEC.isLoaded() || !EggDisplayConfig.TOOLTIPS.get() || event.getEntity() == null || !EggManager.inspectionAllowed()) return;
        EggReader.inspect(event.getItemStack(), true).ifPresent(egg -> {
            var lines = event.getToolTip();
            var color = switch (egg.kind()) {
                case SHINY -> ChatFormatting.GOLD;
                case ASTRAL -> ChatFormatting.LIGHT_PURPLE;
                case LUCID -> ChatFormatting.RED;
                default -> ChatFormatting.GRAY;
            };
            lines.add(Component.literal("Egg Manager: " + egg.kind()).withStyle(color));
            boolean known = DexVisibility.canReveal(
                com.cobblemon.mod.common.client.CobblemonClient.INSTANCE.getClientPokedexData(), egg.species());
            add(lines, "Species", known ? egg.species() : "???");
            if (known) {
                add(lines, "Form", egg.form());
                add(lines, "Nature", egg.nature());
                add(lines, "Ability", egg.ability());
                add(lines, "Gender", egg.gender());
                if (EggDisplayConfig.IVS.get() && !egg.ivs().isEmpty()) {
                    long perfect = egg.perfectIVs();
                    var quality = perfect == 6 ? ChatFormatting.GOLD : perfect == 5 ? ChatFormatting.LIGHT_PURPLE :
                        perfect == 4 ? ChatFormatting.AQUA : perfect == 3 ? ChatFormatting.GREEN : ChatFormatting.GRAY;
                    lines.add(Component.literal("Perfect IVs: " + perfect + "/6" +
                        (egg.ivs().size() < 6 ? " (partial data)" : "")).withStyle(quality));
                    egg.ivs().forEach((stat,value) -> lines.add(Component.literal(stat + ": " + value + "/31").withStyle(ChatFormatting.GRAY)));
                }
            }
            if (egg.ticks() != null && egg.ticks() >= 0) {
                long seconds = (egg.ticks().longValue() + 19) / 20;
                lines.add(Component.literal("Incubation: " + seconds / 60 + "m " + seconds % 60 + "s (base rate)").withStyle(ChatFormatting.GRAY));
            }
        });
    }
    private static void add(java.util.List<Component> lines, String label, String value) {
        if (value != null && !value.isBlank())
            lines.add(Component.literal(label + ": " + value).withStyle(ChatFormatting.GRAY));
    }
}
