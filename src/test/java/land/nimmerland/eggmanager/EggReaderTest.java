package land.nimmerland.eggmanager;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class EggReaderTest {
    @Test void rarityClassification() {
        assertEquals(EggReader.Kind.LUCID, EggReader.classify(true, true));
        assertEquals(EggReader.Kind.ASTRAL, EggReader.classify(false, true));
        assertEquals(EggReader.Kind.SHINY, EggReader.classify(true, false));
        assertEquals(EggReader.Kind.REGULAR, EggReader.classify(false, false));
        assertEquals(EggReader.Kind.UNKNOWN, EggReader.classify(null, true));
    }

    @Test void exactAstralMarkers() {
        assertTrue(EggReader.isAstral("Astral"));
        assertTrue(EggReader.isAstral("ASTRAL=true"));
        assertFalse(EggReader.isAstral("astral=false"));
        assertFalse(EggReader.isAstral("notastral"));
        assertFalse(EggReader.isAstral(null));
    }

    @Test void onlyExplicitValidIVsIncludingZero() {
        assertEquals(Map.of("HP", 0, "ATTACK", 31, "DEFENCE", 7, "SPECIAL_ATTACK", 4, "SPECIAL_DEFENCE", 17, "SPEED", 28),
            EggReader.explicitIVs("riolu HP_iv=0 attack_iv=31 defence_iv=7 special_attack_iv=4 SPECIAL_DEFENCE_iv=17 speed_iv=28"));
        assertTrue(EggReader.explicitIVs("hp_iv=99 attack_iv=-1 speed_iv=31 speed_iv=12 defence_iv=x min_perfect_ivs=6").isEmpty());
    }

    @Test void timerRoundsUpAndNeverGoesBelowZero() {
        assertEquals(0, EggReader.seconds(-40));
        assertEquals(0, EggReader.seconds(0));
        assertEquals(1, EggReader.seconds(1));
        assertEquals(60, EggReader.seconds(1200));
        assertEquals(107374183, EggReader.seconds(Integer.MAX_VALUE));
    }

    @Test void emptyAndOversizedDataIsRefused() {
        assertFalse(EggReader.valid(null));
        assertFalse(EggReader.valid(" "));
        assertFalse(EggReader.valid("a".repeat(EggReader.MAX_LENGTH + 1)));
    }

    @Test void missingDexHidesEverything() { assertFalse(DexVisibility.canReveal(null, "riolu")); }
}
