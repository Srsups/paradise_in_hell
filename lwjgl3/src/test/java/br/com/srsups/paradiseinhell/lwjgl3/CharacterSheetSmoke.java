package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Real character-sheet overlays, controls and rendering; progression is JSON in memory only. */
public final class CharacterSheetSmoke {
    private CharacterSheetSmoke() {}

    private static final class Personal implements ProfileStore {
        String saved;
        String lastWrite="";
        int writes;
        Personal(CampaignProfile profile){saved=profile.toJson();}
        @Override public CampaignProfile load(){return CampaignProfile.fromJson(saved);}
        @Override public void save(CampaignProfile profile)throws IOException {
            writes++;
            lastWrite=java.util.Arrays.toString(new Exception("Unexpected fixture profile write").getStackTrace());
            throw new IOException("Character sheet may not write a character");
        }
    }
    private static final class Global implements SharedProgressStore {
        String saved;
        int reads,writes;
        Global(SharedProgress progress){saved=progress.toJson();}
        @Override public SharedProgress load(){reads++;return SharedProgress.fromJson(saved);}
        @Override public void save(SharedProgress progress)throws IOException {
            writes++;
            throw new IOException("Character sheet may not migrate or save global progress");
        }
    }
    private static final class Fixture implements AutoCloseable {
        final Input actual=Gdx.input;
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>();
        final Personal[] personal=new Personal[SaveSlots.COUNT];
        final String[] durable=new String[SaveSlots.COUNT],live=new String[SaveSlots.COUNT];
        final Global global;
        final Main game;
        final boolean sharedLoaded;
        String globalLive;
        boolean leftHeld,leftPressed;
        int mouseX,mouseY;

        @SuppressWarnings("unchecked")
        Fixture(Profession profession,boolean remapped,boolean sharedLoaded)throws Exception {
            this.sharedLoaded=sharedLoaded;
            for(int index=0;index<personal.length;index++) {
                CampaignProfile profile=new CampaignProfile();
                profile.createCharacter(index==0?profession:index==personal.length-1?Profession.NECROMANTE:Profession.CACADOR,
                    index==0?GameDifficulty.HARD:GameDifficulty.MEDIUM);
                set(profile,"tutorialEnabled",false);
                if(index==0) {
                    // The fixture begins with an acquired build, then deliberately fires a fresh
                    // attack AFTER closing the sheet. Those two observed actions are persisted even
                    // with hints disabled, so seed just BOONS/ATTACK before taking the IO baseline.
                    Set<TutorialTopic> learned=(Set<TutorialTopic>)field(profile,"tutorialSeen");
                    learned.add(TutorialTopic.BOONS);learned.add(TutorialTopic.ATTACK);
                    set(profile,"obols",1234);set(profile,"forgeMaterials",2);set(profile,"weaponRarity",WeaponRarity.RARE);
                    set(profile,"farmerQuest",FarmerQuest.ACCEPTED);
                    Map<PermanentAttribute,Integer> ranks=(Map<PermanentAttribute,Integer>)field(profile,"ranks");
                    ranks.put(PermanentAttribute.STRENGTH,3);ranks.put(PermanentAttribute.ARMOR,4);
                    ranks.put(PermanentAttribute.VITALITY,2);ranks.put(PermanentAttribute.AGILITY,1);
                }
                personal[index]=new Personal(profile);durable[index]=personal[index].saved;
            }
            SharedProgress progress=new SharedProgress();set(progress,"souls",3456);
            // Loaded refuge fixtures already know these unlocks; lazy fixtures keep a legacy Necromancer
            // in slot 8, so accidentally invoking Main.shared() would be observable as a migration write.
            if(sharedLoaded){set(progress,"necromancerUnlocked",true);set(progress,"farmerUnlocked",true);}
            global=new Global(progress);
            ControlSettingsStore controls=ControlSettingsStore.memory();
            if(remapped)controls.save(ControlSettings.DEFAULT.withBinding(ControlAction.BOONS,0,InputBinding.key(Input.Keys.F4)));
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()) {
                case "isKeyPressed" -> held.contains((int)args[0]);
                case "isKeyJustPressed" -> pressed.contains((int)args[0]);
                case "isButtonPressed" -> (int)args[0]==Input.Buttons.LEFT&&leftHeld;
                case "isButtonJustPressed" -> (int)args[0]==Input.Buttons.LEFT&&leftPressed;
                case "getX" -> mouseX;
                case "getY" -> mouseY;
                default -> method.invoke(actual,args);
            });
            game=new Main(new SaveSlots(global,personal),AudioSettingsStore.memory(),new RecordedAudio(),
                VideoSettingsStore.memory(),VideoBackend.memory(),controls,HudSettingsStore.memory(),ReportExportStore.memory());
            try {
                game.create();
                for(int index=0;index<personal.length;index++)live[index]=game.profileAt(index).profile().toJson();
                if(sharedLoaded)globalLive=game.shared().progress().toJson();
            } catch(Exception|Error failure){game.dispose();Gdx.input=actual;throw failure;}
        }
        void frame(float delta,Set<Integer> keys,Set<Integer> taps,boolean mouse,boolean click) {
            held.clear();held.addAll(keys);pressed.clear();pressed.addAll(taps);leftHeld=mouse;leftPressed=click;
            game.getScreen().render(delta);pressed.clear();leftPressed=false;
        }
        void quiet(float delta){frame(delta,Set.of(),Set.of(),false,false);}
        void waitReleased(){for(int frame=0;frame<7;frame++)quiet(.05f);}
        void tap(int key){frame(.01f,Set.of(key),Set.of(key),false,false);quiet(0);}
        void point(Rectangle bounds)throws Exception {
            FitViewport hud=(FitViewport)field(game.getScreen(),"hud");
            Vector2 point=hud.project(new Vector2(bounds.x+bounds.width/2,bounds.y+bounds.height/2));
            mouseX=Math.round(point.x);mouseY=Gdx.graphics.getHeight()-Math.round(point.y);
        }
        void click(Rectangle bounds)throws Exception {point(bounds);frame(.01f,Set.of(),Set.of(),true,true);quiet(0);}
        RunSession campaign(Profession profession) {
            CampaignProfile profile=game.profiles().profile();
            return RunSession.campaign(game.campaignRegion(),profession,profile.bonuses(),profile.difficulty());
        }
        void unchanged() {
            for(int index=0;index<personal.length;index++) {
                check(personal[index].writes==0&&personal[index].saved.equals(durable[index]),
                    "Character sheet does not write any of eight saves; slot="+index+", writes="+personal[index].writes+", stack="+personal[index].lastWrite);
                check(game.profileAt(index).profile().toJson().equals(live[index]),"Character-sheet navigation preserves every loaded profile");
            }
            check(global.writes==0,"Read-only character sheets do not write or migrate shared progress");
            if(sharedLoaded)check(global.reads==1&&game.shared().progress().toJson().equals(globalLive),"The cached shared balance/unlocks remain identical");
            else check(global.reads==0,"A sheet must not initialize global progress or discover a legacy unlock in another slot");
        }
        @Override public void close(){try{game.dispose();}finally{Gdx.input=actual;}}
    }

    public static void verify()throws Exception {
        arenaAndDemo();
        refugeAndFarmer();
        bossAndCutscene();
        System.out.println("CHARACTER_SHEET_SMOKE_OK: default/remapped Tab, boons/ficha keyboard and click navigation, two 800x600 pages, frozen arena/boss/cutscene/refuge, protected attack release, rare farmer tools, demo isolation and no save/global migration writes");
    }

    @SuppressWarnings("unchecked")
    private static void arenaAndDemo()throws Exception {
        try(Fixture fixture=new Fixture(Profession.CACADOR,false,false)) {
            RunSession run=fixture.campaign(Profession.CACADOR);
            for(Upgrade boon:List.of(Upgrade.FORCA,Upgrade.CADENCIA,Upgrade.VIDA,Upgrade.VELOCIDADE,
                Upgrade.RESISTENCIA,Upgrade.INTELIGENCIA,Upgrade.MAGNETISMO))run.applyUpgrade(boon);
            GameScreen room=new GameScreen(fixture.game,run);fixture.game.setScreen(room);
            Jogador actor=(Jogador)field(room,"player");
            var enemies=(List<Inimigo>)field(room,"enemies");
            var atlas=(com.badlogic.gdx.graphics.Texture)field(room,"atlas");
            Inimigo enemy=new Inimigo(actor.x+100,actor.y,atlas,fixture.game.visuals());enemies.add(enemy);
            BoonPanel panel=(BoonPanel)field(room,"boonPanel");String before=runState(run);
            fixture.tap(Input.Keys.TAB);
            check(panel.open()&&!panel.showingSheet()&&panel.pageCount()==2,"Existing Tab still opens the paged boon list first");
            check(runState(run).equals(before),"Opening the reference overlay consumes the frame without advancing the attempt");
            fixture.waitReleased();fixture.tap(Input.Keys.RIGHT);
            check(panel.page()==1,"Boon pagination remains available before entering the sheet");
            fixture.tap(Input.Keys.C);
            check(panel.showingSheet()&&panel.page()==0&&panel.pageCount()==2,"C switches from boons to the two-page character sheet");
            CharacterSheet sheet=fixture.game.characterSheet(run);
            check(sheet.profession()==Profession.CACADOR&&sheet.rarity()==WeaponRarity.RARE&&sheet.permanentKnown(),"The campaign sheet uses this actual class and permanent forged weapon");
            captureNpcDialogue(room,"m8-character-campaign-attributes");
            fixture.tap(Input.Keys.RIGHT);captureNpcDialogue(room,"m8-character-campaign-resources");
            check(panel.page()==1,"The resource/progression page is reachable with the standard page input");
            float x=actor.x,y=actor.y,enemyX=enemy.x,enemyY=enemy.y;before=runState(run);
            for(int frame=0;frame<12;frame++)fixture.frame(.05f,Set.of(Input.Keys.W),Set.of(),true,false);
            check(runState(run).equals(before)&&actor.x==x&&actor.y==y&&enemy.x==enemyX&&enemy.y==enemyY,
                "Reading the sheet freezes player attributes, movement, enemies, attempt clocks and pending rewards");
            int shots=((List<?>)field(room,"projectiles")).size();
            fixture.frame(.05f,Set.of(Input.Keys.W,Input.Keys.ESCAPE),Set.of(Input.Keys.ESCAPE),true,false);
            check(!panel.open()&&runState(run).equals(before),"Closing the character sheet consumes the frame before gameplay can advance");
            for(int frame=0;frame<3;frame++)fixture.frame(.05f,Set.of(Input.Keys.W),Set.of(),true,false);
            check(((List<?>)field(room,"projectiles")).size()==shots,"An attack held across closing the sheet remains blocked until released");
            fixture.unchanged();
            fixture.quiet(0);fixture.frame(.05f,Set.of(),Set.of(),true,true);
            check(((List<?>)field(room,"projectiles")).size()>shots,"A fresh attack works after releasing the carried sheet input");
            fixture.quiet(0);fixture.tap(Input.Keys.TAB);fixture.waitReleased();fixture.click(panel.boundsSheet());
            check(panel.showingSheet(),"A fresh click on the reference button opens the sheet without attacking");
            fixture.waitReleased();fixture.click(panel.boundsSheet());
            check(panel.open()&&!panel.showingSheet()&&panel.page()==0&&panel.pageCount()==2,"The sheet button returns to the unchanged boon list on page one");
            fixture.tap(Input.Keys.ESCAPE);fixture.unchanged();

            RunSession demo=RunSession.demo(Profession.NECROMANTE);GameScreen demoRoom=new GameScreen(fixture.game,demo);fixture.game.setScreen(demoRoom);
            fixture.tap(Input.Keys.TAB);fixture.waitReleased();fixture.tap(Input.Keys.C);
            CharacterSheet demoSheet=fixture.game.characterSheet(demo);
            check(demoSheet.demo()&&!demoSheet.resources().available()&&!demoSheet.permanentKnown(),"The demo's character sheet cannot expose the active save's permanent economy or stats");
            captureNpcDialogue(demoRoom,"m8-character-demo-necromancer");fixture.tap(Input.Keys.RIGHT);
            captureNpcDialogue(demoRoom,"m8-character-demo-resources");fixture.unchanged();
        }
    }

    private static void refugeAndFarmer()throws Exception {
        try(Fixture fixture=new Fixture(Profession.FAZENDEIRO,true,true)) {
            RefugeScreen refuge=new RefugeScreen(fixture.game);fixture.game.setScreen(refuge);
            fixture.tap(Input.Keys.TAB);check(!(boolean)field(refuge,"sheetOpen"),"Unbound Tab does not become a new global character-sheet shortcut");
            Jogador actor=(Jogador)field(refuge,"player");PlayerState stats=(PlayerState)field(refuge,"stats");
            String before=playerState(stats);float x=actor.x,y=actor.y;fixture.tap(Input.Keys.F4);
            check((boolean)field(refuge,"sheetOpen")&&fixture.game.getScreen()==refuge,"The remapped boon/reference action opens a refuge sheet without replacing its screen");
            check(playerState(stats).equals(before)&&actor.x==x&&actor.y==y,"The refuge opening frame cannot move or modify its preview character");
            fixture.waitReleased();captureNpcDialogue(refuge,"m8-character-refuge-farmer");
            fixture.tap(Input.Keys.RIGHT);check((int)field(refuge,"sheetPage")==1,"The refuge exposes the same second sheet page");
            captureNpcDialogue(refuge,"m8-character-refuge-resources");
            fixture.tap(Input.Keys.C);
            check(field(refuge,"state").toString().equals("WALKING")&&(boolean)field(refuge,"sheetOpen"),"C while inspecting the refuge sheet cannot start a Caronte conversation");
            for(int frame=0;frame<8;frame++)fixture.frame(.05f,Set.of(Input.Keys.W,Input.Keys.ENTER),Set.of(),true,false);
            check(fixture.game.getScreen()==refuge&&actor.x==x&&actor.y==y&&playerState(stats).equals(before),"Held movement, departure and attack do not run beneath the refuge sheet");
            fixture.frame(.05f,Set.of(Input.Keys.ESCAPE,Input.Keys.W),Set.of(Input.Keys.ESCAPE),true,false);
            check(!(boolean)field(refuge,"sheetOpen")&&fixture.game.getScreen()==refuge&&actor.x==x&&actor.y==y,"Escape closes the refuge sheet without leaving or advancing its world");
            fixture.quiet(0);fixture.unchanged();

            RunSession run=fixture.campaign(Profession.FAZENDEIRO);GameScreen room=new GameScreen(fixture.game,run);fixture.game.setScreen(room);
            check(run.player().switchTool(),"The farmer fixture selects its genuine alternative weapon");
            run.applyUpgrade(Upgrade.FORCA);run.applyUpgrade(Upgrade.RESISTENCIA);run.player().setWalkingSpeedLimit(24);
            fixture.tap(Input.Keys.F4);fixture.waitReleased();fixture.tap(Input.Keys.C);
            CharacterSheet sheet=fixture.game.characterSheet(run);
            check(sheet.weapon()==WeaponType.SCYTHE&&sheet.rarity()==WeaponRarity.RARE,"The sheet follows the actual forged scythe rather than the profession's default rake");
            captureNpcDialogue(room,"m8-character-forged-scythe-pressure");
            verifyFit((BitmapFont)field(room,"font"));fixture.tap(Input.Keys.F4);fixture.unchanged();
        }
    }

    private static void bossAndCutscene()throws Exception {
        try(Fixture fixture=new Fixture(Profession.SACERDOTE,false,false)) {
            RegionDefinition region=new RegionDefinition("character-sheet-boss","Ficha do Guardião","boss",
                List.of(new ArenaDefinition("boss","Arena de verificação","",ArenaDefinition.Kind.BOSS_ROOM,140,Map.of(),List.of())));
            CampaignProfile profile=fixture.game.profiles().profile();
            RunSession run=RunSession.campaign(region,Profession.SACERDOTE,profile.bonuses(),profile.difficulty());
            fixture.game.profiles().prepareRun(run);BossRoomScreen room=new BossRoomScreen(fixture.game,run);fixture.game.setScreen(room);
            BossEncounter boss=(BossEncounter)field(room,"boss");BoonPanel panel=(BoonPanel)field(room,"boonPanel");
            String before=runState(run);float time=boss.elapsed();fixture.tap(Input.Keys.TAB);fixture.waitReleased();fixture.tap(Input.Keys.C);
            check(panel.showingSheet()&&runState(run).equals(before)&&boss.elapsed()==time,"Opening and reading a boss character sheet freezes the encounter and the attempt");
            fixture.tap(Input.Keys.RIGHT);captureNpcDialogue(room,"m8-character-boss-resources");
            for(int frame=0;frame<10;frame++)fixture.frame(.05f,Set.of(Input.Keys.W),Set.of(),true,false);
            check(runState(run).equals(before)&&boss.elapsed()==time,"A paused sheet cannot tick boss attacks, combat stats or player input");
            fixture.tap(Input.Keys.ESCAPE);check(boss.elapsed()==time,"Closing the boss sheet also consumes its frame");
            fixture.quiet(.05f);check(boss.elapsed()>time,"The original boss resumes its clock after the overlay closes");
            fixture.unchanged();

            BossRoomScreen preview=BossRoomScreen.preview(fixture.game,Profession.SACERDOTE,()->new MenuScreen(fixture.game,true));fixture.game.setScreen(preview);
            CutsceneDirector director=(CutsceneDirector)field(preview,"intro");time=director.elapsed();
            fixture.tap(Input.Keys.TAB);fixture.waitReleased();fixture.tap(Input.Keys.C);
            BoonPanel previewPanel=(BoonPanel)field(preview,"boonPanel");
            check(previewPanel.showingSheet()&&preview.sceneMode()==BossRoomScreen.SceneMode.CUTSCENE&&director.elapsed()==time,
                "The sheet can inspect a guardian presentation without advancing or ending its cutscene");
            captureNpcDialogue(preview,"m8-character-cutscene");fixture.tap(Input.Keys.ESCAPE);
            check(director.elapsed()==time&&preview.sceneMode()==BossRoomScreen.SceneMode.CUTSCENE,"Closing the sheet preserves the pending cutscene and its original timeline");
            fixture.unchanged();
        }
    }

    private static String runState(RunSession run){return run.checkpointState().toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json);}
    private static String playerState(PlayerState stats){return stats.checkpointState().toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json);}
    private static void verifyFit(BitmapFont font) {
        font.getData().setScale(.9f);
        for(String value:List.of("Long attribute description ".repeat(50),"Guerreiro com escudo — ".repeat(30),"1234567890 ".repeat(80))) {
            String fitted=CharacterSheetView.fit(font,value,850);
            check(new GlyphLayout(font,fitted).width<=850,"Long character-sheet text stays inside its 800x600-fit content column");
        }
        font.getData().setScale(1);
    }
}
