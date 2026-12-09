package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static br.com.srsups.paradiseinhell.ActorAnimation.Direction.*;
import static org.junit.jupiter.api.Assertions.*;

class CutsceneScriptJsonTest {
    private static String source() throws IOException {
        try(var stream=CutsceneScriptJsonTest.class.getResourceAsStream("/cinematics/guardian-intro.json")) {
            assertNotNull(stream);return new String(stream.readAllBytes(),StandardCharsets.UTF_8);
        }
    }
    private static JsonValue copy() throws IOException { return new JsonReader().parse(source()); }
    private static String json(JsonValue value) { return value.toJson(JsonWriter.OutputType.json); }
    private static JsonValue action(JsonValue root,int index) { return root.get("actions").get(index); }
    private static void replace(JsonValue object,String key,String value) {
        object.remove(key);object.addChild(key,new JsonReader().parse(value));
    }
    private static void rejected(JsonValue root) {
        assertThrows(IllegalArgumentException.class,()->CutsceneScriptJson.parse(json(root)));
    }
    private static List<JsonValue> objects(JsonValue root) {
        var result=new ArrayList<JsonValue>();result.add(root);result.add(root.get("finalState"));
        for(JsonValue action:root.get("actions")) {
            result.add(action);if(action.has("line"))result.add(action.get("line"));
        }
        return result;
    }
    private static List<String> names(JsonValue object) {
        var result=new ArrayList<String>();for(JsonValue child:object)result.add(child.name);return result;
    }
    private static CutsceneScript originalPilot() {
        return new CutsceneScript(GuardianIntro.ID,List.of(
            new CutsceneScript.Move("approach","player",240,96,38),
            new CutsceneScript.Face("look-up","player",UP),
            new CutsceneScript.Face("look-down","guardian",DOWN),
            new CutsceneScript.Camera("frame-conversation",240,110,.98f,.65f),
            new CutsceneScript.Say("credential","guardian",new DialogueLine("Guardião do Tártaro","Credencial de morto, por favor.",DialoguePortrait.GUARDIAN),1.5f,1.2f),
            new CutsceneScript.Say("curse","player",new DialogueLine("Protagonista","Zeus me amaldiçoou. Serve como documento?",DialoguePortrait.PROTAGONIST),1.5f,1.8f),
            new CutsceneScript.WaitEvent("hear-curse","curse.voice-ended",2),
            new CutsceneScript.Say("bureaucracy","guardian",new DialogueLine("Guardião do Tártaro","Serve. Mas a autorização para passar exige uma pequena luta.",DialoguePortrait.GUARDIAN),1.5f,2.2f),
            new CutsceneScript.WaitEvent("hear-answer","bureaucracy.voice-ended",2.5f),
            new CutsceneScript.Gesture("stamp-gesture","guardian","cast",.65f,"guardian.stamp",.65f),
            new CutsceneScript.WaitEvent("release-stamp","guardian.stamp",.8f),
            new CutsceneScript.Prop("falling-stamp","stamp",240,146,.45f),
            new CutsceneScript.Sound("stamp-impact",SoundCue.HIT),
            new CutsceneScript.Camera("restore-camera",240,135,1,.55f),
            new CutsceneScript.End("begin-fight")),
            new CutsceneScript.FinalState(240,96,UP,240,172,DOWN,240,135,1));
    }

    @Test void packagedPilotPreservesEveryActionTimingLineEventAndFinalState() throws Exception {
        CutsceneScript parsed=CutsceneScriptJson.parse(source());
        assertEquals(originalPilot(),parsed);
        assertEquals(parsed,GuardianIntro.script());assertSame(GuardianIntro.script(),GuardianIntro.script());
        assertEquals(parsed,CutsceneScriptJson.parse(json(copy())));
        assertThrows(UnsupportedOperationException.class,()->parsed.actions().clear());
    }

    @Test void logicalActorDoesNotDependOnDisplayedSpeakerName() throws Exception {
        JsonValue root=copy();replace(action(root,4).get("line"),"speaker","\"Fiscal do Tártaro\"");
        var director=new CutsceneDirector(CutsceneScriptJson.parse(json(root)),240,72,240,172);
        assertEquals("",director.speakerActor());director.instantText(true);director.advance(10);
        assertEquals("credential",director.currentActionId());assertEquals("guardian",director.speakerActor());
        assertEquals("Fiscal do Tártaro",director.dialogue().current().speaker());
        assertEquals(DialoguePortrait.GUARDIAN,director.dialogue().current().portrait());
        assertEquals(DialoguePlayback.Action.FINISHED,director.accept());
        assertEquals("player",director.speakerActor());
        director.advance(2);assertEquals(DialoguePlayback.Action.FINISHED,director.accept());
        assertEquals("guardian",director.speakerActor());
        director.skip();assertEquals("",director.speakerActor());
    }

    @Test void legacySayConstructorRetainsPlayerActorAndInvalidLogicalActorsAreRejected() {
        var line=new DialogueLine("Um nome diferente","Teste",DialoguePortrait.PROTAGONIST);
        assertEquals("player",new CutsceneScript.Say("legacy",line,0,1).actorId());
        for(String invalid:new String[]{null,""," ","zeus","PLAYER"})
            assertThrows(IllegalArgumentException.class,()->new CutsceneScript.Say("invalid",invalid,line,0,1));
    }

    @Test void inactiveDialogueNeverExposesASpeakerAfterCancelOrCompletion() throws Exception {
        var script=CutsceneScriptJson.parse(source());
        var director=new CutsceneDirector(script,240,72,240,172);
        director.advance(10);assertEquals("guardian",director.speakerActor());
        director.cancel();assertEquals("",director.speakerActor());
        var completed=new CutsceneDirector(new CutsceneScript("empty",List.of(new CutsceneScript.End("end")),script.finalState()),0,0,0,0);
        assertTrue(completed.finished());assertEquals("",completed.speakerActor());
    }

    @Test void malformedTruncatedWrongRootAndOversizedDocumentsAreRejected() throws Exception {
        String good=source();
        for(String invalid:new String[]{null,""," ","null","[]","42","true","\"scene\"","{",good.substring(0,good.length()/2),good.substring(0,good.lastIndexOf('}'))})
            assertThrows(IllegalArgumentException.class,()->CutsceneScriptJson.parse(invalid));
        assertThrows(IllegalArgumentException.class,()->CutsceneScriptJson.parse(" ".repeat(CutsceneScriptJson.MAX_JSON_CHARACTERS)+good));
    }

    @Test void everyObjectRejectsMissingDuplicateAndUnknownFields() throws Exception {
        List<JsonValue> baseline=objects(copy());
        for(int index=0;index<baseline.size();index++) {
            for(String name:names(baseline.get(index))) {
                JsonValue missing=copy();objects(missing).get(index).remove(name);rejected(missing);
                JsonValue duplicate=copy();objects(duplicate).get(index).addChild(name,new JsonValue(0));rejected(duplicate);
            }
            JsonValue unknown=copy();objects(unknown).get(index).addChild("grantReward",new JsonValue(100));rejected(unknown);
        }
    }

    @Test void allActionTypesRejectUnknownTypesAndNonObjectActions() throws Exception {
        for(String invalid:List.of("\"ATTACK\"","\"move\"","42","null","[]","{}","\" \"")) {
            JsonValue root=copy();replace(action(root,0),"type",invalid);rejected(root);
        }
        for(String invalid:List.of("null","42","true","[]","\"END\"")) {
            JsonValue root=copy();replace(root,"actions","["+invalid+"]");rejected(root);
        }
    }

    @Test void actionListRequiresFinalEndUniqueIdsAndAtMost128Instructions() throws Exception {
        for(String invalid:List.of("null","{}","\"actions\"","[]")) {
            JsonValue root=copy();replace(root,"actions",invalid);rejected(root);
        }
        JsonValue missingEnd=copy();missingEnd.get("actions").remove(14);rejected(missingEnd);
        JsonValue duplicate=copy();replace(action(duplicate,1),"id","\"approach\"");rejected(duplicate);
        JsonValue premature=copy();replace(premature,"actions","[{\"type\":\"END\",\"id\":\"early\"},{\"type\":\"END\",\"id\":\"end\"}]");rejected(premature);
        for(int count:List.of(1,128,129)) {
            var actions=new ArrayList<String>();
            for(int i=0;i<count-1;i++)actions.add("{\"type\":\"SOUND\",\"id\":\"sound-"+i+"\",\"cue\":\"HIT\"}");
            actions.add("{\"type\":\"END\",\"id\":\"end\"}");
            JsonValue root=copy();replace(root,"actions","["+String.join(",",actions)+"]");
            if(count<=128)assertEquals(count,CutsceneScriptJson.parse(json(root)).actions().size());else rejected(root);
        }
    }

    @Test void actorFieldsRejectUnknownActorsWithoutCoercion() throws Exception {
        for(int index:List.of(0,1,2,4,5,7,9))for(String invalid:List.of("\"Caronte\"","\"PLAYER\"","\" \"","null","42","{}")) {
            JsonValue root=copy();JsonValue value=action(root,index);
            replace(value,value.has("actorId")?"actorId":"actor",invalid);rejected(root);
        }
    }

    @Test void directionsPortraitsAndSoundsRequireKnownStringEnums() throws Exception {
        for(String invalid:List.of("\"UNKNOWN\"","\"up\"","null","42","true","[]","{}")) {
            JsonValue face=copy();replace(action(face,1),"direction",invalid);rejected(face);
            JsonValue sound=copy();replace(action(sound,12),"cue",invalid);rejected(sound);
            JsonValue portrait=copy();replace(action(portrait,4).get("line"),"portrait",invalid);rejected(portrait);
            for(String name:List.of("playerFacing","guardianFacing")) {
                JsonValue root=copy();replace(root.get("finalState"),name,invalid);rejected(root);
            }
        }
    }

    @Test void everyNumericFieldRejectsCoercionAndNonFiniteValues() throws Exception {
        List<JsonValue> baseline=objects(copy());
        for(int index=0;index<baseline.size();index++)for(JsonValue field:baseline.get(index))if(field.isNumber())
            for(String invalid:List.of("null","true","\"1\"","[]","{}","1e100","-1e100","1e309","NaN","Infinity")) {
                JsonValue root=copy();replace(objects(root).get(index),field.name,invalid);rejected(root);
            }
    }

    @Test void durationsSpeedsZoomAndMarkerRangesRetainTheirExistingContracts() throws Exception {
        for(int index:List.of(0,3,4,6,9,11,13)) {
            String name=switch(index) {
                case 0->"speed";case 4->"voiceFallbackSeconds";case 6->"timeoutSeconds";default->"seconds";
            };
            for(String invalid:List.of("0","-1")) {
                JsonValue root=copy();replace(action(root,index),name,invalid);rejected(root);
            }
        }
        for(String invalid:List.of("0","-1")) {
            JsonValue camera=copy();replace(action(camera,3),"zoom",invalid);rejected(camera);
            JsonValue end=copy();replace(end.get("finalState"),"zoom",invalid);rejected(end);
        }
        JsonValue read=copy();replace(action(read,4),"minReadSeconds","-1");rejected(read);
        for(String invalid:List.of("-1","0.66")) {
            JsonValue marker=copy();replace(action(marker,9),"markerAt",invalid);rejected(marker);
        }
        JsonValue zero=copy();replace(action(zero,4),"minReadSeconds","0");replace(action(zero,9),"markerAt","0");
        assertDoesNotThrow(()->CutsceneScriptJson.parse(json(zero)));
    }

    @Test void textAndIdentityFieldsStayBoundedAndNeverCoerceOtherTypes() throws Exception {
        List<JsonValue> baseline=objects(copy());
        for(int index=0;index<baseline.size();index++)for(JsonValue field:baseline.get(index))if(field.isString())
            for(String invalid:List.of("null","42","true","[]","{}","\" \"")) {
                JsonValue root=copy();replace(objects(root).get(index),field.name,invalid);rejected(root);
            }
        for(String name:List.of("speaker","text")) {
            int maximum=name.equals("speaker")?100:600;
            JsonValue exact=copy();replace(action(exact,4).get("line"),name,"\""+"x".repeat(maximum)+"\"");
            assertDoesNotThrow(()->CutsceneScriptJson.parse(json(exact)));
            JsonValue longText=copy();replace(action(longText,4).get("line"),name,"\""+"x".repeat(maximum+1)+"\"");rejected(longText);
        }
        JsonValue identity=copy();replace(identity,"id","\""+"x".repeat(101)+"\"");rejected(identity);
        JsonValue actionIdentity=copy();replace(action(actionIdentity,0),"id","\""+"x".repeat(101)+"\"");rejected(actionIdentity);
        JsonValue clip=copy();replace(action(clip,9),"clip","\""+"x".repeat(101)+"\"");rejected(clip);
        JsonValue event=copy();replace(action(event,6),"eventId","\""+"x".repeat(101)+"\"");rejected(event);
        JsonValue prop=copy();replace(action(prop,11),"propId","\""+"x".repeat(101)+"\"");rejected(prop);
    }
}
