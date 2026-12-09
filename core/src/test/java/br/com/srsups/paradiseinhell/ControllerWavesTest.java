package br.com.srsups.paradiseinhell;

import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ControllerWavesTest {
    private static final class Rolls extends Random {int calls;float value;@Override public float nextFloat(){calls++;return value;}}
    @Test void conversionUsesOnlyEligibleCommonCampaignSlotsAndPreservesRandomStreamOtherwise(){
        Rolls random=new Rolls();EnemyWaves waves=new EnemyWaves(random);
        assertFalse(waves.controller(EnemyType.COMMON,29.99f,true,0,0));
        assertFalse(waves.controller(EnemyType.COMMON,100,false,0,0));
        assertFalse(waves.controller(EnemyType.FAST,100,true,0,0));assertFalse(waves.controller(EnemyType.TANK,100,true,0,0));
        assertFalse(waves.controller(EnemyType.COMMON,100,true,1,0));assertFalse(waves.controller(EnemyType.COMMON,100,true,0,1));
        assertEquals(0,random.calls);assertTrue(waves.controller(EnemyType.COMMON,30,true,0,0));assertEquals(1,random.calls);
    }
    @Test void sharedRangedCapacityAndStrictChancePreventAnExtraSeventhRangedSource(){
        Rolls random=new Rolls();EnemyWaves waves=new EnemyWaves(random);
        assertFalse(waves.controller(EnemyType.COMMON,100,true,0,0,6,0));
        assertFalse(waves.controller(EnemyType.COMMON,100,true,0,0,0,2));assertEquals(0,random.calls);
        random.value=.14f;assertFalse(waves.controller(EnemyType.COMMON,100,true,0,0,5,1));
        random.value=.1399f;assertTrue(waves.controller(EnemyType.COMMON,100,true,0,0,5,1));assertEquals(2,random.calls);
        assertThrows(IllegalArgumentException.class,()->waves.controller(EnemyType.COMMON,-1,true,0,0));
        assertThrows(IllegalArgumentException.class,()->waves.controller(EnemyType.COMMON,30,true,-1,0));
        assertThrows(IllegalArgumentException.class,()->waves.controller(EnemyType.COMMON,30,true,0,0,-1,0));
        assertThrows(IllegalArgumentException.class,()->waves.controller(EnemyType.COMMON,Float.NaN,true,0,0));assertEquals(2,random.calls);
    }
}
