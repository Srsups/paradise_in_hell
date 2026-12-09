package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Real Main.render focus suspension, with simulated window callbacks and JSON-only memory progression. */
public final class FocusPauseSmoke {
    private FocusPauseSmoke() {}
    @FunctionalInterface private interface Reading { String read() throws Exception; }

    private static final class Personal implements ProfileStore {
        final String saved;
        int writes;
        String stack="";
        Personal(CampaignProfile profile){saved=profile.toJson();}
        @Override public CampaignProfile load(){return CampaignProfile.fromJson(saved);}
        @Override public void save(CampaignProfile profile)throws IOException {
            writes++;stack=java.util.Arrays.toString(new Exception("Unexpected focus fixture write").getStackTrace());
            throw new IOException("Window focus may not write a character");
        }
    }
    private static final class Global implements SharedProgressStore {
        final String saved;
        int reads,writes;
        Global(SharedProgress progress){saved=progress.toJson();}
        @Override public SharedProgress load(){reads++;return SharedProgress.fromJson(saved);}
        @Override public void save(SharedProgress progress)throws IOException {
            writes++;throw new IOException("Window focus may not migrate shared progression");
        }
    }
    private static final class VideoStore implements VideoSettingsStore {
        int writes;
        @Override public VideoSettings load(){return VideoSettings.DEFAULT;}
        @Override public void save(VideoSettings value)throws IOException {
            writes++;throw new IOException("Focus rollback may not persist a video preference");
        }
    }
    private static final class AudioStore implements AudioSettingsStore {
        int writes;
        @Override public AudioSettings load(){return AudioSettings.DEFAULT;}
        @Override public void save(AudioSettings value){writes++;}
    }
    private static final class Backend implements VideoBackend {
        VideoSettings current=VideoSettings.DEFAULT;
        Main owner;
        boolean transientFocus,leaveUnfocused,reenter;
        int reentries;
        @Override public VideoSettings current(){return current;}
        @Override public boolean apply(VideoSettings next) {
            current=next;
            if(owner!=null&&reenter) {
                check(owner.video().busy(),"The controlled reentrant render occurs during the video operation");
                reentries++;owner.render();
            }
            if(owner!=null&&(transientFocus||leaveUnfocused)) {
                check(owner.video().busy(),"Controlled native apply emits its focus callbacks while the video service is busy");
                owner.windowPresenceChanged(false,false);
                if(transientFocus)owner.windowPresenceChanged(true,false);
            }
            return true;
        }
    }

    private static final class Fixture implements AutoCloseable {
        final Input actualInput=Gdx.input;
        final Graphics actualGraphics=Gdx.graphics;
        final Personal[] personal=new Personal[SaveSlots.COUNT];
        final String[] live=new String[SaveSlots.COUNT];
        final Global global;
        final VideoStore videoStore=new VideoStore();
        final AudioStore audioStore=new AudioStore();
        final Backend backend=new Backend();
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>();
        final Main game;
        final boolean globalLoaded;
        String globalLive;
        float delta=.05f;
        boolean mouseHeld,mousePressed;
        int mouseX=700,mouseY=270;

        @SuppressWarnings("unchecked")
        Fixture(boolean loadGlobal)throws Exception {
            globalLoaded=loadGlobal;
            for(int index=0;index<personal.length;index++) {
                CampaignProfile profile=new CampaignProfile();
                profile.createCharacter(index==personal.length-1?Profession.NECROMANTE:Profession.CACADOR,GameDifficulty.MEDIUM);
                set(profile,"tutorialEnabled",false);
                if(index==0) {
                    // Actual post-return movement and attack are intentionally exercised below.
                    // Those actions legitimately learn tutorials even with hints disabled.
                    Set<TutorialTopic> seen=(Set<TutorialTopic>)field(profile,"tutorialSeen");
                    seen.add(TutorialTopic.MOVE);seen.add(TutorialTopic.ATTACK);seen.add(TutorialTopic.BOONS);
                    set(profile,"obols",135);set(profile,"forgeMaterials",2);
                }
                personal[index]=new Personal(profile);
            }
            SharedProgress shared=new SharedProgress();set(shared,"souls",246);
            if(loadGlobal){set(shared,"necromancerUnlocked",true);set(shared,"farmerUnlocked",true);}
            global=new Global(shared);
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()) {
                case "isKeyPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!held.isEmpty():held.contains((int)args[0]);
                case "isKeyJustPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!pressed.isEmpty():pressed.contains((int)args[0]);
                case "isButtonPressed" -> (int)args[0]==Input.Buttons.LEFT&&mouseHeld;
                case "isButtonJustPressed" -> (int)args[0]==Input.Buttons.LEFT&&mousePressed;
                case "isTouched" -> mouseHeld;
                case "getX" -> mouseX;
                case "getY" -> mouseY;
                default -> method.invoke(actualInput,args);
            });
            Gdx.graphics=(Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(),new Class<?>[]{Graphics.class},(proxy,method,args)->switch(method.getName()) {
                case "getDeltaTime","getRawDeltaTime" -> delta;
                default -> method.invoke(actualGraphics,args);
            });
            game=new Main(new SaveSlots(global,personal),audioStore,new RecordedAudio(),videoStore,backend,
                ControlSettingsStore.memory(),HudSettingsStore.memory(),ReportExportStore.memory());
            backend.owner=game;
            try {
                game.create();
                for(int index=0;index<personal.length;index++)live[index]=game.profileAt(index).profile().toJson();
                if(loadGlobal)globalLive=game.shared().progress().toJson();
            } catch(Exception|Error failure){game.dispose();Gdx.input=actualInput;Gdx.graphics=actualGraphics;throw failure;}
        }
        void frame(Set<Integer> keys,Set<Integer> taps,boolean mouse,boolean click) {
            held.clear();held.addAll(keys);pressed.clear();pressed.addAll(taps);mouseHeld=mouse;mousePressed=click;
            game.render();pressed.clear();mousePressed=false;
        }
        void quiet(){frame(Set.of(),Set.of(),false,false);}
        void waitReleased(){for(int frame=0;frame<7;frame++)quiet();}
        void tap(int key){frame(Set.of(key),Set.of(key),false,false);quiet();}
        RunSession campaign(){
            CampaignProfile profile=game.profiles().profile();
            return RunSession.campaign(game.campaignRegion(),profile.profession(),profile.bonuses(),profile.difficulty());
        }
        void pointResume()throws Exception {
            Object view=field(game,"focusPauseView");
            Rectangle bounds=(Rectangle)view.getClass().getMethod("boundsResume").invoke(view);
            FitViewport viewport=(FitViewport)field(view,"viewport");
            Vector2 point=viewport.project(new Vector2(bounds.x+bounds.width/2,bounds.y+bounds.height/2));
            mouseX=Math.round(point.x);mouseY=Gdx.graphics.getHeight()-Math.round(point.y);
        }
        void pointHud(Rectangle bounds)throws Exception {
            FitViewport viewport=(FitViewport)field(game.getScreen(),"hud");
            Vector2 point=viewport.project(new Vector2(bounds.x+bounds.width/2,bounds.y+bounds.height/2));
            mouseX=Math.round(point.x);mouseY=Gdx.graphics.getHeight()-Math.round(point.y);
        }
        void capture(String name) {
            float savedDelta=delta;delta=0;
            try {
                captureNpcDialogue(new ScreenAdapter() {
                    @Override public void render(float ignored){game.render();}
                    @Override public void resize(int width,int height){game.resize(width,height);}
                },name);
            } finally {delta=savedDelta;}
        }
        void unchanged() {
            for(int index=0;index<personal.length;index++) {
                check(personal[index].writes==0,"Focus suspension does not write any personal slot: "+index+" / "+personal[index].stack);
                check(personal[index].saved.equals(live[index])&&game.profileAt(index).profile().toJson().equals(live[index]),
                    "Focus suspension preserves all eight durable and loaded characters");
            }
            check(global.writes==0&&videoStore.writes==0&&audioStore.writes==0,"Focus suspension neither migrates shared progress nor saves video/audio settings");
            if(globalLoaded)check(global.reads==1&&globalLive.equals(game.shared().progress().toJson()),"Already loaded shared progression is unchanged");
            else check(global.reads==0,"Focus handling must not discover a legacy unlock in another slot");
        }
        @Override public void close() {
            try{game.dispose();}finally{Gdx.input=actualInput;Gdx.graphics=actualGraphics;}
        }
    }

    public static void verify()throws Exception {
        arenaStatesAndInputs();
        refugeAndMenu();
        bossAndCutscene();
        audioDrag();
        nativeVideoTransitions();
        System.out.println("FOCUS_PAUSE_SMOKE_OK: real Main.render gate, crossed focus/minimize events, protected fresh confirmation/release, exact active/paused/boon/level-up/refuge/boss/cutscene preservation, video busy coalescing and memory-only progression");
    }

    @SuppressWarnings("unchecked")
    private static void arenaStatesAndInputs()throws Exception {
        try(Fixture fixture=new Fixture(false)) {
            RunSession run=fixture.campaign();GameScreen room=new GameScreen(fixture.game,run);fixture.game.setScreen(room);
            Jogador actor=(Jogador)field(room,"player");
            var enemies=(List<Inimigo>)field(room,"enemies");
            var atlas=(com.badlogic.gdx.graphics.Texture)field(room,"atlas");
            Inimigo enemy=new Inimigo(actor.x+100,actor.y,atlas,fixture.game.visuals());enemies.add(enemy);
            fixture.quiet();
            Reading reading=()->runState(run)+"/"+actor.x+"/"+actor.y+"/"+enemy.x+"/"+enemy.y
                +"/"+((List<?>)field(room,"projectiles")).size()+"/"+field(room,"state")+"/"+field(room,"beforePause");
            freezeRoundTrip(fixture,reading,Input.Keys.ENTER,true);
            float before=run.progress().elapsed();fixture.quiet();
            check(run.progress().elapsed()>before,"An originally active run resumes only on the frame after the consumed release");
            int shots=((List<?>)field(room,"projectiles")).size();
            fixture.frame(Set.of(),Set.of(),true,true);
            check(((List<?>)field(room,"projectiles")).size()>shots,"A genuinely fresh attack works after focus return");
            fixture.quiet();

            fixture.tap(Input.Keys.ESCAPE);Object paused=field(room,"state"),beforePause=field(room,"beforePause");
            check(paused.toString().equals("PAUSED"),"The fixture enters its existing manual pause first");
            freezeRoundTrip(fixture,reading,Input.Keys.ESCAPE,false);
            check(field(room,"state")==paused&&field(room,"beforePause")==beforePause,"Focus confirmation does not toggle an existing manual pause");
            fixture.tap(Input.Keys.ESCAPE);

            fixture.tap(Input.Keys.TAB);fixture.waitReleased();fixture.tap(Input.Keys.C);
            BoonPanel panel=(BoonPanel)field(room,"boonPanel");fixture.tap(Input.Keys.RIGHT);
            check(panel.showingSheet()&&panel.page()==1,"The existing character sheet is open on its second page");
            Reading sheetReading=()->reading.read()+"/"+panel.open()+"/"+panel.showingSheet()+"/"+panel.page();
            freezeRoundTrip(fixture,sheetReading,-1,false);
            check(panel.showingSheet()&&panel.page()==1,"Returning to focus preserves the character sheet and its page");
            fixture.tap(Input.Keys.TAB);

            run.player().ganharXP(run.player().getXpParaProximoNivel());fixture.quiet();
            check(field(room,"state").toString().equals("LEVEL_UP"),"The active production update prepares an actual pending level choice");
            Reading choiceReading=()->reading.read()+"/"+field(room,"choices").toString();
            freezeRoundTrip(fixture,choiceReading,Input.Keys.ENTER,false);
            check(field(room,"state").toString().equals("LEVEL_UP"),"Focus confirmation never chooses a boon from the pending level menu");

            fixture.tap(Input.Keys.F3);fixture.waitReleased();
            ControlsPanel controls=(ControlsPanel)field(room,"controlsPanel");
            fixture.pointHud(controls.bindingBounds(0,0));fixture.frame(Set.of(),Set.of(),true,true);fixture.quiet();
            check(controls.open()&&controls.capturing(),"The real controls overlay is capturing a binding before focus is lost");
            String originalBindings=fixture.game.controlSettings().value().toJson();
            Reading captureReading=()->runState(run)+"/"+field(room,"state")+"/"+controls.open()+"/"+controls.capturing()
                +"/"+field(controls,"capture")+"/"+controls.draft().toJson()+"/"+controls.notice();
            freezeRoundTrip(fixture,captureReading,Input.Keys.ENTER,false);
            check(controls.capturing()&&fixture.game.controlSettings().value().toJson().equals(originalBindings),
                "The return confirmation is not captured as a binding or applied to controls");
            fixture.waitReleased();fixture.tap(Input.Keys.F8);
            check(!controls.capturing()&&controls.draft().bindings(ControlAction.MOVE_UP).getFirst().equals(InputBinding.key(Input.Keys.F8)),
                "Only a fresh post-return binding input is accepted after the capture guard releases");
            check(fixture.game.controlSettings().value().toJson().equals(originalBindings),"Editing the preserved capture changes only the draft until explicitly saved");
            fixture.unchanged();
        }
    }

    private static void refugeAndMenu()throws Exception {
        try(Fixture fixture=new Fixture(true)) {
            RefugeScreen refuge=new RefugeScreen(fixture.game);fixture.game.setScreen(refuge);fixture.quiet();
            fixture.tap(Input.Keys.C);
            check(field(refuge,"state").toString().equals("DIALOGUE"),"A real refuge conversation is active before losing focus");
            DialoguePlayback dialogue=(DialoguePlayback)field(refuge,"playback");
            Reading reading=()->field(refuge,"state")+"/"+dialogue.line()+"/"+field(dialogue,"revealed")+"/"+field(refuge,"visualTime");
            freezeRoundTrip(fixture,reading,Input.Keys.ESCAPE,false);
            check(field(refuge,"state").toString().equals("DIALOGUE"),"Esc used to confirm focus return does not close the original conversation");
            fixture.tap(Input.Keys.ESCAPE);fixture.tap(Input.Keys.TAB);fixture.waitReleased();fixture.tap(Input.Keys.RIGHT);
            Object sheet=field(refuge,"sheet");
            Reading sheetReading=()->field(refuge,"sheetOpen")+"/"+field(refuge,"sheetPage")+"/"+field(refuge,"visualTime")+"/"+field(refuge,"sheet");
            freezeRoundTrip(fixture,sheetReading,Input.Keys.ENTER,false);
            check((boolean)field(refuge,"sheetOpen")&&(int)field(refuge,"sheetPage")==1&&field(refuge,"sheet")==sheet,
                "Focus return preserves the same refuge sheet snapshot and its selected page");
            fixture.unchanged();

            fixture.game.setScreen(new MenuScreen(fixture.game));Screen menu=fixture.game.getScreen();
            Reading menuReading=()->fixture.game.getScreen().getClass().getName()+"/"+fixture.game.activeSlot();
            fixture.game.pause();fixture.game.windowPresenceChanged(false,true);fixture.game.resume();fixture.quiet();
            check(fixture.game.focusSuspension().blocking()&&!fixture.game.focusSuspension().available(),"A lifecycle resume cannot override an actually unfocused/minimized native window");
            fixture.game.windowPresenceChanged(true,false);fixture.waitReleased();
            acknowledge(fixture,menuReading.read(),menuReading,Input.Keys.ENTER);
            check(fixture.game.getScreen()==menu&&fixture.game.activeSlot()==0,"The confirmation Enter never starts a campaign or changes the selected save");
            fixture.unchanged();
        }
    }

    private static void bossAndCutscene()throws Exception {
        try(Fixture fixture=new Fixture(false)) {
            ArenaDefinition arena=new ArenaDefinition("boss","Boss","Controlled focus fixture",ArenaDefinition.Kind.BOSS_ROOM,0,java.util.Map.of(),List.of());
            RegionDefinition region=new RegionDefinition("focus-fixture","Focus fixture","boss",List.of(arena));
            RunSession run=RunSession.campaign(region,Profession.CACADOR);BossRoomScreen room=new BossRoomScreen(fixture.game,run);fixture.game.setScreen(room);fixture.quiet();
            BossEncounter boss=(BossEncounter)field(room,"boss");
            Reading reading=()->runState(run)+"/"+boss.elapsed()+"/"+boss.state()+"/"+boss.attack()+"/"+boss.health()+"/"+field(room,"paused");
            freezeRoundTrip(fixture,reading,Input.Keys.ENTER,false);
            check(!(boolean)field(room,"paused"),"An originally active boss stays active rather than gaining an extra manual pause");
            fixture.tap(Input.Keys.ESCAPE);freezeRoundTrip(fixture,reading,Input.Keys.ESCAPE,false);
            check((boolean)field(room,"paused"),"An already paused boss remains paused after focus confirmation");

            BossRoomScreen preview=BossRoomScreen.preview(fixture.game,Profession.CACADOR,()->new MenuScreen(fixture.game));fixture.game.setScreen(preview);
            fixture.quiet();CutsceneDirector intro=(CutsceneDirector)field(preview,"intro");
            Reading cutscene=()->intro.elapsed()+"/"+intro.elapsedInAction()+"/"+intro.currentActionId()+"/"+intro.player()+"/"+intro.camera()
                +"/"+intro.paused()+"/"+preview.sceneMode()+"/"+field(preview,"paused");
            freezeRoundTrip(fixture,cutscene,Input.Keys.ENTER,false);
            check(preview.sceneMode()==BossRoomScreen.SceneMode.CUTSCENE&&!(boolean)field(preview,"paused"),"The original guardian cutscene is preserved without being skipped, paused or restarted");
            float before=intro.elapsed();fixture.quiet();
            check(intro.elapsed()>before,"An originally playing cutscene advances again after the focus gate releases");

            OpeningScreen opening=new OpeningScreen(fixture.game,fixture.game.profiles().profile().characterId(),false,()->new MenuScreen(fixture.game));
            fixture.game.setScreen(opening);fixture.quiet();OpeningPlayback playback=opening.playback();
            Reading openingReading=()->playback.elapsedTotal()+"/"+playback.shotIndex()+"/"+playback.paused()+"/"+opening.confirmingSkip();
            freezeRoundTrip(fixture,openingReading,Input.Keys.ENTER,false);
            before=playback.elapsedTotal();fixture.quiet();
            check(playback.elapsedTotal()>before&&!playback.paused(),"The layered opening resumes its same playing state without skip or an extra pause");
            fixture.unchanged();
        }
    }

    private static void audioDrag()throws Exception {
        try(Fixture fixture=new Fixture(false)) {
            RunSession run=RunSession.demo();GameScreen room=new GameScreen(fixture.game,run);fixture.game.setScreen(room);fixture.quiet();
            fixture.tap(Input.Keys.O);AudioPanel panel=(AudioPanel)field(room,"audioPanel");
            Rectangle slider=((Rectangle[])field(panel,"sliders"))[0];fixture.pointHud(slider);
            fixture.frame(Set.of(),Set.of(),true,true);
            AudioSettings value=fixture.game.audioSettings().value();
            check(panel.open()&&(int)field(panel,"dragging")==0&&fixture.game.audioSettings().pending(),
                "The actual audio panel starts a live unsaved slider drag");
            Reading reading=()->runState(run)+"/"+panel.open()+"/"+fixture.game.audioSettings().value()+"/"+fixture.game.audioSettings().pending();
            freezeRoundTrip(fixture,reading,Input.Keys.ENTER,false);
            check((int)field(panel,"dragging")==-1,"Losing focus releases a slider drag without closing the audio panel");
            fixture.quiet();
            check(fixture.game.audioSettings().value().equals(value)&&fixture.game.audioSettings().pending()&&fixture.audioStore.writes==0,
                "Returning to the unchanged audio overlay does not move its slider or save the draft on a stale release");
            fixture.unchanged();
        }
    }

    private static void nativeVideoTransitions()throws Exception {
        try(Fixture fixture=new Fixture(false)) {
            fixture.game.windowPresenceChanged(false,false);
            check(fixture.game.focusSuspension().blocking()&&field(fixture.game,"focusPauseView")==null,
                "The global gate can be pending before its first overlay draw");
            fixture.backend.reenter=true;
            check(fixture.game.video().preview(VideoSettings.DEFAULT.withVsync(false)),"A controlled video preview triggers an asynchronous-style reentrant render");
            check(fixture.backend.reentries==1&&field(fixture.game,"focusPauseView")==null,
                "A reentrant render during video.busy neither allocates nor draws the focus overlay");
            fixture.backend.reenter=false;fixture.game.video().cancelPreview();
            fixture.game.windowPresenceChanged(true,false);fixture.waitReleased();
            Reading reading=()->fixture.game.getScreen().getClass().getName();
            acknowledge(fixture,reading.read(),reading,Input.Keys.ENTER);fixture.unchanged();
        }
        try(Fixture fixture=new Fixture(false)) {
            Screen menu=fixture.game.getScreen();fixture.backend.transientFocus=true;
            VideoSettings next=VideoSettings.DEFAULT.withVsync(false);
            check(fixture.game.video().preview(next),"A controlled memory video preview starts");fixture.quiet();
            check(!fixture.game.focusSuspension().blocking()&&fixture.game.video().previewing()&&fixture.game.getScreen()==menu,
                "Transient loss/gain inside a synchronous video operation does not open a focus gate or cancel its preview");
            fixture.game.video().cancelPreview();fixture.quiet();fixture.backend.transientFocus=false;fixture.backend.leaveUnfocused=true;
            check(fixture.game.video().preview(next),"A second controlled preview ends with actual focus lost");fixture.quiet();
            check(fixture.game.focusSuspension().blocking()&&!fixture.game.focusSuspension().available()&&!fixture.game.video().previewing()
                &&fixture.backend.current.equals(VideoSettings.DEFAULT),"A final unfocused state after native apply suspends the application and rolls back its unconfirmed preview");
            fixture.backend.leaveUnfocused=false;fixture.game.windowPresenceChanged(true,false);fixture.waitReleased();
            Reading reading=()->fixture.game.getScreen().getClass().getName()+"/"+fixture.backend.current;
            acknowledge(fixture,reading.read(),reading,Input.Keys.ENTER);
            check(fixture.game.getScreen()==menu,"Video-related focus confirmation returns to the same menu");fixture.unchanged();
        }
    }

    /** Deliberately mixes event orders and duplicate notifications, while asserting the real screen never renders. */
    private static void freezeRoundTrip(Fixture fixture,Reading reading,int confirmation,boolean captures)throws Exception {
        Screen original=fixture.game.getScreen();String before=reading.read();
        fixture.game.windowPresenceChanged(false,false);fixture.game.windowPresenceChanged(false,false);
        check(fixture.game.focusSuspension().blocking()&&!fixture.game.focusSuspension().available(),"A focus-loss callback starts global suspension immediately");
        for(int frame=0;frame<6;frame++)fixture.frame(Set.of(Input.Keys.W,Input.Keys.ENTER,Input.Keys.C,Input.Keys.NUM_1),
            Set.of(Input.Keys.ENTER,Input.Keys.C,Input.Keys.NUM_1),true,true);
        check(fixture.game.getScreen()==original&&before.equals(reading.read()),"Unfocused frames ignore even queued actions without rendering or advancing the original screen");
        if(captures)fixture.capture("m8-focus-unfocused");
        fixture.game.windowPresenceChanged(true,true);fixture.quiet();
        check(!fixture.game.focusSuspension().available(),"Gaining focus while still minimized cannot resume the application");
        fixture.game.windowPresenceChanged(false,true);fixture.game.windowPresenceChanged(false,false);fixture.quiet();
        check(!fixture.game.focusSuspension().available(),"Restoring a window before focus returns also remains suspended");
        fixture.game.windowPresenceChanged(true,false);
        for(int frame=0;frame<7;frame++)fixture.frame(Set.of(Input.Keys.ENTER),Set.of(Input.Keys.ENTER),true,true);
        check(fixture.game.focusSuspension().blocking()&&before.equals(reading.read()),"Held Enter/click carried back into the window cannot confirm or activate the covered screen");
        fixture.waitReleased();check(fixture.game.focusSuspension().ready(),"A focused window becomes confirmable only after the delay and complete input release");
        fixture.game.windowPresenceChanged(true,false);fixture.quiet();
        check(fixture.game.focusSuspension().ready(),"Duplicate available notifications do not restart an already satisfied return guard");
        if(captures)fixture.capture("m8-focus-ready");
        acknowledge(fixture,before,reading,confirmation);
        check(fixture.game.getScreen()==original,"Focus confirmation retains the original screen instance and its resources");
    }

    private static void acknowledge(Fixture fixture,String before,Reading reading,int key)throws Exception {
        check(fixture.game.focusSuspension().ready(),"The focus confirmation begins from the guarded ready state");
        if(key<0) {
            fixture.mouseX=0;fixture.mouseY=0;fixture.frame(Set.of(),Set.of(),true,true);
            check(fixture.game.focusSuspension().blocking()&&!fixture.game.focusSuspension().confirming(),"An outside click cannot confirm the return panel");
            fixture.quiet();fixture.pointResume();fixture.frame(Set.of(),Set.of(),true,true);
            check(fixture.game.focusSuspension().confirming()&&fixture.game.focusSuspension().blocking(),"A fresh click inside the resume button waits for its release");
            fixture.frame(Set.of(),Set.of(),true,false);
        } else {
            fixture.frame(Set.of(key),Set.of(key),false,false);
            check(fixture.game.focusSuspension().confirming()&&fixture.game.focusSuspension().blocking(),"A fresh confirmation remains modal while its key is held");
            fixture.frame(Set.of(key),Set.of(),false,false);
        }
        check(before.equals(reading.read()),"The fresh confirmation and held-confirmation frames never reach the covered screen");
        fixture.quiet();
        check(!fixture.game.focusSuspension().blocking()&&before.equals(reading.read()),"The final released confirmation frame is also consumed before the original screen can render");
    }

    private static String runState(RunSession run) {
        if(run.isDemo())return run.player().checkpointState().toJson(JsonWriter.OutputType.json)
            +"/"+run.progress().elapsed()+"/"+run.progress().kills()+"/"+run.progress().won()+"/"+run.finished();
        return run.checkpointState().toJson(JsonWriter.OutputType.json);
    }
}
