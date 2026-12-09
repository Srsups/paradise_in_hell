package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Actual presentation, input, combat roles and sprite resources. Durable stores are memory-only. */
public final class E3EncounterSmoke {
    private E3EncounterSmoke(){}
    private static final float EPSILON=.001f;
    private static final class Fixture implements AutoCloseable {
        final Input originalInput=Gdx.input;final Graphics originalGraphics=Gdx.graphics;
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>(),buttons=new HashSet<>(),clicks=new HashSet<>();
        final Main game;float delta;int mouseX=720,mouseY=270;
        Fixture()throws Exception {this(ControlSettings.DEFAULT);}
        Fixture(ControlSettings bindings)throws Exception {
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()){
                case "isKeyPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!held.isEmpty():held.contains((int)args[0]);
                case "isKeyJustPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!pressed.isEmpty():pressed.contains((int)args[0]);
                case "isButtonPressed" -> buttons.contains((int)args[0]);
                case "isButtonJustPressed" -> clicks.contains((int)args[0]);
                case "isTouched" -> !buttons.isEmpty();case "getX" -> mouseX;case "getY" -> mouseY;
                default -> method.invoke(originalInput,args);
            });
            Gdx.graphics=(Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(),new Class<?>[]{Graphics.class},(proxy,method,args)->switch(method.getName()){
                case "getDeltaTime","getRawDeltaTime" -> delta;default -> method.invoke(originalGraphics,args);
            });
            ControlSettingsStore store=ControlSettingsStore.memory();store.save(bindings);
            game=new Main(SaveSlots.memory(),AudioSettingsStore.memory(),new RecordedAudio(),VideoSettingsStore.memory(),
                VideoBackend.memory(),store,HudSettingsStore.memory());
            try {
                game.create();game.hudSettings().apply(HudSettings.DEFAULT.withHitStop(false));
                check(game.profiles().createCharacter(Profession.CACADOR,GameDifficulty.MEDIUM,false),"The E3 fixture creates one memory-only character");
                game.profiles().setTutorialEnabled(game.profiles().profile().characterId(),false);
            } catch(RuntimeException|Error failure){game.dispose();Gdx.input=originalInput;Gdx.graphics=originalGraphics;throw failure;}
        }
        void frame(float seconds,Set<Integer> keys,Set<Integer> taps,Set<Integer> mouse,Set<Integer> mouseTaps){
            delta=seconds;held.clear();held.addAll(keys);pressed.clear();pressed.addAll(taps);
            buttons.clear();buttons.addAll(mouse);clicks.clear();clicks.addAll(mouseTaps);game.render();pressed.clear();clicks.clear();
        }
        void frame(float seconds){frame(seconds,Set.of(),Set.of(),Set.of(),Set.of());}
        void frames(int count){for(int i=0;i<count;i++)frame(.05f);}
        void tap(int key){frame(0,Set.of(key),Set.of(key),Set.of(),Set.of());frame(0);}
        @Override public void close(){try{game.dispose();}finally{Gdx.input=originalInput;Gdx.graphics=originalGraphics;}}
    }
    private record Arena(GameScreen screen,RunSession run,Jogador actor,Texture atlas,List<Inimigo> enemies,EnemyNavigation navigation) {
        PlayerState player(){return run.player();}float x(){return actor.x+8;}float y(){return actor.y+8;}
    }
    @SuppressWarnings("unchecked") private static Arena arena(Fixture fixture)throws Exception {
        RunSession run=RunSession.campaign(fixture.game.campaignRegion(),Profession.CACADOR,PermanentBonuses.NONE,new RunRandom(19));
        GameScreen screen=new GameScreen(fixture.game,run);fixture.game.setScreen(screen);fixture.frame(0);
        Jogador actor=(Jogador)field(screen,"player");TileMap map=(TileMap)field(screen,"map");map.gerarAreaInicialSegura(actor.x,actor.y,24);
        EnemyNavigation navigation=(EnemyNavigation)field(screen,"navigation");navigation.update(.5f,actor.x+8,actor.y+8);
        return new Arena(screen,run,actor,(Texture)field(screen,"atlas"),(List<Inimigo>)field(screen,"enemies"),navigation);
    }
    private static Object invoke(Object owner,String name,Class<?>[] types,Object...args)throws Exception {
        Method method=owner.getClass().getDeclaredMethod(name,types);method.setAccessible(true);return method.invoke(owner,args);
    }
    private static void near(float actual,float expected,String message){check(Math.abs(actual-expected)<EPSILON,message+" ("+actual+" vs "+expected+")");}
    private static String snapshot(Arena arena){return arena.run().checkpointState().toJson(JsonWriter.OutputType.json);}
    private static CarrascoArrival start(Arena arena)throws Exception {
        if(arena.run().arenaElapsed()<45)arena.run().advance(45-arena.run().arenaElapsed());
        invoke(arena.screen(),"spawnMiniBoss",new Class<?>[0]);
        CarrascoArrival arrival=(CarrascoArrival)field(arena.screen(),"arrival");
        check(arrival!=null&&field(arena.screen(),"miniBoss")==null,"Scheduling starts a presentation before creating a combat entity");
        check(!arena.run().miniBossDue(),"The announcement reserves this room's one Carrasco");return arrival;
    }
    private static void finish(Fixture fixture,Arena arena,Set<Integer> keys,Set<Integer> mouse)throws Exception {
        for(int i=0;i<40&&field(arena.screen(),"arrival")!=null;i++)fixture.frame(.05f,keys,Set.of(),mouse,Set.of());
        check(field(arena.screen(),"arrival")==null&&field(arena.screen(),"miniBoss")!=null,"Landing commits one real Carrasco");
    }
    private static Inimigo enemy(Fixture fixture,Arena arena,EnemyType type,float x,float y){
        Inimigo enemy=new Inimigo(x-8,y-8,arena.atlas(),fixture.game.visuals());enemy.configurarTipo(type);arena.enemies().add(enemy);return enemy;
    }

    public static void verify()throws Exception {
        try(Fixture fixture=new Fixture()) {
            verifyArrivalAndFrozenWorld(fixture);verifyPauseMenusAndFocus(fixture);verifyLifecyclePause(fixture);verifyLevelUpCheckpointAndCleanup(fixture);
            verifyHeraldCombatAndGoals(fixture);verifyLiveSpawnCapsAndQuietHordes(fixture);verifyHeraldCatalog(fixture);
        }
        verifyRemappedInput();
        System.out.println("E3_ENCOUNTER_SMOKE_OK: guarded Carrasco dialogue/flight/landing, frozen entities and clocks, pause/menu/focus, remapped release, safe single commit/grace, checkpoint replay, interruptible visible Herald coverage, actual damage/rewards, normal-wave caps, quiet hordes and sprite masks/catalog at 800x600");
    }
    @SuppressWarnings("unchecked") private static void verifyArrivalAndFrozenWorld(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);
        Inimigo archer=enemy(fixture,arena,EnemyType.COMMON,arena.x()+100,arena.y()+20);archer.configureArcher();
        archer.archer().update(.01f,archer,arena.x(),arena.y(),true,arena.navigation(),10);
        archer.archer().update(1.1f,archer,arena.x(),arena.y(),true,arena.navigation(),10);
        check(!archer.archer().arrows().isEmpty(),"The frozen-world fixture has a real live archer arrow");
        ArcherAttack.Arrow arrow=archer.archer().arrows().getFirst();float arrowX=arrow.x(),arrowY=arrow.y();
        for(Upgrade boon:new Upgrade[]{Upgrade.ECO_DO_ESTIGE,Upgrade.RASTRO_DE_BRASA,Upgrade.FOCO_DE_APOLO})arena.run().applyUpgrade(boon);
        arena.player().boons().observeMotion(.3f,false);arena.player().boons().dash(arena.player().dps());
        CombatEffects effects=(CombatEffects)field(arena.screen(),"effects");effects.dash(arena.player(),arena.x(),arena.y());
        Projetil projectile=new Projetil(arena.x()+20,arena.y()+30,new Vector2(1,0),fixture.game.visuals().region("arrow-0"),WeaponType.BOW);
        projectile.configure(arena.player());projectile.visuals(fixture.game.visuals());((List<Projetil>)field(arena.screen(),"projectiles")).add(projectile);
        CarrascoArrival arrival=start(arena);String frozen=snapshot(arena);
        float px=projectile.x,py=projectile.y,enemyX=archer.x,enemyY=archer.y,zoneTime=effects.zones().getFirst().remaining();
        HordeSchedule hordes=(HordeSchedule)field(arena.screen(),"hordes");float hordeTime=hordes.elapsed();
        for(int i=0;i<12;i++)fixture.frame(.05f,Set.of(Input.Keys.D),Set.of(),Set.of(Input.Buttons.LEFT),Set.of());
        check(!arrival.ready()&&arrival.phase()==CarrascoArrival.Phase.DIALOGUE,"Held attack cannot dismiss the new announcement");
        check(frozen.equals(snapshot(arena)),"HP, XP, stamina, boon timers, difficulty/fury and encounter clocks freeze during presentation");
        near(arrow.x(),arrowX,"Archer arrow X freezes");near(arrow.y(),arrowY,"Archer arrow Y freezes");
        near(projectile.x,px,"Player projectile X freezes");near(projectile.y,py,"Player projectile Y freezes");
        near(archer.x,enemyX,"Enemy movement X freezes");near(archer.y,enemyY,"Enemy movement Y freezes");
        near(effects.zones().getFirst().remaining(),zoneTime,"Ground fire duration freezes");near(hordes.elapsed(),hordeTime,"Horde timing freezes");
        fixture.frame(0);fixture.frames(5);fixture.tap(Input.Keys.ENTER);
        check(arrival.phase()==CarrascoArrival.Phase.DIALOGUE&&arrival.dialogue().complete(),"The first fresh input reveals the full Guardian line");
        check(arrival.dialogue().current().portrait()==DialoguePortrait.GUARDIAN&&arrival.dialogue().current().text().equals(CarrascoArrival.GUARDIAN_LINE),"The exact announcement uses the authored Guardian portrait");
        captureNpcDialogue(arena.screen(),"e3-carrasco-announcement");fixture.tap(Input.Keys.ENTER);
        check(arrival.phase()==CarrascoArrival.Phase.FLIGHT,"A second fresh input releases the airborne entrance");
        fixture.frames(6);captureNpcDialogue(arena.screen(),"e3-carrasco-flight");
        for(int i=0;i<20&&arrival.phase()==CarrascoArrival.Phase.FLIGHT;i++)fixture.frame(.05f);
        check(arrival.phase()==CarrascoArrival.Phase.LANDING,"The bounded flight reaches its landing phase");
        captureNpcDialogue(arena.screen(),"e3-carrasco-landing");
        finish(fixture,arena,Set.of(Input.Keys.D),Set.of(Input.Buttons.LEFT));
        MiniBossEncounter mini=(MiniBossEncounter)field(arena.screen(),"miniBoss");
        near(mini.centerX(),arrival.landingX(),"The combat body's X matches the finished visual");near(mini.centerY(),arrival.landingY(),"The combat body's Y matches the finished visual");
        check(arena.navigation().canOccupy(mini.centerX(),mini.centerY())&&arena.navigation().reachable(mini.centerX(),mini.centerY())
            &&arena.navigation().clearLine(arena.x(),arena.y(),mini.centerX(),mini.centerY()),"The landing is reachable and has a clear line to the player");
        check(Vector2.dst2(arena.x(),arena.y(),mini.centerX(),mini.centerY())>60*60,"The landing cannot overlap the player");
        near((float)field(arena.screen(),"arrivalGrace"),.6f,"A short handoff grace begins after the single landing commit");
        check(frozen.equals(snapshot(arena)),"The complete entrance has no damage, XP, rewards or simulation time");
        float health=arena.player().getVida();invoke(arena.screen(),"receiveHit",new Class<?>[]{CombatHit.class,CombatTarget.class},
            new CombatHit(20,mini.centerX(),mini.centerY(),CombatHit.Kind.CONTACT),mini);near(arena.player().getVida(),health,"Landing grace protects the first resumed frame");
        invoke(arena.screen(),"spawnMiniBoss",new Class<?>[0]);check(field(arena.screen(),"miniBoss")==mini&&field(arena.screen(),"arrival")==null&&!arrival.takeLandingCommit(),"The finished presentation cannot create a second Carrasco");
    }
    private static void verifyPauseMenusAndFocus(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);CarrascoArrival arrival=start(arena);fixture.frames(6);
        fixture.tap(Input.Keys.SPACE);check(arrival.paused(),"Space pauses the scene instead of activating the combat power");
        float at=arrival.elapsed();fixture.frames(8);near(arrival.elapsed(),at,"Scene pause freezes the presentation clock");captureNpcDialogue(arena.screen(),"e3-carrasco-paused");
        fixture.tap(Input.Keys.SPACE);check(!arrival.paused()&&!arrival.ready(),"Resuming rearms the protected dialogue input");fixture.frames(6);
        fixture.tap(Input.Keys.TAB);at=arrival.elapsed();fixture.frames(8);near(arrival.elapsed(),at,"The boon menu freezes the announcement");
        fixture.tap(Input.Keys.TAB);check(!arrival.ready(),"Closing TAB requires a fresh protected return");fixture.frames(6);
        fixture.tap(Input.Keys.F2);at=arrival.elapsed();fixture.frames(7);near(arrival.elapsed(),at,"Video settings freeze the announcement");
        fixture.tap(Input.Keys.ESCAPE);check(!arrival.ready(),"Closing video settings rearms scene input");fixture.frames(6);
        fixture.game.windowPresenceChanged(false,false);at=arrival.elapsed();fixture.frames(8);near(arrival.elapsed(),at,"Window focus loss freezes the announcement");
        fixture.game.windowPresenceChanged(true,false);fixture.frames(8);check(fixture.game.focusSuspension().ready(),"Focus return waits for explicit confirmation");
        fixture.tap(Input.Keys.ENTER);check(!fixture.game.focusSuspension().blocking(),"A released fresh confirmation restores the game");
        check(arrival.phase()==CarrascoArrival.Phase.DIALOGUE&&!arrival.ready(),"Focus confirmation never also advances dialogue");
        fixture.frames(6);fixture.tap(Input.Keys.ESCAPE);check(arrival.phase()==CarrascoArrival.Phase.LANDING,"Skip jumps to the harmless landing rather than cancelling the spawn");
        finish(fixture,arena,Set.of(),Set.of());
    }
    private static void verifyLifecyclePause(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);CarrascoArrival arrival=start(arena);fixture.frames(6);String world=snapshot(arena);
        fixture.game.pause();float at=arrival.elapsed();fixture.frames(8);
        check(arrival.paused()&&field(arena.screen(),"state").toString().equals("PLAYING"),"Lifecycle pause belongs to the scene and cannot expose a gameplay resume frame");
        near(arrival.elapsed(),at,"Lifecycle pause freezes the presentation");fixture.game.resume();fixture.frames(8);
        check(fixture.game.focusSuspension().ready(),"Lifecycle resume still requires the protected global focus confirmation");
        fixture.tap(Input.Keys.ENTER);check(!fixture.game.focusSuspension().blocking()&&arrival.paused(),"Focus confirmation preserves the scene's own pause");
        fixture.tap(Input.Keys.ESCAPE);check(!arrival.paused()&&arrival.phase()==CarrascoArrival.Phase.DIALOGUE,"ESC resumes the scene instead of advancing combat or skipping its dialogue");
        check(world.equals(snapshot(arena)),"Lifecycle/focus/ESC cannot advance enemies, attack, heal, gain XP or move the player for one frame");
        captureNpcDialogue(arena.screen(),"e3-carrasco-lifecycle-return");
    }
    private static void verifyLevelUpCheckpointAndCleanup(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);arena.run().advance(45);arena.player().ganharXP(10);fixture.frame(0);
        check(field(arena.screen(),"state").toString().equals("LEVEL_UP")&&field(arena.screen(),"arrival")==null,"Earned boon choices precede an announcement due on the same frame");
        fixture.frames((int)Math.ceil(ChoiceInputGuard.READ_SECONDS/.05f)+3);
        check(((ChoiceInputGuard)field(arena.screen(),"choiceGuard")).ready(),"The fixture waits beyond the boon reading delay before selecting");
        fixture.tap(Input.Keys.NUM_1);fixture.frame(0);
        check(field(arena.screen(),"arrival")!=null,"The announcement starts after the protected boon choice is resolved");
        CarrascoArrival discarded=(CarrascoArrival)field(arena.screen(),"arrival");arena=arena(fixture);
        check(discarded.cancelled()&&!discarded.takeLandingCommit(),"Replacing a room cancels its pending spawn callback");
        check(fixture.game.profiles().saveCheckpoint(arena.run(),RunCheckpoint.Stage.ROOM_START),"The fixture saves its actual room-start checkpoint in memory");
        String safe=fixture.game.profiles().profile().checkpoint().toJsonString();CarrascoArrival pending=start(arena);fixture.frames(8);
        check(safe.equals(fixture.game.profiles().profile().checkpoint().toJsonString()),"A mid-combat presentation never overwrites the safe checkpoint");
        RunSession resumed=RunCheckpoint.fromJson(safe).restore(fixture.game.campaignRegion());GameScreen screen=new GameScreen(fixture.game,resumed);fixture.game.setScreen(screen);fixture.frame(0);
        check(pending.cancelled()&&!pending.takeLandingCommit()&&field(screen,"arrival")==null&&field(screen,"miniBoss")==null&&resumed.arenaElapsed()==0,"Resume returns to the saved room start and invalidates the discarded flight");
        Jogador actor=(Jogador)field(screen,"player");((TileMap)field(screen,"map")).gerarAreaInicialSegura(actor.x,actor.y,24);((EnemyNavigation)field(screen,"navigation")).update(.5f,actor.x+8,actor.y+8);
        resumed.advance(45);invoke(screen,"spawnMiniBoss",new Class<?>[0]);CarrascoArrival replay=(CarrascoArrival)field(screen,"arrival");
        check(replay!=null&&replay!=pending,"The retried room can announce its one eligible Carrasco again");screen.dispose();
        check(replay.cancelled()&&field(screen,"arrival")==null&&field(screen,"miniBoss")==null,"Disposal releases the view and prevents a late landing commit");
    }
    private static void verifyHeraldCombatAndGoals(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);Inimigo herald=enemy(fixture,arena,EnemyType.COMMON,arena.x()+110,arena.y()+45);herald.configureSupport();
        Inimigo common=enemy(fixture,arena,EnemyType.COMMON,arena.x()+100,arena.y()+30),tank=enemy(fixture,arena,EnemyType.TANK,arena.x()+125,arena.y()+20);
        common.vida=1000;tank.vida=1000;
        Inimigo fast=enemy(fixture,arena,EnemyType.FAST,arena.x()+135,arena.y()+50),archer=enemy(fixture,arena,EnemyType.COMMON,arena.x()+120,arena.y()+70);archer.configureArcher();
        Inimigo flyer=enemy(fixture,arena,EnemyType.COMMON,arena.x()+130,arena.y()+60);flyer.configureFlyer();
        fixture.frames(8);check(herald.herald().chanting()&&!common.supportProtected(),"The visible Herald must finish its warning before protecting allies");captureNpcDialogue(arena.screen(),"e3-herald-channel");
        fixture.frames(13);check(herald.herald().active()&&common.supportProtected()&&tank.supportProtected(),"A completed chant protects at most the nearby common and tank");
        check(!fast.supportProtected()&&!archer.supportProtected()&&!flyer.supportProtected()&&!herald.supportProtected(),"Fast, ranged, flying and support roles never receive this protection");
        captureNpcDialogue(arena.screen(),"e3-herald-protection");
        float before=common.health();invoke(arena.screen(),"weaponHit",new Class<?>[]{CombatTarget.class,float.class,WeaponBonus.class},common,10f,new WeaponBonus(0));
        near(before-common.health(),10*StygianHerald.RECEIVED_MULTIPLIER,"Real weapon damage uses bounded protection instead of immunity");
        invoke(arena.screen(),"weaponHit",new Class<?>[]{CombatTarget.class,float.class,WeaponBonus.class},herald,10000f,new WeaponBonus(0));
        check(!common.supportProtected()&&!tank.supportProtected(),"Killing the caster cuts protection in the same attack queue before refresh");
        before=common.health();invoke(arena.screen(),"weaponHit",new Class<?>[]{CombatTarget.class,float.class,WeaponBonus.class},common,10f,new WeaponBonus(0));near(before-common.health(),10,"The next hit in the same queue has full damage");
        int kills=arena.run().kills(EnemyType.COMMON),fastKills=arena.run().kills(EnemyType.FAST),tankKills=arena.run().kills(EnemyType.TANK);fixture.frame(0);
        check(arena.run().kills(EnemyType.COMMON)==kills+1&&arena.run().kills(EnemyType.FAST)==fastKills&&arena.run().kills(EnemyType.TANK)==tankKills,"The Herald credits the existing COMMON goal without inventing another quota");
        check(herald.getXpDrop()==StygianHerald.XP&&herald.getSoulDrop()==StygianHerald.SOULS,"The new role retains explicit XP and soul rewards");
        check(((DeathVisuals)field(arena.screen(),"deaths")).corpses().stream().anyMatch(c->c.actor.equals("herald")),"Actual Herald death uses its dedicated reaction art");captureNpcDialogue(arena.screen(),"e3-herald-defeated");
        Arena hidden=arena(fixture);Inimigo source=enemy(fixture,hidden,EnemyType.COMMON,hidden.x()+80,hidden.y()+20);source.configureSupport();
        Inimigo ally=enemy(fixture,hidden,EnemyType.TANK,hidden.x()+100,hidden.y()+20);ally.vida=1000;fixture.frames(21);
        check(ally.supportProtected(),"The visibility fixture first establishes a real active ward");source.x=hidden.x()+700;fixture.frame(0);
        check(!source.herald().active()&&!ally.supportProtected(),"Moving the caster out of view cancels coverage immediately");
    }
    private static void verifyLiveSpawnCapsAndQuietHordes(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);set(arena.screen(),"waves",new EnemyWaves(new java.util.Random(){@Override public float nextFloat(){return 0;}}));
        arena.run().advance(20);
        set(arena.screen(),"encounterDirector",CompositionSmoke.directorForPattern(EncounterDirector.Pattern.ESCORT,arena.run().omen(),List.of(EnemyType.COMMON),20,20));
        set(arena.screen(),"spawnTimer",arena.run().spawnInterval()*3);invoke(arena.screen(),"spawnEnemies",new Class<?>[]{float.class},0f);
        check(arena.enemies().stream().filter(Inimigo::isSupport).count()==1,"Actual normal waves respect the one-live-Herald cap across several due waves");
        check(arena.enemies().size()<=arena.run().waveSize()*3,"Support conversion does not add enemies beyond the existing wave budget");
        check(arena.enemies().stream().filter(Inimigo::isSupport).allMatch(e->e.getType()==EnemyType.COMMON)&&EnemyType.values().length==3,"Actual support spawns preserve all three goal identities");
        arena.run().advance(12);set(arena.screen(),"spawnTimer",100f);int before=arena.enemies().size();invoke(arena.screen(),"spawnEnemies",new Class<?>[]{float.class},10f);
        check(((HordeSchedule)field(arena.screen(),"hordes")).phase()==HordeSchedule.Phase.WARNING&&arena.enemies().size()==before,"A horde warning suppresses regular/support spawns instead of accumulating a burst");
        near((float)field(arena.screen(),"spawnTimer"),0,"Quiet windows discard the regular spawn backlog");
        arena.run().advance(3);invoke(arena.screen(),"spawnEnemies",new Class<?>[]{float.class},0f);
        check(arena.enemies().stream().filter(Inimigo::isSupport).count()==1,"Dedicated homogeneous hordes never convert a slot into another support");
        arena.run().advance(5);before=arena.enemies().size();invoke(arena.screen(),"spawnEnemies",new Class<?>[]{float.class},10f);
        check(((HordeSchedule)field(arena.screen(),"hordes")).phase()==HordeSchedule.Phase.RECOVERY&&arena.enemies().size()==before,"The recovery interval also holds normal/support spawning");
    }
    private static void verifyHeraldCatalog(Fixture fixture)throws Exception {
        HeraldArt art=fixture.game.visuals().herald();HeraldArt.Body body=art.body();
        for(String clip:new String[]{"walk","idle","channel","hurt","death"})for(ActorAnimation.Direction direction:ActorAnimation.Direction.values())for(int frame=0;frame<HeraldArt.frames(clip);frame++)
            check(art.frame(clip,direction,frame).getRegionWidth()>0,"Every authored or mirrored Herald clip resolves: "+clip+" / "+direction+" / "+frame);
        for(ActorAnimation.Direction direction:ActorAnimation.Direction.values()) {
            ActorAnimation motion=new ActorAnimation();motion.advance(.2f,(float)Math.cos(Math.toRadians(direction.angle)),(float)Math.sin(Math.toRadians(direction.angle)));motion.advance(.2f,0,0);
            for(boolean chanting:new boolean[]{false,true}) {
                SpriteHitbox mask=body.hitbox(motion,.3f,.6f,chanting,100,100,StygianHerald.SIZE);
                check(mask.right()>mask.left()&&mask.top()>mask.bottom(),"The Herald has visible body collision in every direction");
                check(mask.right()-mask.left()<StygianHerald.SIZE*EquippedArt.DRAW_SCALE*.6f,"The horn and pennant do not enlarge the collision mask");
            }
        }
        HeraldCatalog catalog=new HeraldCatalog(art);fixture.game.setScreen(catalog);fixture.frame(0);captureNpcDialogue(catalog,"e3-herald-catalog");
        catalog.time=.5f;captureNpcDialogue(catalog,"e3-herald-catalog-motion");
    }
    private static void verifyRemappedInput()throws Exception {
        ControlSettings bindings=ControlSettings.DEFAULT.withBinding(ControlAction.ATTACK,0,InputBinding.key(Input.Keys.F4))
            .withBinding(ControlAction.INTERACT,0,InputBinding.key(Input.Keys.F5));
        try(Fixture fixture=new Fixture(bindings)) {
            Arena arena=arena(fixture);fixture.frame(0,Set.of(Input.Keys.F4),Set.of(Input.Keys.F4),Set.of(),Set.of());CarrascoArrival arrival=start(arena);
            for(int i=0;i<8;i++)fixture.frame(.05f,Set.of(Input.Keys.F4),Set.of(),Set.of(),Set.of());
            check(!arrival.ready(),"A held remapped attack also protects the announcement");
            fixture.frame(0);fixture.frames(6);fixture.tap(Input.Keys.F5);check(arrival.phase()==CarrascoArrival.Phase.DIALOGUE&&arrival.dialogue().complete(),"The remapped Interact reveals the line");
            fixture.tap(Input.Keys.F5);check(arrival.phase()==CarrascoArrival.Phase.FLIGHT,"A second remapped input releases the flight");fixture.tap(Input.Keys.ESCAPE);
            finish(fixture,arena,Set.of(Input.Keys.F4,Input.Keys.D),Set.of());float x=arena.actor().x,y=arena.actor().y;
            for(int i=0;i<21;i++)fixture.frame(.05f,Set.of(Input.Keys.F4,Input.Keys.D),Set.of(),Set.of(),Set.of());
            near(arena.actor().x,x,"A movement key held through the landing waits for release");near(arena.actor().y,y,"Protected landing cannot displace the player through held input");
            near((float)field(arena.player(),"cooldownTiro"),0,"A remapped attack held through landing does not automatically fire");
            fixture.frame(0);fixture.frame(.01f,Set.of(Input.Keys.F4),Set.of(Input.Keys.F4),Set.of(),Set.of());
            check((float)field(arena.player(),"cooldownTiro")>0,"A new remapped attack press works after release");captureNpcDialogue(arena.screen(),"e3-carrasco-remapped-handoff");
        }
    }
    private static final class HeraldCatalog extends ScreenAdapter {
        private final HeraldArt art;private final SpriteBatch batch=new SpriteBatch();private final BitmapFont font=UiTheme.bodyFont();
        private final FitViewport viewport=new FitViewport(960,540);float time;
        HeraldCatalog(HeraldArt art){this.art=art;viewport.update(960,540,true);}
        @Override public void render(float delta){
            viewport.apply();batch.setProjectionMatrix(viewport.getCamera().combined);ScreenUtils.clear(UiTheme.INK);batch.begin();
            font.setColor(Color.GOLD);font.draw(batch,"ARAUTO DO TÁRTARO — DIREÇÕES E ATUAÇÕES",30,520);
            String[] clips={"walk","idle","channel","hurt","death"};
            for(int row=0;row<clips.length;row++) {
                font.setColor(Color.LIGHT_GRAY);font.getData().setScale(.75f);font.draw(batch,clips[row],22,464-row*88);
                for(var direction:ActorAnimation.Direction.values()) {
                    float x=145+direction.ordinal()*100,y=440-row*88;int frame=(int)(time*6)%HeraldArt.frames(clips[row]);
                    batch.setColor(Color.WHITE);batch.draw(art.frame(clips[row],direction,frame),x-27,y-27,54,54);
                    font.draw(batch,direction.key(),x-30,y-32);
                }
            }
            font.getData().setScale(1);font.setColor(Color.WHITE);batch.end();
        }
        @Override public void resize(int width,int height){viewport.update(width,height,true);}
        @Override public void dispose(){batch.dispose();font.dispose();}
    }
}
