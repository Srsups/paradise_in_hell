package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Scene receipts remain attempt-local and commit through the existing safe checkpoint transaction. */
class GuardianScenePersistenceTest {
    private static RegionDefinition region(){return region(RegionDefinition.PROTOTYPE_ID);}
    private static RegionDefinition region(String id) {
        return new RegionDefinition(id,"Cena de teste","start",List.of(
            new ArenaDefinition("start","Entrada","",ArenaDefinition.Kind.COMBAT,0,
                Map.of(EnemyType.COMMON,1),List.of("boss")),
            new ArenaDefinition("boss","Guardião","",ArenaDefinition.Kind.BOSS_ROOM,0,Map.of(),List.of())));
    }
    private static RunSession fresh(Profession profession) {
        RunSession run=RunSession.campaign(region(),profession);
        run.bindCharacter(UUID.randomUUID().toString());return run;
    }
    private static void enterBoss(RunSession run){run.recordKill(EnemyType.COMMON);run.enterArena("boss");}
    private static RunSession boss(){RunSession run=fresh(Profession.CACADOR);enterBoss(run);return run;}
    private static RunSession copy(RunSession run,RunCheckpoint.Stage stage) {
        long sequence=run.attemptSequence()==0?1:run.attemptSequence();
        return RunCheckpoint.fromJson(RunCheckpoint.capture(run,stage,sequence,1).toJsonString()).restore(run.region());
    }
    private static String json(JsonValue value){return value.toJson(JsonWriter.OutputType.json);}

    @Test void onlyNewSubmundoAttemptsStartPendingAndAnotherAttemptDoesNotInheritTheReceipt() {
        RunSession run=fresh(Profession.CACADOR);
        assertEquals(RunSceneState.PENDING,run.guardianIntroState());
        assertEquals(RunSceneState.LEGACY,RunSession.demo().guardianIntroState());
        assertEquals(RunSceneState.LEGACY,RunSession.campaign(region("another-region")).guardianIntroState());
        enterBoss(run);run.finishGuardianIntro(false);
        assertEquals(RunSceneState.COMPLETED,run.guardianIntroState());
        RunSession another=run.newAttempt();
        assertNotEquals(run.id(),another.id());assertEquals(RunSceneState.PENDING,another.guardianIntroState());
        assertEquals(0,another.arenaElapsed());assertEquals(0,another.progress().kills());
    }

    @Test void pendingRoomStartAndRouteCheckpointsPreserveTheAttemptWithoutStartingOrCompletingTheScene() {
        RunSession run=fresh(Profession.CACADOR);
        RunSession start=copy(run,RunCheckpoint.Stage.ROOM_START);
        assertEquals(RunSceneState.PENDING,start.guardianIntroState());
        start.recordKill(EnemyType.COMMON);RunSession route=copy(start,RunCheckpoint.Stage.ROUTE);
        assertEquals(RunSceneState.PENDING,route.guardianIntroState());route.enterArena("boss");
        RunSession room=copy(route,RunCheckpoint.Stage.ROOM_START);
        assertEquals(RunSceneState.PENDING,room.guardianIntroState());
        assertEquals(BossRoomScreen.SceneMode.CUTSCENE,BossRoomScreen.entryMode(room.guardianIntroState(),false));
        assertEquals(route.id(),room.id());assertEquals(route.progress().kills(),room.progress().kills());
        assertEquals(0,room.arenaElapsed());assertFalse(room.bossDefeated());
    }

    @Test void completedAndSkippedScenesUseTheSameRoomStartCheckpointWithoutRewardOrPlayerMutation() {
        for(boolean skip:new boolean[]{false,true}) {
            RunSession run=fresh(Profession.GUERREIRO);enterBoss(run);
            run.player().sofrerDano(23);run.player().tryDash();
            assertTrue(run.player().isDashing());
            String playerBefore=json(run.player().checkpointState());
            float total=run.progress().elapsed();int souls=run.earnedSouls(),obols=run.earnedObols(),kills=run.progress().kills();
            String statsBefore=json(run.statistics().checkpointState());
            run.finishGuardianIntro(skip);
            RunSceneState expected=skip?RunSceneState.SKIPPED:RunSceneState.COMPLETED;
            assertEquals(expected,run.guardianIntroState());
            run.finishGuardianIntro(!skip); // A late/stale completion cannot replace the first result.
            assertEquals(expected,run.guardianIntroState());
            assertEquals(playerBefore,json(run.player().checkpointState()));
            assertEquals(statsBefore,json(run.statistics().checkpointState()));
            assertEquals(total,run.progress().elapsed());assertEquals(0,run.arenaElapsed());
            assertEquals(souls,run.earnedSouls());assertEquals(obols,run.earnedObols());assertEquals(kills,run.progress().kills());
            assertFalse(run.bossDefeated());assertFalse(run.arenaComplete());
            RunSession restored=copy(run,RunCheckpoint.Stage.ROOM_START);
            assertEquals(expected,restored.guardianIntroState());
            assertEquals(BossRoomScreen.SceneMode.COMBAT,BossRoomScreen.entryMode(restored.guardianIntroState(),false));
            assertEquals(BossRoomScreen.SceneMode.CUTSCENE,BossRoomScreen.entryMode(restored.guardianIntroState(),true));
            assertEquals(playerBefore,json(restored.player().checkpointState()));
            assertEquals(souls,restored.earnedSouls());assertEquals(obols,restored.earnedObols());
            restored.finishGuardianIntro(!skip);assertEquals(expected,restored.guardianIntroState());
        }
    }

    @Test void checkpointsBeforeTheFeatureKeepLegacyEvenAfterRewriteAndRoomEntry() {
        for(boolean hadOmens:new boolean[]{false,true}) {
            RunSession original=fresh(Profession.CACADOR);original.recordKill(EnemyType.COMMON);
            JsonValue envelope=RunCheckpoint.capture(original,RunCheckpoint.Stage.ROUTE,1,1).json();
            JsonValue state=envelope.get("state");state.remove("guardianIntroState");
            if(!hadOmens)state.remove("omens");
            RunSession legacy=RunCheckpoint.fromJson(envelope).restore(original.region());
            assertEquals(RunSceneState.LEGACY,legacy.guardianIntroState());
            RunSession rewritten=copy(legacy,RunCheckpoint.Stage.ROUTE);rewritten.enterArena("boss");
            assertEquals(RunSceneState.LEGACY,rewritten.guardianIntroState());
            RunSession room=copy(rewritten,RunCheckpoint.Stage.ROOM_START);
            assertEquals("LEGACY",room.checkpointState().getString("guardianIntroState"));
            assertEquals(BossRoomScreen.SceneMode.COMBAT,BossRoomScreen.entryMode(room.guardianIntroState(),false));
            assertEquals(BossRoomScreen.SceneMode.CUTSCENE,BossRoomScreen.entryMode(room.guardianIntroState(),true));
            assertThrows(IllegalStateException.class,()->room.finishGuardianIntro(false));
            assertEquals(RunSceneState.PENDING,room.newAttempt().guardianIntroState());
        }
    }

    @Test void invalidEnumsUnknownFieldsDuplicatesAndPendingCombatAreNotSilentlyMigrated() {
        JsonValue invalid=boss().checkpointState();invalid.get("guardianIntroState").set("UNKNOWN_SCENE_STATE");
        assertThrows(IllegalArgumentException.class,()->RunSession.fromCheckpointState(region(),invalid));
        JsonValue number=boss().checkpointState();number.get("guardianIntroState").set(1L,null);
        assertThrows(IllegalArgumentException.class,()->RunSession.fromCheckpointState(region(),number));
        JsonValue duplicate=boss().checkpointState();duplicate.addChild("guardianIntroState",new JsonValue("SKIPPED"));
        assertThrows(IllegalArgumentException.class,()->RunSession.fromCheckpointState(region(),duplicate));
        JsonValue unknown=boss().checkpointState();unknown.addChild("newSceneField",new JsonValue(true));
        assertThrows(IllegalArgumentException.class,()->RunSession.fromCheckpointState(region(),unknown));
        RunSession progressed=boss();progressed.advance(.1f);JsonValue pending=progressed.checkpointState();
        assertThrows(IllegalArgumentException.class,()->RunSession.fromCheckpointState(region(),pending));
        RunSession foreign=RunSession.campaign(region("other-region"));foreign.bindCharacter(UUID.randomUUID().toString());
        JsonValue foreignState=foreign.checkpointState();foreignState.get("guardianIntroState").set("PENDING");
        assertThrows(IllegalArgumentException.class,()->RunSession.fromCheckpointState(foreign.region(),foreignState));
    }

    @Test void completionRequiresTheLivingUnstartedBossRoomAndLeavesInvalidCallsUntouched() {
        RunSession start=fresh(Profession.CACADOR);
        assertThrows(IllegalStateException.class,()->start.finishGuardianIntro(false));
        assertEquals(RunSceneState.PENDING,start.guardianIntroState());
        RunSession timed=boss();timed.advance(.01f);
        assertThrows(IllegalStateException.class,()->timed.finishGuardianIntro(true));
        RunSession ended=boss();ended.end();
        assertThrows(IllegalStateException.class,()->ended.finishGuardianIntro(false));
        RunSession dead=boss();dead.player().sofrerDano(10000);
        assertThrows(IllegalStateException.class,()->dead.finishGuardianIntro(false));
        RunSession defeated=boss();defeated.recordBossDefeat();
        assertThrows(IllegalStateException.class,()->defeated.finishGuardianIntro(false));
        assertThrows(IllegalStateException.class,()->RunSession.demo().finishGuardianIntro(false));
    }

    private static final class Store implements ProfileStore {
        CampaignProfile saved=new CampaignProfile();boolean fail;
        @Override public CampaignProfile load(){return saved.copy();}
        @Override public void save(CampaignProfile value)throws IOException {
            if(fail)throw new IOException("disk full");saved=value.copy();
        }
    }

    @Test void aFailedSceneCheckpointKeepsThePriorPendingReceiptAndRetryCommitsOnlyTheFinalPresentation() {
        Store store=new Store();ProfileService service=new ProfileService(store);
        assertTrue(service.createCharacter(Profession.CACADOR,GameDifficulty.MEDIUM,false));
        RunSession run=RunSession.campaign(region(),service.profile().profession());service.prepareRun(run);enterBoss(run);
        assertTrue(service.saveCheckpoint(run,RunCheckpoint.Stage.ROOM_START));
        RunCheckpoint before=store.saved.checkpoint();int souls=run.earnedSouls(),obols=run.earnedObols();
        run.finishGuardianIntro(true);store.fail=true;
        assertFalse(service.saveCheckpoint(run,RunCheckpoint.Stage.ROOM_START));
        assertEquals(RunSceneState.SKIPPED,run.guardianIntroState());
        assertEquals(before.revision(),service.profile().checkpoint().revision());
        assertEquals(RunSceneState.PENDING,new ProfileService(store).profile().checkpoint().restore(region()).guardianIntroState());
        store.fail=false;run.finishGuardianIntro(false);assertTrue(service.saveCheckpoint(run,RunCheckpoint.Stage.ROOM_START));
        RunSession resumed=new ProfileService(store).profile().checkpoint().restore(region());
        assertEquals(RunSceneState.SKIPPED,resumed.guardianIntroState());
        assertEquals(before.revision()+1,store.saved.checkpoint().revision());
        assertEquals(souls,resumed.earnedSouls());assertEquals(obols,resumed.earnedObols());
        assertEquals(0,service.profile().attempts());assertNull(service.pendingSettlement());
        assertEquals(0,service.profile().obols());assertFalse(resumed.bossDefeated());
    }

    @Test void sceneStateNeverConsumesTheExistingRandomGenerators() {
        RunSession run=boss();JsonValue before=run.checkpointState();run.finishGuardianIntro(false);
        JsonValue after=run.checkpointState();
        for(String field:List.of("farmerRandom","rewardRandom","boonRandom","encounters","necromancy"))
            assertEquals(json(before.get(field)),json(after.get(field)),field);
    }
}
