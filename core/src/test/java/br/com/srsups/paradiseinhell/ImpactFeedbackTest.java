package br.com.srsups.paradiseinhell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ImpactFeedbackTest {
    @Test void aStrongHitConsumesOnlyItsPortionOfTheNextFrame() {
        var impact=new ImpactFeedback();
        impact.weaponHit(WeaponType.BOW,5,false,false);
        assertEquals(0,impact.advance(.01f,HudSettings.DEFAULT));
        assertEquals(.025f,impact.remaining(),.00001f);
        assertEquals(.025f,impact.advance(.05f,HudSettings.DEFAULT),.00001f);
        assertEquals(0,impact.remaining());
    }
    @Test void frameSplittingPreservesTheSameSimulationBudget() {
        var one=new ImpactFeedback();var many=new ImpactFeedback();
        one.weaponHit(WeaponType.SWORD,8,false,false);many.weaponHit(WeaponType.SWORD,8,false,false);
        float expected=one.advance(.1f,HudSettings.DEFAULT),actual=0;
        for(int frame=0;frame<10;frame++)actual+=many.advance(.01f,HudSettings.DEFAULT);
        assertEquals(expected,actual,.00001f);
    }
    @Test void pistolAndSpellBurstsHaveNoStopUntilAnEliteFinishes() {
        for(WeaponType weapon:new WeaponType[]{WeaponType.PISTOL,WeaponType.WAND,WeaponType.CURSE,WeaponType.SOUL}) {
            var impact=new ImpactFeedback();float simulated=0;
            for(int frame=0;frame<300;frame++) {
                impact.weaponHit(weapon,50,false,true);
                simulated+=impact.advance(.01f,HudSettings.DEFAULT);
            }
            assertEquals(3,simulated,.0001f);
            impact.clear();impact.weaponHit(weapon,50,true,true);
            assertEquals(ImpactFeedback.MAX_STOP,impact.remaining());
        }
    }
    @Test void simultaneousCleaveAndRepeatingContactsCannotStackOrRefreshTheStop() {
        var impact=new ImpactFeedback();
        for(int hit=0;hit<200;hit++)impact.weaponHit(WeaponType.SCYTHE,6,false,true);
        assertEquals(.04f,impact.remaining());
        assertEquals(.01f,impact.advance(.05f,HudSettings.DEFAULT),.00001f);
        for(int hit=0;hit<200;hit++)impact.weaponHit(WeaponType.SCYTHE,6,false,true);
        assertEquals(0,impact.remaining());
        assertEquals(.05f,impact.advance(.05f,HudSettings.DEFAULT));
    }
    @Test void preferencesDisableAnAlreadyPendingStopAndShakeImmediately() {
        var impact=new ImpactFeedback();impact.weaponHit(WeaponType.SWORD,8,false,false);
        HudSettings off=HudSettings.DEFAULT.withHitStop(false).withShake(HudSettings.Shake.OFF);
        assertEquals(.01f,impact.advance(.01f,off));
        assertEquals(0,impact.remaining());assertEquals(0,impact.offsetX(off));assertEquals(0,impact.offsetY(off));
        var normal=HudSettings.DEFAULT.withShake(HudSettings.Shake.NORMAL);
        assertEquals(impact.offsetX(normal)*.45f,impact.offsetX(HudSettings.DEFAULT),.00001f);
    }
    @Test void defensesAndProtectionHaveDistinctImpactsAndAllPresentationExpires() {
        var impact=new ImpactFeedback();impact.receive(0,false,false);
        assertEquals(0,impact.remaining());assertEquals(0,impact.offsetX(HudSettings.DEFAULT));
        impact.receive(0,true,false);assertEquals(0,impact.remaining());
        assertNotEquals(0,impact.offsetX(HudSettings.DEFAULT));
        impact.clear();impact.receive(15,false,false);assertTrue(impact.remaining()>0);
        impact.advance(1,HudSettings.DEFAULT);assertEquals(0,impact.offsetY(HudSettings.DEFAULT));
        impact.weaponHit(WeaponType.BOW,5,false,false);impact.clear();
        assertEquals(0,impact.remaining());assertEquals(0,impact.offsetX(HudSettings.DEFAULT));
    }
    @Test void ineffectiveHitsCannotCreatePresentationAndInvalidTimeIsRejected() {
        var impact=new ImpactFeedback();
        for(float damage:new float[]{0,-1,Float.NaN,Float.POSITIVE_INFINITY})impact.weaponHit(WeaponType.BOW,damage,true,true);
        assertEquals(0,impact.remaining());assertEquals(0,impact.offsetX(HudSettings.DEFAULT));
        for(float delta:new float[]{-1,Float.NaN,Float.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class,()->impact.advance(delta,HudSettings.DEFAULT));
    }
    @Test void receivingDamagePromotesAWeakOffensivePulseWithoutStackingTheBudget() {
        var impact=new ImpactFeedback();impact.weaponHit(WeaponType.PISTOL,2,false,false);
        float weak=impact.offsetX(HudSettings.DEFAULT);
        impact.receive(20,false,false);
        assertTrue(impact.remaining()>0);assertTrue(impact.offsetX(HudSettings.DEFAULT)>weak);
        impact.advance(.025f,HudSettings.DEFAULT);
        float remaining=impact.remaining();
        for(int hit=0;hit<100;hit++)impact.receive(20,false,false);
        assertEquals(remaining,impact.remaining());
        assertTrue(.025f+remaining<=ImpactFeedback.MAX_STOP);
    }
}
