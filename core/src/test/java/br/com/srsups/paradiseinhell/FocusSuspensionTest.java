package br.com.srsups.paradiseinhell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FocusSuspensionTest {
    private static FocusSuspension returned() {
        FocusSuspension state=new FocusSuspension();state.windowState(false,false);state.windowState(true,false);return state;
    }
    private static void ready(FocusSuspension state) {
        state.advance(FocusSuspension.READ_SECONDS,false,false);assertTrue(state.ready());assertTrue(state.blocking());
    }
    private static void confirmedAndReleased(FocusSuspension state) {
        ready(state);state.advance(0,true,true);
        assertTrue(state.confirming());assertTrue(state.blocking());assertFalse(state.ready());
        state.advance(0,false,false);assertFalse(state.blocking());assertFalse(state.confirming());
    }

    @Test void defaultDoesNotInterruptStartupAndInspectionDoesNotChangeIt() {
        FocusSuspension state=new FocusSuspension();
        assertTrue(state.available());assertFalse(state.blocking());assertFalse(state.ready());
        assertFalse(state.confirming());assertEquals(0,state.remaining());
        state.windowState(true,false);state.resume();state.advance(20,true,true);state.advance(0,false,false);
        assertFalse(state.blocking());assertEquals(0,state.remaining());
    }

    @Test void focusLossBlocksAndReturningRequiresDelayAndFreshConfirmation() {
        FocusSuspension state=new FocusSuspension();state.windowState(false,false);
        assertFalse(state.available());assertTrue(state.blocking());assertEquals(.2f,state.remaining());
        state.advance(10,false,true);assertFalse(state.ready());assertFalse(state.confirming());assertEquals(.2f,state.remaining());
        state.windowState(true,false);assertTrue(state.available());assertTrue(state.blocking());
        state.advance(.1f,false,false);assertFalse(state.ready());state.advance(.11f,false,false);
        assertTrue(state.ready());assertTrue(state.blocking());
        state.advance(0,true,true);assertTrue(state.confirming());assertTrue(state.blocking());
        state.advance(.5f,true,false);assertTrue(state.blocking());
        state.advance(0,false,false);assertFalse(state.blocking());assertFalse(state.confirming());
    }

    @Test void releasingBeforeTheDelayDoesNotAuthorizeAHeldKeyAtTheDeadline() {
        FocusSuspension state=returned();state.advance(.1f,false,false);state.advance(.2f,true,true);
        assertEquals(0,state.remaining());assertFalse(state.ready());assertFalse(state.confirming());
        state.advance(0,true,false);assertFalse(state.ready());
        state.advance(0,false,false);assertTrue(state.ready());state.advance(0,true,true);assertTrue(state.confirming());
    }

    @Test void staleConfirmCannotArmAndConfirmInTheSameFrame() {
        FocusSuspension state=returned();state.advance(2,false,true);
        assertFalse(state.ready());assertFalse(state.confirming());assertTrue(state.blocking());
        state.advance(0,false,false);assertTrue(state.ready());
        state.advance(0,false,true);assertTrue(state.confirming());assertTrue(state.blocking());
        state.advance(0,false,true);assertTrue(state.blocking());
        state.advance(0,false,false);assertFalse(state.blocking());
    }

    @Test void heldMovementOrAttackCannotArmTheReturnEvenWithRepeatedConfirms() {
        FocusSuspension state=returned();
        for(int i=0;i<30;i++)state.advance(.05f,true,true);
        assertEquals(0,state.remaining());assertFalse(state.ready());assertFalse(state.confirming());
        state.advance(0,false,false);assertTrue(state.ready());
        state.advance(0,true,true);state.advance(10,true,false);assertTrue(state.confirming());
        state.advance(0,false,false);assertFalse(state.blocking());
    }

    @Test void duplicatesDoNotRestartDelayReadinessOrAcceptedConfirmation() {
        FocusSuspension state=returned();state.advance(.1f,false,false);
        state.windowState(true,false);state.resume();assertEquals(.1f,state.remaining(),.000001f);
        state.advance(.11f,false,false);assertTrue(state.ready());
        state.windowState(true,false);state.resume();assertTrue(state.ready());
        state.advance(0,true,true);state.windowState(true,false);state.resume();assertTrue(state.confirming());
        state.advance(0,false,false);state.windowState(true,false);state.resume();assertFalse(state.blocking());
    }

    @Test void minimizationBlocksEvenWithFocusAndRestoringDoesNotImplyFocus() {
        FocusSuspension state=new FocusSuspension();state.windowState(true,true);
        assertFalse(state.available());assertTrue(state.blocking());
        state.windowState(false,true);state.windowState(false,false);state.advance(1,false,false);
        assertFalse(state.available());assertFalse(state.ready());assertEquals(.2f,state.remaining());
        state.windowState(true,false);confirmedAndReleased(state);
    }

    @Test void lifecyclePauseAndWindowAvailabilityCanRecoverInEitherOrder() {
        for(boolean windowFirst:new boolean[]{false,true}) {
            FocusSuspension state=new FocusSuspension();state.pause();state.windowState(false,true);
            if(windowFirst){state.windowState(true,false);assertFalse(state.available());state.resume();}
            else {state.resume();assertFalse(state.available());state.windowState(true,false);}
            assertTrue(state.available());assertTrue(state.blocking());confirmedAndReleased(state);
        }
    }

    @Test void duplicateLifecycleEventsAreFactsRatherThanAReferenceCounter() {
        FocusSuspension state=new FocusSuspension();state.pause();state.pause();state.pause();
        assertFalse(state.available());state.resume();assertTrue(state.available());
        ready(state);state.resume();assertTrue(state.ready());
        state.advance(0,true,true);state.advance(0,false,false);state.resume();assertFalse(state.blocking());
    }

    @Test void refocusDuringReadinessOrConfirmationAlwaysStartsAnotherProtectedReturn() {
        for(boolean confirming:new boolean[]{false,true}) {
            FocusSuspension state=returned();ready(state);if(confirming)state.advance(0,true,true);
            state.windowState(false,false);assertFalse(state.ready());assertFalse(state.confirming());
            state.windowState(true,false);assertEquals(.2f,state.remaining());
            state.advance(.21f,true,true);assertFalse(state.ready());assertFalse(state.confirming());
            state.advance(0,false,false);assertTrue(state.ready());
            state.pause();assertFalse(state.available());assertFalse(state.ready());
            state.resume();assertEquals(.2f,state.remaining());assertFalse(state.ready());
            confirmedAndReleased(state);
        }
    }

    @Test void zeroDeltaCanObserveReleaseAndConfirmButCannotBypassDelay() {
        FocusSuspension state=returned();state.advance(0,false,false);assertFalse(state.ready());assertEquals(.2f,state.remaining());
        ready(state);state.advance(0,true,true);assertTrue(state.confirming());
        state.advance(0,false,false);assertFalse(state.blocking());
    }

    @Test void invalidDeltasAreRejectedWithoutChangingAnyStage() {
        for(float invalid:new float[]{-.01f,Float.NaN,Float.NEGATIVE_INFINITY,Float.POSITIVE_INFINITY}) {
            FocusSuspension state=returned();
            assertThrows(IllegalArgumentException.class,()->state.advance(invalid,false,true));
            assertTrue(state.available());assertTrue(state.blocking());assertEquals(.2f,state.remaining());
            assertFalse(state.ready());assertFalse(state.confirming());
        }
    }

    @Test void unavailableLifecycleTimeCannotCountAsTheReturnDelay() {
        FocusSuspension state=new FocusSuspension();state.pause();state.advance(100,false,false);
        assertEquals(.2f,state.remaining());assertFalse(state.ready());
        state.resume();assertEquals(.2f,state.remaining());state.advance(.11f,false,false);assertFalse(state.ready());
        state.advance(.1f,false,false);assertTrue(state.ready());assertTrue(state.blocking());
    }
}
