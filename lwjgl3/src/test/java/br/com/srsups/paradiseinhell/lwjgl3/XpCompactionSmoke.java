package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Real collection/exit paths. Injected drops and every character/settings store remain in memory. */
public final class XpCompactionSmoke {
    private XpCompactionSmoke() {}
    static final Method UPDATE=method(GameScreen.class,"updatePlaying",float.class);
    static final Method DRAW=method(GameScreen.class,"draw");
    static Method method(Class<?> owner,String name,Class<?>... types) {
        try {Method result=owner.getDeclaredMethod(name,types);result.setAccessible(true);return result;}
        catch(ReflectiveOperationException failure){throw new ExceptionInInitializerError(failure);}
    }
    static final class Fixture implements AutoCloseable {
        final Main game;
        final RunSession run;
        final GameScreen room;
        final Jogador player;
        final List<OrbeXP> orbs;
        final List<Inimigo> enemies;
        final TextureRegion crystal;
        final Input actual=Gdx.input;
        boolean attack;
        int key=-1;
        @SuppressWarnings("unchecked") Fixture()throws Exception {this(Profession.CACADOR,null);}
        @SuppressWarnings("unchecked") Fixture(Profession profession,RegionDefinition region)throws Exception {
            game=new Main(SaveSlots.memory(),AudioSettingsStore.memory(),new RecordedAudio());
            try {
                game.create();
                check(game.profiles().createCharacter(profession,GameDifficulty.MEDIUM,true,true),"Create a memory-only XP fixture character");
                String id=game.profiles().profile().characterId();game.profiles().markOpening(id,true);
                game.profiles().setTutorialEnabled(id,false);
                for(TutorialTopic topic:TutorialTopic.values())game.profiles().completeTutorial(id,topic);
                run=RunSession.campaign(region==null?game.campaignRegion():region,profession);
                room=new GameScreen(game,run);game.setScreen(room);
                orbs=(List<OrbeXP>)field(room,"orbs");enemies=(List<Inimigo>)field(room,"enemies");
                player=(Jogador)field(room,"player");crystal=Art.cell((Texture)field(room,"atlas"),1,3);
                ((TileMap)field(room,"map")).gerarAreaInicialSegura(player.x,player.y,64);
                Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,m,args)->switch(m.getName()){
                    case "isKeyJustPressed" -> key>=0&&(int)args[0]==key;
                    case "isKeyPressed" -> false;
                    case "isButtonPressed" -> attack&&(int)args[0]==Input.Buttons.LEFT;
                    case "isButtonJustPressed" -> false;
                    case "getX" -> 700;
                    case "getY" -> 270;
                    default -> m.invoke(actual,args);
                });
            } catch(Exception|Error failure){game.dispose();Gdx.input=actual;throw failure;}
        }
        void frame(float delta)throws Exception {
            set(run.player(),"protecaoRessurreicao",2f);game.getScreen().render(delta);
        }
        void tap(int value)throws Exception {key=value;try{frame(1f/60);}finally{key=-1;}}
        void cluster(int count,float x,float y,int xp) {
            for(int i=0;i<count;i++)orbs.add(new OrbeXP(x+(i%5)*.05f,y+(i%3)*.05f,crystal,xp));
        }
        void farCluster(int count,int xp){cluster(count,player.x+200,player.y+32,xp);}
        @Override public void close(){try{game.dispose();}finally{Gdx.input=actual;}}
    }
    static long xp(List<OrbeXP> orbs){long total=0;for(OrbeXP orb:orbs)total+=orb.valorXP;return total;}
    static double awarded(PlayerState player){
        double total=player.getXpAtual();int threshold=10;
        for(int level=1;level<player.getNivel();level++){total+=threshold;threshold=(int)(threshold*1.5f);}
        return total;
    }
    public static void verify()throws Exception {
        verifyLiveCompactionAndCollection();verifyCurrentMagnetProtectsDrops();verifyFrozenOverlaysAndChoices();verifyExitAndSceneCleanup();
        System.out.println("XP_COMPACTION_SMOKE_OK: live in-place reduction, exact XP and Athena collection, current attraction protection, frozen overlays/choices, exit credit once and scene cleanup");
    }
    private static void verifyLiveCompactionAndCollection()throws Exception {
        try(Fixture fixture=new Fixture()) {
            fixture.run.applyUpgrade(Upgrade.INTELIGENCIA);
            fixture.farCluster(1200,1);List<OrbeXP> original=fixture.orbs;long amount=xp(original);
            fixture.frame(.05f);
            check(field(fixture.room,"orbs")==original&&original.size()<256,"The live screen compacts its original list without replacing a referenced collection");
            check(xp(original)==amount&&awarded(fixture.run.player())==0,"Compaction preserves every raw XP unit and does not award XP early");
            OrbeXP pile=original.getFirst();fixture.player.x=pile.x-5;fixture.player.y=pile.y-5;
            fixture.frame(.05f);
            check(original.isEmpty()&&awarded(fixture.run.player())==amount*2.5,"Athena applies once when the compacted raw XP reaches the player");
            double credited=awarded(fixture.run.player());fixture.frame(.05f);
            check(awarded(fixture.run.player())==credited,"The following frame cannot collect a compacted drop twice");
            check(field(fixture.room,"state").toString().equals("LEVEL_UP"),"The real collected XP still opens the normal level-choice flow");
        }
    }
    private static void verifyCurrentMagnetProtectsDrops()throws Exception {
        try(Fixture fixture=new Fixture()) {
            for(int i=0;i<3;i++)fixture.run.applyUpgrade(Upgrade.MAGNETISMO);
            float radius=fixture.run.player().getRaioAtracaoXp();
            fixture.cluster(1000,fixture.player.x+8+radius-8-3,fixture.player.y+8-3,1);
            long amount=xp(fixture.orbs);fixture.frame(.05f);
            check(fixture.orbs.size()==1000&&xp(fixture.orbs)==amount,"Drops inside the upgraded magnet's current attraction region remain individual while moving");
            check(awarded(fixture.run.player())==0,"A remote protected drop is not collected merely because compaction was considered");
            for(int i=0;i<30&&!fixture.orbs.isEmpty();i++)fixture.frame(.05f);
            check(fixture.orbs.isEmpty()&&awarded(fixture.run.player())==amount,"The upgraded magnet still transports and collects every protected drop normally");
        }
    }
    private static void verifyFrozenOverlaysAndChoices()throws Exception {
        try(Fixture fixture=new Fixture()) {
            for(int key:new int[]{Input.Keys.ESCAPE,Input.Keys.TAB,Input.Keys.F1,Input.Keys.F2,Input.Keys.F3,Input.Keys.O}){
                fixture.orbs.clear();fixture.farCluster(1000,1);float time=fixture.run.progress().elapsed();
                fixture.tap(key);fixture.frame(.5f);
                check(fixture.orbs.size()==1000&&xp(fixture.orbs)==1000&&fixture.run.progress().elapsed()==time,
                    "Pause and every gameplay overlay freeze drop movement and compaction");
                fixture.tap(key);fixture.frame(.05f);
                check(fixture.orbs.size()<256&&xp(fixture.orbs)==1000,"Closing an overlay permits compaction only after gameplay resumes");
            }
            fixture.orbs.clear();fixture.run.player().ganharXP(10);fixture.room.iniciarLevelUp();fixture.farCluster(1000,1);
            fixture.frame(2);
            check(fixture.orbs.size()==1000&&field(fixture.room,"state").toString().equals("LEVEL_UP"),"The level-choice screen freezes compaction while waiting for input");
            press(fixture.room,Input.Keys.NUM_1);fixture.frame(.05f);
            check(fixture.orbs.size()<256&&xp(fixture.orbs)==1000,"After a deliberate boon choice the existing drops resume normally");
        }
    }
    private static void verifyExitAndSceneCleanup()throws Exception {
        try(Fixture fixture=new Fixture()) {
            fixture.run.applyUpgrade(Upgrade.INTELIGENCIA);fixture.farCluster(1000,1);fixture.frame(.05f);
            check(xp(fixture.orbs)==1000&&fixture.orbs.size()<256,"The exit fixture starts with actual compacted drops");
            meetGoals(fixture.run);fixture.tap(Input.Keys.E);
            check(fixture.orbs.isEmpty()&&awarded(fixture.run.player())==2500,"Leaving the real room collects its remaining raw XP through Athena once");
            for(int i=0;i<30&&fixture.game.getScreen()==fixture.room;i++)press(fixture.room,Input.Keys.NUM_1);
            check(fixture.game.getScreen()!=fixture.room&&(boolean)field(fixture.room,"disposed"),"Resolving earned choices proceeds to the safe route and disposes the old arena");
            check(awarded(fixture.run.player())==2500&&fixture.orbs.isEmpty()&&fixture.enemies.isEmpty(),"Safe-room handoff does not duplicate XP and clears the old simulation lists");
            fixture.room.render(.05f);check(awarded(fixture.run.player())==2500,"An old disposed screen cannot award its drops again");
            fixture.run.enterArena("portoes");BossRoomScreen boss=new BossRoomScreen(fixture.game,fixture.run);fixture.game.setScreen(boss);
            check(boss.sceneMode()==BossRoomScreen.SceneMode.CUTSCENE,"Entering the Guardian still begins its presentation immediately");
            float elapsed=fixture.run.progress().elapsed();boss.render(.05f);
            check(fixture.run.progress().elapsed()==elapsed&&awarded(fixture.run.player())==2500,"The Guardian scene never resumes collection from a discarded combat room");
        }
    }
}
