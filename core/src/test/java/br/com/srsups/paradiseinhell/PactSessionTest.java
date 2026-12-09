package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonValue;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PactSessionTest {
    private static RegionDefinition region(){
        try(var stream=PactSessionTest.class.getResourceAsStream("/campaign/submundo-prototype.json")){
            assertNotNull(stream);return RegionDefinition.fromJson(new String(stream.readAllBytes(),StandardCharsets.UTF_8));
        }catch(java.io.IOException e){throw new AssertionError(e);}
    }
    private static RunSession run(GameDifficulty difficulty){
        RunSession run=RunSession.campaign(region(),Profession.CACADOR,PermanentBonuses.NONE,difficulty,new Random(41));
        run.bindCharacter(UUID.randomUUID().toString());return run;
    }
    private static void complete(RunSession run){
        for(var goal:run.arena().killGoals().entrySet())for(int i=0;i<goal.getValue();i++)run.recordKill(goal.getKey());
        assertTrue(run.arenaComplete());
    }
    private static RunSession active(GameDifficulty difficulty){
        RunSession run=run(difficulty);complete(run);run.offerPact("cinzas");run.decidePact(true);run.enterArena("cinzas");return run;
    }
    @Test void onlyTheCompletedStartRoomCanOfferOneDisclosedOptionalDestination(){
        RunSession run=run(GameDifficulty.MEDIUM);
        assertFalse(run.canOfferPact("cinzas"));complete(run);
        assertFalse(run.canOfferPact("portoes"));assertTrue(run.canOfferPact("cinzas"));
        run.offerPact("cinzas");assertFalse(run.canOfferPact("sombras"));
        assertThrows(IllegalStateException.class,()->run.enterArena("cinzas"));
        assertEquals("estige",run.arena().id());
        assertThrows(IllegalStateException.class,()->run.offerPact("sombras"));
        assertEquals("cinzas",run.pact().destination());
    }
    @Test void refusalSurvivesRouteReloadAndNeverChangesRiskOrOffersAnotherTrial(){
        RunSession run=run(GameDifficulty.MEDIUM);complete(run);run.offerPact("cinzas");run.decidePact(false);
        RunSession loaded=RunCheckpoint.capture(run,RunCheckpoint.Stage.ROUTE,1,1).restore(run.region());
        assertEquals(PactTrial.Status.DECLINED,loaded.pact().status());assertFalse(loaded.canOfferPact("sombras"));
        loaded.enterArena("sombras");assertEquals(1,loaded.pact().riskMultiplier("sombras"));
    }
    @Test void acceptanceIsBoundToItsRoomAndMultipliesOnlyEnemyDamage(){
        for(GameDifficulty difficulty:GameDifficulty.values()){
            RunSession trial=active(difficulty),control=run(difficulty);complete(control);control.enterArena("cinzas");
            assertEquals(control.enemyDifficulty().healthMultiplier(),trial.enemyDifficulty().healthMultiplier());
            assertEquals(control.enemyDifficulty().damageMultiplier()*1.25f,trial.enemyDifficulty().damageMultiplier(),.0001f);
            RunSession offered=run(difficulty);complete(offered);offered.offerPact("cinzas");offered.decidePact(true);
            assertThrows(IllegalStateException.class,()->offered.enterArena("sombras"));
            assertEquals(PactTrial.Status.ACCEPTED,offered.pact().status());
        }
    }
    @Test void theRewardIsExactlyFifteenWholeCoinsForEveryDifficultyAndCannotBeClaimedTwice(){
        for(GameDifficulty difficulty:GameDifficulty.values()){
            RunSession run=active(difficulty);complete(run);assertEquals(PactTrial.Status.READY,run.pact().status());
            int before=run.earnedObols(),preview=run.previewChestObols(5);
            assertTrue(run.claimPactReward());assertEquals(before+15,run.earnedObols());
            assertEquals(preview,run.previewChestObols(5));assertFalse(run.claimPactReward());
            assertEquals(before+15,run.earnedObols());
            RunSession restored=RunCheckpoint.capture(run,RunCheckpoint.Stage.ARENA_REWARD,1,1).restore(run.region());
            assertEquals(run.earnedObols(),restored.earnedObols());assertFalse(restored.claimPactReward());
        }
    }
    @Test void dyingOrAbandoningBeforeTheSafeClaimForfeitsThePactEvenAfterOpeningTheExit(){
        for(boolean goals:new boolean[]{false,true}){
            RunSession run=active(GameDifficulty.MEDIUM);if(goals)complete(run);
            int before=run.earnedObols();run.end();
            assertEquals(PactTrial.Status.FAILED,run.pact().status());assertEquals(before,run.earnedObols());
        }
    }
    @Test void claimedRewardSurvivesTheNextRoomAndALaterDeathWhileItsRiskDoesNot(){
        RunSession run=active(GameDifficulty.MEDIUM);complete(run);run.claimPactReward();run.claimRecoveryReward(false);
        run.enterArena("portoes");assertEquals(1,run.pact().riskMultiplier("portoes"));
        int before=run.earnedObols();run.end();assertEquals(PactTrial.Status.CLAIMED,run.pact().status());
        assertEquals(before,run.earnedObols());
    }
    @Test void oldCheckpointsKeepTheLegacyNoOfferStateAcrossRepeatedReloads(){
        RunSession run=run(GameDifficulty.MEDIUM);JsonValue old=run.checkpointState();old.remove("pact");
        RunSession loaded=RunSession.fromCheckpointState(run.region(),old);
        assertEquals(PactTrial.Status.LEGACY,loaded.pact().status());
        loaded=RunSession.fromCheckpointState(run.region(),loaded.checkpointState());complete(loaded);
        assertFalse(loaded.canOfferPact("cinzas"));assertEquals(0,loaded.pact().rewardObols());
    }
    @Test void editedTrialStatesCannotClaimARewardInTheWrongRoom(){
        RunSession run=run(GameDifficulty.MEDIUM);complete(run);run.offerPact("cinzas");
        for(String status:new String[]{"ACTIVE","READY","CLAIMED","FAILED"}){
            JsonValue state=run.checkpointState();state.get("pact").get("status").set(status);
            assertThrows(IllegalArgumentException.class,()->RunSession.fromCheckpointState(run.region(),state),status);
        }
    }
    @Test void startingTraversalChoiceIsCapturedOnceAndNeverImportedOverARestoredAttempt(){
        RunSession run=run(GameDifficulty.MEDIUM);run.prepareTraversalStyle(TraversalStyle.TRAVESSIA);run.captureInitialContext();
        assertEquals(TraversalStyle.TRAVESSIA,run.context().initialTraversalStyle());
        run.prepareTraversalStyle(TraversalStyle.NORMAL);assertEquals(TraversalStyle.TRAVESSIA,run.player().traversalStyle());
        RunSession restored=RunSession.fromCheckpointState(run.region(),run.checkpointState());
        restored.prepareTraversalStyle(TraversalStyle.NORMAL);
        assertEquals(TraversalStyle.TRAVESSIA,restored.player().traversalStyle());
        assertEquals(run.context(),restored.context());
        JsonValue legacyContext=run.context().json();legacyContext.remove("initialTraversalStyle");
        assertEquals(TraversalStyle.NORMAL,RunContext.fromJson(legacyContext).initialTraversalStyle());
    }
}
