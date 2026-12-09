package br.com.srsups.paradiseinhell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StygianHeraldTest {
    @Test void visibleAllyStartsWarningBeforeProtectionAndRecoveryPreventsImmediateRecast(){
        StygianHerald herald=new StygianHerald();
        herald.advance(.45f,true,true);assertTrue(herald.chanting());assertFalse(herald.active());assertEquals(.5f,herald.progress(),.0001f);
        herald.advance(.45f,true,true);assertTrue(herald.active());assertEquals(3,herald.secondsRemaining());assertEquals(1,herald.progress());
        herald.advance(3,true,true);assertEquals(StygianHerald.Phase.RECOVERING,herald.phase());assertEquals(6,herald.secondsRemaining());
        herald.advance(5,true,true);assertFalse(herald.chanting());assertEquals(1,herald.secondsRemaining());
        herald.advance(1,true,true);assertEquals(StygianHerald.Phase.SEEKING,herald.phase());
        herald.advance(.1f,true,true);assertTrue(herald.chanting());assertFalse(herald.active());
    }
    @Test void noAllyOrInvisibleCasterCannotStartAndZeroTimeCannotTriggerAChant(){
        StygianHerald herald=new StygianHerald();
        herald.advance(100,false,true);herald.advance(100,true,false);herald.advance(0,true,true);
        assertEquals(StygianHerald.Phase.SEEKING,herald.phase());assertEquals(0,herald.progress());
    }
    @Test void leavingViewCancelsWarningOrProtectionWithoutRefreshingRecoveryEveryFrame(){
        for(float elapsed:new float[]{.4f,1f}){
            StygianHerald herald=new StygianHerald();herald.advance(elapsed,true,true);
            herald.advance(0,false,true);assertFalse(herald.chanting());assertFalse(herald.active());
            assertEquals(StygianHerald.Phase.RECOVERING,herald.phase());assertEquals(6,herald.secondsRemaining());
            herald.advance(1,false,true);assertEquals(5,herald.secondsRemaining());
            herald.advance(5,false,true);assertEquals(StygianHerald.Phase.SEEKING,herald.phase());
            herald.advance(.1f,true,true);assertTrue(herald.chanting());
        }
    }
    @Test void losingEveryAllyAndExplicitDeathCancellationEndProtection(){
        StygianHerald herald=new StygianHerald();herald.advance(1,true,true);assertTrue(herald.active());
        herald.advance(0,true,false);assertFalse(herald.active());
        herald.advance(7,true,true);assertTrue(herald.active());herald.cancel();assertFalse(herald.active());
    }
    @Test void longFramesConsumeWindowsWithoutQueuingOldProtectionAndInvalidTimeIsRejected(){
        StygianHerald herald=new StygianHerald();herald.advance(4,true,true);
        assertEquals(StygianHerald.Phase.RECOVERING,herald.phase());assertEquals(5.9f,herald.secondsRemaining(),.0001f);
        herald.advance(Float.MAX_VALUE,false,true);assertEquals(StygianHerald.Phase.SEEKING,herald.phase());
        herald.advance(Float.MAX_VALUE,true,true);assertTrue(Float.isFinite(herald.secondsRemaining()));
        assertThrows(IllegalArgumentException.class,()->herald.advance(-1,true,true));
        assertThrows(IllegalArgumentException.class,()->herald.advance(Float.NaN,true,true));
        assertThrows(IllegalArgumentException.class,()->herald.advance(Float.POSITIVE_INFINITY,true,true));
    }
}
