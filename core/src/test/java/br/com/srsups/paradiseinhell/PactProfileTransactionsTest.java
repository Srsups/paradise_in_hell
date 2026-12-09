package br.com.srsups.paradiseinhell;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PactProfileTransactionsTest {
    private static final class Store implements ProfileStore {
        CampaignProfile saved=new CampaignProfile();boolean fail;int writes;
        public CampaignProfile load(){return saved.copy();}
        public void save(CampaignProfile profile)throws IOException{writes++;if(fail)throw new IOException("disk full");saved=profile.copy();}
    }
    private static RegionDefinition region(){
        try(var stream=PactProfileTransactionsTest.class.getResourceAsStream("/campaign/submundo-prototype.json")){
            assertNotNull(stream);return RegionDefinition.fromJson(new String(stream.readAllBytes(),StandardCharsets.UTF_8));
        }catch(IOException failure){throw new AssertionError(failure);}
    }
    private static ProfileService profile(Store store){
        ProfileService service=new ProfileService(store);assertTrue(service.createCharacter(Profession.CACADOR,GameDifficulty.MEDIUM,false));return service;
    }
    private static RunSession fresh(ProfileService service){
        RunSession run=RunSession.campaign(region(),service.profile().profession(),service.profile().bonuses(),service.profile().difficulty(),new Random(11));
        service.prepareRun(run);assertTrue(service.saveCheckpoint(run,RunCheckpoint.Stage.ROOM_START));return run;
    }
    private static void complete(RunSession run){
        for(var goal:run.arena().killGoals().entrySet())for(int i=0;i<goal.getValue();i++)run.recordKill(goal.getKey());
        assertTrue(run.arenaComplete());
    }
    private static RunSession offered(ProfileService service){
        RunSession run=fresh(service);complete(run);run.offerPact("cinzas");
        assertTrue(service.saveCheckpoint(run,RunCheckpoint.Stage.ROUTE));return run;
    }
    private static RunSession ready(ProfileService service){
        RunSession run=offered(service);assertTrue(service.decidePact(run,true));run.enterArena("cinzas");
        assertTrue(service.saveCheckpoint(run,RunCheckpoint.Stage.ROOM_START));complete(run);return run;
    }
    @Test void failedDecisionDoesNotAlterTheRunOrCheckpointAndAStaleOfferCannotReplaceAnAcceptedChoice(){
        Store store=new Store();ProfileService service=profile(store);RunSession run=offered(service);
        RunSession stale=service.profile().checkpoint().restore(run.region());long revision=service.profile().checkpoint().revision();
        store.fail=true;assertFalse(service.decidePact(run,true));
        assertEquals(PactTrial.Status.OFFERED,run.pact().status());assertEquals(revision,service.profile().checkpoint().revision());
        store.fail=false;assertTrue(service.decidePact(run,true));assertEquals(PactTrial.Status.ACCEPTED,run.pact().status());
        assertEquals(PactTrial.Status.ACCEPTED,new ProfileService(store).profile().checkpoint().restore(run.region()).pact().status());
        int writes=store.writes;assertFalse(service.decidePact(stale,false));assertEquals(writes,store.writes);
    }
    @Test void refusalIsDurableAndNeverUnlocksTheSideChoice(){
        Store store=new Store();ProfileService service=profile(store);RunSession run=offered(service);
        assertTrue(service.decidePact(run,false));assertEquals(PactTrial.Status.DECLINED,run.pact().status());
        ProfileService loaded=new ProfileService(store);assertFalse(loaded.profile().traversalUnlocked());
        assertEquals(PactTrial.Status.DECLINED,loaded.profile().checkpoint().restore(run.region()).pact().status());
    }
    @Test void claimAndUnlockCommitAtomicallyAndAnOldReadyObjectCannotClaimAgain(){
        Store store=new Store();ProfileService service=profile(store);RunSession run=ready(service);
        RunSession stale=RunCheckpoint.capture(run,RunCheckpoint.Stage.ARENA_REWARD,run.attemptSequence(),service.profile().checkpoint().revision()+1).restore(run.region());
        int before=run.earnedObols();store.fail=true;assertFalse(service.claimPact(run,RunCheckpoint.Stage.ARENA_REWARD));
        assertEquals(before,run.earnedObols());assertEquals(PactTrial.Status.READY,run.pact().status());
        assertFalse(service.profile().traversalUnlocked());assertFalse(store.saved.traversalUnlocked());
        store.fail=false;assertTrue(service.claimPact(run,RunCheckpoint.Stage.ARENA_REWARD));
        assertTrue(service.profile().traversalUnlocked());assertEquals(before+15,run.earnedObols());
        ProfileService loaded=new ProfileService(store);assertTrue(loaded.profile().traversalUnlocked());
        assertEquals(PactTrial.Status.CLAIMED,loaded.profile().checkpoint().restore(run.region()).pact().status());
        int writes=store.writes;assertFalse(service.claimPact(stale,RunCheckpoint.Stage.ARENA_REWARD));assertEquals(writes,store.writes);
        assertEquals(before+15,run.earnedObols());
    }
    @Test void noOriginForeignCharacterAndWrongSafeStageCannotGainTheUnlock(){
        Store a=new Store(),b=new Store();ProfileService first=profile(a),second=profile(b);RunSession run=ready(first);
        assertFalse(second.claimPact(run,RunCheckpoint.Stage.ARENA_REWARD));assertFalse(second.profile().traversalUnlocked());
        assertFalse(first.claimPact(run,RunCheckpoint.Stage.ROUTE));assertFalse(first.profile().traversalUnlocked());
        RunSession unbound=RunSession.campaign(region());first.prepareRun(unbound);complete(unbound);unbound.offerPact("cinzas");
        assertFalse(first.decidePact(unbound,true));assertEquals(PactTrial.Status.OFFERED,unbound.pact().status());
        run.player().sofrerDano(10000);assertFalse(first.claimPact(run,RunCheckpoint.Stage.ARENA_REWARD));
        assertFalse(first.profile().traversalUnlocked());
    }
    @Test void selectionIsFreeDurableAndFailedIoDoesNotChangeTheChosenStyle(){
        Store store=new Store();ProfileService service=profile(store);service.profile().unlockTraversalStyle();assertTrue(service.retrySave());
        int coins=service.profile().obols();store.fail=true;assertFalse(service.selectTraversalStyle(TraversalStyle.TRAVESSIA));
        assertEquals(TraversalStyle.NORMAL,service.profile().traversalStyle());assertEquals(TraversalStyle.NORMAL,store.saved.traversalStyle());
        store.fail=false;assertTrue(service.selectTraversalStyle(TraversalStyle.TRAVESSIA));assertEquals(coins,service.profile().obols());
        ProfileService loaded=new ProfileService(store);assertEquals(TraversalStyle.TRAVESSIA,loaded.profile().traversalStyle());
        RunSession next=RunSession.campaign(region());loaded.prepareRun(next);
        assertEquals(TraversalStyle.TRAVESSIA,next.player().traversalStyle());assertEquals(TraversalStyle.TRAVESSIA,next.context().initialTraversalStyle());
    }
    @Test void checkpointAndPendingSettlementBlockSelectionUntilTheReturnIsDurablyAcknowledged(){
        Store store=new Store();ProfileService service=profile(store);service.profile().unlockTraversalStyle();assertTrue(service.retrySave());
        assertTrue(service.selectTraversalStyle(TraversalStyle.TRAVESSIA));RunSession run=fresh(service);
        assertFalse(service.selectTraversalStyle(TraversalStyle.NORMAL));assertEquals(TraversalStyle.TRAVESSIA,service.profile().traversalStyle());
        run.end();service.settle(run,RunOutcome.ABANDONED);assertNotNull(service.pendingSettlement());
        assertFalse(service.selectTraversalStyle(TraversalStyle.NORMAL));
        assertTrue(service.acknowledgeSettlement(service.pendingSettlement()));assertTrue(service.selectTraversalStyle(TraversalStyle.NORMAL));
        assertEquals(TraversalStyle.NORMAL,new ProfileService(store).profile().traversalStyle());
    }
}
