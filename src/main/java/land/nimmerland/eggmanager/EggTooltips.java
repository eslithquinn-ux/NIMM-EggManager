package land.nimmerland.eggmanager;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import ludichat.cobbreeding.PokemonEgg;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = EggManager.ID, value = Dist.CLIENT)
public final class EggTooltips {
    private EggTooltips() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        // Search indexes build tooltips on other threads. They keep the original text.
        if (!EggStacks.isEgg(stack) || !Minecraft.getInstance().isSameThread() || !EggDisplayConfig.SPEC.isLoaded()) return;
        var name = stack.get(PokemonEgg.Companion.getNAME());
        String species = name == null ? null : name.split(" ")[0];
        boolean owned = ClientEggs.owns(species);
        var lines = event.getToolTip();
        if (!owned) {
            // The item name and Cobbreeding's lines give the species away.
            lines.clear();
            lines.add(Component.literal("Egg: ???"));
            general(lines, stack);
            lines.add(gray("Own this species to see more"));
            return;
        }
        if (!EggDisplayConfig.TOOLTIPS.get()) return;
        // Replace only Cobbreeding's own block, keeping the lines of other mods.
        var original = new ArrayList<Component>();
        stack.getItem().appendHoverText(stack, event.getContext(), original, event.getFlags());
        int first = Collections.indexOfSubList(lines, original);
        if (first >= 0 && !original.isEmpty()) lines.subList(first, first + original.size()).clear();
        lines.add(species(species));
        general(lines, stack);
        var eggs = EggStacks.timed(stack);
        if (eggs.size() == 1) single(lines, ClientEggs.details(eggs.getFirst().egg(), true).orElse(null));
        else for (int i = 0; i < eggs.size(); i++)
            lines.add(row(i + 1, eggs.get(i).timer(), ClientEggs.details(eggs.get(i).egg(), true).orElse(null)));
    }

    private static Component species(String name) {
        var species = PokemonSpecies.getByName(name.toLowerCase(Locale.ROOT));
        return species == null ? Component.literal(name) : species.getTranslatedName();
    }

    private static void general(List<Component> lines, ItemStack stack) {
        var kind = ClientEggs.kind(EggStacks.entry(stack));
        if (kind != null) lines.add(gray("Rarity: ").append(Component.literal(label(kind))
            .withStyle(Style.EMPTY.withColor(EggDisplayConfig.color(kind)))));
        int eggs = EggStacks.eggs(stack);
        if (eggs > 1) lines.add(gray("Eggs: " + eggs));
        if (EggDisplayConfig.TIMERS.get()) {
            String time = time(EggStacks.timer(stack));
            lines.add(gray((eggs > 1 ? "Next one hatches in: " : "Hatches in: ") + time));
        }
    }

    private static String time(int ticks) {
        long seconds = EggReader.seconds(ticks);
        return seconds / 60 + "m " + seconds % 60 + "s";
    }

    private static String label(EggReader.Kind kind) {
        return switch (kind) {
            case REGULAR -> "Regular";
            case SHINY -> "Shiny";
            case ASTRAL -> "Astral";
            case LUCID -> "Lucid";
            case UNKNOWN -> "Unknown";
        };
    }

    private static void single(List<Component> lines, EggReader.Snapshot egg) {
        if (egg == null) return;
        if (egg.form() != null) lines.add(gray("Form: " + pretty(egg.form())));
        if (egg.nature() != null) lines.add(gray("Nature: ").append(name("nature", egg.nature())));
        if (egg.ability() != null) lines.add(gray("Ability: ").append(name("ability", egg.ability())));
        if (egg.gender() != null) lines.add(gray("Gender: ").append(name("gender", egg.gender())));
        if (EggDisplayConfig.IVS.get() && !egg.ivs().isEmpty()) lines.add(gray("IVs: ").append(ivs(egg)));
    }

    private static Component row(int number, int timer, EggReader.Snapshot egg) {
        var row = gray(number + ". ");
        if (EggDisplayConfig.TIMERS.get()) row.append(Component.literal(EggDecorator.time(timer) + " ").withStyle(ChatFormatting.WHITE));
        if (egg == null) return row.append("...");
        var parts = new ArrayList<Component>();
        // Short, so a full stack fits on the screen with one line per egg.
        if ("MALE".equals(egg.gender())) row.append("\u2642 ");
        else if ("FEMALE".equals(egg.gender())) row.append("\u2640 ");
        if (egg.nature() != null) parts.add(name("nature", egg.nature()));
        if (egg.ability() != null) parts.add(name("ability", egg.ability()));
        for (int i = 0; i < parts.size(); i++) row.append(i == 0 ? "" : ", ").append(parts.get(i));
        if (EggDisplayConfig.IVS.get() && !egg.ivs().isEmpty()) row.append("  ").append(ivs(egg));
        return row;
    }

    /** HP/Atk/Def/SpA/SpD/Spe, the usual order. */
    private static Component ivs(EggReader.Snapshot egg) {
        var values = new ArrayList<String>();
        for (var stat : EggReader.STATS) {
            var value = egg.ivs().get(stat);
            values.add(value == null ? "?" : value.toString());
        }
        return Component.literal(String.join("/", values)).withColor(quality(egg.perfectIVs()) & 0xFFFFFF);
    }

    static int quality(long perfect) {
        return perfect == 6 ? 0xFFFFAA00 : perfect == 5 ? 0xFFFF55FF : perfect == 4 ? 0xFF55FFFF
            : perfect == 3 ? 0xFF55FF55 : 0xFFAAAAAA;
    }

    /** Cobblemon's own name in the player's language. */
    private static Component name(String type, String id) {
        String path = id.substring(id.indexOf(':') + 1).toLowerCase(Locale.ROOT);
        return Component.translatableWithFallback("cobblemon." + type + "." + path, pretty(id));
    }

    private static String pretty(String id) {
        if (id == null || id.isBlank()) return null;
        String text = id.substring(id.indexOf(':') + 1).toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static MutableComponent gray(String text) { return Component.literal(text).withStyle(ChatFormatting.GRAY); }
}
