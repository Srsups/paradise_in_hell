package br.com.srsups.paradiseinhell;

import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OmenCombatTest {
    @Test void eligibleConversionsUseTheirOwnProbabilitiesWithoutCreatingMoreMembers() {
        EnemyWaves waves=new EnemyWaves(new Random(817));int bats=0,watchers=0,usualArchers=0;
        for(int i=0;i<20_000;i++) {
            if(waves.flyer(EnemyType.COMMON,RoomOmen.NINHADA,0,0))bats++;
            if(waves.archer(EnemyType.COMMON,30,true,0,0,RoomOmen.VIGILIA))watchers++;
            if(waves.archer(EnemyType.COMMON,30,true,0,0,RoomOmen.NONE))usualArchers++;
        }
        assertEquals(.35,bats/20_000d,.02);assertEquals(.4,watchers/20_000d,.02);assertEquals(.2,usualArchers/20_000d,.02);
    }

    @Test void ordinaryFlyerConversionsStopAtTheirLiveAndPerWaveLimits() {
        EnemyWaves waves=new EnemyWaves(new Random(){@Override public float nextFloat(){return 0;}});
        assertTrue(waves.flyer(EnemyType.COMMON,RoomOmen.NINHADA,9,0));
        assertFalse(waves.flyer(EnemyType.COMMON,RoomOmen.NINHADA,10,0));
        assertFalse(waves.flyer(EnemyType.COMMON,RoomOmen.NINHADA,14,0)); // A dedicated bando can already contain more than ten.
        assertFalse(waves.flyer(EnemyType.COMMON,RoomOmen.NINHADA,0,1));
        for(RoomOmen omen:new RoomOmen[]{RoomOmen.NONE,RoomOmen.PROCISSAO,RoomOmen.VIGILIA})
            assertFalse(waves.flyer(EnemyType.COMMON,omen,0,0));
        for(EnemyType type:new EnemyType[]{EnemyType.FAST,EnemyType.TANK})
            assertFalse(waves.flyer(type,RoomOmen.NINHADA,0,0));
    }

    @Test void strongerArcherChanceKeepsTheExistingIntroductionAndCrowdLimits() {
        EnemyWaves waves=new EnemyWaves(new Random(){@Override public float nextFloat(){return .3f;}});
        assertTrue(waves.archer(EnemyType.COMMON,15,true,0,0,RoomOmen.VIGILIA));
        assertFalse(waves.archer(EnemyType.COMMON,15,true,0,0,RoomOmen.NONE));
        assertFalse(waves.archer(EnemyType.COMMON,14.99f,true,0,0,RoomOmen.VIGILIA));
        assertFalse(waves.archer(EnemyType.COMMON,100,true,6,0,RoomOmen.VIGILIA));
        assertFalse(waves.archer(EnemyType.COMMON,100,true,0,2,RoomOmen.VIGILIA));
        assertFalse(waves.archer(EnemyType.COMMON,100,false,0,0,RoomOmen.VIGILIA));
        for(EnemyType type:new EnemyType[]{EnemyType.FAST,EnemyType.TANK})
            assertFalse(waves.archer(type,100,true,0,0,RoomOmen.VIGILIA));
    }

    @Test void IneligibleCandidatesDoNotConsumeTheWaveRandomSequence() {
        Random forbidden=new Random(){@Override public float nextFloat(){throw new AssertionError("Ineligible conversion consulted RNG");}};
        EnemyWaves waves=new EnemyWaves(forbidden);
        assertFalse(waves.flyer(EnemyType.COMMON,RoomOmen.NONE,0,0));
        assertFalse(waves.flyer(EnemyType.COMMON,RoomOmen.NINHADA,10,0));
        assertFalse(waves.archer(EnemyType.COMMON,0,true,0,0,RoomOmen.VIGILIA));
        assertFalse(waves.archer(EnemyType.TANK,30,true,0,0,RoomOmen.VIGILIA));
    }
}
