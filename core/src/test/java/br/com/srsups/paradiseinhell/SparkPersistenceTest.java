package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** The permanent narrative event authorizes the run power; safe-point reloads preserve its spent time. */
class SparkPersistenceTest {
    private static final class Store implements ProfileStore {
        CampaignProfile saved=new CampaignProfile();
        boolean fail;
        @Override public CampaignProfile load(){return saved.copy();}
        @Override public void save(CampaignProfile profile)throws IOException {
            if(fail)throw new IOException("Disk unavailable");
            saved=profile.copy();
        }
    }
    private static RegionDefinition region(){return new RegionDefinition(RegionDefinition.PROTOTYPE_ID,"Submundo","fight",List.of(
        new ArenaDefinition("fight","Estige","",ArenaDefinition.Kind.COMBAT,0,Map.of(EnemyType.COMMON,1),List.of("boss")),
        new ArenaDefinition("boss","Guardião","",ArenaDefinition.Kind.BOSS_ROOM,0,Map.of(),List.of())));}
    private static ProfileService character(Store store,boolean earned){
        ProfileService service=new ProfileService(store);
        assertTrue(service.createCharacter(Profession.CACADOR,GameDifficulty.MEDIUM,false));
        if(earned){service.profile().finishConversation(CampaignProfile.Event.INSURGENCE_SPARK_OBTAINED);assertTrue(service.retrySave());}
        return service;
    }
    private static RunSession run(ProfileService service){
        RunSession run=RunSession.campaign(region(),service.profile().profession(),service.profile().bonuses(),service.profile().difficulty());
        service.prepareRun(run);return run;
    }
    private static RunSession completeFight(RunSession run){run.recordKill(EnemyType.COMMON);return run;}
    private static void legacyPlayer(JsonValue checkpoint){
        JsonValue player=checkpoint.get("state").get("player");player.get("version").set(1L,null);player.remove("parry");player.remove("traversalStyle");
        JsonValue boons=player.get("boons");
        for(String field:List.of("version","fireTrailCooldown","pendingFireTrail","focusCharge","focusCooldown","ashStormCooldown"))boons.remove(field);
    }

    @Test void onlyTheCurrentCharactersNarrativeEventAuthorizesThePowerAndTheDemoStaysLocked(){
        Store earnedStore=new Store();ProfileService earned=character(earnedStore,true);
        assertTrue(run(earned).spark().ready());
        RunSession demo=RunSession.demo(Profession.CACADOR);earned.prepareRun(demo);
        assertFalse(demo.spark().unlocked());assertFalse(demo.spark().tryActivate());

        Store unearnedStore=new Store();ProfileService unearned=character(unearnedStore,false);
        // A counter alone is deliberately not treated as a new acquisition or narrative migration.
        unearned.profile().recordReturn(RunOutcome.VICTORY,0);assertTrue(unearned.retrySave());
        assertEquals(1,unearned.profile().victories());assertFalse(run(unearned).spark().unlocked());
        assertFalse(new ProfileService(unearnedStore).profile().has(CampaignProfile.Event.INSURGENCE_SPARK_OBTAINED));
    }

    @Test void firstRealVictoryKeepsItsExistingNarrativeBoundaryAndEnablesOnlyTheNextAttempt(){
        Store store=new Store();ProfileService service=character(store,false);RunSession first=run(service);
        assertFalse(first.spark().unlocked());completeFight(first).enterArena("boss");
        first.recordBossDefeat();first.end();service.settle(first,RunOutcome.VICTORY,0);
        assertTrue(service.profile().has(CampaignProfile.Event.INSURGENCE_SPARK_OBTAINED));
        assertFalse(first.spark().unlocked(),"Settling must not retroactively arm the completed attempt");
        assertTrue(run(new ProfileService(store)).spark().ready());
    }

    @Test void savedCooldownSurvivesRepeatedPreparationSafePointsAndTheNextRoom(){
        Store store=new Store();ProfileService service=character(store,true);RunSession original=run(service);
        assertTrue(original.spark().tryActivate());original.advance(3);completeFight(original);
        assertTrue(service.saveCheckpoint(original,RunCheckpoint.Stage.ROUTE));
        assertEquals(RunCheckpoint.CURRENT_VERSION,service.profile().checkpoint().json().getInt("version"));
        ProfileService restarted=new ProfileService(store);
        RunSession restored=restarted.profile().checkpoint().restore(region());
        assertEquals(9,restored.spark().cooldownRemaining());
        restarted.prepareRun(restored);restarted.prepareRun(restored);
        assertEquals(9,restored.spark().cooldownRemaining());assertFalse(restored.spark().tryActivate());
        assertTrue(restarted.saveCheckpoint(restored,RunCheckpoint.Stage.ROUTE));
        RunSession again=restarted.profile().checkpoint().restore(region());
        restarted.prepareRun(again);again.enterArena("boss");restarted.prepareRun(again);
        assertEquals(9,again.spark().cooldownRemaining(),"Changing rooms must not replenish a spent power");
        assertTrue(restarted.saveCheckpoint(again,RunCheckpoint.Stage.ROOM_START));
        again.advance(2);assertEquals(7,again.spark().cooldownRemaining());
    }

    @Test void checkpointFailureAndRetryDoNotRefreshTheLiveCooldown(){
        Store store=new Store();ProfileService service=character(store,true);RunSession original=run(service);
        assertTrue(service.saveCheckpoint(original,RunCheckpoint.Stage.ROOM_START));
        original.spark().tryActivate();original.advance(4);completeFight(original);
        store.fail=true;assertFalse(service.saveCheckpoint(original,RunCheckpoint.Stage.ROUTE));
        assertEquals(8,original.spark().cooldownRemaining());service.prepareRun(original);
        assertEquals(8,original.spark().cooldownRemaining());
        store.fail=false;assertTrue(service.saveCheckpoint(original,RunCheckpoint.Stage.ROUTE));
        assertEquals(8,store.saved.checkpoint().restore(region()).spark().cooldownRemaining());
    }

    @Test void legacyCheckpointLoadsWithoutSparkAndItsEnvelopeRemainsReadableUntilTheNextCapture(){
        Store store=new Store();ProfileService service=character(store,true);RunSession original=run(service);
        original.spark().tryActivate();
        JsonValue legacy=RunCheckpoint.capture(original,RunCheckpoint.Stage.ROOM_START,1,1).json();
        legacy.get("version").set(1L,null);legacy.get("state").remove("spark");legacyPlayer(legacy);
        RunCheckpoint checkpoint=RunCheckpoint.fromJson(legacy);
        assertEquals(1,checkpoint.json().getInt("version"));
        RunSession restored=checkpoint.restore(region());
        assertFalse(restored.spark().unlocked(),"An old snapshot cannot invent its missing acquisition");
        service.prepareRun(restored);assertTrue(restored.spark().ready(),"The durable event can authorize an old attempt");
        RunCheckpoint upgraded=RunCheckpoint.capture(restored,RunCheckpoint.Stage.ROOM_START,1,2);
        assertEquals(RunCheckpoint.CURRENT_VERSION,upgraded.json().getInt("version"));assertNotNull(upgraded.state().get("spark"));
        JsonValue missing=upgraded.json();missing.get("state").remove("spark");
        assertThrows(IllegalArgumentException.class,()->RunCheckpoint.fromJson(missing));
    }

    @Test void versionTwoCheckpointKeepsItsSparkAndLegacyBoonWindowsWhenRewritten(){
        Store store=new Store();ProfileService service=character(store,true);RunSession original=run(service);
        original.applyUpgrade(Upgrade.RASTRO);original.player().tryDash();original.spark().tryActivate();
        original.advance(.4f);completeFight(original);
        JsonValue legacy=RunCheckpoint.capture(original,RunCheckpoint.Stage.ROUTE,1,1).json();
        legacy.get("version").set(2L,null);legacyPlayer(legacy);
        RunCheckpoint checkpoint=RunCheckpoint.fromJson(legacy);assertEquals(2,checkpoint.json().getInt("version"));
        RunSession restored=checkpoint.restore(region());
        assertEquals(original.spark().cooldownRemaining(),restored.spark().cooldownRemaining());
        assertEquals(original.player().checkpointState().toJson(JsonWriter.OutputType.json),restored.player().checkpointState().toJson(JsonWriter.OutputType.json));
        assertTrue(restored.player().boons().collectionActive());assertTrue(restored.player().parry().ready());
        RunCheckpoint current=RunCheckpoint.capture(restored,RunCheckpoint.Stage.ROUTE,1,2);
        assertEquals(RunCheckpoint.CURRENT_VERSION,current.json().getInt("version"));
        assertEquals(PlayerState.CURRENT_VERSION,current.state().get("player").getInt("version"));
        assertEquals(BoonState.CURRENT_VERSION,current.state().get("player").get("boons").getInt("version"));
    }

    @Test void profileRevalidationDoesNotTrustAnUnlockedCheckpointWithoutTheDurableEvent(){
        Store store=new Store();ProfileService service=character(store,false);RunSession original=run(service);
        original.spark().setUnlocked(true);original.spark().tryActivate();
        RunSession restored=RunCheckpoint.capture(original,RunCheckpoint.Stage.ROOM_START,1,1).restore(region());
        assertTrue(restored.spark().unlocked());service.prepareRun(restored);
        assertFalse(restored.spark().unlocked());assertEquals(0,restored.spark().cooldownRemaining());
    }

    @Test void deathKeepsTheEarnedEventWhileANewAttemptStartsReady(){
        Store store=new Store();ProfileService service=character(store,true);RunSession previous=run(service);
        previous.spark().tryActivate();previous.advance(2);previous.end();service.settle(previous,RunOutcome.DEATH,0);
        RunSession fresh=run(new ProfileService(store));
        assertTrue(fresh.spark().ready());assertEquals(0,fresh.spark().cooldownRemaining());
        assertEquals(1,service.profile().deaths());assertTrue(previous.newAttempt().spark().ready());
    }

    @Test void anotherCharactersPreparationCannotChangeASpentPower(){
        Store firstStore=new Store(),secondStore=new Store();
        ProfileService first=character(firstStore,true),second=character(secondStore,false);RunSession original=run(first);
        original.spark().tryActivate();original.advance(2);
        assertThrows(IllegalStateException.class,()->second.prepareRun(original));
        assertTrue(original.spark().unlocked());assertEquals(10,original.spark().cooldownRemaining());
        assertFalse(second.profile().has(CampaignProfile.Event.INSURGENCE_SPARK_OBTAINED));
    }
}
