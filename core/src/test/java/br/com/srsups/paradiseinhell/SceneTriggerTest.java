package br.com.srsups.paradiseinhell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SceneTriggerTest {
    @Test void sweptDashesCrossTheWholeRegionAndConsumeOnlyOnce() {
        SceneTrigger trigger=new SceneTrigger(100,70,20,12);
        assertTrue(trigger.test(0,76,240,76));assertTrue(trigger.consumed());
        assertFalse(trigger.test(240,76,0,76));assertFalse(trigger.test(110,76,110,76));
        for(float x:new float[]{BossEncounter.MIN_X+8,240,BossEncounter.MAX_X-8})
            assertTrue(GuardianIntro.trigger().test(x,56,x,112),"The Guardian entry must also cover the walkable arena edges");
    }
    @Test void disjointParallelAndDiagonalSegmentsDoNotFire() {
        SceneTrigger trigger=new SceneTrigger(100,70,20,12);
        assertFalse(trigger.test(0,69,240,69));assertFalse(trigger.test(90,0,90,200));
        assertFalse(trigger.test(0,0,80,60));assertFalse(trigger.consumed());
        assertTrue(trigger.test(0,0,220,152));
    }
    @Test void initialInsidePolicyIsExplicitAndLeavingDoesNotCountAsAnEntry() {
        assertTrue(new SceneTrigger(0,0,10,10,true).test(5,5,5,5));
        SceneTrigger crossing=new SceneTrigger(0,0,10,10,false);
        assertFalse(crossing.test(5,5,15,5));assertFalse(crossing.consumed());
        assertTrue(crossing.test(15,5,5,5));
    }
    @Test void worldCoordinatesCanBeNegativeAndMalformedGeometryIsRejected() {
        assertTrue(new SceneTrigger(-120,-40,8,16).cross(-140,-32,-100,-32));
        assertThrows(IllegalArgumentException.class,()->new SceneTrigger(0,0,0,2));
        assertThrows(IllegalArgumentException.class,()->new SceneTrigger(0,Float.NaN,2,2));
        assertThrows(IllegalArgumentException.class,()->new SceneTrigger(0,0,2,2).test(0,0,Float.POSITIVE_INFINITY,1));
    }
}
