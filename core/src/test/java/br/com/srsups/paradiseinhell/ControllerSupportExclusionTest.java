package br.com.srsups.paradiseinhell;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ControllerSupportExclusionTest {
    private static final class Unit implements HeraldSupport.Member {
        boolean support,controller;float x;StygianHerald model=new StygianHerald(),source;
        public EnemyType getType(){return EnemyType.COMMON;}public boolean isArcher(){return false;}public boolean isFlyer(){return false;}
        public boolean isSupport(){return support;}public boolean isController(){return controller;}public StygianHerald herald(){return support?model:null;}
        public void setSupportSource(StygianHerald source){this.source=source;}
        public float centerX(){return x;}public float centerY(){return 0;}public float health(){return 22;}public float maxHealth(){return 22;}
        public float strength(){return 2;}public void hurt(float damage){}
    }
    @Test void commonGoalIdentityNeverLetsTheHeraldProtectTheTerrainController(){
        Unit herald=new Unit();herald.support=true;
        Unit controller=new Unit();controller.controller=true;controller.x=5;
        Unit common=new Unit();common.x=10;
        HeraldSupport.advance(.9f,List.of(herald,controller,common),(x,y,tx,ty)->true,u->true);
        assertNull(controller.source);assertSame(herald.model,common.source);assertTrue(herald.model.active());
    }
}
