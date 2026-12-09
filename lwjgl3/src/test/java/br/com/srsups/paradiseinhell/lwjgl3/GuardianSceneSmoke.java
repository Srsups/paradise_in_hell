package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Automatic scene entry, real overlays and durable completion, with all profiles and preferences in memory. */
public final class GuardianSceneSmoke {
    private GuardianSceneSmoke() {}

    private static final class Store implements ProfileStore {
        String saved=new CampaignProfile().toJson();boolean fail;int writes;
        @Override public CampaignProfile load(){return CampaignProfile.fromJson(saved);}
        @Override public void save(CampaignProfile profile)throws IOException {
            writes++;if(fail)throw new IOException("guardian scene checkpoint fixture failure");saved=profile.toJson();
        }
    }
    private static final class Fixture implements AutoCloseable {
        final Store store=new Store();
        final SaveSlots saves=new SaveSlots(store);
        final Input actual=Gdx.input;
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>();
        boolean leftHeld,leftPressed;
        Main game;
        RunSession run;
        BossRoomScreen room;
        BossEncounter boss;

        Fixture(boolean ally)throws Exception {
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()) {
                case "isKeyPressed" -> held.contains((int)args[0]);
                case "isKeyJustPressed" -> pressed.contains((int)args[0]);
                case "isButtonPressed" -> (int)args[0]==Input.Buttons.LEFT&&leftHeld;
                case "isButtonJustPressed" -> (int)args[0]==Input.Buttons.LEFT&&leftPressed;
                case "getX" -> Gdx.graphics.getWidth()/2;
                case "getY" -> Gdx.graphics.getHeight()/2;
                default -> method.invoke(actual,args);
            });
            try {
                open();Profession profession=ally?Profession.NECROMANTE:Profession.CACADOR;
                check(game.profiles().createCharacter(profession,GameDifficulty.MEDIUM,true,true),"The scene fixture creates a valid in-memory character");
                String character=game.profiles().profile().characterId();game.profiles().markOpening(character,true);
                game.profiles().setTutorialEnabled(character,false);
                run=RunSession.campaign(game.campaignRegion(),profession,game.profiles().profile().bonuses(),GameDifficulty.MEDIUM);
                game.profiles().prepareRun(run);run.applyUpgrade(Upgrade.POSEIDON);run.applyUpgrade(Upgrade.EGIDE);
                run.player().sofrerDano(10);
                if(ally) {
                    JsonValue deterministic=run.necromancy().checkpointState();
                    deterministic.get("random").get("state").set(new RunRandom(0).state(),null);
                    run.necromancy().restoreCheckpointState(deterministic);
                    for(int i=0;i<30&&run.necromancy().allies().isEmpty();i++)run.necromancy().resurrect(run.player(),new Corpse());
                    check(!run.necromancy().allies().isEmpty(),"The scene freeze check includes a legitimate resurrected ally");
                }
                check(game.profiles().saveCheckpoint(run,RunCheckpoint.Stage.ROOM_START),"The fixture commits the attempt before reaching its boss");
                meetGoals(run);run.enterArena("portoes");
                check(game.profiles().saveCheckpoint(run,RunCheckpoint.Stage.ROOM_START),"The pending introduction has a real boss-room checkpoint");
                room=new BossRoomScreen(game,run);game.setScreen(room);boss=(BossEncounter)field(room,"boss");
                if(ally)for(Necromancy.Ally companion:run.necromancy().allies()) {
                    companion.x=boss.x()-8;companion.y=boss.y()-8;
                }
                quiet(0);
            } catch(Exception|Error failure) {if(game!=null)game.dispose();Gdx.input=actual;throw failure;}
        }
        private void open(){game=new Main(saves,AudioSettingsStore.memory(),new RecordedAudio());game.create();}
        void frame(float delta,int[] down,int[] just,boolean attack,boolean attackJust) {
            held.clear();pressed.clear();for(int key:down)held.add(key);for(int key:just)pressed.add(key);
            leftHeld=attack;leftPressed=attackJust;
            room.render(delta);pressed.clear();leftPressed=false;
            check(game.getScreen()==room,"The scene and save retry retain the same live arena screen");
        }
        void quiet(float delta){frame(delta,new int[0],new int[0],false,false);}
        void waitSeconds(float seconds){for(int frame=0;frame<(int)Math.ceil(seconds/.05f);frame++)quiet(.05f);}
        void tap(int key){frame(.01f,new int[]{key},new int[]{key},false,false);quiet(0);}
        CutsceneDirector intro()throws Exception{return (CutsceneDirector)field(room,"intro");}
        Jogador player()throws Exception{return (Jogador)field(room,"player");}
        OrthographicCamera camera()throws Exception{return (OrthographicCamera)((FitViewport)field(room,"world")).getCamera();}
        void assertAutomaticEntry()throws Exception {
            check(room.sceneMode()==BossRoomScreen.SceneMode.CUTSCENE&&intro()!=null,
                "Entering a pending arena creates its director immediately without movement or dash input");
            check(Math.abs(player().x+8-240)<.001f&&Math.abs(player().y+8-72)<.001f,
                "The automatic entrance begins at the authored walk's starting point");
            check(intro().elapsed()==0&&intro().currentActionId().equals("approach"),
                "The first rendered frame starts the existing directed walk rather than skipping into dialogue");
            check(run.guardianIntroState()==RunSceneState.PENDING&&!run.player().isDashing(),
                "Starting presentation neither consumes its receipt nor starts a gameplay dash");
        }
        void waitForDialogue()throws Exception {
            for(int frame=0;frame<200&&intro().dialogue()==null;frame++)quiet(.05f);
            check(intro().dialogue()!=null,"The director reaches its first manual line");
        }
        void reloadAndResume()throws Exception {
            held.clear();pressed.clear();leftHeld=false;leftPressed=false;
            game.dispose();open();game.resumeCampaign();
            check(game.getScreen() instanceof BossRoomScreen,"A saved boss room resumes through Main's actual checkpoint flow");
            room=(BossRoomScreen)game.getScreen();run=(RunSession)field(room,"session");boss=(BossEncounter)field(room,"boss");
        }
        @Override public void close(){try{game.dispose();}finally{Gdx.input=actual;}}
    }
    private static final class Corpse implements CombatTarget {
        public float centerX(){return 100;}public float centerY(){return 100;}
        public float health(){return 0;}public float maxHealth(){return 10;}public float strength(){return 1;}
        public void hurt(float amount){}
    }
    private static final class PortraitBatch extends SpriteBatch {
        final TextureRegion guardian,protagonist;
        TextureRegion lastPortrait;
        PortraitBatch(TextureRegion guardian,TextureRegion protagonist){this.guardian=guardian;this.protagonist=protagonist;}
        @Override public void draw(TextureRegion region,float x,float y,float width,float height){
            if(region.getTexture()==guardian.getTexture()||region.getTexture()==protagonist.getTexture())lastPortrait=region;
            super.draw(region,x,y,width,height);
        }
    }
    private static PortraitBatch capturePortraits(Fixture fixture)throws Exception {
        ExpandedArt art=fixture.game.visuals().expanded();
        TextureRegion guardian=art.region(DialoguePortrait.GUARDIAN.regionName());
        TextureRegion protagonist=art.region(DialoguePortrait.PROTAGONIST.regionName());
        check(guardian.getRegionWidth()>=256&&guardian.getRegionWidth()==guardian.getRegionHeight()
            &&guardian.getRegionX()==0&&guardian.getRegionY()==0
            &&guardian.getRegionWidth()==guardian.getTexture().getWidth()&&guardian.getRegionHeight()==guardian.getTexture().getHeight(),
            "The guardian portrait borrows the entire dedicated square illustration instead of cropping a body frame");
        check(guardian.getTexture()!=protagonist.getTexture()
            &&guardian.getTexture()!=fixture.game.visuals().equipped().frame("guardian-idle",ActorAnimation.Direction.DOWN,1).getTexture(),
            "The guardian illustration has its own texture, distinct from protagonist and combat sprite atlases");
        check(guardian==art.region(DialoguePortrait.GUARDIAN.regionName())
            &&guardian==field(field(fixture.room,"sceneUi"),"guardianPortrait"),
            "Repeated portrait lookup and the live dialogue view share one cached region and texture");
        var batch=new PortraitBatch(guardian,protagonist);
        SpriteBatch original=(SpriteBatch)field(fixture.room,"batch");set(fixture.room,"batch",batch);original.dispose();
        return batch;
    }
    private static void checkDrawnPortrait(Fixture fixture,PortraitBatch batch,String actor,DialoguePortrait portrait)throws Exception {
        batch.lastPortrait=null;fixture.quiet(0);
        check(fixture.intro().speakerActor().equals(actor)&&fixture.intro().dialogue().current().portrait()==portrait,
            "The active dialogue retains its logical actor and authored portrait identity");
        TextureRegion expected=portrait==DialoguePortrait.GUARDIAN?batch.guardian:batch.protagonist;
        check(batch.lastPortrait==expected,"The dialogue renderer draws the entire portrait belonging to the active speaker");
    }
    private record FinalPose(float playerX,float playerY,float bossX,float bossY,float cameraX,float cameraY,float zoom) {}
    private static String json(JsonValue value){return value.toJson(JsonWriter.OutputType.json);}
    private static FinalPose pose(Fixture fixture)throws Exception {
        Jogador player=fixture.player();OrthographicCamera camera=fixture.camera();
        return new FinalPose(player.x+8,player.y+8,fixture.boss.x(),fixture.boss.y(),camera.position.x,camera.position.y,camera.zoom);
    }
    private static void checkFinalPose(FinalPose pose) {
        check(Math.abs(pose.playerX-240)<.001f&&Math.abs(pose.playerY-96)<.001f
            &&Math.abs(pose.bossX-240)<.001f&&Math.abs(pose.bossY-172)<.001f
            &&Math.abs(pose.cameraX-240)<.001f&&Math.abs(pose.cameraY-135)<.001f&&Math.abs(pose.zoom-1)<.0001f,
            "Normal completion and skip restore the declared actor and camera state");
    }
    private static void frozen(Fixture fixture,String player,String allies,float elapsed,float life)throws Exception {
        check(json(fixture.run.player().checkpointState()).equals(player),"The scene freezes all gameplay attributes, cooldowns and stamina");
        check(json(fixture.run.necromancy().checkpointState()).equals(allies),"The scene freezes ally lifetimes, cooldowns and resurrection RNG");
        check(fixture.run.progress().elapsed()==elapsed&&fixture.run.arenaElapsed()==0&&fixture.boss.elapsed()==0,
            "The automatic entrance and direction do not advance attempt, room or boss combat time");
        check(fixture.boss.health()==life&&((List<?>)field(fixture.room,"projectiles")).isEmpty(),
            "Held attack, passive aura and allies cannot damage the waiting boss or emit a weapon projectile");
    }

    public static void verify()throws Exception {
        FinalPose normal=verifyNormalCompletionAndFrozenWorld();
        verifyPendingCheckpointResume();verifyProtectedSkipAndSaveFailure(normal);verifyLegacyRoom();
        System.out.println("GUARDIAN_SCENE_SMOKE_OK: automatic entry and pending resume, frozen combat and allies, protected reading, paused overlays, authored gestures, same-world save retry, final poses and checkpoint resume");
    }
    private static FinalPose verifyNormalCompletionAndFrozenWorld()throws Exception {
        try(Fixture fixture=new Fixture(true)) {
            fixture.assertAutomaticEntry();
            String player=json(fixture.run.player().checkpointState()),allies=json(fixture.run.necromancy().checkpointState());
            float elapsed=fixture.run.progress().elapsed(),bossLife=fixture.boss.health();
            for(int i=0;i<6;i++)fixture.frame(.05f,new int[0],new int[0],true,i==0);
            frozen(fixture,player,allies,elapsed,bossLife);
            fixture.waitForDialogue();frozen(fixture,player,allies,elapsed,bossLife);
            PortraitBatch portraits=capturePortraits(fixture);checkDrawnPortrait(fixture,portraits,"guardian",DialoguePortrait.GUARDIAN);
            CutsceneDirector intro=fixture.intro();String line=intro.currentActionId();
            fixture.tap(Input.Keys.ENTER);check(line.equals(intro.currentActionId()),"The initial 1.5-second line guard blocks a premature confirm");
            fixture.tap(Input.Keys.T);check(intro.instantText()&&line.equals(intro.currentActionId()),"Instant text reveals without advancing the line");
            fixture.tap(Input.Keys.T);check(!intro.instantText()&&intro.dialogue().complete(),"Returning to gradual text preserves the revealed line");
            while(intro.elapsedInAction()<1.6f)fixture.quiet(.05f);
            // Keep one line deliberately unrevealed after its guard to isolate reveal-vs-confirm input handling.
            set(intro.dialogue(),"revealed",0f);fixture.tap(Input.Keys.ENTER);
            check(line.equals(intro.currentActionId())&&intro.dialogue().complete(),"One accepted input only reveals the current text");
            captureNpcDialogue(fixture.room,"m7-guardian-scene-dialogue");
            verifyFrozenOverlays(fixture);frozen(fixture,player,allies,elapsed,bossLife);
            boolean gesture=false,prop=false,protagonistPortrait=false;
            for(int frame=0;frame<1200&&fixture.room.sceneMode()==BossRoomScreen.SceneMode.CUTSCENE;frame++) {
                intro=fixture.intro();
                if(intro.currentActionId().equals("curse")&&intro.elapsedInAction()>=1&&!protagonistPortrait){
                    checkDrawnPortrait(fixture,portraits,"player",DialoguePortrait.PROTAGONIST);
                    captureNpcDialogue(fixture.room,"m7-guardian-scene-protagonist");protagonistPortrait=true;
                }
                if(intro.guardian().clip().equals("cast")&&!gesture) {captureNpcDialogue(fixture.room,"m7-guardian-scene-gesture");gesture=true;}
                if(!intro.props().isEmpty()&&!prop) {captureNpcDialogue(fixture.room,"m7-guardian-scene-object");prop=true;}
                if(intro.dialogue()!=null&&intro.elapsedInAction()>=1.6f)fixture.tap(Input.Keys.ENTER);
                else fixture.frame(.05f,new int[0],new int[0],intro.currentActionId().equals("restore-camera"),false);
                if(fixture.room.sceneMode()==BossRoomScreen.SceneMode.CUTSCENE)frozen(fixture,player,allies,elapsed,bossLife);
            }
            check(gesture&&prop,"The live director presents both a guardian gesture and the event-created falling object"
                +" (gesture="+gesture+", prop="+prop+", mode="+fixture.room.sceneMode()+", paused="+field(fixture.room,"paused")
                +", action="+fixture.intro().currentActionId()+", elapsed="+fixture.intro().elapsed()+")");
            check(protagonistPortrait,"The protagonist's curse line switches to and captures his own dialogue portrait");
            check(fixture.room.sceneMode()==BossRoomScreen.SceneMode.COMBAT&&fixture.run.guardianIntroState()==RunSceneState.COMPLETED,
                "Watching the scene commits completion before enabling the fight");
            check(fixture.run.arenaElapsed()==0&&fixture.boss.elapsed()==0,"The completion frame itself carries no accumulated combat time");
            FinalPose result=pose(fixture);checkFinalPose(result);
            check(fixture.game.profiles().profile().checkpoint().restore(fixture.run.region()).guardianIntroState()==RunSceneState.COMPLETED,
                "The same boss-room checkpoint durably records the watched result");
            fixture.frame(.05f,new int[0],new int[0],true,false);
            check(fixture.run.player().checkpointState().getFloat("cooldownTiro")==0&&((List<?>)field(fixture.room,"projectiles")).isEmpty(),
                "An attack held across the camera's final action cannot fire on return to gameplay");
            fixture.quiet(0);fixture.waitSeconds(.3f);fixture.frame(.05f,new int[0],new int[0],true,true);
            check(fixture.run.player().checkpointState().getFloat("cooldownTiro")>0,
                "A released and freshly pressed attack works again after scene control returns");
            fixture.reloadAndResume();
            check(fixture.room.sceneMode()==BossRoomScreen.SceneMode.COMBAT&&fixture.run.guardianIntroState()==RunSceneState.COMPLETED&&fixture.intro()==null,
                "Reloading a watched introduction enters combat without replaying it");
            checkFinalPose(pose(fixture));
            check(fixture.game.profiles().profile().attempts()==0&&fixture.game.shared().progress().souls()==0,
                "Watching, saving and resuming do not liquidate rewards or create an attempt result");
            return result;
        }
    }
    private static void verifyPendingCheckpointResume()throws Exception {
        try(Fixture fixture=new Fixture(false)) {
            fixture.assertAutomaticEntry();
            RunCheckpoint checkpoint=fixture.game.profiles().profile().checkpoint();
            String execution=fixture.intro().executionId();int writes=fixture.store.writes;
            fixture.waitSeconds(.35f);
            check(fixture.intro().elapsed()>0&&fixture.player().y+8>72,
                "The pending scene's existing movement advances automatically before an interrupted viewing");
            fixture.reloadAndResume();fixture.assertAutomaticEntry();
            check(!fixture.intro().executionId().equals(execution),"Resuming pending presentation creates a fresh director execution");
            check(fixture.game.profiles().profile().checkpoint().revision()==checkpoint.revision()&&fixture.store.writes==writes,
                "Resuming an unfinished viewing reuses the durable pending checkpoint without writing completion");
            check(fixture.run.arenaElapsed()==0&&fixture.boss.elapsed()==0&&fixture.run.guardianIntroState()==RunSceneState.PENDING,
                "Automatic pending resume freezes combat and keeps its receipt pending");
            fixture.waitForDialogue();
            check(fixture.game.profiles().profile().attempts()==0&&fixture.game.shared().progress().souls()==0,
                "Resuming the automatic introduction does not settle the attempt or grant rewards");
        }
    }
    private static void verifyFrozenOverlays(Fixture fixture)throws Exception {
        CutsceneDirector intro=fixture.intro();
        for(int key:new int[]{Input.Keys.F1,Input.Keys.F2,Input.Keys.F3,Input.Keys.TAB,Input.Keys.O}) {
            float before=intro.elapsed();String action=intro.currentActionId();fixture.tap(key);fixture.quiet(.5f);
            check(before==intro.elapsed()&&action.equals(intro.currentActionId()),"Guide, video, controls, boon list and audio freeze the scene director");
            fixture.tap(key);check(before==intro.elapsed(),"Closing a settings overlay consumes the return frame");
        }
        fixture.waitSeconds(.25f); // Settings close with the same protected return delay as normal scene inputs.
        float before=intro.elapsed();fixture.tap(Input.Keys.SPACE);fixture.waitSeconds(.3f);
        check(intro.elapsed()==before,"Space pauses the presentation without touching the combat simulation");
        fixture.tap(Input.Keys.SPACE);check(!(boolean)field(fixture.room,"paused"),"Space resumes after its protected release delay");
        fixture.room.pause();before=intro.elapsed();fixture.waitSeconds(.3f);
        check(intro.elapsed()==before,"Application pause freezes the scene clock");fixture.tap(Input.Keys.SPACE);
        check(!(boolean)field(fixture.room,"paused"),"The application-paused scene resumes after its protected release delay");
        float cameraX=fixture.camera().position.x,cameraY=fixture.camera().position.y,zoom=fixture.camera().zoom;
        fixture.room.resize(800,600);fixture.room.render(0);
        check(Math.abs(fixture.camera().position.x-cameraX)<.001f&&Math.abs(fixture.camera().position.y-cameraY)<.001f
            &&Math.abs(fixture.camera().zoom-zoom)<.0001f,"Resize preserves the active cinematic camera pose");
        fixture.room.resize(960,540);fixture.room.render(0);
    }
    private static void verifyProtectedSkipAndSaveFailure(FinalPose normal)throws Exception {
        try(Fixture fixture=new Fixture(false)) {
            fixture.assertAutomaticEntry();fixture.waitSeconds(2);
            Object map=field(fixture.room,"map"),atlas=field(fixture.room,"atlas");BossRoomScreen original=fixture.room;
            RunCheckpoint before=fixture.game.profiles().profile().checkpoint();fixture.store.fail=true;
            fixture.tap(Input.Keys.ESCAPE);fixture.tap(Input.Keys.ENTER);
            check(!fixture.intro().finished(),"An immediate skip-confirm input is rejected until the confirmation guard expires");
            fixture.waitSeconds(.3f);fixture.tap(Input.Keys.ENTER);
            check(fixture.room.sceneMode()==BossRoomScreen.SceneMode.SAVE_PENDING&&fixture.run.guardianIntroState()==RunSceneState.SKIPPED,
                "A failed final checkpoint keeps the skipped scene awaiting an explicit retry");
            check(fixture.game.getScreen()==original&&field(fixture.room,"map")==map&&field(fixture.room,"atlas")==atlas,
                "Save failure leaves the same arena, map and textures alive");
            check(fixture.game.profiles().profile().checkpoint().revision()==before.revision()
                &&fixture.store.load().checkpoint().restore(fixture.run.region()).guardianIntroState()==RunSceneState.PENDING,
                "A failed scene commit retains the previous durable pending checkpoint");
            float elapsed=fixture.run.progress().elapsed();int writes=fixture.store.writes;fixture.waitSeconds(.5f);
            check(fixture.store.writes==writes&&fixture.run.progress().elapsed()==elapsed&&fixture.boss.elapsed()==0,
                "A pending save neither retries every frame nor starts combat");
            captureNpcDialogue(fixture.room,"m7-guardian-scene-save-error");
            fixture.store.fail=false;fixture.tap(Input.Keys.S);
            check(fixture.room.sceneMode()==BossRoomScreen.SceneMode.COMBAT&&fixture.game.getScreen()==original,
                "Explicit save retry commits and releases combat in the same world");
            FinalPose skipped=pose(fixture);checkFinalPose(skipped);check(skipped.equals(normal),"Skip and normal completion restore identical final poses");
            fixture.reloadAndResume();
            check(fixture.room.sceneMode()==BossRoomScreen.SceneMode.COMBAT&&fixture.run.guardianIntroState()==RunSceneState.SKIPPED&&fixture.intro()==null,
                "A skipped introduction remains consumed after actual profile reload");
            checkFinalPose(pose(fixture));
        }
    }
    private static void verifyLegacyRoom()throws Exception {
        try(Fixture fixture=new Fixture(false)) {
            JsonValue stored=new JsonReader().parse(fixture.store.saved);stored.get("checkpoint").get("state").remove("guardianIntroState");
            fixture.store.saved=stored.toJson(JsonWriter.OutputType.json);fixture.reloadAndResume();
            check(fixture.run.guardianIntroState()==RunSceneState.LEGACY&&fixture.room.sceneMode()==BossRoomScreen.SceneMode.COMBAT&&fixture.intro()==null,
                "A real checkpoint from before the feature retains the old immediate-combat behavior");
        }
    }
}
