package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static br.com.srsups.paradiseinhell.EncounterDirector.*;
import static org.junit.jupiter.api.Assertions.*;

class EncounterDirectorTest {
    private static final List<EnemyType> ONE=List.of(EnemyType.COMMON);
    private static EncounterDirector first(Pattern pattern,RoomOmen omen){
        for(int seed=0;seed<1000;seed++){
            var candidate=new EncounterDirector(seed,omen);
            if(candidate.next(List.of(),60,120,Counts.ZERO).pattern()==pattern)return new EncounterDirector(seed,omen);
        }
        throw new AssertionError("No initial pattern seed");
    }
    private static Plan next(EncounterDirector director,List<EnemyType> types){return director.next(types,60,120,Counts.ZERO);}
    private static long count(Plan plan,Role role){return plan.slots().stream().filter(slot->slot.role()==role).count();}

    @Test void packetsHaveThreeConsumedWavesAndOffsetsCountAllRequestedSlots(){
        var director=new EncounterDirector("attempt","estige",RoomOmen.NONE);
        assertNull(director.currentPattern());assertEquals(0,director.wavesPlanned());assertEquals(-1,director.packetIndex());
        var a=next(director,ONE);var b=next(director,List.of(EnemyType.FAST,EnemyType.TANK));var c=next(director,ONE);
        assertEquals(0,a.step());assertEquals(1,b.step());assertEquals(2,c.step());
        assertEquals(a.pattern(),c.pattern());assertEquals(a.formationSeed(),b.formationSeed());
        assertEquals(0,a.slotOffset());assertEquals(1,b.slotOffset());assertEquals(3,c.slotOffset());
        var d=next(director,ONE);assertEquals(3,d.waveIndex());assertEquals(1,d.packetIndex());assertEquals(0,d.step());
        assertEquals(0,d.slotOffset());assertNotEquals(c.pattern(),d.pattern());assertNotEquals(c.formationSeed(),d.formationSeed());
        assertEquals(4,director.wavesPlanned());assertEquals(d.pattern(),director.currentPattern());
    }
    @Test void balancedGoalTypesAndOrderArePreservedAndPlansOwnTheirLists(){
        var director=first(Pattern.ARCHERS,RoomOmen.NONE);
        var types=new ArrayList<>(List.of(EnemyType.FAST,EnemyType.COMMON,EnemyType.TANK,EnemyType.COMMON));
        var plan=next(director,types);types.clear();
        assertEquals(List.of(EnemyType.FAST,EnemyType.COMMON,EnemyType.TANK,EnemyType.COMMON),plan.slots().stream().map(Slot::type).toList());
        assertEquals(Role.BASE,plan.slots().get(0).role());assertEquals(Role.BASE,plan.slots().get(2).role());
        assertEquals(2,count(plan,Role.ARCHER));assertThrows(UnsupportedOperationException.class,()->plan.slots().clear());
    }
    @Test void failedPlacementsAndBaseFallbackDoNotSpendTheOneSlotEscortQuota(){
        var director=first(Pattern.ESCORT,RoomOmen.NONE);
        var failed=next(director,ONE);assertEquals(Role.HERALD,failed.slots().getFirst().role());
        var fallback=next(director,ONE);assertEquals(Role.HERALD,fallback.slots().getFirst().role());
        director.recordSpawn(fallback,0,Role.BASE);
        var last=next(director,ONE);assertEquals(Role.HERALD,last.slots().getFirst().role());director.recordSpawn(last,0,Role.HERALD);
        assertEquals(3,director.wavesPlanned());
        assertThrows(IllegalArgumentException.class,()->director.recordSpawn(last,0,Role.HERALD));
        assertThrows(IllegalArgumentException.class,()->director.recordSpawn(failed,0,Role.HERALD));
        var spent=first(Pattern.ESCORT,RoomOmen.NONE);var actual=next(spent,ONE);spent.recordSpawn(actual,0,Role.HERALD);
        assertEquals(Role.BASE,next(spent,ONE).slots().getFirst().role());assertEquals(Role.BASE,next(spent,ONE).slots().getFirst().role());
    }
    @Test void reservationsAndSuccessfulSpawnsLimitArchersAcrossTheWholePacket(){
        var director=first(Pattern.ARCHERS,RoomOmen.NONE);
        var first=next(director,Collections.nCopies(5,EnemyType.COMMON));assertEquals(2,count(first,Role.ARCHER));
        director.recordSpawn(first,0,Role.BASE);director.recordSpawn(first,1,Role.ARCHER);
        var second=next(director,Collections.nCopies(4,EnemyType.COMMON));assertEquals(1,count(second,Role.ARCHER));
        director.recordSpawn(second,0,Role.ARCHER);
        assertEquals(0,count(next(director,ONE),Role.ARCHER));
        assertEquals(1,count(next(first(Pattern.ESCORT,RoomOmen.NONE),Collections.nCopies(6,EnemyType.COMMON)),Role.HERALD));
        assertEquals(1,count(next(first(Pattern.DISTILLERY,RoomOmen.NONE),Collections.nCopies(6,EnemyType.COMMON)),Role.DISTILLER));
        assertEquals(1,count(next(first(Pattern.FLOCK,RoomOmen.NINHADA),Collections.nCopies(6,EnemyType.COMMON)),Role.FLYER));
    }
    @Test void timeGatesUseRoomTimeForControllersAndTotalTimeForArchersWithoutRerolls(){
        assertFalse(allowed(Role.ARCHER,0,14.99f,Counts.ZERO,Counts.ZERO));assertTrue(allowed(Role.ARCHER,0,15,Counts.ZERO,Counts.ZERO));
        assertFalse(allowed(Role.HERALD,19.99f,100,Counts.ZERO,Counts.ZERO));assertTrue(allowed(Role.HERALD,20,100,Counts.ZERO,Counts.ZERO));
        assertFalse(allowed(Role.DISTILLER,29.99f,100,Counts.ZERO,Counts.ZERO));assertTrue(allowed(Role.DISTILLER,30,100,Counts.ZERO,Counts.ZERO));
        for(var pattern:List.of(Pattern.ARCHERS,Pattern.ESCORT,Pattern.DISTILLERY)){
            var director=first(pattern,RoomOmen.NONE);var early=director.next(ONE,0,0,Counts.ZERO);
            assertEquals(pattern,early.pattern());assertEquals(Role.BASE,early.slots().getFirst().role());
            var later=next(director,ONE);assertEquals(pattern,later.pattern());assertNotEquals(Role.BASE,later.slots().getFirst().role());
        }
        assertEquals(Role.ARCHER,first(Pattern.ARCHERS,RoomOmen.NONE).next(ONE,0,100,Counts.ZERO).slots().getFirst().role());
    }
    @Test void liveCapsDoNotDoubleCountTheInWaveSubsetAndControllersAreMutuallyExclusive(){
        assertTrue(allowed(Role.ARCHER,60,120,new Counts(0,5,0,0,0),new Counts(0,1,0,0,0)));
        assertFalse(allowed(Role.ARCHER,60,120,new Counts(0,6,0,0,0),Counts.ZERO));
        assertFalse(allowed(Role.ARCHER,60,120,Counts.ZERO,new Counts(0,1,0,1,0)));
        assertFalse(allowed(Role.HERALD,60,120,new Counts(0,0,0,1,0),Counts.ZERO));
        assertFalse(allowed(Role.HERALD,60,120,Counts.ZERO,new Counts(0,0,1,0,0)));
        assertFalse(allowed(Role.DISTILLER,60,120,new Counts(0,0,1,0,0),Counts.ZERO));
        assertFalse(allowed(Role.DISTILLER,60,120,new Counts(0,0,0,1,0),Counts.ZERO));
        assertTrue(allowed(Role.DISTILLER,60,120,new Counts(8,5,0,0,0),new Counts(1,1,0,0,0)));
        assertFalse(allowed(Role.DISTILLER,60,120,new Counts(9,0,0,0,0),Counts.ZERO));
        assertFalse(allowed(Role.DISTILLER,60,120,Counts.ZERO,new Counts(2,0,0,0,0)));
        assertTrue(allowed(Role.FLYER,0,0,new Counts(0,0,0,0,9),Counts.ZERO));
        assertFalse(allowed(Role.FLYER,0,0,new Counts(0,0,0,0,10),Counts.ZERO));
        assertFalse(allowed(Role.FLYER,0,0,Counts.ZERO,new Counts(0,0,0,0,1)));
        assertTrue(allowed(Role.BASE,0,0,new Counts(99,99,99,99,99),new Counts(99,99,99,99,99)));
    }
    @Test void laterFastSlotsAreConsideredBeforeSchedulingADistiller(){
        var twoFast=next(first(Pattern.DISTILLERY,RoomOmen.NONE),List.of(EnemyType.COMMON,EnemyType.FAST,EnemyType.FAST));
        assertEquals(Role.BASE,twoFast.slots().getFirst().role());
        var eightAlive=first(Pattern.DISTILLERY,RoomOmen.NONE).next(List.of(EnemyType.COMMON,EnemyType.FAST),60,120,new Counts(8,0,0,0,0));
        assertEquals(Role.BASE,eightAlive.slots().getFirst().role());
        assertEquals(Role.DISTILLER,first(Pattern.DISTILLERY,RoomOmen.NONE).next(List.of(EnemyType.COMMON,EnemyType.FAST),60,120,new Counts(7,0,0,0,0)).slots().getFirst().role());
    }
    @Test void omenDecksHaveTheirExactCompositionAndAvoidAdjacentDuplicatesAcrossDecks(){
        for(var omen:RoomOmen.values())for(int seed=0;seed<32;seed++){
            var director=new EncounterDirector(seed,omen);Pattern previous=null;
            int size=omen==RoomOmen.NINHADA?6:omen==RoomOmen.VIGILIA?5:4;
            for(int deck=0;deck<12;deck++){
                var cards=new EnumMap<Pattern,Integer>(Pattern.class);
                for(int index=0;index<size;index++){
                    var plan=next(director,ONE);assertNotEquals(previous,plan.pattern());previous=plan.pattern();
                    cards.merge(plan.pattern(),1,Integer::sum);next(director,ONE);next(director,ONE);
                }
                assertEquals(1,cards.getOrDefault(Pattern.PATROL,0));assertEquals(1,cards.getOrDefault(Pattern.ESCORT,0));
                assertEquals(1,cards.getOrDefault(Pattern.DISTILLERY,0));
                assertEquals(omen==RoomOmen.VIGILIA?2:1,cards.getOrDefault(Pattern.ARCHERS,0));
                assertEquals(omen==RoomOmen.NINHADA?2:0,cards.getOrDefault(Pattern.FLOCK,0));
            }
        }
    }
    @Test void sameRoomSeedAndActualSpawnOutcomesReplayWithoutTouchingRewardRandomness(){
        var a=new EncounterDirector("run-7","cinzas",RoomOmen.NINHADA);
        var b=new EncounterDirector("run-7","cinzas",RoomOmen.NINHADA);
        var reward=new Random(93);var control=new Random(93);
        for(int wave=0;wave<120;wave++){
            var types=List.of(EnemyType.COMMON,EnemyType.FAST,EnemyType.TANK,EnemyType.COMMON);
            var x=a.next(types,60+wave,180+wave,Counts.ZERO);var y=b.next(types,60+wave,180+wave,Counts.ZERO);
            assertEquals(x,y);
            for(int slot=0;slot<x.slots().size();slot++)if((wave+slot)%3==0){
                var role=x.slots().get(slot).role();a.recordSpawn(x,slot,role);b.recordSpawn(y,slot,role);
            }
            assertEquals(control.nextLong(),reward.nextLong());
        }
        assertNotEquals(next(new EncounterDirector("other-run","cinzas",RoomOmen.NINHADA),ONE).formationSeed(),
            next(new EncounterDirector("run-7","cinzas",RoomOmen.NINHADA),ONE).formationSeed());
    }
    @Test void malformedInputsAndUnplannedPromotionAreRejectedWithoutSpendingQuota(){
        assertThrows(IllegalArgumentException.class,()->new Counts(-1,0,0,0,0));
        assertThrows(IllegalArgumentException.class,()->new Slot(EnemyType.TANK,Role.ARCHER));
        assertThrows(IllegalArgumentException.class,()->Counts.ZERO.added(EnemyType.FAST,Role.HERALD));
        assertEquals(Integer.MAX_VALUE,new Counts(Integer.MAX_VALUE,0,0,0,0).added(EnemyType.FAST,Role.BASE).fast());
        var director=first(Pattern.ESCORT,RoomOmen.NONE);
        assertThrows(IllegalArgumentException.class,()->director.next(ONE,Float.NaN,100,Counts.ZERO));
        assertThrows(IllegalArgumentException.class,()->director.next(ONE,20,19,Counts.ZERO));assertEquals(0,director.wavesPlanned());
        var plan=next(director,ONE);assertThrows(IllegalArgumentException.class,()->director.recordSpawn(plan,0,Role.DISTILLER));
        director.recordSpawn(plan,0,Role.HERALD);assertEquals(Role.BASE,next(director,ONE).slots().getFirst().role());
    }
}
