package land.nimmerland.eggmanager;

import java.util.ArrayList;
import java.util.Collections;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = EggManager.ID, value = Dist.CLIENT)
public final class EggTooltips {
    private EggTooltips() {}
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        if (!EggStackSafety.isEgg(stack)) return;
        var lines = event.getToolTip();
        var mc = Minecraft.getInstance();
        var egg = mc.isSameThread() && event.getEntity() != null && event.getEntity() == mc.player
            ? ClientEggs.inspect(stack).orElse(null) : null;
        // The native NAME, form and timer lines exist even on encrypted eggs.
        // Never trust a custom name, lore or an advanced tooltip for a hidden egg.
        if (egg == null || egg.hidden()) {
            lines.clear();
            lines.add(Component.literal("Egg: ???"));
            return;
        }
        boolean details = EggDisplayConfig.TOOLTIPS.get();
        if (!details && EggDisplayConfig.TIMERS.get()) return;
        // Replace only Cobbreeding's own block, retaining unrelated mod lines.
        var nativeLines = new ArrayList<Component>();
        stack.getItem().appendHoverText(stack, event.getContext(), nativeLines, event.getFlags());
        int first = Collections.indexOfSubList(lines, nativeLines);
        if (first >= 0 && !nativeLines.isEmpty()) {
            int end = first + nativeLines.size();
            lines.subList(details ? first : end - 1, end).clear();
        }
        if (!details) return;
        var color = switch (egg.kind()) {
            case SHINY -> ChatFormatting.GOLD;
            case ASTRAL -> ChatFormatting.LIGHT_PURPLE;
            case LUCID -> ChatFormatting.RED;
            default -> ChatFormatting.GRAY;
        };
        lines.add(Component.literal("Egg Manager: " + egg.kind()).withStyle(color));
        add(lines, "Species", egg.species());
        add(lines, "Form", egg.form());
        add(lines, "Nature", egg.nature());
        add(lines, "Ability", egg.ability());
        add(lines, "Gender", egg.gender());
        if (EggDisplayConfig.IVS.get() && !egg.ivs().isEmpty()) {
            long perfect = egg.perfectIVs();
            var quality = perfect == 6 ? ChatFormatting.GOLD : perfect == 5 ? ChatFormatting.LIGHT_PURPLE :
                perfect == 4 ? ChatFormatting.AQUA : perfect == 3 ? ChatFormatting.GREEN : ChatFormatting.GRAY;
            lines.add(Component.literal("Perfect IVs: " + perfect + "/" + egg.ivs().size() +
                (egg.ivs().size() < 6 ? " (partial data)" : "")).withStyle(quality));
            for (var stat : com.cobblemon.mod.common.api.pokemon.stats.Stats.values()) {
                var value = egg.ivs().get(stat.name());
                if (value != null) add(lines, stat.name(), value + "/31");
            }
        }
        if (EggDisplayConfig.TIMERS.get() && egg.ticks() != null) {
            long seconds = EggReader.baseSeconds(egg.ticks());
            add(lines, "Incubation", seconds / 60 + "m " + seconds % 60 + "s (base rate)");
        }
    }
    private static void add(java.util.List<Component> lines, String label, String value) {
        if (value != null && !value.isBlank())
            lines.add(Component.literal(label + ": " + value).withStyle(ChatFormatting.GRAY));
    }
}
