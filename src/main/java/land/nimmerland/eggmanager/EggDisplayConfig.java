package land.nimmerland.eggmanager;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class EggDisplayConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue BORDERS, TIMERS, COUNTERS, TOOLTIPS, IVS, IV_BADGES;
    public static final ModConfigSpec.IntValue SHINY_COLOR, ASTRAL_COLOR, LUCID_COLOR, MIN_PERFECT_IVS, ORGANIZER_KEY, ORGANIZER_MODIFIERS;
    static {
        var b = new ModConfigSpec.Builder();
        BORDERS = b.define("showBorders", true);
        TIMERS = b.define("showTimers", true);
        COUNTERS = b.define("showCounters", true);
        TOOLTIPS = b.define("showTooltips", true);
        IVS = b.define("showIVs", true);
        IV_BADGES = b.define("showIVBadges", true);
        MIN_PERFECT_IVS = b.defineInRange("minimumPerfectIVs", 4, 1, 6);
        SHINY_COLOR = b.defineInRange("shinyColor", 0xE5B83B, 0, 0xFFFFFF);
        ASTRAL_COLOR = b.defineInRange("astralColor", 0xA78BFA, 0, 0xFFFFFF);
        LUCID_COLOR = b.defineInRange("lucidColor", 0xDC3545, 0, 0xFFFFFF);
        ORGANIZER_KEY = b.defineInRange("organizerKeyCode", 79, 32, 348);
        ORGANIZER_MODIFIERS = b.defineInRange("organizerModifiers", 4, 0, 15);
        SPEC = b.build();
    }
    private EggDisplayConfig() {}
}
