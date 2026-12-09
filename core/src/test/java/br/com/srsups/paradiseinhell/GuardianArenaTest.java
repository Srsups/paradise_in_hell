package br.com.srsups.paradiseinhell;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import static br.com.srsups.paradiseinhell.GuardianArena.*;
import static org.junit.jupiter.api.Assertions.*;

class GuardianArenaTest {
    private static void frames(GuardianArena arena,int count){
        for(int frame=0;frame<count;frame++)arena.advance(MAX_DELTA,true,false);
    }
    private static void seconds(GuardianArena arena,float seconds){frames(arena,Math.round(seconds/MAX_DELTA));}
    private static GuardianArena warning(){
        var arena=new GuardianArena();arena.advance(MAX_DELTA,true,false);return arena;
    }
    private static GuardianArena active(){
        var arena=warning();seconds(arena,WARNING_SECONDS);assertEquals(Phase.ACTIVE,arena.phase());return arena;
    }
    private static GuardianArena pattern(Pattern pattern){
        var arena=warning();
        if(pattern==Pattern.ENDS){arena.advance(MAX_DELTA,true,true);arena.advance(MAX_DELTA,true,false);}
        assertEquals(pattern,arena.pattern());return arena;
    }
    private static boolean overlaps(float px,float py,float bodyRadius,float x,float y,float radius){
        double dx=(double)px-x,dy=(double)py-y,total=radius+bodyRadius;
        return dx*dx+dy*dy<=total*total;
    }

    @Test void phaseOneAndZeroElapsedCannotStartAWarning(){
        var arena=new GuardianArena();
        for(int frame=0;frame<300;frame++)arena.advance(MAX_DELTA,false,false);
        assertEquals(Phase.DORMANT,arena.phase());assertTrue(arena.zones().isEmpty());
        assertEquals(0,arena.warningId());assertEquals(0,arena.progress());
        arena.advance(0,true,false);assertEquals(Phase.DORMANT,arena.phase());
        assertNull(arena.pollHit((x,y,r)->true));assertEquals(0,arena.hitCooldownRemaining());
    }
    @Test void theFullWarningIsVisibleBeforeActivationAndItsGeometryNeverFollowsThePlayer(){
        var arena=warning();assertEquals(Phase.WARNING,arena.phase());assertEquals(0,arena.progress());
        assertEquals(Pattern.SIDES,arena.pattern());assertEquals(1,arena.warningId());
        List<Zone> fixed=arena.zones();assertEquals(12,fixed.size());
        for(int frame=0;frame<47;frame++){
            assertNull(arena.pollHit((x,y,r)->true));arena.advance(MAX_DELTA,true,false);
            assertSame(fixed,arena.zones());
        }
        assertEquals(Phase.WARNING,arena.phase());assertTrue(arena.progress()>.97f);
        arena.advance(MAX_DELTA,true,false);assertEquals(Phase.ACTIVE,arena.phase());
        assertEquals(0,arena.progress());assertSame(fixed,arena.zones());assertNotNull(arena.pollHit((x,y,r)->true));
        assertThrows(UnsupportedOperationException.class,()->fixed.clear());
    }
    @Test void activeSealsExpireIntoASafeRestBeforeTheOtherAxisGetsANewFullWarning(){
        var arena=active();seconds(arena,ACTIVE_SECONDS);
        assertEquals(Phase.REST,arena.phase());assertEquals(0,arena.progress());assertTrue(arena.zones().isEmpty());
        assertNull(arena.pollHit((x,y,r)->true));frames(arena,43);
        assertEquals(Phase.REST,arena.phase());assertEquals(1,arena.warningId());
        arena.advance(MAX_DELTA,true,false);assertEquals(Phase.WARNING,arena.phase());
        assertEquals(Pattern.ENDS,arena.pattern());assertEquals(2,arena.warningId());
        assertEquals(22,arena.zones().size());assertEquals(0,arena.progress());
        assertNull(arena.pollHit((x,y,r)->true));
    }
    @Test void overlappingCirclesShareOneScaledGroundTickAndAnOpaqueFootprintCanRejectIt(){
        var arena=new GuardianArena(1.75f);arena.advance(MAX_DELTA,true,false);seconds(arena,WARNING_SECONDS);
        assertNull(arena.pollHit((x,y,r)->false));assertEquals(0,arena.hitCooldownRemaining());
        int[] checks={0};CombatHit hit=arena.pollHit((x,y,r)->{checks[0]++;return true;});
        assertNotNull(hit);assertEquals(1,checks[0]);assertEquals(17.5f,hit.damage());
        assertEquals(CombatHit.Kind.GROUND,hit.kind());assertEquals(BossEncounter.NAME+" / Selos do Tártaro",hit.label());
        assertEquals(arena.zones().getFirst().x(),hit.x());assertEquals(arena.zones().getFirst().y(),hit.y());
        assertEquals(HIT_INTERVAL,arena.hitCooldownRemaining());assertNull(arena.pollHit((x,y,r)->true));
        frames(arena,15);assertNull(arena.pollHit((x,y,r)->true));arena.advance(MAX_DELTA,true,false);
        assertNotNull(arena.pollHit((x,y,r)->true));
    }
    @Test void observingOrPollingWithoutAdvanceCannotConsumeTimersOrCreateExtraDamage(){
        var arena=active();assertNotNull(arena.pollHit((x,y,r)->true));
        float progress=arena.progress(),cooldown=arena.hitCooldownRemaining();long id=arena.warningId();
        for(int observation=0;observation<200;observation++){
            assertEquals(progress,arena.progress());assertEquals(id,arena.warningId());
            assertFalse(arena.zones().isEmpty());assertNull(arena.pollHit((x,y,r)->true));
        }
        arena.advance(0,true,false);assertEquals(cooldown,arena.hitCooldownRemaining());assertEquals(progress,arena.progress());
    }
    @Test void aLeapCancelsActiveDamageAndRecoveryNeverRestoresAnUnannouncedField(){
        var arena=active();assertNotNull(arena.pollHit((x,y,r)->true));
        arena.advance(MAX_DELTA,true,true);
        assertEquals(Phase.DORMANT,arena.phase());assertTrue(arena.zones().isEmpty());
        assertEquals(0,arena.hitCooldownRemaining());assertNull(arena.pollHit((x,y,r)->true));
        for(int frame=0;frame<150;frame++)arena.advance(MAX_DELTA,true,true);
        assertEquals(1,arena.warningId());assertEquals(0,arena.progress());
        arena.advance(MAX_DELTA,true,false);assertEquals(Phase.WARNING,arena.phase());
        assertEquals(Pattern.ENDS,arena.pattern());assertEquals(2,arena.warningId());assertEquals(0,arena.progress());
        assertNull(arena.pollHit((x,y,r)->true));frames(arena,47);assertEquals(Phase.WARNING,arena.phase());
        arena.advance(MAX_DELTA,true,false);assertEquals(Phase.ACTIVE,arena.phase());
    }
    @Test void interruptedWarningsStillAlternateTheirAxisAndRepeatedLeapFramesDoNotConsumePatterns(){
        var arena=warning();
        for(int warning=1;warning<9;warning++){
            assertEquals(warning,arena.warningId());assertEquals(warning%2==1?Pattern.SIDES:Pattern.ENDS,arena.pattern());
            arena.advance(0,true,true);assertTrue(arena.zones().isEmpty());
            for(int frame=0;frame<80;frame++)arena.advance(MAX_DELTA,true,true);
            assertEquals(warning,arena.warningId());arena.advance(1,true,false);
            assertEquals(0,arena.progress());assertEquals(Phase.WARNING,arena.phase());
        }
    }
    @Test void disabledAndExplicitClearDiscardTheFightAndResetTheFirstPattern(){
        var arena=pattern(Pattern.ENDS);seconds(arena,WARNING_SECONDS);arena.pollHit((x,y,r)->true);
        arena.advance(0,false,false);
        assertEquals(Phase.DORMANT,arena.phase());assertEquals(Pattern.SIDES,arena.pattern());
        assertEquals(0,arena.warningId());assertEquals(0,arena.hitCooldownRemaining());assertTrue(arena.zones().isEmpty());
        arena.advance(MAX_DELTA,true,false);assertEquals(Pattern.SIDES,arena.pattern());assertEquals(1,arena.warningId());
        arena.clear();assertEquals(Phase.DORMANT,arena.phase());assertTrue(arena.zones().isEmpty());assertEquals(0,arena.warningId());
    }
    @Test void aLongFrameCannotSkipAnUnseenWarningOrReplayExpiredCycles(){
        var arena=new GuardianArena();arena.advance(Float.MAX_VALUE,true,false);
        assertEquals(Phase.WARNING,arena.phase());assertEquals(0,arena.progress());assertEquals(1,arena.warningId());
        arena.advance(100,true,false);assertEquals(MAX_DELTA/WARNING_SECONDS,arena.progress(),.00001f);
        seconds(arena,WARNING_SECONDS-MAX_DELTA);assertEquals(Phase.ACTIVE,arena.phase());
        arena.pollHit((x,y,r)->true);arena.advance(100,true,false);
        assertEquals(Phase.ACTIVE,arena.phase());assertEquals(MAX_DELTA/ACTIVE_SECONDS,arena.progress(),.00001f);
        assertEquals(HIT_INTERVAL-MAX_DELTA,arena.hitCooldownRemaining(),.00001f);assertEquals(1,arena.warningId());
    }
    @Test void theTwoEdgePatternsUseFixedUniformBoundedCirclesWithoutAllocatingAnUnboundedHistory(){
        for(Pattern pattern:Pattern.values()){
            var arena=pattern(pattern);List<Zone> zones=arena.zones();int perEdge=pattern==Pattern.SIDES?6:11;
            assertEquals(perEdge*2,zones.size());assertEquals(zones.size(),new HashSet<>(zones).size());
            float last=0,spacing=0;
            for(int index=0;index<zones.size();index++){
                Zone zone=zones.get(index);assertEquals(RADIUS,zone.radius());
                assertTrue(zone.x()>=BossEncounter.MIN_X&&zone.x()<=BossEncounter.MAX_X);
                assertTrue(zone.y()>=BossEncounter.MIN_Y&&zone.y()<=BossEncounter.MAX_Y);
                float along=pattern==Pattern.SIDES?zone.y():zone.x();
                float edge=pattern==Pattern.SIDES?zone.x():zone.y();
                assertEquals(index<perEdge?(pattern==Pattern.SIDES?BossEncounter.MIN_X:BossEncounter.MIN_Y)
                    :(pattern==Pattern.SIDES?BossEncounter.MAX_X:BossEncounter.MAX_Y),edge);
                if(index%perEdge==1)spacing=along-last;
                if(index%perEdge>1)assertEquals(spacing,along-last,.0001f);
                last=along;
            }
            assertEquals((pattern==Pattern.SIDES?BossEncounter.MIN_Y:BossEncounter.MIN_X)+RADIUS,
                pattern==Pattern.SIDES?zones.getFirst().y():zones.getFirst().x());
            assertEquals((pattern==Pattern.SIDES?BossEncounter.MAX_Y:BossEncounter.MAX_X)-RADIUS,
                pattern==Pattern.SIDES?zones.get(perEdge-1).y():zones.get(perEdge-1).x());
            for(int frame=0;frame<5000;frame++){
                arena.advance(MAX_DELTA,true,false);assertTrue(arena.zones().size()<=MAX_ZONES);
            }
        }
    }
    @Test void theCentralWalkingRectangleStaysClearWithMoreThanTheActualBodyHalfWidth(){
        for(Pattern pattern:Pattern.values()){
            var arena=pattern(pattern);seconds(arena,WARNING_SECONDS);
            for(float x=54;x<=426;x+=8)for(float y=54;y<=186;y+=8){
                float px=x,py=y;
                assertNull(arena.pollHit((cx,cy,r)->overlaps(px,py,15.9f,cx,cy,r)),
                    "The central rectangle has body clearance in either pattern");
            }
        }
    }
    @Test void theSlowestGuardedOrExhaustedProfessionCanWalkOutOfEveryEdgeAndCornerBeforeActivation(){
        var warrior=new PlayerState(Profession.GUERREIRO);warrior.setGuard(true,1,0);
        assertEquals(27.5f,warrior.movementSpeed());
        var checkpoint=new PlayerState(Profession.GUERREIRO).checkpointState();
        checkpoint.get("estaminaAtual").set(0L,null);checkpoint.get("exausto").set(true);
        var exhausted=PlayerState.fromCheckpointState(checkpoint);assertTrue(exhausted.isExausto());
        assertEquals(30,exhausted.movementSpeed(),.0001f);
        for(var profession:Profession.values())assertTrue(profession.baseSpeed>=Profession.GUERREIRO.baseSpeed);
        float[] startsX={24,240,456},startsY={24,120,216};
        for(Pattern pattern:Pattern.values())for(float speed:new float[]{warrior.movementSpeed(),exhausted.movementSpeed(),16.5f})
            for(float startX:startsX)for(float startY:startsY){
                var arena=pattern(pattern);
                float targetX=pattern==Pattern.SIDES?Math.max(55,Math.min(425,startX)):startX;
                float targetY=pattern==Pattern.ENDS?Math.max(55,Math.min(185,startY)):startY;
                float dx=targetX-startX,dy=targetY-startY,distance=(float)Math.hypot(dx,dy);
                assertTrue(distance<=31.001f);assertTrue(speed*WARNING_SECONDS>distance);
                for(int frame=1;frame<=Math.round(WARNING_SECONDS/MAX_DELTA);frame++){
                    float travelled=Math.min(distance,frame*MAX_DELTA*speed),fraction=distance==0?1:travelled/distance;
                    float px=startX+dx*fraction,py=startY+dy*fraction;
                    if(frame<Math.round(WARNING_SECONDS/MAX_DELTA))assertNull(arena.pollHit((x,y,r)->true));
                    arena.advance(MAX_DELTA,true,false);
                    if(arena.phase()==Phase.ACTIVE)assertNull(arena.pollHit((x,y,r)->overlaps(px,py,PLAYER_CLEARANCE,x,y,r)));
                }
                assertEquals(Phase.ACTIVE,arena.phase());
            }
    }
    @Test void invalidInputsAreRejectedWithoutChangingTheWarning(){
        for(float multiplier:new float[]{0,-1,Float.NaN,Float.POSITIVE_INFINITY,Float.MAX_VALUE})
            assertThrows(IllegalArgumentException.class,()->new GuardianArena(multiplier));
        var arena=warning();float progress=arena.progress();long id=arena.warningId();
        for(float delta:new float[]{-1,Float.NaN,Float.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class,()->arena.advance(delta,false,true));
        assertEquals(progress,arena.progress());assertEquals(id,arena.warningId());assertEquals(Phase.WARNING,arena.phase());
        assertThrows(NullPointerException.class,()->arena.pollHit(null));
        assertThrows(IllegalArgumentException.class,()->new Zone(Float.NaN,0,22));
        assertThrows(IllegalArgumentException.class,()->new Zone(0,0,-1));
    }
}
