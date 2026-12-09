package br.com.srsups.paradiseinhell;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GoalSupplyRunTest {
    private static void complete(RunSession run, EnemyType type) {
        while(run.kills(type)<run.arena().killGoals().get(type))run.recordKill(type);
    }

    @Test void suppliesDoNotCountAsKillsRewardsExperienceOrCompletedGoals() {
        RunSession run=RunSession.campaign(HordeSupplyProbe.region());
        complete(run,EnemyType.COMMON);complete(run,EnemyType.TANK);
        int souls=run.earnedSouls(),kills=run.progress().kills();
        var goals=run.arena().killGoals();
        for(int i=0;i<20;i++)assertEquals(List.of(EnemyType.FAST),run.balanceWave(List.of(EnemyType.COMMON),type->0));
        assertEquals(0,run.kills(EnemyType.FAST));assertEquals(kills,run.progress().kills());
        assertEquals(souls,run.earnedSouls());assertEquals(0,run.player().getXpAtual());
        assertEquals(1,run.player().getNivel());assertFalse(run.arenaComplete());assertEquals(goals,run.arena().killGoals());
    }

    @Test void demoUnlockedRoomsBossAndEndedAttemptsUseTheirOriginalWaves() {
        var raw=List.of(EnemyType.COMMON);
        java.util.function.ToIntFunction<EnemyType> untouched=type->{throw new AssertionError("Inactive assistance must not count live enemies");};
        assertSame(raw,RunSession.demo().balanceWave(raw,untouched));
        RunSession run=RunSession.campaign(HordeSupplyProbe.region());
        for(EnemyType type:EnemyType.values())complete(run,type);
        assertTrue(run.arenaComplete());assertSame(raw,run.balanceWave(raw,untouched));
        run.enterArena("portoes");assertSame(raw,run.balanceWave(raw,untouched));
        RunSession ended=RunSession.campaign(HordeSupplyProbe.region());ended.end();
        assertSame(raw,ended.balanceWave(raw,untouched));
    }

    @Test void checkpointResumeUsesTheSameGoalsWithoutNewStateOrConsumingBoonRandomness() {
        var region=HordeSupplyProbe.region();RunSession run=RunSession.campaign(region);
        run.bindCharacter(UUID.randomUUID().toString());
        RunSession restored=RunCheckpoint.capture(run,RunCheckpoint.Stage.ROOM_START,1,1).restore(region);
        for(RunSession attempt:List.of(run,restored)) {
            complete(attempt,EnemyType.COMMON);complete(attempt,EnemyType.TANK);
            for(int i=0;i<29;i++)attempt.recordKill(EnemyType.FAST);
        }
        var raw=List.of(EnemyType.COMMON,EnemyType.TANK);
        assertEquals(run.balanceWave(raw,type->0),restored.balanceWave(raw,type->0));
        assertSame(raw,restored.balanceWave(raw,type->type==EnemyType.FAST?1:0));
        for(int i=0;i<20;i++)assertEquals(run.boonRandom().nextLong(),restored.boonRandom().nextLong());
        assertEquals(run.earnedSouls(),restored.earnedSouls());assertFalse(restored.arenaComplete());
    }
}
