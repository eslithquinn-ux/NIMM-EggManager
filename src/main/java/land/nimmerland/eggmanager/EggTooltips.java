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
        if (event.getEntity() == null || !EggManager.inspectionAllowed()) return;
        EggReader.inspect(event.getItemStack(), true).ifPresent(egg -> {
            var lines = event.getToolTip();
            var color = switch (egg.kind()) {
                case SHINY -> ChatFormatting.GOLD;
                case ASTRAL -> ChatFormatting.LIGHT_PURPLE;
                case LUCID -> ChatFormatting.RED;
                default -> ChatFormatting.GRAY;
            };
            lines.add(Component.literal("Egg Manager: " + egg.kind()).withStyle(color));
            // Fail closed until the viewer-specific Pokédex lookup is verified.
            add(lines, "Species", "???");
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
