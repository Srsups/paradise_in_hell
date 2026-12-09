package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.graphics.OrthographicCamera;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static br.com.srsups.paradiseinhell.EncounterDirector.*;
import static org.junit.jupiter.api.Assertions.*;

class EncounterApproachTest {
    private static OrthographicCamera camera(float x,float y,float zoom){
        var camera=new OrthographicCamera();camera.viewportWidth=320;camera.viewportHeight=180;
        camera.position.set(x,y,0);camera.zoom=zoom;return camera;
    }
    private static Plan plan(long seed,Pattern pattern,int offset,List<Slot> slots){return new Plan(0,0,0,pattern,seed,offset,slots);}
    private static Plan plain(long seed,int count){return plan(seed,Pattern.ESCORT,0,
        java.util.Collections.nCopies(count,new Slot(EnemyType.COMMON,Role.BASE)));}
    private static boolean onSide(OrthographicCamera camera,float x,float y,int side){
        float cx=x+8,cy=y+8,r=EncounterApproach.OFFSCREEN_RADIUS;
        return switch(side){
            case 0->cx+r<camera.position.x-camera.viewportWidth*camera.zoom/2;
            case 1->cx-r>camera.position.x+camera.viewportWidth*camera.zoom/2;
            case 2->cy+r<camera.position.y-camera.viewportHeight*camera.zoom/2;
            case 3->cy-r>camera.position.y+camera.viewportHeight*camera.zoom/2;
            default->throw new AssertionError();
        };
    }
    private static boolean outside(OrthographicCamera camera,float x,float y){
        for(int side=0;side<4;side++)if(onSide(camera,x,y,side))return true;return false;
    }
    private static double distance(EnemySpawner.SpawnPoint a,EnemySpawner.SpawnPoint b){return Math.hypot(a.x()-b.x(),a.y()-b.y());}

    @Test void preferredPointsAreStableSeparatedAndKeepTheWholeSpriteOffscreen(){
        for(int seed=0;seed<80;seed++){
            var camera=camera(-50,80,seed%2==0?1:1.5f);var plan=plain(seed,6);
            var points=EncounterApproach.points(camera,plan);assertEquals(points,EncounterApproach.points(camera,plan));
            assertEquals(6,new HashSet<>(points).size());
            for(var point:points)assertTrue(outside(camera,point.x(),point.y()));
            for(int a=0;a<points.size();a++)for(int b=a+1;b<points.size();b++)assertTrue(distance(points.get(a),points.get(b))>=23.999);
            assertThrows(UnsupportedOperationException.class,()->points.clear());
        }
    }
    @Test void eachWaveRebasesItsApproachOnTheCurrentCameraIncludingZoomChanges(){
        var camera=camera(100,120,1);var plan=plain(27,6);var before=EncounterApproach.points(camera,plan);
        camera.position.add(417,-263,0);var after=EncounterApproach.points(camera,plan);
        for(int slot=0;slot<before.size();slot++){
            assertEquals(417,after.get(slot).x()-before.get(slot).x(),.0001f);
            assertEquals(-263,after.get(slot).y()-before.get(slot).y(),.0001f);
            assertTrue(outside(camera,after.get(slot).x(),after.get(slot).y()));
        }
        camera.zoom=2.5f;
        for(var point:EncounterApproach.points(camera,plan))assertTrue(outside(camera,point.x(),point.y()));
        var next=plan(27,Pattern.ESCORT,6,plan.slots());
        assertNotEquals(EncounterApproach.points(camera,plan),EncounterApproach.points(camera,next));
        assertTrue(onSide(camera,EncounterApproach.points(camera,next).getFirst().x(),
            EncounterApproach.points(camera,next).getFirst().y(),new Random(27).nextInt(4)));
    }
    @Test void fastSlotsAndRangedPatrolPatternsUseWiderSpacingThanCompactEscorts(){
        var camera=camera(0,0,1);var compact=plain(0,2);
        var fast=plan(0,Pattern.ESCORT,0,List.of(new Slot(EnemyType.FAST,Role.BASE),new Slot(EnemyType.COMMON,Role.BASE)));
        var patrol=plan(0,Pattern.PATROL,0,compact.slots());var archers=plan(0,Pattern.ARCHERS,0,compact.slots());
        var a=EncounterApproach.points(camera,compact);var b=EncounterApproach.points(camera,fast);
        assertEquals(24,distance(a.get(0),a.get(1)),.0001);
        assertEquals(36,distance(b.get(0),b.get(1)),.0001);
        assertEquals(b,EncounterApproach.points(camera,patrol));assertEquals(b,EncounterApproach.points(camera,archers));
    }
    @Test void nearbyBlockedPointsUseDeterministicLocalFallbackWithoutCollapsingAdjacentSlots(){
        var camera=camera(0,0,1);var plan=plain(0,2);var preferred=EncounterApproach.points(camera,plan);
        // Seed zero approaches from below; force the neighboring slots towards each other as far as allowed.
        assertEquals(2,new Random(0).nextInt(4));
        float targetA=preferred.get(0).x()+3,targetB=preferred.get(1).x()-2,y=preferred.get(0).y();
        EncounterApproach.Placement valid=(x,py,flyer)->Math.abs(py-y)<.001f&&(Math.abs(x-targetA)<.001f||Math.abs(x-targetB)<.001f);
        var a=EncounterApproach.locate(camera,plan,0,Role.BASE,valid);var b=EncounterApproach.locate(camera,plan,1,Role.BASE,valid);
        assertNotNull(a);assertNotNull(b);assertEquals(19,distance(a,b),.001);
        assertEquals(a,EncounterApproach.locate(camera,plan,0,Role.BASE,valid));
        assertTrue(outside(camera,a.x(),a.y()));assertTrue(outside(camera,b.x(),b.y()));
    }
    @Test void aFlyerOnlyPrincipalBandDoesNotPreventGroundGoalsUsingACompleteAdjacentBand(){
        var camera=camera(0,0,1);camera.viewportWidth=1000;camera.viewportHeight=1000;
        var plan=plan(0,Pattern.FLOCK,0,List.of(new Slot(EnemyType.COMMON,Role.FLYER),new Slot(EnemyType.TANK,Role.BASE)));
        int primary=new Random(0).nextInt(4),adjacent=primary<2?2:0;
        EncounterApproach.Placement valid=(x,y,flyer)->onSide(camera,x,y,adjacent)||flyer&&onSide(camera,x,y,primary);
        var flyer=EncounterApproach.locate(camera,plan,0,Role.FLYER,valid);
        var tank=EncounterApproach.locate(camera,plan,1,Role.BASE,valid);
        assertNotNull(flyer);assertNotNull(tank);assertTrue(onSide(camera,flyer.x(),flyer.y(),adjacent));
        assertTrue(onSide(camera,tank.x(),tank.y(),adjacent));
    }
    @Test void theOppositeEdgeIsUsedWhenTheOtherThreeAreBlockedAndImpossibleMapsReturnNull(){
        var camera=camera(0,0,1);camera.viewportWidth=1000;camera.viewportHeight=1000;var plan=plain(3,3);
        int opposite=new Random(3).nextInt(4)^1;
        for(int slot=0;slot<3;slot++){
            var point=EncounterApproach.locate(camera,plan,slot,Role.BASE,(x,y,flyer)->onSide(camera,x,y,opposite));
            assertNotNull(point);assertTrue(onSide(camera,point.x(),point.y(),opposite));
        }
        int[] probes={0};
        assertNull(EncounterApproach.locate(camera,plan,0,Role.BASE,(x,y,flyer)->{
            assertTrue(outside(camera,x,y));probes[0]++;return false;
        }));
        assertEquals(4*3*EncounterApproach.ATTEMPTS_PER_BAND,probes[0]);
    }
    @Test void partialBandsMaximizeSlotsAndFavorGroundGoalsWhenCountsTie(){
        var camera=camera(0,0,1);camera.viewportWidth=1000;camera.viewportHeight=1000;
        var plan=plan(0,Pattern.FLOCK,0,List.of(new Slot(EnemyType.COMMON,Role.FLYER),new Slot(EnemyType.FAST,Role.BASE)));
        int primary=new Random(0).nextInt(4),adjacent=primary<2?2:0;
        EncounterApproach.Placement valid=(x,y,flyer)->flyer?onSide(camera,x,y,primary):onSide(camera,x,y,adjacent);
        assertNull(EncounterApproach.locate(camera,plan,0,Role.FLYER,valid));
        var fast=EncounterApproach.locate(camera,plan,1,Role.BASE,valid);
        assertNotNull(fast);assertTrue(onSide(camera,fast.x(),fast.y(),adjacent));
    }
    @Test void placementChecksTheActualFlyerFallbackAndRejectsUnscheduledPromotions(){
        var camera=camera(0,0,1);var plan=plan(12,Pattern.FLOCK,0,List.of(new Slot(EnemyType.COMMON,Role.FLYER)));
        assertNotNull(EncounterApproach.locate(camera,plan,0,Role.FLYER,(x,y,flyer)->{assertTrue(flyer);return true;}));
        assertNotNull(EncounterApproach.locate(camera,plan,0,Role.BASE,(x,y,flyer)->{assertFalse(flyer);return true;}));
        assertThrows(IllegalArgumentException.class,()->EncounterApproach.locate(camera,plan,0,Role.HERALD,(x,y,f)->true));
        assertThrows(IllegalArgumentException.class,()->EncounterApproach.locate(camera,plan,1,Role.BASE,(x,y,f)->true));
        camera.zoom=Float.NaN;assertThrows(IllegalArgumentException.class,()->EncounterApproach.points(camera,plan));
    }
}
