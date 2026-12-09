package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Real presentation navigation; all progress stores are counted and isolated from the user's files. */
public final class SceneGallerySmoke {
    private SceneGallerySmoke() {}

    private static final class Store implements ProfileStore {
        String saved=new CampaignProfile().toJson();int writes;boolean failRead,failWrite;
        public CampaignProfile load()throws IOException {
            if(failRead)throw new IOException("Gallery fixture cannot read");
            return CampaignProfile.fromJson(saved);
        }
        public void save(CampaignProfile profile)throws IOException {
            writes++;if(failWrite)throw new IOException("Gallery fixture cannot save");saved=profile.toJson();
        }
    }
    private static final class SharedStore implements SharedProgressStore {
        final String saved=new SharedProgress().toJson();int reads,writes;
        public SharedProgress load(){reads++;return SharedProgress.fromJson(saved);}
        public void save(SharedProgress profile)throws IOException {writes++;throw new IOException("Previews must not save shared progress");}
    }
    private static final class Fixture implements AutoCloseable {
        final Store[] stores=new Store[SaveSlots.COUNT];final SharedStore shared=new SharedStore();
        final String[] original=new String[SaveSlots.COUNT],durableOriginal=new String[SaveSlots.COUNT];
        final Input actual=Gdx.input;final Application actualApp=Gdx.app;
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>();
        boolean leftHeld,leftPressed,exitRequested;int mouseX=480,mouseY=270;
        final Main game;
        RunSession suspended;

        Fixture(boolean checkpoint,boolean unreadable)throws Exception {
            for(int i=0;i<stores.length;i++)stores[i]=new Store();stores[0].failRead=unreadable;
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()) {
                case "isKeyPressed" -> held.contains((int)args[0]);
                case "isKeyJustPressed" -> pressed.contains((int)args[0]);
                case "isButtonPressed" -> (int)args[0]==Input.Buttons.LEFT&&leftHeld;
                case "isButtonJustPressed" -> (int)args[0]==Input.Buttons.LEFT&&leftPressed;
                case "getX" -> mouseX;
                case "getY" -> mouseY;
                default -> method.invoke(actual,args);
            });
            Gdx.app=(Application)Proxy.newProxyInstance(Application.class.getClassLoader(),new Class<?>[]{Application.class},(proxy,method,args)->{
                if(method.getName().equals("exit")){exitRequested=true;return null;}
                return method.invoke(actualApp,args);
            });
            game=new Main(new SaveSlots(shared,stores),AudioSettingsStore.memory(),new RecordedAudio());
            try {
                game.create();
                if(checkpoint) {
                    check(game.profiles().createCharacter(Profession.SACERDOTE,GameDifficulty.HARD,true,true),"Gallery fixture creates an independent character");
                    suspended=RunSession.campaign(game.campaignRegion(),Profession.SACERDOTE,PermanentBonuses.NONE,GameDifficulty.HARD);
                    game.profiles().prepareRun(suspended);suspended.applyUpgrade(Upgrade.POSEIDON);
                    check(game.profiles().saveCheckpoint(suspended,RunCheckpoint.Stage.ROOM_START),"Gallery fixture has a suspended campaign checkpoint");
                }
                for(int i=0;i<stores.length;i++) {
                    original[i]=game.profileAt(i).profile().toJson();durableOriginal[i]=stores[i].saved;
                    stores[i].writes=0;stores[i].failWrite=true;
                }
            } catch(Exception|Error failure) {game.dispose();Gdx.input=actual;Gdx.app=actualApp;throw failure;}
        }
        void frame(float delta,int key,boolean just,boolean attack,boolean click) {
            held.clear();pressed.clear();if(key>=0)held.add(key);if(just&&key>=0)pressed.add(key);
            leftHeld=attack;leftPressed=click;game.getScreen().render(delta);pressed.clear();leftPressed=false;
        }
        void quiet(float delta){frame(delta,-1,false,false,false);}
        void waitSeconds(float seconds){for(int i=0;i<(int)Math.ceil(seconds/.05f);i++)quiet(.05f);}
        void tap(int key){frame(.01f,key,true,false,false);quiet(0);}
        void point(Rectangle bounds)throws Exception {
            Screen screen=game.getScreen();String fieldName=screen instanceof BossRoomScreen?"hud":"viewport";
            var viewport=(FitViewport)field(screen,fieldName);
            Vector2 pixel=viewport.project(new Vector2(bounds.x+bounds.width/2,bounds.y+bounds.height/2));
            mouseX=Math.round(pixel.x);mouseY=Gdx.graphics.getHeight()-Math.round(pixel.y);
        }
        void click(Rectangle bounds)throws Exception {point(bounds);frame(.01f,-1,false,true,true);quiet(0);}
        CutsceneDirector intro()throws Exception{return (CutsceneDirector)field(game.getScreen(),"intro");}
        void unchanged() {
            for(int i=0;i<stores.length;i++) {
                check(stores[i].writes==0,"Watching a preview must never attempt a personal save, including an unavailable store");
                check(game.profileAt(i).profile().toJson().equals(original[i]),"All eight in-memory characters and checkpoint JSON remain unchanged");
                check(stores[i].saved.equals(durableOriginal[i]),"The durable character JSON, identity, resources and checkpoint remain byte-for-byte unchanged");
            }
            check(shared.reads==0&&shared.writes==0,"Preview does not initialize global migrations or write shared currency, unlocks or reports");
            check(game.activeSlot()==0,"Preview keeps the selected save slot");
            if(suspended!=null)check(suspended.progress().elapsed()==0,"The suspended run is not simulated while watching");
        }
        @Override public void close(){try{game.dispose();}finally{Gdx.input=actual;Gdx.app=actualApp;}}
    }

    public static void verify()throws Exception {
        verifyCheckpointIsolationAndNaturalCompletion();
        verifyEmptyAndUnreadableSlots();
        System.out.println("SCENE_GALLERY_SMOKE_OK: menu gallery, clicks and keyboard, isolated natural/skip previews, all-slot checkpoint preservation, unavailable saves, paused overlays, protected return, resize and opening shortcut");
    }

    private static void verifyCheckpointIsolationAndNaturalCompletion()throws Exception {
        try(Fixture fixture=new Fixture(true,false)) {
            fixture.frame(.01f,Input.Keys.G,true,false,false);
            check(fixture.game.getScreen() instanceof SceneGalleryScreen,"Menu G opens the gallery");
            SceneGalleryScreen gallery=(SceneGalleryScreen)fixture.game.getScreen();
            fixture.point(gallery.boundsOpening());
            for(int i=0;i<8;i++)fixture.frame(.05f,Input.Keys.ENTER,true,true,true);
            check(fixture.game.getScreen()==gallery,"Entry held Enter and mouse cannot open a gallery preview");
            fixture.waitSeconds(.3f);captureNpcDialogue(gallery,"m7-scene-gallery");
            fixture.click(gallery.boundsGuardian());
            check(fixture.game.getScreen() instanceof BossRoomScreen,"A real guardian card click opens its presentation");
            BossRoomScreen room=(BossRoomScreen)fixture.game.getScreen();
            check(room.preview()&&room.sceneMode()==BossRoomScreen.SceneMode.CUTSCENE,"Guardian preview starts directly in direction without enabling approach/combat");
            RunSession preview=(RunSession)field(room,"session");BossEncounter boss=(BossEncounter)field(room,"boss");
            check(preview!=fixture.suspended&&preview.player().getProfession()==Profession.SACERDOTE&&preview.characterId().isEmpty()
                &&preview.attemptSequence()==0,"Presentation uses the selected profession in an unbound fresh session");
            for(int i=0;i<100&&fixture.intro().dialogue()==null;i++)fixture.quiet(.05f);
            check(fixture.intro().dialogue()!=null,"Preview reaches its first authored dialogue");
            captureNpcDialogue(room,"m7-guardian-preview");verifyOverlays(fixture);
            CutsceneDirector intro=fixture.intro();
            for(int frame=0;frame<1500&&fixture.game.getScreen()==room;frame++) {
                if(intro.dialogue()!=null&&intro.elapsedInAction()>=1.6f)fixture.tap(Input.Keys.ENTER);
                else fixture.quiet(.05f);
            }
            check(fixture.game.getScreen() instanceof SceneGalleryScreen,"Watching all authored actions returns to a fresh gallery");
            check((boolean)field(room,"disposed")&&room.sceneMode()==BossRoomScreen.SceneMode.CUTSCENE,"Natural preview completion disposes the arena before any combat handoff");
            check(preview.progress().elapsed()==0&&preview.arenaElapsed()==0&&boss.elapsed()==0&&!preview.finished()
                &&preview.earnedSouls()==0&&preview.earnedObols()==0,"Watching a complete preview advances no combat clock and settles no reward");
            fixture.unchanged();
            fixture.waitSeconds(.3f);gallery=(SceneGalleryScreen)fixture.game.getScreen();
            fixture.click(gallery.boundsOpening());
            check(fixture.game.getScreen() instanceof OpeningScreen&&!(boolean)field(fixture.game.getScreen(),"recordCompletion"),"Opening card uses the non-recording presentation path");
            OpeningScreen opening=(OpeningScreen)fixture.game.getScreen();
            for(int i=0;i<700&&fixture.game.getScreen()==opening;i++)fixture.quiet(.1f);
            check(fixture.game.getScreen() instanceof SceneGalleryScreen,"Watching the full opening returns to the gallery");
            fixture.unchanged();
        }
    }

    private static void verifyOverlays(Fixture fixture)throws Exception {
        CutsceneDirector intro=fixture.intro();
        for(int key:new int[]{Input.Keys.F2,Input.Keys.F3,Input.Keys.O,Input.Keys.TAB}) {
            float before=intro.elapsed();fixture.tap(key);fixture.waitSeconds(.3f);
            check(before==intro.elapsed(),"Settings and boon-list overlays suspend the preview director");
            fixture.tap(key);check(before==intro.elapsed(),"Closing an overlay consumes its return frame");
        }
        fixture.waitSeconds(.3f);float before=intro.elapsed();fixture.tap(Input.Keys.SPACE);fixture.waitSeconds(.3f);
        check(before==intro.elapsed(),"Space pauses presentation time");fixture.tap(Input.Keys.SPACE);
        check(!(boolean)field(fixture.game.getScreen(),"paused"),"A released Space resumes the preview");
        fixture.waitSeconds(.3f);before=intro.elapsed();fixture.game.getScreen().pause();fixture.waitSeconds(.3f);
        check(before==intro.elapsed(),"Application pause freezes preview time");fixture.tap(Input.Keys.SPACE);
        fixture.tap(Input.Keys.H);fixture.tap(Input.Keys.F1);fixture.unchanged();
    }

    private static void verifyEmptyAndUnreadableSlots()throws Exception {
        for(boolean unreadable:new boolean[]{false,true})try(Fixture fixture=new Fixture(false,unreadable)) {
            fixture.tap(Input.Keys.G);fixture.waitSeconds(.3f);fixture.tap(Input.Keys.NUM_2);
            check(fixture.game.getScreen() instanceof BossRoomScreen,"An empty or unreadable character slot can still view the Guardian");
            BossRoomScreen room=(BossRoomScreen)fixture.game.getScreen();RunSession preview=(RunSession)field(room,"session");
            check(preview.player().getProfession()==Profession.CACADOR,"An unchosen slot uses the default presentation profession without creating a character");
            fixture.waitSeconds(.3f);fixture.tap(Input.Keys.ESCAPE);fixture.tap(Input.Keys.ENTER);
            check(fixture.game.getScreen()==room&&!fixture.intro().finished(),"An immediate skip confirm is rejected by its own guard");
            fixture.waitSeconds(.3f);fixture.frame(.01f,Input.Keys.ENTER,true,false,false);
            check(fixture.game.getScreen() instanceof SceneGalleryScreen,"Confirming skip exits the preview without saving or starting combat");
            Screen gallery=fixture.game.getScreen();
            for(int i=0;i<10;i++)fixture.frame(.05f,Input.Keys.ENTER,true,false,false);
            check(fixture.game.getScreen()==gallery,"Enter held through preview return cannot open another scene");
            fixture.point(((SceneGalleryScreen)gallery).boundsGuardian());
            for(int i=0;i<10;i++)fixture.frame(.05f,Input.Keys.ENTER,true,true,true);
            check(fixture.game.getScreen()==gallery,"Held click and Enter remain blocked until a complete release");
            fixture.waitSeconds(.3f);fixture.frame(.01f,Input.Keys.ESCAPE,true,false,false);
            check(fixture.game.getScreen() instanceof MenuScreen,"Gallery Escape returns to a new guarded menu");
            Screen menu=fixture.game.getScreen();
            for(int i=0;i<10;i++)fixture.frame(.05f,Input.Keys.ESCAPE,true,false,false);
            for(int i=0;i<10;i++)fixture.frame(.05f,Input.Keys.ENTER,true,false,false);
            check(fixture.game.getScreen()==menu&&!fixture.exitRequested,"Held Escape/Enter through return neither quits nor starts a demo");
            fixture.waitSeconds(.3f);fixture.tap(Input.Keys.I);
            check(fixture.game.getScreen() instanceof OpeningScreen,"The existing I shortcut still opens the opening directly");
            fixture.tap(Input.Keys.ESCAPE);fixture.waitSeconds(.3f);fixture.frame(.01f,Input.Keys.ENTER,true,false,false);
            check(fixture.game.getScreen() instanceof MenuScreen,"Direct opening replay returns to a guarded menu");
            menu=fixture.game.getScreen();for(int i=0;i<10;i++)fixture.frame(.05f,Input.Keys.ENTER,true,false,false);
            check(fixture.game.getScreen()==menu,"Direct opening skip confirmation cannot leak into demo selection");
            fixture.waitSeconds(.3f);fixture.tap(Input.Keys.G);
            check(fixture.game.getScreen() instanceof SceneGalleryScreen,"A released fresh menu command works after preview return");
            fixture.unchanged();
        }
    }
}
