package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.junit.jupiter.api.Test;
import static br.com.srsups.paradiseinhell.ActorAnimation.Direction.*;
import static org.junit.jupiter.api.Assertions.*;

class CutsceneDirectorTest {
    private static CutsceneScript.FinalState end(){return new CutsceneScript.FinalState(240,96,UP,240,172,DOWN,240,135,1);}
    private static CutsceneDirector scene(List<CutsceneScript.Action> actions){return new CutsceneDirector(new CutsceneScript("test-scene",actions,end()),240,72,240,172);}
    private static CutsceneDirector guardian(){return new CutsceneDirector(GuardianIntro.script(),240,72,240,172);}
    private static List<String> events(CutsceneDirector director){var result=new ArrayList<String>();String event;while((event=director.pollEvent())!=null)result.add(event);return result;}
    private static void drive(CutsceneDirector director,float step) {
        for(int frame=0;frame<10_000&&!director.finished();frame++) {
            director.advance(step);
            if(director.dialogue()!=null)director.accept();
        }
        assertTrue(director.finished(),"A manually confirmed pilot must reach its final state");
    }
    @Test void sixtyAndOneHundredTwentyHzProduceTheSameFinalPositionsAndSingleEvents() {
        CutsceneDirector sixty=guardian(),oneTwenty=guardian();drive(sixty,1f/60);drive(oneTwenty,1f/120);
        assertEquals(sixty.player(),oneTwenty.player());assertEquals(sixty.guardian(),oneTwenty.guardian());
        assertEquals(sixty.camera(),oneTwenty.camera());assertEquals(sixty.elapsed(),oneTwenty.elapsed(),.12f);
        assertFalse(sixty.skipped());assertTrue(sixty.props().isEmpty());
        List<String> a=events(sixty),b=events(oneTwenty);assertEquals(a,b);
        assertEquals(a.size(),a.stream().distinct().count());assertEquals(1,a.stream().filter("guardian.stamp"::equals).count());
        assertTrue(a.indexOf("curse.confirmed")<a.indexOf("curse.voice-ended"));
    }
    @Test void protectedUnicodeTextRevealDoesNotConfirmOrCompleteTheVoice() {
        CutsceneDirector director=scene(List.of(new CutsceneScript.Say("line",new DialogueLine("Pessoa","Olá, viajante 🏛!"),1.5f,4),new CutsceneScript.End("done")));
        assertFalse(director.canAccept());assertNull(director.accept());director.advance(.05f);String partial=director.dialogue().visibleText();
        assertFalse(partial.endsWith("\ud83c"));assertNull(director.accept());
        director.instantText(true);assertTrue(director.dialogue().complete());
        assertFalse(events(director).contains("line.voice-ended"));assertFalse(director.finished());
        director.advance(1.45f);assertTrue(director.canAccept());assertEquals(DialoguePlayback.Action.FINISHED,director.accept());
        assertTrue(director.finished());assertFalse(events(director).contains("line.voice-ended"));
    }
    @Test void voiceFallbackSurvivesEarlyTextConfirmationAndUnblocksOnlyItsOwnWait() {
        CutsceneDirector director=scene(List.of(new CutsceneScript.Say("line",new DialogueLine("Pessoa","Uma fala."),1.5f,3),
            new CutsceneScript.WaitEvent("listen","line.voice-ended",5),
            new CutsceneScript.Gesture("gesture","guardian","cast",.4f,"marker",.2f),new CutsceneScript.End("done")));
        director.advance(1.5f);assertEquals(DialoguePlayback.Action.FINISHED,director.accept());
        assertEquals("listen",director.currentActionId());assertTrue(events(director).contains("line.confirmed"));
        director.advance(1.4f);assertEquals("listen",director.currentActionId());assertFalse(events(director).contains("line.voice-ended"));
        director.advance(.1f);assertEquals("gesture",director.currentActionId());
        assertTrue(events(director).contains("line.voice-ended"));director.advance(.4f);assertTrue(director.finished());
    }
    @Test void callbacksCarryExecutionIdentityAndDuplicateOrDisposedSignalsAreIgnored() {
        CutsceneDirector first=scene(List.of(new CutsceneScript.WaitEvent("wait","audio.done",5),new CutsceneScript.End("done")));
        CutsceneDirector second=scene(List.of(new CutsceneScript.WaitEvent("wait","audio.done",5),new CutsceneScript.End("done")));
        assertNotEquals(first.executionId(),second.executionId());
        assertFalse(second.signal(first.executionId(),"audio.done"));assertFalse(second.signal(second.executionId(),"unknown"));
        assertTrue(second.signal(second.executionId(),"audio.done"));assertFalse(second.signal(second.executionId(),"audio.done"));
        second.advance(0);assertTrue(second.finished());assertFalse(second.signal(second.executionId(),"audio.done"));
        first.cancel();assertTrue(first.cancelled());assertFalse(first.signal(first.executionId(),"audio.done"));
        assertNull(first.pollSound());assertNull(first.pollEvent());
    }
    @Test void missingEventsUseAnExplicitTimeoutWithoutInventingTheMissingMarker() {
        CutsceneDirector director=scene(List.of(new CutsceneScript.WaitEvent("wait","lost-marker",.25f),
            new CutsceneScript.Sound("impact",SoundCue.BLOCK),new CutsceneScript.End("done")));
        director.advance(.24f);assertFalse(director.finished());director.advance(.01f);assertTrue(director.finished());
        var emitted=events(director);assertTrue(emitted.contains("wait.timeout"));assertFalse(emitted.contains("lost-marker"));
        assertEquals(SoundCue.BLOCK,director.pollSound());assertNull(director.pollSound());
    }
    @Test void animationMarkersCreateOnePropAndItsFallUsesPresentationTime() {
        CutsceneDirector director=scene(List.of(new CutsceneScript.Gesture("gesture","guardian","cast",.5f,"release",.5f),
            new CutsceneScript.WaitEvent("marker-wait","release",1),new CutsceneScript.Prop("fall","stamp",240,140,.5f),
            new CutsceneScript.Camera("linger",240,110,1,.5f),new CutsceneScript.End("done")));
        director.advance(.49f);assertTrue(director.props().isEmpty());assertFalse(events(director).contains("release"));
        director.advance(.01f);assertEquals("fall",director.currentActionId());assertEquals(1,director.props().size());
        assertEquals(1,events(director).stream().filter("release"::equals).count());
        director.advance(.25f);assertEquals(.5f,director.props().getFirst().progress(),.0001f);assertTrue(director.props().getFirst().y()<140);
        director.advance(.75f);assertTrue(director.finished());assertTrue(director.props().isEmpty());
    }
    @Test void pauseFreezesActorsCameraSpeechAndAudioQueueUntilResume() {
        CutsceneDirector director=scene(List.of(new CutsceneScript.Sound("start",SoundCue.PASSAGE),
            new CutsceneScript.Camera("pan",250,110,.9f,1),new CutsceneScript.End("done")));
        director.advance(.2f);var actor=director.player();var camera=director.camera();float elapsed=director.elapsed();
        director.pause(true);director.advance(100);assertEquals(actor,director.player());assertEquals(camera,director.camera());
        assertEquals(elapsed,director.elapsed());assertNull(director.pollSound());assertNull(director.accept());
        director.pause(false);assertEquals(SoundCue.PASSAGE,director.pollSound());director.advance(.8f);assertTrue(director.finished());
    }
    @Test void skipAtEveryBlockingStageAppliesTheSameFinalStateAndClearsPendingEffects() {
        CutsceneDirector completed=guardian();drive(completed,.01f);
        for(String stage:List.of("approach","frame-conversation","credential","curse","hear-curse","bureaucracy","hear-answer","stamp-gesture","falling-stamp","restore-camera")) {
            CutsceneDirector director=guardian();
            for(int i=0;i<2000&&!director.finished()&&!stage.equals(director.currentActionId());i++) {
                director.advance(.01f);if(director.dialogue()!=null)director.accept();
            }
            assertEquals(stage,director.currentActionId(),stage);director.skip();
            assertTrue(director.finished());assertTrue(director.skipped());assertEquals(completed.player(),director.player());
            assertEquals(completed.guardian(),director.guardian());assertEquals(completed.camera(),director.camera());
            assertTrue(director.props().isEmpty());assertNull(director.dialogue());assertNull(director.pollSound());assertNull(director.pollEvent());
            float time=director.elapsed();director.skip();director.advance(100);assertEquals(time,director.elapsed());
        }
        completed.skip();assertFalse(completed.skipped());
    }
    @Test void movementAndCameraReachTheirEndpointsWithoutOvershootAndMalformedScriptsAreRejected() {
        CutsceneDirector director=scene(List.of(new CutsceneScript.Move("move","player",240,96,24),
            new CutsceneScript.Camera("camera",240,110,.98f,.5f),new CutsceneScript.End("end")));
        director.advance(.5f);assertEquals(84,director.player().y(),.0001f);assertTrue(director.player().moving());
        director.advance(.5f);assertEquals(96,director.player().y(),.0001f);assertFalse(director.player().moving());
        director.advance(.25f);assertTrue(director.camera().y()<135&&director.camera().y()>110);
        assertThrows(IllegalArgumentException.class,()->director.advance(Float.NaN));assertThrows(IllegalArgumentException.class,()->director.advance(-1));
        assertThrows(IllegalArgumentException.class,()->new CutsceneScript("bad",List.of(new CutsceneScript.Sound("only",SoundCue.HIT)),end()));
        assertThrows(IllegalArgumentException.class,()->new CutsceneScript.Move("bad","enemy",0,0,1));
        assertThrows(IllegalArgumentException.class,()->new CutsceneScript.Gesture("bad","guardian","cast",1,"marker",2));
        assertThrows(IllegalArgumentException.class,()->new CutsceneScript("bad",List.of(new CutsceneScript.Face("same","player",UP),new CutsceneScript.End("same")),end()));
    }
}
