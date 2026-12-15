package land.nimmerland.eggmanager;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

class EggOrganizationTest {
    private EggReader.Snapshot egg(String species) {
        return new EggReader.Snapshot(species,"astral",true,1200,"adamant","test","MALE",
            EggReader.Kind.LUCID,Map.of("HP",31,"ATTACK",31,"DEFENCE",31,"SPECIAL_ATTACK",31,"SPECIAL_DEFENCE",31,"SPEED",31));
    }
    @Test void unknownSpeciesAndIVsAreMasked() {
        var entry = EggOrganization.project(0,1,egg("riolu"),s -> false);
        assertEquals("???",entry.species());
        assertNull(entry.perfectIVs());
        assertEquals(EggReader.Kind.LUCID,entry.kind());
    }
    @Test void knownSpeciesAndCompleteIVsAreVisible() {
        var entry = EggOrganization.project(0,1,egg("riolu"),s -> true);
        assertEquals("riolu",entry.species());
        assertEquals(Integer.valueOf(6),entry.perfectIVs());
    }
    @Test void dexFailureFailsClosed() {
        var entry = EggOrganization.project(0,1,egg("riolu"),s -> { throw new IllegalStateException(); });
        assertEquals("???",entry.species());
        assertNull(entry.perfectIVs());
    }
    @Test void groupingConservesLargeQuantitiesAndMasksSpecies() {
        var a = EggOrganization.project(2,3_000_000_000L,egg("riolu"),s -> false);
        var b = EggOrganization.project(1,4_000_000_000L,egg("eevee"),s -> false);
        var groups = EggOrganization.groups(List.of(a,b));
        assertEquals(1,groups.size());
        assertEquals(7_000_000_000L,groups.getFirst().count());
        assertEquals("???",groups.getFirst().key().species());
        assertEquals(List.of(b,a),EggOrganization.sorted(List.of(a,b),EggOrganization.Sort.SPECIES));
    }
    @Test void timerSortingPlacesMissingLast() {
        var a = new EggOrganization.Entry(0,1,"???",EggReader.Kind.UNKNOWN,null,null);
        var b = new EggOrganization.Entry(1,1,"???",EggReader.Kind.UNKNOWN,20,null);
        assertEquals(List.of(b,a),EggOrganization.sorted(List.of(a,b),EggOrganization.Sort.TIMER));
    }
    @Test void rarityClassification() {
        assertEquals(EggReader.Kind.LUCID,EggReader.classify(true,true));
        assertEquals(EggReader.Kind.ASTRAL,EggReader.classify(false,true));
        assertEquals(EggReader.Kind.SHINY,EggReader.classify(true,false));
        assertEquals(EggReader.Kind.REGULAR,EggReader.classify(false,false));
        assertEquals(EggReader.Kind.UNKNOWN,EggReader.classify(null,true));
    }
}
