package land.nimmerland.eggmanager;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class EggDisplayConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue BORDERS, TIMERS, TOOLTIPS, IVS, IV_BADGES;
    public static final ModConfigSpec.IntValue REGULAR_COLOR, SHINY_COLOR, ASTRAL_COLOR, LUCID_COLOR, MIN_PERFECT_IVS;
    static {
        var b = new ModConfigSpec.Builder();
        BORDERS = b.define("showBorders", true);
        TIMERS = b.define("showTimers", true);
        TOOLTIPS = b.define("showTooltips", true);
        IVS = b.define("showIVs", true);
        IV_BADGES = b.define("showIVBadges", true);
        MIN_PERFECT_IVS = b.defineInRange("minimumPerfectIVs", 4, 1, 6);
        REGULAR_COLOR = b.defineInRange("regularColor", 0x9AA3B2, 0, 0xFFFFFF);
        SHINY_COLOR = b.defineInRange("shinyColor", 0xE5B83B, 0, 0xFFFFFF);
        ASTRAL_COLOR = b.defineInRange("astralColor", 0xA78BFA, 0, 0xFFFFFF);
        LUCID_COLOR = b.defineInRange("lucidColor", 0xDC3545, 0, 0xFFFFFF);
        SPEC = b.build();
    }
    private EggDisplayConfig() {}

    static int color(EggReader.Kind kind) {
        return switch (kind) {
            case SHINY -> SHINY_COLOR.get();
            case ASTRAL -> ASTRAL_COLOR.get();
            case LUCID -> LUCID_COLOR.get();
            default -> REGULAR_COLOR.get();
        };
    }
}
