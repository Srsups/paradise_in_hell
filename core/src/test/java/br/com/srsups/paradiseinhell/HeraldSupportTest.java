package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HeraldSupportTest {
    private static final CombatEffects.LineOfSight CLEAR=(x,y,tx,ty)->true;
    private static final class Unit implements HeraldSupport.Member {
        float x,y,health=100;EnemyType type=EnemyType.COMMON;boolean archer,flyer,floor;
        StygianHerald herald,source;
        Unit(float x,float y){this.x=x;this.y=y;}
        Unit support(){herald=new StygianHerald();return this;}
        public float centerX(){return x;}public float centerY(){return y;}public float health(){return health;}
        public float maxHealth(){return 100;}public float strength(){return 1;}public boolean floorBoss(){return floor;}
        public EnemyType getType(){return type;}public boolean isArcher(){return archer;}public boolean isFlyer(){return flyer;}
        public boolean isSupport(){return herald!=null;}public StygianHerald herald(){return herald;}
        public void setSupportSource(StygianHerald source){this.source=source;}
        boolean protectedNow(){return source!=null&&source.active();}
        public void hurt(float damage){health-=damage*(protectedNow()?StygianHerald.RECEIVED_MULTIPLIER:1);if(health<=0&&herald!=null)herald.cancel();}
    }
    @Test void warningIsHarmlessAndOnlyTheTwoNearestEligibleAlliesReceiveProtection(){
        Unit source=new Unit(0,0).support(),a=new Unit(10,0),b=new Unit(20,0),c=new Unit(30,0);
        List<Unit> units=List.of(source,a,b,c);HeraldSupport.advance(.4f,units,CLEAR,u->true);
        assertTrue(source.herald.chanting());assertFalse(a.protectedNow());assertFalse(b.protectedNow());
        HeraldSupport.advance(.5f,units,CLEAR,u->true);
        assertTrue(a.protectedNow());assertTrue(b.protectedNow());assertFalse(c.protectedNow());assertFalse(source.protectedNow());
        a.hurt(10);assertEquals(93,a.health);assertEquals(100,b.health);
        HeraldSupport.advance(3,units,CLEAR,u->true);assertFalse(a.protectedNow());assertFalse(b.protectedNow());
    }
    @Test void rangeWallsAndUnsupportedRolesCannotReceiveProtection(){
        Unit source=new Unit(0,0).support(),tank=new Unit(10,0);tank.type=EnemyType.TANK;
        Unit edge=new Unit(96,0),outside=new Unit(96.1f,0),blocked=new Unit(0,10);
        Unit fast=new Unit(1,0);fast.type=EnemyType.FAST;
        Unit archer=new Unit(2,0);archer.archer=true;Unit flyer=new Unit(3,0);flyer.flyer=true;
        Unit support=new Unit(4,0).support(),boss=new Unit(5,0);boss.floor=true;
        Unit dead=new Unit(6,0);dead.health=0;
        List<Unit> units=List.of(source,tank,edge,outside,blocked,fast,archer,flyer,support,boss,dead);
        HeraldSupport.advance(.9f,units,(x,y,tx,ty)->ty==0,u->u==source);
        assertTrue(tank.protectedNow());assertTrue(edge.protectedNow());
        for(Unit unit:List.of(outside,blocked,fast,archer,flyer,support,boss,dead,source))assertFalse(unit.protectedNow());
    }
    @Test void multipleSourcesNeverMultiplyReductionAndDeadSourceStopsBeforeAnotherAttack(){
        Unit source=new Unit(0,0).support(),second=new Unit(1,0).support(),ally=new Unit(5,0);
        List<Unit> units=List.of(source,second,ally);HeraldSupport.advance(.9f,units,CLEAR,u->true);
        ally.hurt(10);assertEquals(93,ally.health);
        StygianHerald owner=ally.source;
        Unit emitter=owner==source.herald?source:second;emitter.hurt(1000);
        assertFalse(ally.protectedNow(),"An already bound source must stop shielding in the same attack queue");
        ally.hurt(10);assertEquals(83,ally.health);
        HeraldSupport.refresh(units,CLEAR,u->true);assertTrue(ally.protectedNow(),"The remaining emitter may supply one non-stacking reduction");
    }
    @Test void invisibleDeadOrRemovedEmittersReleaseTargetsAndRefreshNeverStartsAChant(){
        Unit source=new Unit(0,0).support(),ally=new Unit(5,0);var units=new ArrayList<>(List.of(source,ally));
        HeraldSupport.refresh(units,CLEAR,u->true);assertEquals(StygianHerald.Phase.SEEKING,source.herald.phase());
        HeraldSupport.advance(.9f,units,CLEAR,u->true);assertTrue(ally.protectedNow());
        float recovery=source.herald.secondsRemaining();HeraldSupport.refresh(units,CLEAR,u->true);
        assertEquals(recovery,source.herald.secondsRemaining());
        HeraldSupport.refresh(units,CLEAR,u->u!=source);assertFalse(ally.protectedNow());assertFalse(source.herald.active());
        source.herald.advance(6.9f,true,true);assertTrue(source.herald.active());HeraldSupport.refresh(units,CLEAR,u->true);
        units.remove(source);HeraldSupport.refresh(units,CLEAR,u->true);assertFalse(ally.protectedNow());
        units.add(source);HeraldSupport.refresh(units,CLEAR,u->true);source.health=0;
        HeraldSupport.refresh(units,CLEAR,u->true);assertFalse(ally.protectedNow());assertFalse(source.herald.active());
    }
    @Test void alliesLeavingRangeOrLineOfSightLoseCoverageAndNoHealthIsEverRestored(){
        Unit source=new Unit(0,0).support(),ally=new Unit(5,0);List<Unit> units=List.of(source,ally);
        ally.health=31;HeraldSupport.advance(.9f,units,CLEAR,u->true);assertEquals(31,ally.health);
        HeraldSupport.refresh(units,(x,y,tx,ty)->false,u->true);assertFalse(ally.protectedNow());assertFalse(source.herald.active());
        source.herald.advance(6.9f,true,true);ally.x=97;HeraldSupport.refresh(units,CLEAR,u->true);
        assertFalse(ally.protectedNow());assertFalse(source.herald.active());assertEquals(31,ally.health);
        assertThrows(IllegalArgumentException.class,()->HeraldSupport.advance(-1,units,CLEAR,u->true));
    }
}
