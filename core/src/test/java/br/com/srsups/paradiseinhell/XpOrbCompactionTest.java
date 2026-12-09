package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class XpOrbCompactionTest {
    private static OrbeXP atCenter(float x,float y,int xp){return new OrbeXP(x-3,y-3,null,xp);}
    private static long total(List<OrbeXP> orbs){return orbs.stream().mapToLong(orb->orb.valorXP).sum();}
    private static void padProtected(List<OrbeXP> orbs){
        while(orbs.size()<=XpOrbCompaction.ACTIVATION_COUNT)orbs.add(atCenter(0,0,1));
    }

    @Test void oneHundredThousandDropsKeepEveryXpUnitWhileRepeatedCellsStopAddingSprites(){
        XpOrbCompaction compaction=new XpOrbCompaction();List<OrbeXP> orbs=new ArrayList<>();
        for(int i=0;i<100_000;i++)orbs.add(atCenter(400+(i%100)*8+(i%3),400+(i%5),1+i%20));
        long before=total(orbs);List<OrbeXP> first=List.copyOf(orbs.subList(0,100));
        assertEquals(99_900,compaction.compact(orbs,0,0,36));assertEquals(100,orbs.size());assertEquals(before,total(orbs));
        for(int cell=0;cell<100;cell++)assertSame(first.get(cell),orbs.get(cell));
        for(int round=0;round<10;round++){
            for(int i=0;i<1000;i++)orbs.add(atCenter(400+(i%100)*8,400,3));
            before+=3000;compaction.compact(orbs,0,0,36);
            assertEquals(100,orbs.size());assertEquals(before,total(orbs));
        }
    }

    @Test void thresholdKeepsNormalPickupDensityAndActivatesOnlyAboveTheBoundary(){
        var orbs=new ArrayList<OrbeXP>();var compaction=new XpOrbCompaction();
        for(int i=0;i<XpOrbCompaction.ACTIVATION_COUNT;i++)orbs.add(atCenter(400,400,2));
        List<OrbeXP> original=List.copyOf(orbs);assertEquals(0,compaction.compact(orbs,0,0,36));assertEquals(original,orbs);
        orbs.add(atCenter(400,400,2));assertEquals(256,compaction.compact(orbs,0,0,36));
        assertEquals(1,orbs.size());assertSame(original.getFirst(),orbs.getFirst());assertEquals(514,orbs.getFirst().valorXP);
    }

    @Test void signedCellsUseFloorAndBothAxesAndNeverCombineAdjacentCells(){
        var orbs=new ArrayList<OrbeXP>();
        OrbeXP negative=atCenter(-.5f,-.5f,2),same=atCenter(-7.5f,-7.5f,3);
        OrbeXP right=atCenter(.5f,-.5f,5),above=atCenter(-.5f,.5f,7),left=atCenter(-8.5f,-.5f,11);
        orbs.addAll(List.of(negative,same,right,above,left));
        while(orbs.size()<=256)orbs.add(atCenter(1000,1000,1));
        long before=total(orbs);new XpOrbCompaction().compact(orbs,1000,1000,36);
        assertEquals(before,total(orbs));assertEquals(5,negative.valorXP);
        assertSame(negative,orbs.get(0));assertSame(right,orbs.get(1));assertSame(above,orbs.get(2));assertSame(left,orbs.get(3));
        assertEquals(5,right.valorXP);assertEquals(7,above.valorXP);assertEquals(11,left.valorXP);
    }

    @Test void distantCellsRemainDistinctAndTheFirstPositionIsNotAveraged(){
        var orbs=new ArrayList<OrbeXP>();
        OrbeXP first=atCenter(400.1f,400.1f,3),same=atCenter(407.9f,407.9f,5),far=atCenter(800,800,7);
        float x=first.x,y=first.y;orbs.addAll(List.of(first,same,far));padProtected(orbs);
        long before=total(orbs);assertEquals(1,new XpOrbCompaction().compact(orbs,0,0,36));
        assertEquals(before,total(orbs));assertSame(first,orbs.get(0));assertSame(far,orbs.get(1));
        assertEquals(x,first.x);assertEquals(y,first.y);assertEquals(8,first.valorXP);assertEquals(7,far.valorXP);
    }

    @Test void attractionAreaAndItsFullCellMarginRemainUntouchedForEveryMagnetRank(){
        for(float radius:new float[]{0,36,68,100,132,228}){
            var orbs=new ArrayList<OrbeXP>();
            float limit=(float)(Math.max(14,radius)+Math.sqrt(2)*XpOrbCompaction.CELL_SIZE);
            OrbeXP collectible=atCenter(12,0,2),attracted=atCenter(Math.max(1,radius-1),0,3);
            OrbeXP margin=atCenter(limit-.01f,0,5),matchingMargin=atCenter(limit-.02f,0,7);
            OrbeXP outside=atCenter(400,400,11),matchingOutside=atCenter(401,401,13);
            orbs.addAll(List.of(collectible,attracted,margin,matchingMargin,outside,matchingOutside));padProtected(orbs);
            long before=total(orbs);assertEquals(1,new XpOrbCompaction().compact(orbs,0,0,radius));assertEquals(before,total(orbs));
            assertEquals(2,collectible.valorXP);assertEquals(3,attracted.valorXP);assertEquals(5,margin.valorXP);assertEquals(7,matchingMargin.valorXP);
            assertEquals(24,outside.valorXP);assertSame(collectible,orbs.get(0));assertSame(attracted,orbs.get(1));
            assertSame(margin,orbs.get(2));assertSame(matchingMargin,orbs.get(3));
        }
    }

    @Test void compactionNeverMovesAttractsOrCollectsProtectedCrystals(){
        PlayerState player=new PlayerState();player.ganharXP(7);float initialXp=player.getXpAtual();
        var orbs=new ArrayList<OrbeXP>();
        for(int i=0;i<300;i++)orbs.add(atCenter(12,0,1));
        List<OrbeXP> original=List.copyOf(orbs);assertEquals(0,new XpOrbCompaction().compact(orbs,0,0,36));
        assertEquals(original,orbs);assertEquals(300,total(orbs));assertEquals(initialXp,player.getXpAtual());
        for(OrbeXP orb:orbs){assertEquals(9,orb.x);assertEquals(-3,orb.y);assertEquals(1,orb.valorXP);}
    }

    @Test void overflowPreservesCrystalsWithoutSaturationAndLaterSmallValuesCanStillCombine(){
        var orbs=new ArrayList<OrbeXP>();
        OrbeXP full=atCenter(400,400,Integer.MAX_VALUE),second=atCenter(401,401,Integer.MAX_VALUE-1),one=atCenter(402,402,1);
        OrbeXP overflow=atCenter(403,403,1),tail=atCenter(404,404,2);
        orbs.addAll(List.of(full,second,one,overflow,tail));padProtected(orbs);long before=total(orbs);
        assertEquals(2,new XpOrbCompaction().compact(orbs,0,0,36));assertEquals(before,total(orbs));
        assertSame(full,orbs.get(0));assertSame(second,orbs.get(1));assertSame(overflow,orbs.get(2));
        assertEquals(Integer.MAX_VALUE,full.valorXP);assertEquals(Integer.MAX_VALUE,second.valorXP);assertEquals(3,overflow.valorXP);
    }

    @Test void consecutiveCallsAndClearNeverKeepAnEarlierArenasEntitiesInTheIndex(){
        var compaction=new XpOrbCompaction();var firstList=new ArrayList<OrbeXP>();
        OrbeXP old=atCenter(400,400,5);firstList.add(old);firstList.add(atCenter(401,401,7));padProtected(firstList);
        assertEquals(1,compaction.compact(firstList,0,0,36));assertEquals(12,old.valorXP);compaction.clear();
        var nextList=new ArrayList<OrbeXP>();OrbeXP fresh=atCenter(400,400,11);
        nextList.add(fresh);nextList.add(atCenter(401,401,13));padProtected(nextList);
        assertEquals(1,compaction.compact(nextList,0,0,36));assertEquals(24,fresh.valorXP);assertEquals(12,old.valorXP);
        assertSame(fresh,nextList.getFirst());compaction.clear();compaction.clear();
    }

    @Test void extremeOrNonFiniteCoordinatesCannotAliasIntoAnOrdinaryCell(){
        var orbs=new ArrayList<OrbeXP>();
        OrbeXP huge=atCenter(Float.MAX_VALUE,1000,3),differentHuge=atCenter(Float.MAX_VALUE/2,1000,5),nan=atCenter(Float.NaN,1000,7);
        orbs.addAll(List.of(huge,differentHuge,nan));padProtected(orbs);
        assertEquals(0,new XpOrbCompaction().compact(orbs,0,0,36));assertSame(huge,orbs.get(0));assertSame(differentHuge,orbs.get(1));
        assertEquals(3,huge.valorXP);assertEquals(5,differentHuge.valorXP);assertEquals(7,nan.valorXP);
    }

    @Test void invalidAttractionArgumentsAreRejectedBeforeChangingTheList(){
        var orbs=new ArrayList<OrbeXP>();for(int i=0;i<300;i++)orbs.add(atCenter(400,400,1));
        var original=List.copyOf(orbs);var compaction=new XpOrbCompaction();
        for(float bad:new float[]{Float.NaN,Float.NEGATIVE_INFINITY,Float.POSITIVE_INFINITY}){
            assertThrows(IllegalArgumentException.class,()->compaction.compact(orbs,bad,0,36));
            assertThrows(IllegalArgumentException.class,()->compaction.compact(orbs,0,bad,36));
            assertThrows(IllegalArgumentException.class,()->compaction.compact(orbs,0,0,bad));
        }
        assertThrows(IllegalArgumentException.class,()->compaction.compact(orbs,0,0,-1));assertEquals(original,orbs);assertEquals(300,total(orbs));
        assertThrows(NullPointerException.class,()->compaction.compact(null,0,0,36));
    }
}
