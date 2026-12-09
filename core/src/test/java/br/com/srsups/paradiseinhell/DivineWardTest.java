package br.com.srsups.paradiseinhell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DivineWardTest {
    @Test void disabledWardsLeaveDamageUnchangedAndEnableIsIdempotent() {
        var ward=new DivineWard();ward.advance(100);
        assertFalse(ward.enabled());assertFalse(ward.protectedNow());assertEquals(1,ward.damageMultiplier());
        assertFalse(ward.breakOpen());ward.enable(true);ward.advance(1);
        ward.enable(true);assertEquals(1,ward.phaseRemaining());
        ward.advance(1);assertTrue(ward.protectedNow());
        ward.enable(false);assertEquals(1,ward.damageMultiplier());assertEquals(0,ward.phaseRemaining());
    }

    @Test void ordinaryCombatAlwaysGetsItsOwnFullDamageWindowWithoutTheSpark() {
        var ward=new DivineWard();ward.enable(true);
        assertEquals(1,ward.damageMultiplier());ward.advance(2);
        assertTrue(ward.protectedNow());assertEquals(.35f,ward.damageMultiplier());
        ward.advance(2.5f);assertFalse(ward.protectedNow());assertEquals(1,ward.damageMultiplier());
        assertEquals(5,ward.phaseRemaining());ward.advance(5);assertTrue(ward.protectedNow());
    }

    @Test void breakingAProtectionIsOneShotAndDoesNotBecomeAPermanentDamageBonus() {
        var ward=new DivineWard();ward.enable(true);
        assertFalse(ward.breakOpen());ward.advance(2);
        assertTrue(ward.breakOpen());assertFalse(ward.breakOpen());
        assertEquals(4,ward.exposedRemaining());assertEquals(1,ward.damageMultiplier());
        ward.advance(4);assertEquals(0,ward.exposedRemaining());assertEquals(1,ward.damageMultiplier());
        ward.advance(5);assertTrue(ward.protectedNow());assertEquals(.35f,ward.damageMultiplier());
    }

    @Test void framePartitioningAndLargeAdvancesPreserveTheCycle() {
        var whole=new DivineWard();var split=new DivineWard();whole.enable(true);split.enable(true);
        whole.advance(37.25f);
        for(int frame=0;frame<149;frame++)split.advance(.25f);
        assertEquals(whole.protectedNow(),split.protectedNow());
        assertEquals(whole.phaseRemaining(),split.phaseRemaining(),.00001f);
        assertDoesNotThrow(()->whole.advance(Float.MAX_VALUE));
        assertTrue(whole.phaseRemaining()>0);assertTrue(whole.phaseRemaining()<=DivineWard.OPEN_SECONDS);
        for(float invalid:new float[]{-1,Float.NaN,Float.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class,()->whole.advance(invalid));
    }

    @Test void eliteDamageUsesEffectiveReductionAndRuptureRestoresNormalDamage() {
        MiniBossEncounter mini=new MiniBossEncounter(0,0,EnemyDifficulty.BASE);
        mini.hurt(10);assertEquals(170,mini.health());
        mini.divineWard().enable(true);mini.divineWard().advance(2);mini.hurt(10);
        assertEquals(166.5f,mini.health(),.00001f);
        assertTrue(mini.divineWard().breakOpen());mini.hurt(10);assertEquals(156.5f,mini.health(),.00001f);
        assertEquals(18,mini.strength(),.00001f);

        BossEncounter boss=new BossEncounter();boss.divineWard().enable(true);boss.divineWard().advance(2);
        boss.hurt(10);assertEquals(BossEncounter.MAX_HEALTH-3.5f,boss.health(),.00001f);
        boss.divineWard().breakOpen();boss.hurt(10);assertEquals(BossEncounter.MAX_HEALTH-13.5f,boss.health(),.00001f);
        assertTrue(boss.floorBoss());assertEquals(Float.POSITIVE_INFINITY,boss.strength());
    }

    @Test void guardianIntroAndAirborneTimeNeverConsumeWardWindowsOrLoseImmunity() {
        BossEncounter boss=new BossEncounter();boss.divineWard().enable(true);
        boss.update(.5f,120,80,false);assertEquals(2,boss.divineWard().phaseRemaining());
        for(int frame=0;frame<3000&&!boss.airborne();frame++)boss.update(.01f,120,80,false);
        assertTrue(boss.airborne());float remaining=boss.divineWard().phaseRemaining(),health=boss.health();
        boss.hurt(100);assertEquals(health,boss.health());
        boss.update(.5f,120,80,false);
        assertTrue(boss.airborne());assertEquals(remaining,boss.divineWard().phaseRemaining());
        assertTrue(boss.leapVisible());assertEquals(0,boss.divineWard().exposedRemaining());
    }

    @Test void defeatedElitesDoNotContinueProtectionCycles() {
        MiniBossEncounter mini=new MiniBossEncounter(0,0,EnemyDifficulty.BASE);mini.divineWard().enable(true);
        mini.hurt(mini.maxHealth());float time=mini.divineWard().phaseRemaining();
        mini.update(10,100,100,new EnemyNavigation((x,y)->false),false);
        assertTrue(mini.defeated());assertEquals(time,mini.divineWard().phaseRemaining());
        BossEncounter boss=new BossEncounter();boss.divineWard().enable(true);boss.hurt(boss.maxHealth());
        boss.update(10,100,100,false);assertTrue(boss.defeated());assertEquals(2,boss.divineWard().phaseRemaining());
    }
}
