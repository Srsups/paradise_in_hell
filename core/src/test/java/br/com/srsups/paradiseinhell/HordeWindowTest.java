package br.com.srsups.paradiseinhell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HordeWindowTest {
    @Test void liveThreatGateMatchesEveryQuietBoundaryWithoutConsumingTheHorde(){
        HordeSchedule observed=new HordeSchedule(19),control=new HordeSchedule(19);
        float[] times={0,31.9f,32,34.9f,35,39.9f,40,43.9f,44,71.9f,72,75,80,84};
        for(float time:times){
            boolean allowed=HordeSchedule.allowsRegularAt(time);
            assertEquals(control.update(time,time,true,ArenaVariation.BALANCED,0),
                observed.update(time,time,true,ArenaVariation.BALANCED,0));
            assertEquals(observed.allowsRegularSpawns(),allowed,"Boundary "+time);
        }
        assertThrows(IllegalArgumentException.class,()->HordeSchedule.allowsRegularAt(-1));
        assertThrows(IllegalArgumentException.class,()->HordeSchedule.allowsRegularAt(Float.NaN));
    }
}
