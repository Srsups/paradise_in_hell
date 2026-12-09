package br.com.srsups.paradiseinhell;

import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SupportWavesTest {
    private static final class Rolls extends Random {
        int calls;float value;
        @Override public float nextFloat(){calls++;return value;}
    }
    @Test void ineligibleSlotsPreserveRandomStreamAndNeverCreateSupportBeforeItsCampaignWindow(){
        Rolls rolls=new Rolls();EnemyWaves waves=new EnemyWaves(rolls);
        assertFalse(waves.support(EnemyType.COMMON,19.99f,true,0,0));
        assertFalse(waves.support(EnemyType.COMMON,100,false,0,0));
        assertFalse(waves.support(EnemyType.FAST,100,true,0,0));
        assertFalse(waves.support(EnemyType.TANK,100,true,0,0));
        assertFalse(waves.support(EnemyType.COMMON,100,true,1,0));
        assertFalse(waves.support(EnemyType.COMMON,100,true,0,1));
        assertEquals(0,rolls.calls);
        assertTrue(waves.support(EnemyType.COMMON,20,true,0,0));assertEquals(1,rolls.calls);
    }
    @Test void theInitialChanceIsStrictAndAllInputsAreCheckedBeforeRolling(){
        Rolls rolls=new Rolls();EnemyWaves waves=new EnemyWaves(rolls);rolls.value=.18f;
        assertFalse(waves.support(EnemyType.COMMON,20,true,0,0));
        rolls.value=.1799f;assertTrue(waves.support(EnemyType.COMMON,20,true,0,0));
        assertEquals(2,rolls.calls);
        assertThrows(IllegalArgumentException.class,()->waves.support(EnemyType.COMMON,-1,true,0,0));
        assertThrows(IllegalArgumentException.class,()->waves.support(EnemyType.COMMON,Float.NaN,true,0,0));
        assertThrows(IllegalArgumentException.class,()->waves.support(EnemyType.COMMON,20,true,-1,0));
        assertThrows(IllegalArgumentException.class,()->waves.support(EnemyType.COMMON,20,true,0,-1));
        assertEquals(2,rolls.calls);
    }
}
