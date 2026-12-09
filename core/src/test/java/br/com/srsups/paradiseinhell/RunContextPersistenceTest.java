package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RunContextPersistenceTest {
    private static RegionDefinition region(){
        return new RegionDefinition(RegionDefinition.PROTOTYPE_ID,"Submundo de contexto","start",List.of(
            new ArenaDefinition("start","Estige","",ArenaDefinition.Kind.COMBAT,0,Map.of(EnemyType.COMMON,1),List.of("side","boss")),
            new ArenaDefinition("side","Sombras","",ArenaDefinition.Kind.COMBAT,60,Map.of(EnemyType.COMMON,1),List.of("boss"),ArenaReward.RARE_BOON,1),
            new ArenaDefinition("boss","Guardião","",ArenaDefinition.Kind.BOSS_ROOM,120,Map.of(),List.of())));
    }
    private static ProfileService service(boolean evolved,boolean rare){
        ProfileService service=new ProfileService(ProfileStore.memory());
        assertTrue(service.createCharacter(Profession.CACADOR,GameDifficulty.HARD,true,true));
        if(evolved){
            service.profile().credit(1000);
            for(PermanentAttribute attribute:PermanentAttribute.values())for(int i=0;i<2;i++)assertTrue(service.buy(attribute));
        }
        if(rare){assertTrue(service.profile().claimForgeMaterial(region().id()));service.profile().forgeWeapon();assertTrue(service.retrySave());}
        return service;
    }
    private static RunSession fresh(ProfileService service,boolean prepare){
        RunRandom random=new RunRandom(0);random.restoreState(0); // First encounter draw schedules the smith, without non-resumable RNG.
        RunSession run=RunSession.campaign(region(),service.profile().profession(),service.profile().bonuses(),service.profile().difficulty(),random);
        if(prepare)service.prepareRun(run);return run;
    }
    private static void complete(RunSession run){for(var goal:run.arena().killGoals().entrySet())while(run.kills(goal.getKey())<goal.getValue())run.recordKill(goal.getKey());}
    private static String json(JsonValue root){return root.toJson(JsonWriter.OutputType.json);}
    private static RunSession copy(RunSession run,RunCheckpoint.Stage stage){
        long sequence=run.attemptSequence()==0?1:run.attemptSequence();
        return RunCheckpoint.fromJson(RunCheckpoint.capture(run,stage,sequence,2).toJsonString()).restore(region());
    }

    @Test void freshCampaignCapturesActualAltarAndForgedWeaponAfterPreparationWithoutChangingGameplay(){
        ProfileService service=service(true,true);RunSession run=fresh(service,false);
        String profileBefore=service.profile().toJson();Instant before=Instant.now();
        assertNull(run.context());service.prepareRun(run);Instant after=Instant.now();RunContext context=run.context();
        assertNotNull(context);Instant recorded=Instant.parse(context.startedAtUtc());
        assertFalse(recorded.isBefore(before));assertFalse(recorded.isAfter(after));
        assertEquals(service.profile().bonuses(),context.initialBonuses());assertEquals(WeaponRarity.RARE,context.initialRarity());
        assertEquals(RunContext.CURRENT_REVISION,context.balanceRevision());assertEquals(profileBefore,service.profile().toJson());
        JsonValue gameplay=run.checkpointState();gameplay.remove("context");
        service.prepareRun(run);assertSame(context,run.context());
        JsonValue again=run.checkpointState();again.remove("context");assertEquals(json(gameplay),json(again));
        run.end();assertSame(context,run.report(RunOutcome.ABANDONED,0).context());
    }

    @Test void everySafeCheckpointStageRetainsExactStartingConditionsAndOldRevisionAcrossRepeatedPreparation(){
        for(RunCheckpoint.Stage stage:RunCheckpoint.Stage.values()){
            ProfileService service=service(true,true);RunSession run=fresh(service,true);
            if(stage!=RunCheckpoint.Stage.ROOM_START)complete(run);
            switch(stage){
                case ARENA_REWARD->{run.enterArena("side");complete(run);}
                case BLACKSMITH->assertTrue(run.encounters().openBlacksmith());
                case FARMER->{RunRandom always=new RunRandom(0);always.restoreState(0);assertTrue(run.encounters().openFarmer(true,always));}
                default->{}
            }
            RunContext expected=run.context();RunSession restored=copy(run,stage);
            assertEquals(expected,restored.context(),stage.name());service.prepareRun(restored);
            assertEquals(expected,restored.context(),stage.name());assertEquals(expected,copy(restored,stage).context());
        }
        ProfileService service=service(false,false);RunSession run=fresh(service,true);
        JsonValue checkpoint=RunCheckpoint.capture(run,RunCheckpoint.Stage.ROOM_START,1,1).json();
        checkpoint.get("state").get("context").get("balanceRevision").set("submundo-prior-r0");
        checkpoint.get("state").get("context").get("startedAtUtc").set("2026-10-01T10:00:00Z");
        RunSession prior=RunCheckpoint.fromJson(checkpoint).restore(region());service.prepareRun(prior);prior.end();
        RunContext stored=prior.report(RunOutcome.ABANDONED,0).context();
        assertEquals("submundo-prior-r0",stored.balanceRevision());assertEquals("2026-10-01T10:00:00Z",stored.startedAtUtc());
    }

    @Test void anAbsentLegacyContextStaysAbsentThroughResumePreparationResaveAndReport(){
        ProfileService service=service(true,true);RunSession run=fresh(service,true);
        JsonValue legacy=RunCheckpoint.capture(run,RunCheckpoint.Stage.ROOM_START,1,1).json();legacy.get("state").remove("context");
        RunSession restored=RunCheckpoint.fromJson(legacy).restore(region());assertNull(restored.context());
        service.prepareRun(restored);assertNull(restored.context());
        assertFalse(restored.checkpointState().has("context"));RunSession again=copy(restored,RunCheckpoint.Stage.ROOM_START);
        assertNull(again.context());again.end();RunReport report=again.report(RunOutcome.ABANDONED,0);
        assertNull(report.context());assertFalse(report.json().has("context"));assertNull(RunReport.fromJson(report.json()).context());
    }

    @Test void presentMalformedOrContradictoryCheckpointContextIsRejectedRatherThanDropped(){
        ProfileService service=service(false,false);RunSession run=fresh(service,true);
        for(JsonValue invalid:List.of(new JsonValue(JsonValue.ValueType.nullValue),new JsonValue("legacy"),new JsonValue(JsonValue.ValueType.object))){
            JsonValue checkpoint=RunCheckpoint.capture(run,RunCheckpoint.Stage.ROOM_START,1,1).json();
            checkpoint.get("state").remove("context");checkpoint.get("state").addChild("context",invalid);
            assertThrows(IllegalArgumentException.class,()->RunCheckpoint.fromJson(checkpoint).restore(region()));
        }
        JsonValue wrongBonuses=RunCheckpoint.capture(run,RunCheckpoint.Stage.ROOM_START,1,1).json();
        wrongBonuses.get("state").get("context").get("initialBonuses").get("strength").set(2L,null);
        assertThrows(IllegalArgumentException.class,()->RunCheckpoint.fromJson(wrongBonuses).restore(region()));
        JsonValue rareBeforeCommon=RunCheckpoint.capture(run,RunCheckpoint.Stage.ROOM_START,1,1).json();
        rareBeforeCommon.get("state").get("context").get("initialRarity").set("RARE");
        assertThrows(IllegalArgumentException.class,()->RunCheckpoint.fromJson(rareBeforeCommon).restore(region()));
    }

    @Test void forgingDuringTheAttemptChangesOnlyFinalRarityAndTheNextAttemptStartsWithThePermanentUpgrade(){
        ProfileService service=service(false,false);RunSession run=fresh(service,true);RunContext initial=run.context();
        assertTrue(service.saveCheckpoint(run,RunCheckpoint.Stage.ROOM_START));complete(run);
        assertTrue(run.encounters().openBlacksmith());assertTrue(service.saveCheckpoint(run,RunCheckpoint.Stage.BLACKSMITH));
        assertTrue(service.profile().claimForgeMaterial(region().id()));assertTrue(service.retrySave());
        assertTrue(service.forgeWeapon(run));assertEquals(WeaponRarity.RARE,run.player().getWeaponRarity());
        assertSame(initial,run.context());assertEquals(WeaponRarity.COMMON,initial.initialRarity());
        RunSession resumed=service.profile().checkpoint().restore(region());service.prepareRun(resumed);
        assertEquals(initial,resumed.context());resumed.end();RunReport report=resumed.report(RunOutcome.ABANDONED,0);
        assertEquals(WeaponRarity.RARE,report.rarity());assertEquals(WeaponRarity.COMMON,report.context().initialRarity());
        RunSession next=resumed.newAttempt();assertNotEquals(resumed.id(),next.id());
        assertEquals(RunContext.CURRENT_REVISION,next.context().balanceRevision());
        assertEquals(WeaponRarity.RARE,next.context().initialRarity());assertEquals(initial.initialBonuses(),next.context().initialBonuses());
    }

    @Test void demoAlwaysStartsWithKnownZeroBonusesAndACommonWeaponAcrossRetries(){
        RunSession demo=RunSession.demo(Profession.NECROMANTE,GameDifficulty.HARD);RunContext initial=demo.context();
        assertNotNull(initial);assertEquals(PermanentBonuses.NONE,initial.initialBonuses());assertEquals(WeaponRarity.COMMON,initial.initialRarity());
        demo.applyUpgrade(Upgrade.FORCA);demo.player().forgeWeapon();demo.end();
        RunReport report=demo.report(RunOutcome.ABANDONED,0);assertSame(initial,report.context());
        assertEquals(0,report.obols());assertEquals(0,report.souls());
        RunSession next=demo.newAttempt();assertEquals(PermanentBonuses.NONE,next.context().initialBonuses());
        assertEquals(WeaponRarity.COMMON,next.context().initialRarity());assertNotEquals(demo.id(),next.id());
    }

    @Test void nonstandardPreparationAfterGameplayCannotInventAnInitialSnapshot(){
        List<Consumer<RunSession>> changes=List.of(run->run.advance(.1f),run->run.recordKill(EnemyType.COMMON),
            run->run.player().ganharXP(1),run->run.applyUpgrade(Upgrade.FORCA),run->run.player().sofrerDano(1),
            run->{complete(run);run.enterArena("side");},run->run.statistics().receive(1,"Contato"));
        for(Consumer<RunSession> change:changes){
            ProfileService service=service(false,false);RunSession run=fresh(service,false);change.accept(run);
            service.prepareRun(run);assertNull(run.context());service.prepareRun(run);assertNull(run.context());
            run.end();assertNull(run.report(RunOutcome.ABANDONED,0).context());
        }
    }

    private static final class Store implements ProfileStore {
        CampaignProfile saved=new CampaignProfile();boolean fail;
        public CampaignProfile load(){return saved.copy();}
        public void save(CampaignProfile profile)throws IOException{if(fail)throw new IOException("disk unavailable");saved=profile.copy();}
    }
    private static final class SharedStore implements SharedProgressStore {
        SharedProgress saved=new SharedProgress();boolean fail;
        public SharedProgress load(){return saved.copy();}
        public void save(SharedProgress progress)throws IOException{if(fail)throw new IOException("disk unavailable");saved=progress.copy();}
    }
    @Test void personalAndSharedSettlementRetriesKeepOneIdenticalContextWithoutDuplicateRewards(){
        Store store=new Store();ProfileService service=new ProfileService(store);
        assertTrue(service.createCharacter(Profession.CACADOR,GameDifficulty.HARD,true,true));
        RunSession run=fresh(service,true);RunContext initial=run.context();
        assertTrue(service.saveCheckpoint(run,RunCheckpoint.Stage.ROOM_START));complete(run);run.addChestObols(5);run.end();
        store.fail=true;int earned=service.settle(run,RunOutcome.ABANDONED,0);
        assertFalse(service.settlementDurable());assertEquals(initial,service.pendingSettlement().report().context());
        assertEquals(0,store.saved.attempts());store.fail=false;assertTrue(service.retrySave());
        ProfileService loaded=new ProfileService(store);RunSettlement receipt=loaded.pendingSettlement();
        assertEquals(initial,receipt.report().context());assertEquals(earned,loaded.profile().obols());
        SharedStore globalStore=new SharedStore();SharedProgressService shared=new SharedProgressService(globalStore);
        globalStore.fail=true;assertFalse(shared.settleReceipt(receipt));assertEquals(0,shared.progress().souls());
        globalStore.fail=false;assertTrue(shared.retrySave());assertEquals(initial,shared.progress().history().getFirst().context());
        int souls=shared.progress().souls();assertTrue(shared.settleReceipt(receipt));assertEquals(souls,shared.progress().souls());
        assertEquals(1,shared.progress().history().size());assertTrue(loaded.acknowledgeSettlement(receipt));
        assertEquals(1,new ProfileService(store).profile().attempts());assertNull(new ProfileService(store).pendingSettlement());
    }
}
