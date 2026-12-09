package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Real campaign eligibility, input, combat and rendering; all durable stores are in memory. */
public final class InsurgenceSparkSmoke {
    private static final float EPSILON=.0001f;
    private InsurgenceSparkSmoke() {}

    private static final class Fixture implements AutoCloseable {
        final Input actualInput=Gdx.input;
        final Graphics actualGraphics=Gdx.graphics;
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>();
        final SaveSlots saves=SaveSlots.memory();
        final Main game;
        float delta;
        int mouseX=720,mouseY=270;
        Fixture(boolean obtained)throws Exception { this(obtained,ControlSettings.DEFAULT); }
        Fixture(boolean obtained,ControlSettings controls)throws Exception {
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()) {
                case "isKeyPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!held.isEmpty():held.contains((int)args[0]);
                case "isKeyJustPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!pressed.isEmpty():pressed.contains((int)args[0]);
                case "isButtonPressed","isButtonJustPressed","isTouched" -> false;
                case "getX" -> mouseX;
                case "getY" -> mouseY;
                default -> method.invoke(actualInput,args);
            });
            Gdx.graphics=(Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(),new Class<?>[]{Graphics.class},(proxy,method,args)->switch(method.getName()) {
                case "getDeltaTime","getRawDeltaTime" -> delta;
                default -> method.invoke(actualGraphics,args);
            });
            ControlSettingsStore bindings=ControlSettingsStore.memory();bindings.save(controls);
            game=new Main(saves,AudioSettingsStore.memory(),new RecordedAudio(),
                VideoSettingsStore.memory(),VideoBackend.memory(),bindings,HudSettingsStore.memory());
            try {
                game.create();
                check(game.profiles().createCharacter(Profession.CACADOR,GameDifficulty.MEDIUM,false),"The fixture creates a normal character");
                game.profiles().setTutorialEnabled(game.profiles().profile().characterId(),false);
                if(obtained) {
                    // Prepare a completed encounter, then use the real settlement path that awards the narrative fact.
                    RunSession victory=bossSession(Profession.CACADOR);game.profiles().prepareRun(victory);
                    check(!victory.spark().unlocked(),"The first winning attempt has not obtained the Spark early");
                    victory.recordBossDefeat();victory.end();game.profiles().settle(victory,RunOutcome.VICTORY);
                    check(game.profiles().profile().has(CampaignProfile.Event.INSURGENCE_SPARK_OBTAINED)
                        &&saves.store(0).load().has(CampaignProfile.Event.INSURGENCE_SPARK_OBTAINED),
                        "A settled Underworld victory grants and saves the narrative Spark");
                }
            } catch(Exception|Error failure){game.dispose();Gdx.input=actualInput;Gdx.graphics=actualGraphics;throw failure;}
        }
        void frame(float seconds,Set<Integer> down,Set<Integer> taps) {
            delta=seconds;held.clear();held.addAll(down);pressed.clear();pressed.addAll(taps);
            game.render();pressed.clear();
        }
        void frame(float seconds){frame(seconds,Set.of(),Set.of());}
        void tap(int key){frame(.01f,Set.of(key),Set.of(key));frame(0);}
        void point(Screen screen,float x,float y)throws Exception {
            FitViewport world=(FitViewport)field(screen,"world");Vector2 screenPoint=world.project(new Vector2(x,y));
            mouseX=Math.round(screenPoint.x);mouseY=Gdx.graphics.getHeight()-Math.round(screenPoint.y);
        }
        @Override public void close(){try{game.dispose();}finally{Gdx.input=actualInput;Gdx.graphics=actualGraphics;}}
    }
    private record Arena(GameScreen screen,RunSession run,Jogador player,MiniBossEncounter mini) {}

    private static Arena arena(Fixture fixture)throws Exception {
        RunSession run=RunSession.campaign(fixture.game.campaignRegion(),Profession.CACADOR,PermanentBonuses.NONE,new java.util.Random(0L));
        GameScreen screen=new GameScreen(fixture.game,run);fixture.game.setScreen(screen);fixture.frame(0);
        Jogador player=(Jogador)field(screen,"player");TileMap map=(TileMap)field(screen,"map");
        map.gerarAreaInicialSegura(player.x,player.y,20);
        ((EnemyNavigation)field(screen,"navigation")).update(.5f,player.x+8,player.y+8);
        run.advance(45);invoke(screen,"spawnMiniBoss",new Class<?>[0]);
        MiniBossEncounter mini=completeCarrascoArrival(screen);
        check(mini!=null,"The campaign creates the actual scheduled mini-boss");
        mini.x=player.x+56;mini.y=player.y;
        fixture.point(screen,mini.centerX(),mini.centerY());
        return new Arena(screen,run,player,mini);
    }
    private static void protect(Arena arena) {
        check(arena.mini().divineWard().enabled(),"Earned runs enable protection on the spawned elite");
        arena.mini().divineWard().advance(DivineWard.INITIAL_OPEN_SECONDS);
        check(arena.mini().divineWard().protectedNow(),"The protection has a normal opening before it closes");
    }
    private static void weaponHit(Arena arena,float amount)throws Exception {
        invoke(arena.screen(),"weaponHit",new Class<?>[]{CombatTarget.class,float.class,WeaponBonus.class},arena.mini(),amount,new WeaponBonus(0));
    }
    private static ImpactFeedback impact(Screen screen)throws Exception{return ((CombatFeedback)field(screen,"feedback")).impact();}
    private static SparkCast cast(Screen screen)throws Exception{return (SparkCast)field(screen,"sparkCast");}
    private static void invoke(Object owner,String name,Class<?>[] types,Object...args)throws Exception {
        Method method=owner.getClass().getDeclaredMethod(name,types);method.setAccessible(true);method.invoke(owner,args);
    }
    private static void near(float actual,float expected,String message){check(Math.abs(actual-expected)<EPSILON,message+" ("+actual+" vs "+expected+")");}

    public static void verify()throws Exception {
        verifyEligibility();
        verifyRuptureAndDamage();
        verifyReachAndRemapping();
        verifyPauseAndCheckpoint();
        verifyImpactBufferAndMenuCancellation();
        verifyGuardian();
        System.out.println("INSURGENCE_SPARK_SMOKE_OK: earned campaign gate, optional elite ward, real damage, directional rupture, remapped/buffered input, frozen cooldown, checkpoint resume and airborne guardian");
    }

    private static void verifyEligibility()throws Exception {
        try(Fixture fixture=new Fixture(false)) {
            Arena arena=arena(fixture);
            check(!arena.run().spark().unlocked()&&!arena.mini().divineWard().enabled(),"A first campaign keeps both the power and elite wards unavailable");
            float health=arena.mini().health();fixture.tap(Input.Keys.SPACE);
            near(arena.run().spark().cooldownRemaining(),0,"Pressing the locked power does not spend a cooldown");
            near(arena.mini().health(),health,"Locked activation cannot damage an elite");
            check(!fixture.game.profiles().profile().has(CampaignProfile.Event.INSURGENCE_SPARK_OBTAINED),"A key press cannot grant the narrative fact");
        }
        try(Fixture fixture=new Fixture(true)) {
            RunSession demo=RunSession.demo(Profession.CACADOR);fixture.game.setScreen(new GameScreen(fixture.game,demo));fixture.frame(0);
            fixture.tap(Input.Keys.SPACE);
            check(!demo.spark().unlocked()&&!cast(fixture.game.getScreen()).visible(),"The five-minute demo remains isolated even for an earned character");
        }
    }
    @SuppressWarnings("unchecked")
    private static void verifyRuptureAndDamage()throws Exception {
        try(Fixture fixture=new Fixture(true)) {
            Arena arena=arena(fixture);protect(arena);
            float health=arena.mini().health();weaponHit(arena,20);
            near(health-arena.mini().health(),20*DivineWard.PROTECTED_DAMAGE_MULTIPLIER,"Real weapon damage is reduced while the elite is protected");
            List<DamageNumber> numbers=(List<DamageNumber>)field(arena.screen(),"damageNumbers");
            check(numbers.getLast().texto.equals(CombatNumbers.format(20*DivineWard.PROTECTED_DAMAGE_MULTIPLIER)),"Damage labels report the effective protected damage");
            impact(arena.screen()).clear();captureNpcDialogue(arena.screen(),"e2-mini-ward");
            health=arena.mini().health();fixture.tap(Input.Keys.SPACE);
            check(arena.run().spark().cooldownRemaining()>11.9f&&!arena.mini().divineWard().protectedNow()
                &&arena.mini().divineWard().exposedRemaining()>0,"Space opens the ward once and starts the Spark cooldown");
            near(arena.mini().health(),health,"The rupture itself causes no damage or weapon proc");
            check(cast(arena.screen()).visible()&&!cast(arena.screen()).cracks().isEmpty(),"The real activation creates the rupture sprites");
            captureNpcDialogue(arena.screen(),"e2-mini-rupture");
            weaponHit(arena,20);near(health-arena.mini().health(),20,"The opening restores normal weapon damage without a universal multiplier");
            float cooldown=arena.run().spark().cooldownRemaining();fixture.tap(Input.Keys.SPACE);
            check(arena.run().spark().cooldownRemaining()<=cooldown,"A repeat press cannot refill or restart an active cooldown");
        }
    }
    private static void verifyReachAndRemapping()throws Exception {
        ControlSettings remapped=ControlSettings.DEFAULT.withBinding(ControlAction.SPARK,0,InputBinding.key(Input.Keys.F4));
        try(Fixture fixture=new Fixture(true,remapped)) {
            Arena arena=arena(fixture);protect(arena);
            fixture.tap(Input.Keys.SPACE);check(arena.run().spark().ready(),"The previous default key no longer activates a remapped Spark");
            fixture.point(arena.screen(),arena.player().x-64,arena.player().y+8);fixture.tap(Input.Keys.F4);
            check(arena.run().spark().ready()&&arena.mini().divineWard().protectedNow(),"A target behind the aim cone does not spend a charge");
            arena.mini().x=arena.player().x+144;fixture.point(arena.screen(),arena.mini().centerX(),arena.mini().centerY());fixture.tap(Input.Keys.F4);
            check(arena.run().spark().ready(),"A protected target outside range does not spend a charge");
            arena.mini().x=arena.player().x+56;fixture.point(arena.screen(),arena.mini().centerX(),arena.mini().centerY());fixture.tap(Input.Keys.F4);
            check(!arena.run().spark().ready()&&!arena.mini().divineWard().protectedNow(),"The remapped key reaches a valid aimed target");
        }
    }
    private static void verifyPauseAndCheckpoint()throws Exception {
        try(Fixture fixture=new Fixture(true)) {
            Arena arena=arena(fixture);protect(arena);fixture.tap(Input.Keys.SPACE);
            float cooldown=arena.run().spark().cooldownRemaining();
            fixture.tap(Input.Keys.ESCAPE);fixture.frame(.05f);
            near(arena.run().spark().cooldownRemaining(),cooldown,"Explicit pause freezes the Spark cooldown");
            fixture.tap(Input.Keys.ESCAPE);cooldown=arena.run().spark().cooldownRemaining();
            fixture.tap(Input.Keys.F2);fixture.frame(.05f);
            near(arena.run().spark().cooldownRemaining(),cooldown,"Video settings freeze the Spark cooldown");
            fixture.tap(Input.Keys.F2);fixture.tap(Input.Keys.TAB);fixture.frame(.05f);
            near(arena.run().spark().cooldownRemaining(),cooldown,"The boon sheet freezes the Spark cooldown");
            fixture.tap(Input.Keys.TAB);
            meetGoals(arena.run());
            check(fixture.game.profiles().saveCheckpoint(arena.run(),RunCheckpoint.Stage.ROUTE),"The earned power is stored through a real safe-point save");
            cooldown=arena.run().spark().cooldownRemaining();RunCheckpoint checkpoint=fixture.saves.store(0).load().checkpoint();
            RunSession restored=RunCheckpoint.fromJson(checkpoint.toJsonString()).restore(fixture.game.campaignRegion());
            fixture.game.profiles().prepareRun(restored);fixture.game.profiles().prepareRun(restored);
            near(restored.spark().cooldownRemaining(),cooldown,"A saved cooldown survives JSON restore and repeated profile preparation");
            check(restored.spark().unlocked(),"Restoring an earned character keeps the narrative eligibility");
            fixture.game.setScreen(new RouteScreen(fixture.game,restored));fixture.frame(1);
            near(restored.spark().cooldownRemaining(),cooldown,"A safe route cannot recharge the combat power");
        }
    }
    private static void verifyImpactBufferAndMenuCancellation()throws Exception {
        try(Fixture fixture=new Fixture(true)) {
            Arena arena=arena(fixture);protect(arena);weaponHit(arena,5);
            check(impact(arena.screen()).remaining()>.01f,"A real bow hit prepares the hit-stop case");
            fixture.frame(.01f,Set.of(Input.Keys.SPACE),Set.of(Input.Keys.SPACE));
            check(arena.run().spark().ready(),"Spark cannot act before the frozen simulation resumes");
            fixture.frame(.05f);
            check(!arena.run().spark().ready()&&!arena.mini().divineWard().protectedNow(),"A short Spark press survives release during hit-stop");
        }
        try(Fixture fixture=new Fixture(true)) {
            Arena arena=arena(fixture);protect(arena);weaponHit(arena,5);
            fixture.frame(.01f,Set.of(Input.Keys.SPACE),Set.of(Input.Keys.SPACE));fixture.tap(Input.Keys.ESCAPE);
            impact(arena.screen()).clear();fixture.tap(Input.Keys.ESCAPE);fixture.frame(.05f);
            check(arena.run().spark().ready()&&arena.mini().divineWard().protectedNow(),"Opening pause cancels the old buffered Spark press");
        }
    }
    private static void verifyGuardian()throws Exception {
        try(Fixture fixture=new Fixture(true)) {
            RunSession run=bossSession(Profession.CACADOR);fixture.game.profiles().prepareRun(run);
            BossRoomScreen room=new BossRoomScreen(fixture.game,run);fixture.game.setScreen(room);fixture.frame(0);
            BossEncounter boss=(BossEncounter)field(room,"boss");Jogador player=(Jogador)field(room,"player");
            check(boss.divineWard().enabled(),"An earned run enables the real Guardian ward on entry");
            boss.divineWard().advance(DivineWard.INITIAL_OPEN_SECONDS);
            player.x=boss.x()-60-8;player.y=boss.y()-8;fixture.point(room,boss.x(),boss.y());
            captureNpcDialogue(room,"e2-guardian-ward");
            float health=boss.health();fixture.tap(Input.Keys.SPACE);
            check(!run.spark().ready()&&!boss.divineWard().protectedNow()&&cast(room).visible(),"The same input and rupture work in the actual Guardian room");
            near(boss.health(),health,"Guardian rupture does not inflict false direct damage");
            captureNpcDialogue(room,"e2-guardian-rupture");
        }
        try(Fixture fixture=new Fixture(true)) {
            RunSession run=bossSession(Profession.CACADOR);fixture.game.profiles().prepareRun(run);
            BossRoomScreen room=new BossRoomScreen(fixture.game,run);fixture.game.setScreen(room);fixture.frame(0);
            BossEncounter boss=(BossEncounter)field(room,"boss");Jogador player=(Jogador)field(room,"player");
            boss.divineWard().advance(DivineWard.INITIAL_OPEN_SECONDS);
            player.x=boss.x()-50-8;player.y=boss.y()-8;fixture.point(room,boss.x(),boss.y());
            set(boss,"attack",BossEncounter.Attack.LEAP);set(boss,"state",BossEncounter.State.TELEGRAPH);
            set(boss,"leapElapsed",.7f);set(boss,"timer",1.3f);set(boss,"telegraphDuration",2f);
            float health=boss.health();fixture.tap(Input.Keys.SPACE);
            check(run.spark().ready()&&boss.divineWard().protectedNow(),"Airborne immunity rejects rupture without spending the Spark");
            near(boss.health(),health,"The airborne Guardian remains unharmed");
        }
    }
}
