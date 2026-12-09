package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.List;
import org.junit.jupiter.api.Test;
import static br.com.srsups.paradiseinhell.PactTrial.Status.*;
import static org.junit.jupiter.api.Assertions.*;

class PactTrialTest {
    private static JsonValue json(String value){return new JsonReader().parse(value);}
    private static String snapshot(PactTrial pact){return pact.checkpointState().toJson(JsonWriter.OutputType.json);}
    private static PactTrial at(PactTrial.Status status,String destination){
        return PactTrial.fromCheckpointState(json("{\"status\":\""+status+"\",\"destination\":\""+destination+"\"}"));
    }
    private static String destination(PactTrial.Status status){return status==AVAILABLE||status==LEGACY?"":"cinzas";}

    @Test void freshAttemptsMayOfferWhileLegacyAttemptsNeverGainARetroactivePact(){
        PactTrial fresh=new PactTrial(),old=PactTrial.legacy();
        assertEquals(AVAILABLE,fresh.status());assertEquals("",fresh.destination());
        assertEquals(LEGACY,old.status());assertEquals("",old.destination());
        assertThrows(IllegalStateException.class,()->old.offer("cinzas"));
        old.enterRoom("cinzas");old.completeRoom("cinzas");old.finish();
        assertEquals(LEGACY,old.status());assertEquals(0,old.rewardObols());assertEquals(1,old.riskMultiplier("cinzas"));
    }
    @Test void anOfferAcceptsOnlyTheTwoOptionalRoomsAndCannotChangeItsAnnouncedTarget(){
        for(String target:List.of("cinzas","sombras")){
            PactTrial pact=new PactTrial();pact.offer(target);
            assertEquals(OFFERED,pact.status());assertEquals(target,pact.destination());
            String before=snapshot(pact);
            assertThrows(IllegalStateException.class,()->pact.offer(target.equals("cinzas")?"sombras":"cinzas"));
            assertEquals(before,snapshot(pact));
        }
        for(String target:new String[]{null,"","estige","portoes","CINZAS","sombras "}){
            PactTrial pact=new PactTrial();String before=snapshot(pact);
            assertThrows(IllegalArgumentException.class,()->pact.offer(target));assertEquals(before,snapshot(pact));
        }
    }
    @Test void refusalStaysRecordedAndCannotBeReopenedForAnotherRoute(){
        PactTrial pact=new PactTrial();pact.offer("cinzas");pact.decline();
        assertEquals(DECLINED,pact.status());assertEquals("cinzas",pact.destination());
        String before=snapshot(pact);
        assertThrows(IllegalStateException.class,pact::accept);
        assertThrows(IllegalStateException.class,()->pact.offer("sombras"));
        pact.enterRoom("sombras");pact.completeRoom("sombras");pact.finish();
        assertEquals(before,snapshot(pact));assertEquals(1,pact.riskMultiplier("cinzas"));assertEquals(0,pact.rewardObols());
    }
    @Test void acceptingBindsTheNextRoomBeforeAnyTemporaryRiskApplies(){
        PactTrial pact=new PactTrial();pact.offer("sombras");pact.accept();
        assertEquals(ACCEPTED,pact.status());assertEquals(1,pact.riskMultiplier("sombras"));
        String before=snapshot(pact);
        assertThrows(IllegalStateException.class,()->pact.enterRoom("cinzas"));assertEquals(before,snapshot(pact));
        pact.enterRoom("sombras");assertEquals(ACTIVE,pact.status());
        assertEquals(1.25f,pact.riskMultiplier("sombras"));assertEquals(1,pact.riskMultiplier("portoes"));
        assertEquals(1,pact.riskMultiplier("cinzas"));assertEquals(0,pact.rewardObols());
    }
    @Test void completingTheThreeGoalsOnlyPreparesTheRewardUntilTheSafeClaim(){
        for(String target:List.of("cinzas","sombras")){
            PactTrial pact=new PactTrial();pact.offer(target);pact.accept();pact.enterRoom(target);
            String before=snapshot(pact);
            assertThrows(IllegalStateException.class,()->pact.completeRoom("portoes"));assertEquals(before,snapshot(pact));
            assertThrows(IllegalStateException.class,pact::claim);assertEquals(ACTIVE,pact.status());
            pact.completeRoom(target);assertEquals(READY,pact.status());assertEquals(0,pact.rewardObols());
            assertEquals(1.25f,pact.riskMultiplier(target));assertTrue(pact.claim());
            assertEquals(CLAIMED,pact.status());assertEquals(15,pact.rewardObols());
        }
    }
    @Test void aClaimIsIdempotentAndTheFixedFifteenCoinsSurviveFinishingTheAttempt(){
        PactTrial pact=at(READY,"cinzas");assertTrue(pact.claim());String before=snapshot(pact);
        for(int retry=0;retry<10;retry++){assertFalse(pact.claim());assertEquals(15,pact.rewardObols());}
        pact.finish();pact.finish();assertEquals(before,snapshot(pact));assertEquals(CLAIMED,pact.status());
    }
    @Test void deathOrAbandonmentBeforeTheSafeClaimForfeitsBothRiskAndReward(){
        for(var status:List.of(OFFERED,ACCEPTED,ACTIVE,READY)){
            PactTrial pact=at(status,"sombras");pact.finish();
            assertEquals(FAILED,pact.status());assertEquals("sombras",pact.destination());
            assertEquals(1,pact.riskMultiplier("sombras"));assertEquals(0,pact.rewardObols());
            assertThrows(IllegalStateException.class,pact::claim);
            pact.finish();assertEquals(FAILED,pact.status());
        }
    }
    @Test void OrdinaryRoomHooksDoNotResurrectTerminalOrUnavailablePacts(){
        for(var status:PactTrial.Status.values()){
            PactTrial pact=at(status,destination(status));String before=snapshot(pact);
            if(status!=ACCEPTED)pact.enterRoom("portoes");
            if(status!=ACTIVE)pact.completeRoom("portoes");
            assertEquals(before,snapshot(pact));
        }
    }
    @Test void onlyTheBoundRoomKeepsItsRiskInActiveReadyAndClaimedStates(){
        for(var status:PactTrial.Status.values()){
            PactTrial pact=at(status,destination(status));String before=snapshot(pact);
            boolean risky=status==ACTIVE||status==READY||status==CLAIMED;
            assertEquals(risky?1.25f:1,pact.riskMultiplier("cinzas"));
            for(String other:new String[]{null,"","estige","sombras","portoes"})assertEquals(1,pact.riskMultiplier(other));
            assertEquals(status==CLAIMED?15:0,pact.rewardObols());assertEquals(before,snapshot(pact));
        }
    }
    @Test void everyStateRoundTripsWithoutSharingMutableJson(){
        for(var status:PactTrial.Status.values()){
            PactTrial original=at(status,destination(status));JsonValue data=original.checkpointState();
            PactTrial restored=PactTrial.fromCheckpointState(data);assertEquals(snapshot(original),snapshot(restored));
            String before=snapshot(original);data.get("status").set("LEGACY");data.get("destination").set("");
            assertEquals(before,snapshot(original));assertEquals(before,snapshot(restored));
        }
    }
    @Test void malformedAndContradictoryCheckpointFieldsAreRejected(){
        for(String invalid:List.of("null","[]","{}",
            "{\"status\":\"ACTIVE\",\"destination\":\"cinzas\",\"future\":1}",
            "{\"status\":\"ACTIVE\",\"status\":\"READY\",\"destination\":\"cinzas\"}",
            "{\"status\":1,\"destination\":\"cinzas\"}",
            "{\"status\":\"UNKNOWN\",\"destination\":\"cinzas\"}",
            "{\"status\":\"AVAILABLE\",\"destination\":\"cinzas\"}",
            "{\"status\":\"LEGACY\",\"destination\":\"sombras\"}",
            "{\"status\":\"OFFERED\",\"destination\":\"\"}",
            "{\"status\":\"FAILED\",\"destination\":\"portoes\"}",
            "{\"status\":\"CLAIMED\",\"destination\":null}"))
            assertThrows(IllegalArgumentException.class,()->PactTrial.fromCheckpointState(json(invalid)),invalid);
    }
    @Test void restoringInvalidDataCannotPartiallyChangeAnExistingActivePact(){
        PactTrial pact=at(ACTIVE,"sombras");String before=snapshot(pact);
        assertThrows(IllegalArgumentException.class,()->pact.restoreState(json("{\"status\":\"LEGACY\",\"destination\":\"cinzas\"}")));
        assertEquals(before,snapshot(pact));pact.restoreState(PactTrial.legacy().checkpointState());
        assertEquals(LEGACY,pact.status());assertEquals("",pact.destination());assertEquals(0,pact.rewardObols());
    }
}
