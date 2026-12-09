package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DistillerFieldsTest {
    private static final class Unit implements DistillerFields.Member {
        float x,y,health=22,damage=8;boolean controller=true;StygianDistiller model=new StygianDistiller();
        Unit(float x,float y){this.x=x;this.y=y;}
        public boolean isController(){return controller;}public StygianDistiller distiller(){return model;}
        public float fieldDamage(){return damage;}public float centerX(){return x;}public float centerY(){return y;}
        public float health(){return health;}public float maxHealth(){return 22;}public float strength(){return 2.2f;}
        public void hurt(float damage){health-=damage;if(health<=0)model.cancel();}
    }
    private static EnemyNavigation open(){return new EnemyNavigation((x,y)->false);}
    private static DistillerFields active(Unit source,EnemyNavigation nav){
        DistillerFields fields=new DistillerFields();fields.advance(DistillerFields.WARNING_SECONDS,List.of(source),100,0,nav,u->true,true);return fields;
    }
    @Test void warningAndProjectileOriginStayFixedWhileThePlayerAndCasterMove(){
        Unit source=new Unit(0,0);EnemyNavigation nav=open();DistillerFields fields=new DistillerFields();
        fields.advance(.4f,List.of(source),100,0,nav,u->true,true);assertEquals(1,fields.zones().size());
        DistillerFields.Zone zone=fields.zones().getFirst();assertTrue(zone.warning());assertFalse(zone.active());
        assertNull(fields.pollHit(100,0,8));assertEquals(1,fields.newCasts().size());
        source.x=20;source.y=5;fields.advance(.4f,List.of(source),110,25,nav,u->true,true);
        assertEquals(100,zone.x());assertEquals(0,zone.y());assertEquals(0,zone.originX());assertEquals(0,zone.originY());
        assertTrue(fields.newCasts().isEmpty());assertEquals(100,source.model.aimX());assertEquals(0,source.model.aimY());
        fields.advance(.71f,List.of(source),110,25,nav,u->true,true);assertTrue(zone.active());
        assertNotNull(fields.pollHit(100,0,8));assertEquals(100,zone.x());
    }
    @Test void onlyOneSharedGroundTickCanResolveAcrossOverlappingPools(){
        Unit a=new Unit(0,0),b=new Unit(0,10);b.damage=12;var units=List.of(a,b);EnemyNavigation nav=open();
        DistillerFields fields=new DistillerFields();fields.advance(DistillerFields.WARNING_SECONDS,units,100,0,nav,u->true,true);
        assertEquals(2,fields.zones().size());DistillerFields.Threat hit=fields.pollHit(100,0,8);assertNotNull(hit);
        assertEquals(12,hit.hit().damage());assertSame(b,hit.source());assertEquals(CombatHit.Kind.GROUND,hit.hit().kind());
        assertTrue(hit.hit().label().contains(StygianDistiller.NAME));assertNull(fields.pollHit(100,0,8));
        fields.advance(.79f,units,100,0,nav,u->true,true);assertNull(fields.pollHit(100,0,8));
        fields.advance(.02f,units,100,0,nav,u->true,true);assertNotNull(fields.pollHit(100,0,8));
    }
    @Test void opaqueFootprintCanRejectAHitEvenWhenThePlayerCenterWouldOverlap(){
        Unit source=new Unit(0,0);DistillerFields fields=active(source,open());
        assertNull(fields.pollHit(100,0,(x,y,radius)->false));assertEquals(0,fields.hitCooldownRemaining());
        DistillerFields.Threat hit=fields.pollHit(100,0,(x,y,radius)->x==100&&y==0&&radius==22);
        assertNotNull(hit);assertEquals(8,hit.hit().damage());
    }
    @Test void casterDeathAndReconfigurationInvalidateFieldsBeforeAnotherHitInTheSameQueue(){
        Unit source=new Unit(0,0);DistillerFields fields=active(source,open());DistillerFields.Zone zone=fields.zones().getFirst();
        source.hurt(100);assertFalse(zone.valid());assertNull(fields.pollHit(100,0,8));
        source=new Unit(0,0);fields=active(source,open());source.model=new StygianDistiller();
        assertFalse(fields.zones().getFirst().valid());assertNull(fields.pollHit(100,0,8));
    }
    @Test void invisibilityRemovalAndHordeQuietPhasesCancelWithoutStartingNewCasts(){
        Unit source=new Unit(0,0);EnemyNavigation nav=open();List<Unit> units=new ArrayList<>(List.of(source));
        DistillerFields fields=active(source,nav);fields.refresh(units,nav,u->false,true);
        assertTrue(fields.zones().isEmpty());assertTrue(source.model.suspended());assertNull(fields.pollHit(100,0,8));
        for(int i=0;i<30;i++)fields.advance(.1f,units,100,0,nav,u->true,false);
        assertEquals(0,source.model.secondsRemaining(),.0001f);assertEquals(1,source.model.castsStarted());
        fields.advance(.01f,units,100,0,nav,u->true,true);assertEquals(2,source.model.castsStarted());
        DistillerFields.Zone removed=fields.zones().getFirst();units.clear();fields.refresh(units,nav,u->true,true);
        assertFalse(removed.valid());assertTrue(fields.zones().isEmpty());
    }
    @Test void blockedTargetRangeOrNoWalkingExitPreventsAPlacement(){
        Unit source=new Unit(0,0);DistillerFields fields=new DistillerFields();EnemyNavigation nav=open();
        fields.advance(.1f,List.of(source),161,0,nav,u->true,true);assertTrue(fields.zones().isEmpty());
        EnemyNavigation closed=new EnemyNavigation((x,y)->Math.abs(x-100)>18||Math.abs(y)>18);
        source.x=100;fields.advance(.1f,List.of(source),100,0,closed,u->true,true);
        assertTrue(fields.zones().isEmpty(),"A small pocket with no walking exit must never receive a pool");
        EnemyNavigation wall=new EnemyNavigation((x,y)->x>=40&&x<=60);source.x=0;
        fields.advance(.1f,List.of(source),100,0,wall,u->true,true);assertTrue(fields.zones().isEmpty());
        assertEquals(0,source.model.castsStarted());
    }
    @Test void oneNarrowWalkingExitIsEnoughAndWarningAllowsTheShieldedWarriorToUseIt(){
        Unit source=new Unit(0,0);EnemyNavigation corridor=new EnemyNavigation((x,y)->Math.abs(y)>8);
        DistillerFields fields=new DistillerFields();fields.advance(.1f,List.of(source),100,0,corridor,u->true,true);
        assertEquals(1,fields.zones().size());
        PlayerState warrior=new PlayerState(Profession.GUERREIRO);warrior.setGuard(true,1,0);
        assertTrue(warrior.movementSpeed()*DistillerFields.WARNING_SECONDS>DistillerFields.ESCAPE_RADIUS);
    }
    @Test void existingCoverageCannotCloseTheOnlyExitAndWallBetweenPoolAndPlayerBlocksDamage(){
        Unit first=new Unit(130,0);EnemyNavigation open=open();DistillerFields fields=new DistillerFields();
        fields.advance(.1f,List.of(first),150,0,open,u->true,true);
        Unit trapped=new Unit(100,0);var units=List.of(first,trapped);
        // A dead-end pocket only permits escaping right, where the first circle already stands.
        EnemyNavigation pocket=new EnemyNavigation((x,y)->x<89||Math.abs(y)>8);
        fields.advance(.1f,units,100,0,pocket,u->true,true);
        assertEquals(1,fields.zones().size());assertEquals(0,trapped.model.castsStarted());
        fields.advance(1.4f,List.of(first),150,0,open,u->true,true);assertTrue(fields.zones().getFirst().active());
        EnemyNavigation barrier=new EnemyNavigation((x,y)->x>=160&&x<176);
        fields.refresh(List.of(first),barrier,u->true,true);assertNull(fields.pollHit(176,0,8));
    }
    @Test void boundedZonesAndLongFramesNeverQueueMissedThrowsOrRetainExpiredDamage(){
        Unit a=new Unit(0,0),b=new Unit(0,1),c=new Unit(0,2);var units=List.of(a,b,c);DistillerFields fields=new DistillerFields();EnemyNavigation nav=open();
        fields.advance(.1f,units,100,0,nav,u->true,true);assertEquals(DistillerFields.MAX_ZONES,fields.zones().size());
        assertEquals(0,c.model.castsStarted());
        assertThrows(UnsupportedOperationException.class,()->fields.zones().clear());
        assertThrows(UnsupportedOperationException.class,()->fields.newCasts().clear());
        fields.advance(100,units,100,0,nav,u->true,true);assertTrue(fields.zones().isEmpty());assertTrue(fields.newCasts().isEmpty());
        assertNull(fields.pollHit(100,0,8));assertEquals(1,a.model.castsStarted());assertEquals(1,b.model.castsStarted());
        fields.clear();assertEquals(0,fields.hitCooldownRemaining());assertTrue(fields.zones().isEmpty());
    }
    @Test void zeroElapsedDoesNotStartCastAndInvalidInputsAreRejected(){
        Unit source=new Unit(0,0);DistillerFields fields=new DistillerFields();EnemyNavigation nav=open();
        fields.advance(0,List.of(source),100,0,nav,u->true,true);assertEquals(0,source.model.castsStarted());
        assertThrows(IllegalArgumentException.class,()->fields.advance(-1,List.of(source),100,0,nav,u->true,true));
        assertThrows(IllegalArgumentException.class,()->fields.advance(.1f,List.of(source),Float.NaN,0,nav,u->true,true));
        assertThrows(IllegalArgumentException.class,()->fields.pollHit(100,0,-1));
        assertThrows(IllegalArgumentException.class,()->fields.pollHit(Float.NaN,0,(x,y,r)->true));
    }
    @Test void anEscapeEndpointCannotHideAPathCrossingAndExistingOverlapStillAllowsAnOutwardExit(){
        float radius=DistillerFields.RADIUS+DistillerFields.PLAYER_CLEARANCE,outside=radius+10;
        assertFalse(DistillerFields.safeRoute(-outside,0,outside,0,0,0,radius),"Both endpoints are outside, but the route crosses the pool");
        assertFalse(DistillerFields.safeRoute(-outside,radius,outside,radius,0,0,radius),"Touching the danger boundary leaves no body clearance");
        assertTrue(DistillerFields.safeRoute(-outside,radius+.01f,outside,radius+.01f,0,0,radius));
        assertTrue(DistillerFields.safeRoute(10,0,outside,0,0,0,radius),"Starting inside allows a monotone outward route");
        assertFalse(DistillerFields.safeRoute(10,0,-outside,0,0,0,radius),"Crossing the center first is not an escape");
        assertTrue(DistillerFields.safeRoute(0,0,DistillerFields.ESCAPE_RADIUS,0,0,0,radius),"Two fields at the same center retain an exit");
        assertFalse(DistillerFields.safeRoute(outside,0,20,0,0,0,radius),"An endpoint inside is never safe");
        assertFalse(DistillerFields.safeRoute(Float.NaN,0,outside,0,0,0,radius));
    }
}
