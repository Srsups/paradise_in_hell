package br.com.srsups.paradiseinhell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SceneApproachTest {
    @Test void walkingAndDashCrossTheWorldTriggerWithoutDependingOnFrameRate(){
        for(int fps:new int[]{60,120}){
            SceneApproach walk=new SceneApproach(240,56),dash=new SceneApproach(240,56);
            SceneTrigger walked=GuardianIntro.trigger(),dashed=GuardianIntro.trigger();boolean a=false,b=false;
            for(int i=0;i<fps;i++){
                float before=walk.y();walk.advance(1f/fps,0,1,false,50,220);
                a|=walked.test(240,before,walk.x(),walk.y());
                before=dash.y();dash.advance(1f/fps,0,1,i==0,50,220);
                b|=dashed.test(240,before,dash.x(),dash.y());
                if(i==fps/4)assertTrue(b,"Dash reaches the entry line promptly");
            }
            assertTrue(a&&b);assertTrue(dash.y()>walk.y());
            assertFalse(dashed.test(240,56,240,200),"One entry starts only one scene");
        }
    }
    @Test void preparationMotionStaysInsideTheArenaAndRejectsInvalidClock(){
        SceneApproach approach=new SceneApproach(240,56);
        approach.advance(10,1,-1,true,80,300);
        assertTrue(approach.x()<=BossEncounter.MAX_X-8);assertTrue(approach.y()>=BossEncounter.MIN_Y+8);
        assertThrows(IllegalArgumentException.class,()->approach.advance(-1,0,0,false,50,220));
        assertThrows(IllegalArgumentException.class,()->approach.advance(1,0,0,false,Float.NaN,220));
    }
    @Test void directingOnlyEndsActiveDashAndGuardWithoutRefillingResourcesOrClearingCooldowns(){
        PlayerState state=new PlayerState(Profession.GUERREIRO);state.tryDash();
        float stamina=state.getEstaminaAtual(),cooldown=state.dashCooldownRemaining(),life=state.getVida();
        assertTrue(state.isDashing());state.stopDirectedMotion();
        assertFalse(state.isDashing());assertFalse(state.guarding());
        assertEquals(stamina,state.getEstaminaAtual());assertEquals(cooldown,state.dashCooldownRemaining());assertEquals(life,state.getVida());
        state.stopDirectedMotion();assertEquals(stamina,state.getEstaminaAtual());
    }
}
