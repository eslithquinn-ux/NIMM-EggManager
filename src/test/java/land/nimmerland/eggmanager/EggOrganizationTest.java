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
        assertEquals(EggReader.Kind.UNKNOWN,entry.kind());
        assertNull(entry.ticks());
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
        assertEquals(java.math.BigInteger.valueOf(7_000_000_000L),groups.getFirst().count());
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
    @Test void perPlayerMaskIsIndependentAndCannotReacquireTimer() {
        var original = egg("jirachi");
        var hidden = original.forViewer(s -> false);
        assertEquals(new EggReader.Snapshot("???",null,null,null,null,null,null,
            EggReader.Kind.UNKNOWN, Map.of()), hidden.withTimer(1200));
        assertEquals(original,original.forViewer(s -> true));
        assertEquals(hidden,original.forViewer(s -> { throw new IllegalStateException(); }));
        assertEquals(hidden,egg(null).forViewer(s -> true));
        assertEquals(hidden,egg("").forViewer(s -> true));
        assertEquals(hidden,original.forViewer(s -> false));
    }
    @Test void allHiddenMetadataUsesTheSameSortAndGroupKeys() {
        var regular = new EggReader.Snapshot("eevee",null,false,40,null,null,null,EggReader.Kind.REGULAR,Map.of());
        var a = EggOrganization.project(0,1,egg("jirachi"),s -> false);
        var b = EggOrganization.project(1,1,regular,s -> false);
        for (var sort : EggOrganization.Sort.values())
            assertEquals(List.of(a,b),EggOrganization.sorted(List.of(b,a),sort));
        assertEquals(1,EggOrganization.groups(List.of(a,b)).size());
    }
    @Test void largeCountsDoNotWrapOrCreateGhosts() {
        var a = EggOrganization.project(0,Long.MAX_VALUE,egg("jirachi"),s -> true);
        var b = EggOrganization.project(1,1,egg("jirachi"),s -> true);
        assertEquals(java.math.BigInteger.ONE.shiftLeft(63), EggOrganization.groups(List.of(a,b)).getFirst().count());
        assertThrows(IllegalArgumentException.class, () -> EggOrganization.project(1,0,egg("x"),s -> true));
        assertThrows(IllegalArgumentException.class, () -> EggOrganization.project(1,-1,egg("x"),s -> true));
    }
    @Test void togglesRemoveFilterAndSortInputs() {
        var e = EggOrganization.entry(0,1,egg("jirachi"),false,false);
        assertNull(e.ticks());
        assertNull(e.perfectIVs());
    }
    @Test void partialValuesNeverBecomeComplete() {
        var partial = new EggReader.Snapshot("eevee",null,null,1200,null,null,null,EggReader.Kind.UNKNOWN,Map.of("HP",31));
        assertNull(EggOrganization.project(0,1,partial,s -> true).perfectIVs());
    }
    @Test void exactAstralMarkers() {
        assertTrue(EggReader.isAstral("Astral"));
        assertTrue(EggReader.isAstral("ASTRAL=true"));
        assertFalse(EggReader.isAstral("astral=false"));
        assertFalse(EggReader.isAstral("notastral"));
        assertFalse(EggReader.isAstral(null));
    }
    @Test void onlyExplicitValidIVsIncludingZero() {
        var ivs = EggReader.explicitIVs("riolu HP_iv=0 attack_iv=31 defence_iv=7 special_attack_iv=4 SPECIAL_DEFENCE_iv=17 speed_iv=28");
        assertEquals(Map.of("HP",0,"ATTACK",31,"DEFENCE",7,"SPECIAL_ATTACK",4,"SPECIAL_DEFENCE",17,"SPEED",28),ivs);
        assertTrue(EggReader.explicitIVs("hp_iv=99 attack_iv=-1 speed_iv=31 speed_iv=12 defence_iv=x accuracy_iv=31 min_perfect_ivs=6").isEmpty());
    }
    @Test void baseTimerRefreshesAndRoundsWithoutOverflow() {
        var egg = egg("riolu");
        assertEquals(20,egg.withTimer(20).ticks());
        assertNull(egg.withTimer(null).ticks());
        assertNull(egg.withTimer(-1).ticks());
        assertEquals(0,EggReader.baseSeconds(0));
        assertEquals(1,EggReader.baseSeconds(1));
        assertEquals(1,EggReader.baseSeconds(20));
        assertEquals(2,EggReader.baseSeconds(21));
        assertEquals(60,EggReader.baseSeconds(1200));
        assertEquals(107374183,EggReader.baseSeconds(Integer.MAX_VALUE));
    }
    @Test void absentOversizeAndDeniedInputNeverParsed() {
        assertFalse(EggReader.validPlaintext(null));
        assertFalse(EggReader.validPlaintext(" "));
        assertFalse(EggReader.validPlaintext("a".repeat(32769)));
        assertTrue(EggReader.inspect(null,false,s -> fail()).isEmpty());
    }
    @Test void localCoordinatesAndClipping() {
        assertTrue(StorageSlotPolicy.visible(160,150,20,20,176,166,320,240));
        assertFalse(StorageSlotPolicy.visible(161,150,20,20,176,166,320,240));
        assertFalse(StorageSlotPolicy.visible(8,-100,20,120,176,166,320,240));
        assertFalse(StorageSlotPolicy.visible(8,8,-20,20,176,166,320,240));
        assertFalse(StorageSlotPolicy.visible(150,8,160,20,176,166,320,240));
    }
    @Test void noServerPolicyOrConnectionMeansNoInspection() {
        assertFalse(InspectionPolicy.serverAllows());
        assertFalse(InspectionPolicy.allows(null));
    }
    @Test void individualViewPreservesOrderingWithoutMerging() {
        var a = EggOrganization.project(0,3,egg("eevee"),s -> true);
        var b = EggOrganization.project(1,7,egg("eevee"),s -> true);
        var groups = EggOrganization.individual(List.of(b,a));
        assertEquals(List.of(b),groups.getFirst().entries());
        assertEquals(List.of(a),groups.getLast().entries());
        assertEquals(2,groups.size());
    }
    @Test void standardMenuDoesNotNeedTerminalClasses() {
        var adapter = TomTerminalAdapter.forType(net.minecraft.world.inventory.AbstractContainerMenu.class);
        assertFalse(adapter.isTerminal());
        assertFalse(adapter.supported());
    }
}
