package br.com.srsups.paradiseinhell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StygianDistillerTest {
    @Test void throwLocksItsTargetAndCannotBeRefreshedByRepeatedRequests(){
        StygianDistiller model=new StygianDistiller();assertTrue(model.ready());
        assertTrue(model.tryCast(70,90));assertEquals(StygianDistiller.Phase.CASTING,model.phase());
        model.advance(.75f);assertEquals(.5f,model.progress(),.0001f);
        assertFalse(model.tryCast(100,110));assertEquals(70,model.aimX());assertEquals(90,model.aimY());
        assertEquals(1,model.castsStarted());model.advance(.75f);
        assertEquals(StygianDistiller.Phase.RECOVERING,model.phase());assertEquals(2,model.secondsRemaining());
        assertFalse(model.tryCast(100,110));model.advance(2);assertTrue(model.ready());
        assertTrue(model.tryCast(100,110));assertEquals(2,model.castsStarted());assertEquals(0,model.generation());
    }
    @Test void cancellationInvalidatesFieldsButRepeatedSuspensionDoesNotRefreshRecovery(){
        StygianDistiller model=new StygianDistiller();model.tryCast(10,20);model.advance(.5f);
        model.suspend();assertFalse(model.casting());assertTrue(model.suspended());long generation=model.generation();
        assertEquals(2,model.secondsRemaining());
        for(int i=0;i<20;i++){model.suspend();model.advance(.1f);}
        assertEquals(generation,model.generation());assertEquals(0,model.secondsRemaining(),.0001f);
        assertFalse(model.ready());model.resume();assertTrue(model.ready());assertTrue(model.tryCast(10,20));
        model.cancel();assertTrue(model.generation()>generation);assertFalse(model.casting());
    }
    @Test void largeAdvancesExpireWithoutReplayingThrowsAndInvalidInputDoesNotStartOne(){
        StygianDistiller model=new StygianDistiller();assertTrue(model.tryCast(0,0));
        model.advance(Float.MAX_VALUE);assertTrue(model.ready());assertEquals(1,model.castsStarted());
        assertEquals(0,model.secondsRemaining());assertFalse(model.casting());
        assertThrows(IllegalArgumentException.class,()->model.advance(-1));
        assertThrows(IllegalArgumentException.class,()->model.advance(Float.NaN));
        assertThrows(IllegalArgumentException.class,()->model.tryCast(Float.NaN,0));
        assertThrows(IllegalArgumentException.class,()->model.tryCast(0,Float.POSITIVE_INFINITY));
        assertEquals(1,model.castsStarted());
    }
}
