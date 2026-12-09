package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Real combat, settings and rendering; all character and global stores remain in memory. */
public final class CombatImpactSmoke {
    private static final float EPSILON=.00002f;
    private CombatImpactSmoke() {}

    private static final class Store implements HudSettingsStore {
        HudSettings saved=HudSettings.DEFAULT;
        int writes;
        @Override public HudSettings load(){return saved;}
        @Override public void save(HudSettings value){saved=value;writes++;}
    }
    private static final class Fixture implements AutoCloseable {
        final Input actualInput=Gdx.input;
        final Graphics actualGraphics=Gdx.graphics;
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>();
        final Store store=new Store();
        final Main game;
        float delta;
        boolean mouseHeld,mousePressed;
        int mouseX=720,mouseY=270;
        Fixture() {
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
            game=new Main(SaveSlots.memory(),AudioSettingsStore.memory(),new RecordedAudio(),
                VideoSettingsStore.memory(),VideoBackend.memory(),ControlSettingsStore.memory(),store);
            try {game.create();}
            catch(RuntimeException|Error failure){game.dispose();Gdx.input=actualInput;Gdx.graphics=actualGraphics;throw failure;}
        }
        void frame(float seconds,Set<Integer> down,Set<Integer> taps,boolean mouse,boolean click) {
            delta=seconds;held.clear();held.addAll(down);pressed.clear();pressed.addAll(taps);mouseHeld=mouse;mousePressed=click;
            game.render();pressed.clear();mousePressed=false;
        }
        void frame(float seconds){frame(seconds,Set.of(),Set.of(),false,false);}
        void tap(int key){frame(.01f,Set.of(key),Set.of(key),false,false);frame(0);}
        void release(){frame(.25f);}
        void click(Rectangle bounds)throws Exception {
            release();
            Screen screen=game.getScreen();
            FitViewport viewport=(FitViewport)field(screen,screen instanceof VideoSettingsScreen?"viewport":"hud");
            Vector2 point=viewport.project(new Vector2(bounds.x+bounds.width/2,bounds.y+bounds.height/2));
            mouseX=Math.round(point.x);mouseY=Gdx.graphics.getHeight()-Math.round(point.y);
            frame(.01f,Set.of(),Set.of(),true,true);frame(0);
        }
        @Override public void close(){try{game.dispose();}finally{Gdx.input=actualInput;Gdx.graphics=actualGraphics;}}
    }
    private record Arena(GameScreen screen,RunSession run,Jogador player,Inimigo target,List<Projetil> projectiles) {}

    @SuppressWarnings("unchecked")
    private static Arena arena(Fixture fixture,Profession profession)throws Exception {
        RunSession run=RunSession.demo(profession);
        GameScreen screen=new GameScreen(fixture.game,run);fixture.game.setScreen(screen);fixture.frame(0);
        Jogador player=(Jogador)field(screen,"player");
        Inimigo target=new Inimigo(player.x+64,player.y,(Texture)field(screen,"atlas"),fixture.game.visuals());
        target.vida=10000;
        ((List<Inimigo>)field(screen,"enemies")).add(target);
        return new Arena(screen,run,player,target,(List<Projetil>)field(screen,"projectiles"));
    }
    private static ImpactFeedback impact(Screen screen)throws Exception{return ((CombatFeedback)field(screen,"feedback")).impact();}
    private static void weaponHit(Arena arena,float amount)throws Exception {
        invoke(arena.screen(),"weaponHit",new Class<?>[]{CombatTarget.class,float.class,WeaponBonus.class},arena.target(),amount,new WeaponBonus(0));
    }
    private static void invoke(Object owner,String name,Class<?>[] types,Object...args)throws Exception {
        Method method=owner.getClass().getDeclaredMethod(name,types);method.setAccessible(true);method.invoke(owner,args);
    }
    private static void near(float actual,float expected,String message){check(Math.abs(actual-expected)<EPSILON,message+" ("+actual+" vs "+expected+")");}

    public static void verify()throws Exception {
        try(Fixture fixture=new Fixture()) {
            verifyPreferences(fixture);
            verifyFreezeAndAim(fixture);
            verifyBufferedCombatInput(fixture);
            verifyTransitionDropsBufferedInput(fixture);
            verifyMenusAndDisable(fixture);
            verifyRapidAndContinuousDamage(fixture);
            verifyDefense(fixture);
            verifyBoss(fixture);
        }
        System.out.println("COMBAT_IMPACT_SMOKE_OK: real impacts, bounded simulation freeze, stable aim, buffered dash/click, menus, accessibility preferences, rapid/DOT exclusions and airborne guardian");
    }

    private static void verifyPreferences(Fixture fixture)throws Exception {
        fixture.tap(Input.Keys.F2);
        check(fixture.game.getScreen() instanceof VideoSettingsScreen,"E1 preferences reuse the existing video settings entry");
        Screen screen=fixture.game.getScreen();VideoPanel video=(VideoPanel)field(screen,"panel");
        fixture.click(video.hudButtonBounds());
        HudPanel panel=(HudPanel)field(video,"hudPanel");
        fixture.click(panel.effectsButtonBounds());
        check(panel.effectsPage(),"Combat preferences appear inside the existing HUD panel");
        fixture.click(panel.effectBounds(0));
        fixture.click(panel.effectBounds(1));fixture.click(panel.effectBounds(1));
        fixture.click(panel.effectBounds(2));fixture.click(panel.effectBounds(2));
        check(!panel.draft().hitStop()&&panel.draft().shake()==HudSettings.Shake.OFF
            &&panel.draft().damageNumbers()==HudSettings.DamageNumbers.HIDDEN,"All three comfort controls can be changed by mouse");
        check(fixture.game.hudSettings().value().equals(HudSettings.DEFAULT)&&fixture.store.writes==0,
            "Combat preferences remain a draft until explicitly saved");
        captureNpcDialogue(screen,"e1-combat-options");
        fixture.click(panel.applyBounds());
        check(fixture.store.writes==1&&fixture.store.saved.equals(panel.draft())
            &&fixture.game.hudSettings().value().equals(panel.draft()),"Saving applies and persists one global combat preference");
        fixture.tap(Input.Keys.F2);
        check(fixture.game.getScreen() instanceof MenuScreen,"F2 closes combat preferences through the existing video entry");
        fixture.game.hudSettings().apply(HudSettings.DEFAULT);
    }

    private static void verifyFreezeAndAim(Fixture fixture)throws Exception {
        Arena arena=arena(fixture,Profession.CACADOR);
        Projetil shot=new Projetil(arena.player().x+8,arena.player().y+8,new Vector2(1,0),fixture.game.visuals().region("arrow-0"));
        arena.projectiles().add(shot);
        float initialLife=arena.target().health();weaponHit(arena,5);
        ImpactFeedback impact=impact(arena.screen());
        near(arena.target().health(),initialLife-5,"Only actual resolved weapon damage starts an impact");
        check(impact.remaining()>.01f,"A strong bow impact requests a short simulation stop");
        float clock=arena.run().progress().elapsed(),playerX=arena.player().x,enemyX=arena.target().x,shotX=shot.x;
        fixture.frame(.01f,Set.of(Input.Keys.D),Set.of(),false,false);
        near(arena.run().progress().elapsed(),clock,"Impact stop freezes the run clock");
        near(arena.player().x,playerX,"Impact stop freezes the player");
        near(arena.target().x,enemyX,"Impact stop freezes enemies");
        near(shot.x,shotX,"Impact stop freezes projectiles");
        float remaining=impact.remaining();
        fixture.frame(.05f,Set.of(Input.Keys.D),Set.of(),false,false);
        near(arena.run().progress().elapsed(),clock+.05f-remaining,"The finishing impact frame simulates only its unconsumed time");
        check(arena.player().x>playerX&&shot.x>shotX,"Normal movement resumes on the first positive simulation remainder");

        impact.clear();weaponHit(arena,5);
        FitViewport world=(FitViewport)field(arena.screen(),"world");
        OrthographicCamera camera=(OrthographicCamera)world.getCamera();
        Matrix4 combined=new Matrix4(camera.combined);Vector2 before=world.unproject(new Vector2(720,270));
        float cameraX=camera.position.x,cameraY=camera.position.y;
        fixture.frame(0);
        near(camera.position.x,cameraX,"Drawing shake never changes the logical world camera X");
        near(camera.position.y,cameraY,"Drawing shake never changes the logical world camera Y");
        check(java.util.Arrays.equals(combined.val,camera.combined.val),"World camera projection is restored after impact drawing");
        Vector2 after=world.unproject(new Vector2(720,270));
        near(after.x,before.x,"Shake cannot move the mouse world aim X");near(after.y,before.y,"Shake cannot move the mouse world aim Y");
        captureNpcDialogue(arena.screen(),"e1-bow-impact");
    }

    private static void verifyBufferedCombatInput(Fixture fixture)throws Exception {
        Arena arena=arena(fixture,Profession.CACADOR);ImpactFeedback impact=impact(arena.screen());
        weaponHit(arena,5);
        fixture.frame(.01f,Set.of(Input.Keys.D,Input.Keys.SHIFT_LEFT),Set.of(Input.Keys.SHIFT_LEFT),false,false);
        check(!arena.run().player().isDashing(),"A buffered dash cannot move the actor during impact stop");
        fixture.frame(.05f,Set.of(Input.Keys.D),Set.of(),false,false);
        check(arena.run().player().isDashing(),"A one-frame dash tap survives impact stop even after its key is released");

        impact.clear();arena.projectiles().clear();weaponHit(arena,5);
        fixture.frame(.01f,Set.of(),Set.of(),true,true);
        check(arena.projectiles().isEmpty(),"A click during impact stop does not simulate an early shot");
        fixture.frame(.05f);
        check(arena.projectiles().size()==1,"A short attack click is emitted once after the impact stop");
    }

    private static void verifyMenusAndDisable(Fixture fixture)throws Exception {
        Arena arena=arena(fixture,Profession.FERREIRO);ImpactFeedback impact=impact(arena.screen());weaponHit(arena,8);
        float clock=arena.run().progress().elapsed(),remaining=impact.remaining();
        fixture.tap(Input.Keys.ESCAPE);fixture.frame(.05f);
        check(field(arena.screen(),"state").toString().equals("PAUSED"),"Escape can pause during a hit-stop");
        near(arena.run().progress().elapsed(),clock,"Pause freezes the run even with an impact pending");
        near(impact.remaining(),remaining,"Explicit pause does not consume a pending impact");
        fixture.tap(Input.Keys.ESCAPE);
        check(field(arena.screen(),"state").toString().equals("PLAYING"),"Escape can resume a paused impact");

        impact.clear();weaponHit(arena,8);remaining=impact.remaining();clock=arena.run().progress().elapsed();
        fixture.tap(Input.Keys.F2);fixture.frame(.05f);
        check(((VideoPanel)field(arena.screen(),"videoPanel")).open(),"Video settings open during an impact");
        near(arena.run().progress().elapsed(),clock,"Settings freeze the combat clock during impact");
        near(impact.remaining(),remaining,"Video settings preserve the pending impact");
        fixture.tap(Input.Keys.F2);
        fixture.tap(Input.Keys.TAB);fixture.frame(.05f);
        check(((BoonPanel)field(arena.screen(),"boonPanel")).open(),"The boon sheet opens during a hit-stop");
        near(arena.run().progress().elapsed(),clock,"Boon sheet freezes simulation during impact");
        fixture.tap(Input.Keys.TAB);

        fixture.game.hudSettings().apply(HudSettings.DEFAULT.withHitStop(false).withShake(HudSettings.Shake.OFF));
        fixture.frame(.02f);
        near(impact.remaining(),0,"Disabling impact stop removes the pending freeze immediately");
        near(arena.run().progress().elapsed(),clock+.02f,"Disabled impact stop returns the complete delta to simulation");
        near(impact.offsetX(fixture.game.hudSettings().value()),0,"Disabled shake has no X displacement");
        near(impact.offsetY(fixture.game.hudSettings().value()),0,"Disabled shake has no Y displacement");
        fixture.game.hudSettings().apply(HudSettings.DEFAULT);
    }

    private static void verifyTransitionDropsBufferedInput(Fixture fixture)throws Exception {
        Arena previous=arena(fixture,Profession.CACADOR);weaponHit(previous,5);
        fixture.frame(.01f,Set.of(Input.Keys.D,Input.Keys.SHIFT_LEFT),Set.of(Input.Keys.SHIFT_LEFT),true,true);
        check(impact(previous.screen()).remaining()>0&&previous.projectiles().isEmpty()
            &&!previous.run().player().isDashing(),"The old arena holds a pending attack and dash during impact");
        Arena next=arena(fixture,Profession.CACADOR);
        fixture.frame(.01f,Set.of(Input.Keys.D),Set.of(),false,false);
        check((boolean)field(previous.screen(),"disposed"),"A transition releases the previous combat arena");
        check(next.projectiles().isEmpty()&&!next.run().player().isDashing(),
            "setScreen discards impact-buffered attacks and dash before the next arena can consume them");
    }

    private static void verifyRapidAndContinuousDamage(Fixture fixture)throws Exception {
        Arena rapid=arena(fixture,Profession.VIGILANTE);float clock=rapid.run().progress().elapsed();
        for(int frame=0;frame<25;frame++) {
            weaponHit(rapid,2);fixture.frame(.01f);
            near(impact(rapid.screen()).remaining(),0,"A normal rapid pistol hit never queues simulation stop");
        }
        near(rapid.run().progress().elapsed(),clock+.25f,"A burst of pistol hits does not keep the game suspended");
        check(((CombatFeedback)field(rapid.screen(),"feedback")).pulses().size()<=CombatFeedback.LIMIT,"Rapid impacts preserve the bounded visual pulse budget");

        Arena curse=arena(fixture,Profession.SACERDOTE);weaponHit(curse,3);
        CombatEffects effects=(CombatEffects)field(curse.screen(),"effects");
        check(effects.cursed(curse.target()),"The real priest weapon applies a curse before testing continuous damage");
        ImpactFeedback impact=impact(curse.screen());impact.clear();float health=curse.target().health();
        fixture.frame(.05f);
        check(curse.target().health()<health,"Curse damage continues through the real combat update");
        near(impact.remaining(),0,"Curse ticks do not initiate impact stop");

        Arena aura=arena(fixture,Profession.CACADOR);aura.run().applyUpgrade(Upgrade.POSEIDON);
        aura.target().x=aura.player().x+28;health=aura.target().health();fixture.frame(.05f);
        check(aura.target().health()<health,"The existing aura deals actual damage in this fixture");
        near(impact(aura.screen()).remaining(),0,"Aura ticks do not initiate impact stop");
    }

    private static void verifyDefense(Fixture fixture)throws Exception {
        Arena arena=arena(fixture,Profession.GUERREIRO);PlayerState player=arena.run().player();
        float health=player.getVida();player.setGuard(true,1,0);
        CombatHit hit=new CombatHit(20,arena.player().x+35,arena.player().y+8,CombatHit.Kind.PROJECTILE);
        invoke(arena.screen(),"receiveHit",new Class<?>[]{CombatHit.class,CombatTarget.class},hit,arena.target());
        near(player.getVida(),health,"A real frontal shield block preserves player health");
        CombatFeedback feedback=(CombatFeedback)field(arena.screen(),"feedback");
        check(feedback.pulses().stream().anyMatch(pulse->pulse.kind==CombatFeedback.Kind.BLOCK),"Shield impact is represented by a real defense pulse");
        captureNpcDialogue(arena.screen(),"e1-shield-block");
    }

    private static void verifyBoss(Fixture fixture)throws Exception {
        RunSession run=bossSession(Profession.CACADOR);BossRoomScreen screen=new BossRoomScreen(fixture.game,run);
        fixture.game.setScreen(screen);fixture.frame(0);
        BossEncounter boss=(BossEncounter)field(screen,"boss");
        invoke(screen,"hurtBoss",new Class<?>[]{float.class,WeaponBonus.class},5f,new WeaponBonus(0));
        ImpactFeedback impact=impact(screen);check(impact.remaining()>.01f,"A targetable Guardian receives strong weapon impact");
        float clock=run.progress().elapsed(),bossTime=boss.elapsed();fixture.frame(.01f);
        near(run.progress().elapsed(),clock,"Guardian combat uses the same hit-stop simulation clock");
        near(boss.elapsed(),bossTime,"Guardian patterns and telegraphs freeze with the player");
        captureNpcDialogue(screen,"e1-guardian-impact");

        impact.clear();set(boss,"attack",BossEncounter.Attack.LEAP);set(boss,"state",BossEncounter.State.TELEGRAPH);
        set(boss,"leapElapsed",.7f);set(boss,"timer",1.3f);set(boss,"telegraphDuration",2f);
        float health=boss.health();invoke(screen,"hurtBoss",new Class<?>[]{float.class,WeaponBonus.class},25f,new WeaponBonus(0));
        near(boss.health(),health,"An airborne Guardian cannot receive weapon damage");
        near(impact.remaining(),0,"An airborne miss cannot start a false impact stop");
        fixture.frame(.01f);
        check(boss.elapsed()>bossTime,"A miss does not pause the airborne tracking attack");
    }
}
