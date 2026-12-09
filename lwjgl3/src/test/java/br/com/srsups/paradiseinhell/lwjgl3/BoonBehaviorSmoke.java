package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** E2 uses actual input, combat screens and OpenGL; all stores remain in memory. */
public final class BoonBehaviorSmoke {
    private static final float EPSILON=.001f;
    private BoonBehaviorSmoke() {}

    private static final class Fixture implements AutoCloseable {
        final Input actualInput=Gdx.input;
        final Graphics actualGraphics=Gdx.graphics;
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>(),buttons=new HashSet<>(),clicks=new HashSet<>();
        final Main game;
        float delta;
        int mouseX=720,mouseY=270;
        Fixture()throws Exception {this(ControlSettings.DEFAULT);}
        Fixture(ControlSettings bindings)throws Exception {
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()) {
                case "isKeyPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!held.isEmpty():held.contains((int)args[0]);
                case "isKeyJustPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!pressed.isEmpty():pressed.contains((int)args[0]);
                case "isButtonPressed" -> buttons.contains((int)args[0]);
                case "isButtonJustPressed" -> clicks.contains((int)args[0]);
                case "isTouched" -> !buttons.isEmpty();
                case "getX" -> mouseX;
                case "getY" -> mouseY;
                default -> method.invoke(actualInput,args);
            });
            Gdx.graphics=(Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(),new Class<?>[]{Graphics.class},(proxy,method,args)->switch(method.getName()) {
                case "getDeltaTime","getRawDeltaTime" -> delta;
                default -> method.invoke(actualGraphics,args);
            });
            ControlSettingsStore store=ControlSettingsStore.memory();store.save(bindings);
            game=new Main(SaveSlots.memory(),AudioSettingsStore.memory(),new RecordedAudio(),VideoSettingsStore.memory(),
                VideoBackend.memory(),store,HudSettingsStore.memory());
            try {
                game.create();game.hudSettings().apply(HudSettings.DEFAULT.withHitStop(false));
                check(game.profiles().createCharacter(Profession.CACADOR,GameDifficulty.MEDIUM,false),"The fixture creates one in-memory character");
                game.profiles().setTutorialEnabled(game.profiles().profile().characterId(),false);
            }
            catch(RuntimeException|Error failure){game.dispose();Gdx.input=actualInput;Gdx.graphics=actualGraphics;throw failure;}
        }
        void frame(float seconds,Set<Integer> down,Set<Integer> taps,Set<Integer> mouse,Set<Integer> mouseTaps) {
            delta=seconds;held.clear();held.addAll(down);pressed.clear();pressed.addAll(taps);
            buttons.clear();buttons.addAll(mouse);clicks.clear();clicks.addAll(mouseTaps);
            game.render();pressed.clear();clicks.clear();
        }
        void frame(float seconds){frame(seconds,Set.of(),Set.of(),Set.of(),Set.of());}
        void tap(int key){frame(0,Set.of(key),Set.of(key),Set.of(),Set.of());frame(0);}
        void right(boolean fresh){frame(0,Set.of(),Set.of(),Set.of(Input.Buttons.RIGHT),fresh?Set.of(Input.Buttons.RIGHT):Set.of());}
        void point(Screen screen,float x,float y)throws Exception {
            Vector2 point=((FitViewport)field(screen,"world")).project(new Vector2(x,y));
            mouseX=Math.round(point.x);mouseY=Gdx.graphics.getHeight()-Math.round(point.y);
        }
        @Override public void close(){try{game.dispose();}finally{Gdx.input=actualInput;Gdx.graphics=actualGraphics;}}
    }
    private record Arena(GameScreen screen,RunSession run,Jogador actor,Inimigo target,CombatEffects effects,CombatFeedback feedback) {
        PlayerState player(){return run.player();}
        float x(){return actor.x+8;}
        float y(){return actor.y+8;}
    }
    @SuppressWarnings("unchecked")
    private static Arena arena(Fixture fixture,Profession profession)throws Exception {
        RunSession run=RunSession.campaign(fixture.game.campaignRegion(),profession,PermanentBonuses.NONE,new java.util.Random(17));
        run.bindAttemptSequence(1);
        GameScreen screen=new GameScreen(fixture.game,run);fixture.game.setScreen(screen);fixture.frame(0);
        Jogador actor=(Jogador)field(screen,"player");
        ((TileMap)field(screen,"map")).gerarAreaInicialSegura(actor.x,actor.y,20);
        ((EnemyNavigation)field(screen,"navigation")).update(.5f,actor.x+8,actor.y+8);
        Inimigo target=new Inimigo(actor.x+100,actor.y,(Texture)field(screen,"atlas"),fixture.game.visuals());
        target.vida=100000;((List<Inimigo>)field(screen,"enemies")).add(target);
        fixture.point(screen,target.centerX(),target.centerY());
        return new Arena(screen,run,actor,target,(CombatEffects)field(screen,"effects"),(CombatFeedback)field(screen,"feedback"));
    }
    private static void invoke(Object owner,String name,Class<?>[] types,Object...args)throws Exception {
        Method method=owner.getClass().getDeclaredMethod(name,types);method.setAccessible(true);method.invoke(owner,args);
    }
    private static void hit(Arena arena,CombatHit.Kind kind,float damage,boolean front)throws Exception {
        invoke(arena.screen(),"receiveHit",new Class<?>[]{CombatHit.class,CombatTarget.class},
            new CombatHit(damage,arena.x()+(front?20:-20),arena.y(),kind),arena.target());
    }
    private static void weaponHit(Arena arena)throws Exception {
        invoke(arena.screen(),"weaponHit",new Class<?>[]{CombatTarget.class,float.class,WeaponBonus.class},arena.target(),1f,new WeaponBonus(0));
    }
    private static void near(float actual,float expected,String message){check(Math.abs(actual-expected)<EPSILON,message+" ("+actual+" vs "+expected+")");}
    private static boolean flashed(Arena arena,CombatEffects.Kind kind){return arena.effects().flashes().stream().anyMatch(f->f.kind==kind);}

    public static void verify()throws Exception {
        try(Fixture fixture=new Fixture()) {
            verifyParryInputAndEligibility(fixture);
            verifyGroundAndPause(fixture);
            verifyDashAndFocus(fixture);
            verifyCombinations(fixture);
            verifyCheckpointAndReset(fixture);
            verifyIconsAndPanels(fixture);
        }
        verifyRemapAndBuffer();
        System.out.println("BOON_BEHAVIOR_SMOKE_OK: real parry input, five eligible professions, shield fallback, ground precedence, remap/buffer, fire trail, focus, two automatic combinations, cooldown snapshots/reset and 25 icons plus TAB/J at 800x600");
    }

    private static void verifyParryInputAndEligibility(Fixture fixture)throws Exception {
        for(Profession profession:Profession.values()) {
            Arena arena=arena(fixture,profession);PlayerState player=arena.player();boolean eligible=player.parryEligible();
            check(Upgrade.APARO.availableIn(arena.run())==eligible,"The offer pool respects the weapon: "+profession);
            if(eligible)arena.run().applyUpgrade(Upgrade.APARO);
            fixture.right(true);
            check(player.parry().active()==eligible,"The real right mouse button starts only a learned, eligible parry: "+profession);
            if(!eligible){near(player.parry().cooldownRemaining(),0,"Ranged professions spend no parry cooldown");continue;}
            near(player.getEstaminaAtual(),85,"Pressing defense spends fifteen stamina exactly once");
            float health=player.getVida();hit(arena,CombatHit.Kind.PROJECTILE,12,true);
            near(player.getVida(),health,"A frontal timed parry absorbs a projectile");
            near(player.getEstaminaAtual(),93,"Success refunds eight stamina");
            check(!player.parry().active()&&player.parry().successes()==1,"Success closes the one-hit window");
            check(arena.feedback().pulses().stream().anyMatch(p->p.kind==CombatFeedback.Kind.PARRY)
                &&arena.feedback().pulses().stream().noneMatch(p->p.kind==CombatFeedback.Kind.BLOCK),"Parry has a distinct visual cue");
            hit(arena,CombatHit.Kind.CONTACT,7,true);
            near(player.getVida(),profession==Profession.GUERREIRO?health:health-7,"Only the Warrior retains ordinary held guard after success");
            if(profession==Profession.GUERREIRO)check(player.guarding(),"Parry preserves the Warrior's held shield");
            player.advance(2);fixture.right(false);
            check(!player.parry().active()&&player.parry().cooldownRemaining()==0,"Holding defense cannot automatically restart an expired cooldown");
            fixture.frame(0);fixture.right(true);
            check(player.parry().active(),"A fresh defense press starts a new parry");
            if(profession==Profession.FAZENDEIRO){player.switchTool();check(player.getWeapon()==WeaponType.SCYTHE&&player.parryEligible(),"Both Farmer tools remain eligible");}
        }
    }

    private static void verifyGroundAndPause(Fixture fixture)throws Exception {
        Arena arena=arena(fixture,Profession.FERREIRO);arena.run().applyUpgrade(Upgrade.APARO);fixture.right(true);
        float health=arena.player().getVida();
        CombatDefense.resolve(arena.player(),List.of(new CombatHit(5,arena.x()+20,arena.y(),CombatHit.Kind.PROJECTILE),
            new CombatHit(20,arena.x(),arena.y(),CombatHit.Kind.GROUND)),arena.x(),arena.y(),arena.target(),new java.util.Random(1),
            arena.run().statistics(),arena.feedback().defenseObserver(arena.player().getWeapon(),arena.x(),arena.y(),arena.target().centerX(),arena.target().centerY()));
        near(arena.player().getVida(),health-20,"An overlapping larger ground hit is never hidden by an aparable projectile");
        check(arena.player().parry().active()&&arena.player().parry().successes()==0,"Ground damage cannot consume a parry success");
        hit(arena,CombatHit.Kind.CONTACT,3,false);near(arena.player().getVida(),health-23,"A backside contact bypasses the frontal cone");
        float cooldown=arena.player().parry().cooldownRemaining(),window=arena.player().parry().windowRemaining();
        fixture.tap(Input.Keys.TAB);fixture.frame(.5f);
        near(arena.player().parry().cooldownRemaining(),cooldown,"TAB freezes the cooldown");
        near(arena.player().parry().windowRemaining(),window,"TAB freezes the active parry window");
        captureNpcDialogue(arena.screen(),"e2-parry-paused");fixture.tap(Input.Keys.TAB);
        fixture.frame(.05f);check(arena.player().parry().windowRemaining()<window,"Resuming advances the remaining window");
        for(int i=0;i<4;i++)fixture.frame(.05f);
        check(!arena.player().parry().active(),"A late hit cannot reuse an expired timing window");
        health=arena.player().getVida();hit(arena,CombatHit.Kind.CONTACT,3,true);near(arena.player().getVida(),health-3,"Late frontal contact deals damage");
    }

    private static void verifyDashAndFocus(Fixture fixture)throws Exception {
        Arena arena=arena(fixture,Profession.FERREIRO);
        arena.run().applyUpgrade(Upgrade.RASTRO_DE_BRASA);float originX=arena.x(),originY=arena.y();
        fixture.frame(.02f,Set.of(Input.Keys.D,Input.Keys.SHIFT_LEFT),Set.of(Input.Keys.SHIFT_LEFT),Set.of(),Set.of());
        check(arena.player().isDashing()&&arena.effects().zones().size()==1,"A real dash instantiates one fire zone");
        var zone=arena.effects().zones().getFirst();near(zone.x,originX,"Fire stays at the dash origin");near(zone.y,originY,"Fire preserves the origin's Y");
        near(zone.dps,arena.player().dps()*.35f,"Fire scales with the chosen profession's DPS");
        arena.target().x=originX-8;arena.target().y=originY-8;float health=arena.target().health();
        arena.effects().update(.1f,List.of(arena.target()),(x,y,tx,ty)->true);
        check(arena.target().health()<health,"The zone applies damage through the screen's statistics sink");
        arena.target().x=originX+150;float remaining=zone.remaining(),cooldown=arena.player().boons().checkpointState().getFloat("fireTrailCooldown");
        fixture.tap(Input.Keys.TAB);fixture.frame(.5f);
        near(zone.remaining(),remaining,"Overlay freezes ground fire lifetime");
        near(arena.player().boons().checkpointState().getFloat("fireTrailCooldown"),cooldown,"Overlay freezes fire cooldown");
        captureNpcDialogue(arena.screen(),"e2-fire-trail");fixture.tap(Input.Keys.TAB);
        arena.effects().update(2,List.of(arena.target()),(x,y,tx,ty)->true);check(arena.effects().zones().isEmpty(),"Fire zones expire without leaving persistent entities");

        arena=arena(fixture,Profession.VIGILANTE);arena.run().applyUpgrade(Upgrade.FOCO_DE_APOLO);
        for(int i=0;i<16;i++)fixture.frame(.05f);
        check(arena.player().boons().focusReady(),"The real idle update charges Focus after 0.75 seconds");
        fixture.frame(.02f,Set.of(Input.Keys.D),Set.of(),Set.of(),Set.of());
        check(!arena.player().boons().focusReady()&&arena.player().boons().focusProgress()==0,"Actual movement discards idle focus");
        for(int i=0;i<16;i++)fixture.frame(.05f);weaponHit(arena);
        check(flashed(arena,CombatEffects.Kind.FOCUS)&&arena.player().boons().focusCooldownRemaining()>0,"A direct weapon hit consumes charged focus and produces its area flash");
        long flashes=arena.effects().flashes().stream().filter(f->f.kind==CombatEffects.Kind.FOCUS).count();weaponHit(arena);
        check(arena.effects().flashes().stream().filter(f->f.kind==CombatEffects.Kind.FOCUS).count()==flashes,"Multiple impacts share one Focus cooldown");
        captureNpcDialogue(arena.screen(),"e2-focus-impact");
    }

    private static void verifyCombinations(Fixture fixture)throws Exception {
        Arena arena=arena(fixture,Profession.CACADOR);arena.run().applyUpgrade(Upgrade.POSEIDON);arena.run().applyUpgrade(Upgrade.ECO_DO_ESTIGE);
        arena.target().x=arena.actor().x+35;float health=arena.target().health();
        fixture.frame(.02f,Set.of(Input.Keys.D,Input.Keys.SHIFT_LEFT),Set.of(Input.Keys.SHIFT_LEFT),Set.of(),Set.of());
        check(BoonSynergies.stygianTide(arena.player())&&flashed(arena,CombatEffects.Kind.TIDE),"Poseidon and Echo combine on the real dash path");
        check(arena.effects().echoes().size()==1&&arena.target().health()<health,"The immediate tide retains one delayed Echo");
        arena.effects().update(.36f,List.of(arena.target()),(x,y,tx,ty)->true);
        check(arena.effects().echoes().isEmpty()&&flashed(arena,CombatEffects.Kind.ECHO),"The delayed component resolves independently once");
        captureNpcDialogue(arena.screen(),"e2-stygian-tide");

        arena=arena(fixture,Profession.VIGILANTE);arena.run().applyUpgrade(Upgrade.QUEIMADURA);arena.run().applyUpgrade(Upgrade.CHOQUE);
        weaponHit(arena);check(arena.effects().burning(arena.target()),"The first weapon impact applies the existing burn");
        check(!flashed(arena,CombatEffects.Kind.ASH_STORM),"A fresh burn does not immediately detonate on the same first hit");
        weaponHit(arena);check(BoonSynergies.ashStorm(arena.player())&&flashed(arena,CombatEffects.Kind.ASH_STORM),"A second direct impact detonates an already burning target");
        check(!arena.effects().burning(arena.target())&&arena.player().boons().ashStormCooldownRemaining()>0,"The storm consumes the burn and sets its shared cooldown");
        float cooldown=arena.player().boons().ashStormCooldownRemaining();
        arena.effects().onHit(arena.player(),arena.target(),List.of(arena.target()),arena.x(),arena.y(),(x,y,tx,ty)->true,false);
        near(arena.player().boons().ashStormCooldownRemaining(),cooldown,"Secondary effects cannot restart the storm cooldown");
        captureNpcDialogue(arena.screen(),"e2-ash-storm");
    }

    private static void verifyCheckpointAndReset(Fixture fixture)throws Exception {
        Arena arena=arena(fixture,Profession.FERREIRO);
        for(Upgrade boon:new Upgrade[]{Upgrade.APARO,Upgrade.RASTRO_DE_BRASA,Upgrade.FOCO_DE_APOLO,Upgrade.QUEIMADURA,Upgrade.CHOQUE})arena.run().applyUpgrade(boon);
        check(arena.player().tryParry(1,0),"Snapshot fixture starts a timed defense");
        arena.player().boons().observeMotion(.5f,false);arena.player().boons().dash(arena.player().dps());
        arena.effects().dash(arena.player(),arena.x(),arena.y());arena.player().boons().tryAshStorm();
        RunCheckpoint checkpoint=RunCheckpoint.capture(arena.run(),RunCheckpoint.Stage.ROOM_START,1,1);
        RunSession restored=RunCheckpoint.fromJson(checkpoint.toJsonString()).restore(fixture.game.campaignRegion());
        near(restored.player().parry().windowRemaining(),arena.player().parry().windowRemaining(),"Checkpoint preserves the remaining parry window");
        near(restored.player().boons().focusProgress(),arena.player().boons().focusProgress(),"Checkpoint preserves a partial Focus charge");
        near(restored.player().boons().ashStormCooldownRemaining(),arena.player().boons().ashStormCooldownRemaining(),"Checkpoint preserves storm cooldown without a fresh detonation");
        GameScreen resumed=new GameScreen(fixture.game,restored);fixture.game.setScreen(resumed);
        check(((CombatEffects)field(resumed,"effects")).zones().isEmpty(),"Checkpoint restores cooldowns without recreating expired room entities");
        fixture.frame(0);captureNpcDialogue(resumed,"e2-resumed-defense");
        var legacy=new JsonReader().parse(new PlayerState(Profession.FERREIRO).checkpointState().toJson(JsonWriter.OutputType.json));
        legacy.get("version").set(1L,null);legacy.remove("parry");legacy.remove("traversalStyle");
        check(PlayerState.fromCheckpointState(legacy).parry().ready(),"Version-one players resume with a clean optional parry");
        Arena fresh=arena(fixture,Profession.FERREIRO);
        check(fresh.run().rank(Upgrade.APARO)==0&&fresh.player().parry().ready()&&fresh.player().boons().focusProgress()==0
            &&fresh.player().boons().ashStormCooldownRemaining()==0&&fresh.effects().zones().isEmpty(),"A new run resets learned E2 powers, cooldowns and ground effects");
    }

    private static void verifyIconsAndPanels(Fixture fixture)throws Exception {
        check(Upgrade.values().length==25,"The E2 catalog contains exactly twenty-five boons");
        for(Upgrade boon:Upgrade.values())check(fixture.game.visuals().boonIcon(boon).getRegionWidth()>0,"Every boon has an actual texture region: "+boon);
        fixture.game.setScreen(new IconCatalog(fixture.game.visuals()));fixture.frame(0);
        captureNpcDialogue(fixture.game.getScreen(),"e2-boon-icons-25");
        Arena arena=arena(fixture,Profession.FEITICEIRA);for(Upgrade boon:Upgrade.values())arena.run().applyUpgrade(boon);
        fixture.tap(Input.Keys.TAB);BoonPanel panel=(BoonPanel)field(arena.screen(),"boonPanel");
        check(panel.open()&&panel.acquired().size()==25&&panel.pageCount()==5,"TAB lists all twenty-five acquired boons over five pages");
        String before=arena.player().checkpointState().toJson(JsonWriter.OutputType.json);float elapsed=arena.run().progress().elapsed();
        captureNpcDialogue(arena.screen(),"e2-tab-boons-1");
        for(int i=1;i<5;i++){fixture.tap(Input.Keys.RIGHT);captureNpcDialogue(arena.screen(),"e2-tab-boons-"+(i+1));}
        fixture.frame(.3f);fixture.tap(Input.Keys.J);
        check(panel.showingSynergies()&&BoonSynergies.entries(arena.run()).stream().allMatch(BoonSynergies.Entry::active),"J opens both active automatic combinations inside TAB");
        captureNpcDialogue(arena.screen(),"e2-tab-combinations");fixture.frame(.5f);
        check(before.equals(arena.player().checkpointState().toJson(JsonWriter.OutputType.json))&&arena.run().progress().elapsed()==elapsed,
            "Rendering every page, changing size and inspecting combinations never changes combat state");
        fixture.tap(Input.Keys.C);check(panel.showingSheet()&&!panel.showingSynergies(),"The existing character sheet remains reachable beside combinations");
        fixture.tap(Input.Keys.J);check(panel.showingSynergies()&&!panel.showingSheet(),"J returns directly from the character sheet to combinations");
        fixture.tap(Input.Keys.ESCAPE);check(!panel.open(),"Escape closes the read-only overlays");
    }

    private static void verifyRemapAndBuffer()throws Exception {
        ControlSettings bindings=ControlSettings.DEFAULT.withBinding(ControlAction.GUARD,0,InputBinding.key(Input.Keys.F4));
        try(Fixture fixture=new Fixture(bindings)) {
            Arena arena=arena(fixture,Profession.FEITICEIRA);arena.run().applyUpgrade(Upgrade.APARO);fixture.right(true);
            check(!arena.player().parry().active(),"Remapping removes the former right-mouse defense command");fixture.frame(0);
            fixture.game.hudSettings().apply(HudSettings.DEFAULT);
            arena.feedback().impact().weaponHit(WeaponType.BOW,5,false,false);
            fixture.frame(.01f,Set.of(Input.Keys.F4),Set.of(Input.Keys.F4),Set.of(),Set.of());
            check(!arena.player().parry().active(),"A remapped press during hit-stop is buffered instead of consuming the timing window");
            fixture.frame(.01f);fixture.frame(.03f);
            check(arena.player().parry().active(),"The short remapped press survives release and starts when combat resumes");
            near(arena.player().parry().windowRemaining(),ParryState.WINDOW_SECONDS,"The new buffered parry receives its full timing window");
            hit(arena,CombatHit.Kind.PROJECTILE,10,true);
            check(arena.feedback().pulses().stream().anyMatch(p->p.kind==CombatFeedback.Kind.PARRY),"The remapped magical shield uses the successful parry cue");
            captureNpcDialogue(arena.screen(),"e2-remapped-magic-parry");

            arena=arena(fixture,Profession.FERREIRO);arena.run().applyUpgrade(Upgrade.APARO);
            arena.feedback().impact().weaponHit(WeaponType.BOW,5,false,false);
            fixture.frame(.01f,Set.of(Input.Keys.F4),Set.of(Input.Keys.F4),Set.of(),Set.of());fixture.tap(Input.Keys.TAB);
            fixture.frame(.3f);fixture.tap(Input.Keys.TAB);fixture.frame(.05f);
            check(!arena.player().parry().active()&&arena.player().parry().cooldownRemaining()==0,"Opening a modal discards the buffered defense rather than executing it on return");
        }
    }

    private static final class IconCatalog extends ScreenAdapter {
        private final PilotArt art;
        private final FitViewport viewport=new FitViewport(960,540);
        private final SpriteBatch batch=new SpriteBatch();
        private final BitmapFont font=UiTheme.bodyFont();
        IconCatalog(PilotArt art){this.art=art;}
        @Override public void resize(int width,int height){viewport.update(width,height,true);}
        @Override public void render(float delta) {
            viewport.apply();ScreenUtils.clear(.035f,.052f,.075f,1);batch.setProjectionMatrix(viewport.getCamera().combined);batch.begin();
            font.setColor(Color.GOLD);font.draw(batch,"DÁDIVAS — CATÁLOGO E2",35,525);
            for(Upgrade boon:Upgrade.values()) {
                int index=boon.ordinal();float x=35+index%5*185,y=495-index/5*94;
                batch.draw(art.boonIcon(boon),x+48,y-56,48,48);font.getData().setScale(.75f);font.setColor(Color.WHITE);
                font.draw(batch,boon.title,x,y-64,165,com.badlogic.gdx.utils.Align.center,true);
            }
            font.getData().setScale(1);batch.end();
        }
        @Override public void dispose(){batch.dispose();font.dispose();}
    }
}
