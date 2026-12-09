package br.com.srsups.paradiseinhell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CarrascoArrivalTest {
    private static CarrascoArrival arrival(boolean instant){return new CarrascoArrival(-80,170,140,80,instant);}
    private static void ready(CarrascoArrival arrival){arrival.observeAttackHeld(false);arrival.advance(CarrascoArrival.INPUT_DELAY);}
    private static CarrascoArrival flying(){CarrascoArrival arrival=arrival(true);ready(arrival);assertEquals(DialoguePlayback.Action.FINISHED,arrival.accept());return arrival;}

    @Test void announcementUsesTheFullRequestedLineAndTheDedicatedGuardianPortrait(){
        CarrascoArrival arrival=arrival(false);
        assertEquals(CarrascoArrival.Phase.DIALOGUE,arrival.phase());assertTrue(arrival.active());assertFalse(arrival.finished());
        assertEquals("Quem ousa causar esse tumulto todo no meu território? Ei você, vai lá resolver isso",arrival.dialogue().current().text());
        assertEquals(DialoguePortrait.GUARDIAN,arrival.dialogue().current().portrait());
        assertEquals("Guardião do Tártaro",arrival.dialogue().current().speaker());
        arrival.advance(20);assertEquals(CarrascoArrival.GUARDIAN_LINE,arrival.dialogue().visibleText());
        assertEquals(CarrascoArrival.Phase.DIALOGUE,arrival.phase(),"Text never auto-advances the announcement");
    }
    @Test void protectedInputRequiresBothTheDelayAndAReleasedAttack(){
        CarrascoArrival arrival=arrival(false);arrival.observeAttackHeld(true);arrival.advance(.3f);
        assertFalse(arrival.ready());assertNull(arrival.accept());arrival.observeAttackHeld(false);assertTrue(arrival.ready());
        assertEquals(DialoguePlayback.Action.REVEALED,arrival.accept());assertEquals(CarrascoArrival.Phase.DIALOGUE,arrival.phase());
        assertEquals(DialoguePlayback.Action.FINISHED,arrival.accept());assertEquals(CarrascoArrival.Phase.FLIGHT,arrival.phase());
        CarrascoArrival early=arrival(true);early.observeAttackHeld(false);early.advance(.19f);assertFalse(early.ready());assertNull(early.accept());
        early.advance(.02f);assertTrue(early.ready());assertEquals(DialoguePlayback.Action.FINISHED,early.accept());
    }
    @Test void flightUsesAnArcAndArrivesAtTheExactGroundPointBeforeTheCommit(){
        CarrascoArrival arrival=flying();CarrascoArrival.Visual start=arrival.visual();
        assertEquals(-80,start.x());assertEquals(170,start.y());assertEquals(-55,start.rotation());assertFalse(arrival.takeLandingCommit());
        arrival.advance(.35f);CarrascoArrival.Visual middle=arrival.visual();
        assertEquals(30,middle.x(),.0001f);assertTrue(middle.y()>(170+80)/2f);assertTrue(middle.rotation()>-55&&middle.rotation()<0);
        arrival.advance(.35f);assertEquals(CarrascoArrival.Phase.LANDING,arrival.phase());
        assertEquals(140,arrival.visual().x());assertEquals(80,arrival.visual().y());assertEquals(0,arrival.visual().rotation());
        assertFalse(arrival.takeLandingCommit());assertTrue(arrival.takeLandingImpact());assertFalse(arrival.takeLandingImpact());
        arrival.advance(CarrascoArrival.LANDING_SECONDS);assertTrue(arrival.finished());assertFalse(arrival.active());
        assertTrue(arrival.takeLandingCommit());assertFalse(arrival.takeLandingCommit());assertFalse(arrival.takeLandingImpact());
    }
    @Test void aLongPresentationStepStopsAtTheLandingWithoutDuplicatingTheCommit(){
        CarrascoArrival arrival=flying();arrival.advance(50);
        assertTrue(arrival.finished());assertEquals(CarrascoArrival.INPUT_DELAY+CarrascoArrival.FLIGHT_SECONDS+CarrascoArrival.LANDING_SECONDS,arrival.elapsed(),.0001f);
        assertEquals(1,arrival.visual().progress());assertTrue(arrival.takeLandingImpact());assertTrue(arrival.takeLandingCommit());
        arrival.advance(50);assertFalse(arrival.takeLandingCommit());assertFalse(arrival.takeLandingImpact());
    }
    @Test void pauseFreezesTheDialogueFlightAndLandingClocks(){
        for(CarrascoArrival.Phase phase:new CarrascoArrival.Phase[]{CarrascoArrival.Phase.DIALOGUE,CarrascoArrival.Phase.FLIGHT,CarrascoArrival.Phase.LANDING}){
            CarrascoArrival arrival=phase==CarrascoArrival.Phase.DIALOGUE?arrival(false):flying();
            if(phase==CarrascoArrival.Phase.LANDING)arrival.skipToLanding();
            float elapsed=arrival.elapsed(),local=arrival.phaseElapsed();CarrascoArrival.Visual visual=arrival.visual();
            String text=arrival.dialogue()==null?null:arrival.dialogue().visibleText();
            arrival.togglePause();arrival.advance(10);assertTrue(arrival.paused());assertEquals(phase,arrival.phase());
            assertEquals(elapsed,arrival.elapsed());assertEquals(local,arrival.phaseElapsed());assertEquals(visual,arrival.visual());
            if(text!=null)assertEquals(text,arrival.dialogue().visibleText());assertNull(arrival.accept());
            arrival.skipToLanding();assertEquals(phase,arrival.phase());arrival.togglePause();arrival.advance(.05f);assertTrue(arrival.elapsed()>elapsed);
        }
    }
    @Test void skipAlwaysLandsAndCannotBeUsedToRestartTheLandingTimer(){
        CarrascoArrival arrival=arrival(false);arrival.skipToLanding();assertEquals(CarrascoArrival.Phase.LANDING,arrival.phase());
        assertEquals(140,arrival.visual().x());assertEquals(80,arrival.visual().y());assertNull(arrival.dialogue());
        arrival.advance(.2f);float elapsed=arrival.phaseElapsed();arrival.skipToLanding();assertEquals(elapsed,arrival.phaseElapsed());
        assertFalse(arrival.takeLandingCommit());arrival.advance(.3f);assertTrue(arrival.takeLandingCommit());assertFalse(arrival.takeLandingCommit());
    }
    @Test void disposalCancelsPresentationAndAnyPendingSpawnOrSound(){
        for(boolean completed:new boolean[]{false,true}){
            CarrascoArrival arrival=flying();arrival.advance(completed?5:.2f);arrival.cancel();arrival.cancel();
            assertTrue(arrival.cancelled());assertFalse(arrival.active());assertFalse(arrival.finished());assertFalse(arrival.paused());
            float elapsed=arrival.elapsed();arrival.advance(10);assertEquals(elapsed,arrival.elapsed());
            assertFalse(arrival.takeLandingCommit());assertFalse(arrival.takeLandingImpact());assertNull(arrival.dialogue());
        }
    }
    @Test void modalReturnRearmsBothPartsOfTheInputGuard(){
        CarrascoArrival arrival=arrival(true);ready(arrival);assertTrue(arrival.ready());arrival.suspendInput();
        assertFalse(arrival.ready());arrival.advance(.3f);assertFalse(arrival.ready());assertNull(arrival.accept());
        arrival.observeAttackHeld(false);assertTrue(arrival.ready());
        arrival.suspendInput();arrival.observeAttackHeld(false);arrival.advance(.19f);assertFalse(arrival.ready());
        arrival.advance(.02f);assertTrue(arrival.ready());
    }
    @Test void invalidPositionsAndTimeNeverPoisonPresentationState(){
        for(float invalid:new float[]{Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY}){
            assertThrows(IllegalArgumentException.class,()->new CarrascoArrival(invalid,0,0,0,false));
            assertThrows(IllegalArgumentException.class,()->new CarrascoArrival(0,invalid,0,0,false));
            assertThrows(IllegalArgumentException.class,()->new CarrascoArrival(0,0,invalid,0,false));
            assertThrows(IllegalArgumentException.class,()->new CarrascoArrival(0,0,0,invalid,false));
        }
        CarrascoArrival arrival=flying();CarrascoArrival.Visual before=arrival.visual();float elapsed=arrival.elapsed();
        for(float invalid:new float[]{-.01f,Float.NaN,Float.POSITIVE_INFINITY})assertThrows(IllegalArgumentException.class,()->arrival.advance(invalid));
        assertEquals(before,arrival.visual());assertEquals(elapsed,arrival.elapsed());
        arrival.togglePause();assertThrows(IllegalArgumentException.class,()->arrival.advance(Float.NaN));
    }
    @Test void textPreferenceRevealsTheWholeLineWithoutStartingTheFlight(){
        CarrascoArrival arrival=arrival(false);assertFalse(arrival.instantText());arrival.instantText(true);
        assertTrue(arrival.instantText());assertEquals(CarrascoArrival.GUARDIAN_LINE,arrival.dialogue().visibleText());
        arrival.instantText(false);assertFalse(arrival.instantText());assertTrue(arrival.dialogue().complete());
        assertEquals(CarrascoArrival.Phase.DIALOGUE,arrival.phase());assertFalse(arrival.takeLandingCommit());
    }
    @Test void finiteCoordinatesCannotOverflowTheTrajectoryInterpolation(){
        CarrascoArrival arrival=new CarrascoArrival(-Float.MAX_VALUE,Float.MAX_VALUE,Float.MAX_VALUE,-Float.MAX_VALUE,true);
        ready(arrival);arrival.accept();arrival.advance(.35f);
        assertTrue(Float.isFinite(arrival.visual().x()));assertTrue(Float.isFinite(arrival.visual().y()));
        assertTrue(Float.isFinite(arrival.visual().rotation()));
    }
}
