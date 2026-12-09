package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Real world, controls and packaged sprite resources; no durable user profile is read or written. */
public final class DistillerSmoke {
    private static final float EPSILON=.001f;
    private DistillerSmoke(){}
    private static final class Fixture implements AutoCloseable {
        final Input originalInput=Gdx.input;final Graphics originalGraphics=Gdx.graphics;
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>(),buttons=new HashSet<>(),clicks=new HashSet<>();
        final RecordedAudio audio=new RecordedAudio();final Main game;float delta;
        Fixture()throws Exception {this(ControlSettings.DEFAULT);}
        Fixture(ControlSettings bindings)throws Exception {
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()){
                case "isKeyPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!held.isEmpty():held.contains((int)args[0]);
                case "isKeyJustPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!pressed.isEmpty():pressed.contains((int)args[0]);
                case "isButtonPressed" -> buttons.contains((int)args[0]);
                case "isButtonJustPressed" -> clicks.contains((int)args[0]);
                case "isTouched" -> !buttons.isEmpty();case "getX" -> 720;case "getY" -> 270;
                default -> method.invoke(originalInput,args);
            });
            Gdx.graphics=(Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(),new Class<?>[]{Graphics.class},(proxy,method,args)->switch(method.getName()){
                case "getDeltaTime","getRawDeltaTime" -> delta;default -> method.invoke(originalGraphics,args);
            });
            ControlSettingsStore controls=ControlSettingsStore.memory();controls.save(bindings);
            game=new Main(SaveSlots.memory(),AudioSettingsStore.memory(),audio,VideoSettingsStore.memory(),
                VideoBackend.memory(),controls,HudSettingsStore.memory());
            try {
                game.create();game.hudSettings().apply(HudSettings.DEFAULT.withHitStop(false));
                check(game.profiles().createCharacter(Profession.GUERREIRO,GameDifficulty.MEDIUM,false),"The distiller fixture creates only a memory profile");
                game.profiles().setTutorialEnabled(game.profiles().profile().characterId(),false);
            }catch(RuntimeException|Error failure){game.dispose();Gdx.input=originalInput;Gdx.graphics=originalGraphics;throw failure;}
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
    private record Arena(GameScreen screen,RunSession run,Jogador actor,Texture atlas,List<Inimigo> enemies,EnemyNavigation navigation,DistillerFields fields){
        PlayerState player(){return run.player();}float x(){return actor.x+8;}float y(){return actor.y+8;}
    }
    @SuppressWarnings("unchecked") private static Arena arena(Fixture fixture)throws Exception {
        RunSession run=RunSession.campaign(fixture.game.campaignRegion(),Profession.GUERREIRO,PermanentBonuses.NONE,new RunRandom(27));
        GameScreen screen=new GameScreen(fixture.game,run);fixture.game.setScreen(screen);fixture.frame(0);
        Jogador actor=(Jogador)field(screen,"player");((TileMap)field(screen,"map")).gerarAreaInicialSegura(actor.x,actor.y,24);
        EnemyNavigation navigation=(EnemyNavigation)field(screen,"navigation");navigation.update(.5f,actor.x+8,actor.y+8);
        return new Arena(screen,run,actor,(Texture)field(screen,"atlas"),(List<Inimigo>)field(screen,"enemies"),navigation,(DistillerFields)field(screen,"distillerFields"));
    }
    private static Inimigo enemy(Fixture fixture,Arena arena,EnemyType type,float x,float y){
        Inimigo enemy=new Inimigo(x-8,y-8,arena.atlas(),fixture.game.visuals());enemy.configurarTipo(type);arena.enemies().add(enemy);return enemy;
    }
    private static Inimigo controller(Fixture fixture,Arena arena){
        Inimigo source=enemy(fixture,arena,EnemyType.COMMON,arena.x()+105,arena.y());source.configureController();return source;
    }
    private static Object invoke(Object owner,String method,Class<?>[] types,Object...args)throws Exception {
        Method call=owner.getClass().getDeclaredMethod(method,types);call.setAccessible(true);return call.invoke(owner,args);
    }
    private static void near(float actual,float expected,String message){check(Math.abs(actual-expected)<EPSILON,message+" ("+actual+" vs "+expected+")");}
    private static String state(Arena arena){
        StringBuilder text=new StringBuilder(arena.run().checkpointState().toJson(JsonWriter.OutputType.json));
        text.append('|').append(arena.fields().hitCooldownRemaining());
        for(var zone:arena.fields().zones())text.append('|').append(zone.x()).append(',').append(zone.y()).append(',').append(zone.remaining()).append(',').append(zone.warning());
        for(Inimigo enemy:arena.enemies())if(enemy.isController())text.append('|').append(enemy.x).append(',').append(enemy.y).append(',').append(enemy.distiller().phase()).append(',').append(enemy.distiller().secondsRemaining());
        return text.toString();
    }
    private static void activate(Fixture fixture,Arena arena){
        for(int i=0;i<50&&arena.fields().zones().stream().noneMatch(DistillerFields.Zone::active);i++)fixture.frame(.05f);
        check(arena.fields().zones().stream().anyMatch(DistillerFields.Zone::active),"A real visible cast reaches its active field");
    }
    public static void verify()throws Exception {
        try(Fixture fixture=new Fixture()){
            verifyWalkingEscape(fixture);verifyGroundDamageAndOwnership(fixture);verifyGeometryAndOverlap(fixture);
            verifyPausedWorldAndCheckpoint(fixture);verifyHordeBoundaryAndSpawns(fixture);verifyCatalog(fixture);
        }
        verifyRemappedWalking();
        System.out.println("DISTILLER_SMOKE_OK: fixed warning and shielded walking escape, real shared ground damage, parry/guard exclusion, immediate owner cleanup, geometry/visibility, frozen modals/focus/arrival, checkpoint isolation, ranged caps and quiet horde boundaries, three goals/rewards and sprite/FX catalog at 800x600");
    }
    private static void verifyWalkingEscape(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);Inimigo source=controller(fixture,arena);float health=arena.player().getVida();
        fixture.frame(.05f);check(source.distiller().casting()&&arena.fields().zones().size()==1,"A visible controller begins one bounded warning");
        var zone=arena.fields().zones().getFirst();check(zone.warning()&&!zone.active(),"The initial warning causes no ground damage");
        float x=zone.x(),y=zone.y();near(x,arena.x(),"The warning captures the player X once");near(y,arena.y(),"The warning captures the player Y once");
        captureNpcDialogue(arena.screen(),"e3-distiller-warning");
        for(int i=0;i<32;i++)fixture.frame(.05f,Set.of(Input.Keys.A),Set.of(),Set.of(Input.Buttons.RIGHT),Set.of());
        check(arena.player().guarding()&&!arena.player().isDashing()&&arena.run().rank(Upgrade.VELOCIDADE)==0,"The slow Warrior escapes while guarding, without dash or movement boons");
        check(arena.x()<x-DistillerFields.ESCAPE_RADIUS,"Actual walking leaves a full safe clearance");
        near(zone.x(),x,"Walking never drags the warning X");near(zone.y(),y,"Walking never drags the warning Y");
        near(arena.player().getVida(),health,"The complete warned throw can be escaped on foot");
        captureNpcDialogue(arena.screen(),"e3-distiller-walking-escape");
    }
    private static void verifyGroundDamageAndOwnership(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);Inimigo source=controller(fixture,arena);float health=arena.player().getVida();fixture.frame(.05f);
        for(int i=0;i<32&&arena.fields().zones().getFirst().progress()<.78f;i++)fixture.frame(.05f);
        check(arena.fields().zones().getFirst().warning(),"The final red warning remains harmless before activation");
        near(arena.player().getVida(),health,"The entire fixed warning gives time to react before any damage");captureNpcDialogue(arena.screen(),"e3-distiller-red-warning");activate(fixture,arena);
        near(health-arena.player().getVida(),source.fieldDamage(),"The live loop applies the authored scaled field damage");
        health=arena.player().getVida();fixture.frame(0);near(arena.player().getVida(),health,"Zero-time overlap cannot apply another tick");
        check(arena.fields().hitCooldownRemaining()>0,"The field has one shared hit cooldown");captureNpcDialogue(arena.screen(),"e3-distiller-active");
        Upgrade.APARO.apply(arena.player());arena.player().setGuard(true,1,0);check(arena.player().tryParry(1,0),"The Warrior fixture can attempt a timed parry");
        CombatDefense.resolve(arena.player(),List.of(new CombatHit(8,arena.x()+10,arena.y(),CombatHit.Kind.GROUND,StygianDistiller.NAME+" (miasma)")),
            arena.x(),arena.y(),source,new java.util.Random(1));
        near(arena.player().getVida(),health-8,"Held guard and a live parry cannot absorb a ground hit");check(arena.player().parry().successes()==0,"Ground damage grants no parry success");
        int common=arena.run().kills(EnemyType.COMMON),fast=arena.run().kills(EnemyType.FAST),tank=arena.run().kills(EnemyType.TANK);
        invoke(arena.screen(),"weaponHit",new Class<?>[]{CombatTarget.class,float.class,WeaponBonus.class},source,10000f,new WeaponBonus(0));
        check(arena.fields().zones().stream().noneMatch(DistillerFields.Zone::valid),"The killing weapon invalidates its owner's fields before another hit in the same queue");
        check(arena.fields().pollHit(arena.x(),arena.y(),8)==null,"A dead owner cannot issue an overlapping field hit");fixture.frame(0);
        check(arena.fields().zones().isEmpty()&&arena.run().kills(EnemyType.COMMON)==common+1&&arena.run().kills(EnemyType.FAST)==fast&&arena.run().kills(EnemyType.TANK)==tank,"Death clears fields and credits exactly the existing COMMON quota");
        check(source.getXpDrop()==StygianDistiller.XP&&source.getSoulDrop()==StygianDistiller.SOULS&&arena.run().earnedSouls()==StygianDistiller.SOULS,"The real controller has its explicit XP and soul reward");
        check(((DeathVisuals)field(arena.screen(),"deaths")).corpses().stream().anyMatch(c->c.actor.equals("distiller")),"A controller death uses its own authored reaction");
        captureNpcDialogue(arena.screen(),"e3-distiller-defeated");
        arena=arena(fixture);source=controller(fixture,arena);fixture.frame(.05f);int stopped=fixture.audio.stopped.size();source.x=arena.x()+700;fixture.frame(0);
        check(arena.fields().zones().isEmpty()&&!source.distiller().casting(),"A caster outside the screen loses its warnings immediately");
        check(fixture.audio.stopped.size()>stopped,"The controller's warning voice stops when its emitter leaves the screen");
        int warned=fixture.audio.played.size();fixture.frames(10);check(fixture.audio.played.size()==warned,"An offscreen controller cannot start a new warning sound");
        Arena wardArena=arena(fixture);Inimigo herald=enemy(fixture,wardArena,EnemyType.COMMON,wardArena.x()+80,wardArena.y()+30);herald.configureSupport();
        Inimigo distiller=controller(fixture,wardArena),ally=enemy(fixture,wardArena,EnemyType.COMMON,wardArena.x()+110,wardArena.y()+30);fixture.frames(22);
        check(ally.supportProtected()&&!distiller.supportProtected(),"The Herald can protect an ordinary ally but cannot amplify the terrain controller");
    }
    private static void verifyGeometryAndOverlap(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);Inimigo first=controller(fixture,arena),second=enemy(fixture,arena,EnemyType.COMMON,arena.x()-105,arena.y());second.configureController();second.applyDifficulty(new EnemyDifficulty(1,1.5f));
        DistillerFields fields=new DistillerFields();fields.advance(DistillerFields.WARNING_SECONDS+.01f,List.of(first,second),arena.x(),arena.y(),arena.navigation(),e->true,true);
        check(fields.zones().size()==DistillerFields.MAX_ZONES&&fields.zones().stream().allMatch(DistillerFields.Zone::active),"A synthetic worst-case overlap respects the global two-zone bound");
        var hit=fields.pollHit(arena.x(),arena.y(),8);check(hit!=null&&hit.hit().kind()==CombatHit.Kind.GROUND,"An active pool returns a typed ground threat");
        near(hit.hit().damage(),second.fieldDamage(),"Overlapping pools choose one strongest scaled hit rather than summing damage");check(fields.pollHit(arena.x(),arena.y(),8)==null,"A second overlapping pool shares the same cooldown");
        fields.advance(DistillerFields.HIT_INTERVAL-.05f,List.of(first,second),arena.x(),arena.y(),arena.navigation(),e->true,true);check(fields.pollHit(arena.x(),arena.y(),8)==null,"The shared cooldown cannot refresh early");
        fields.advance(.06f,List.of(first,second),arena.x(),arena.y(),arena.navigation(),e->true,true);check(fields.pollHit(arena.x(),arena.y(),8)!=null,"A fresh bounded tick resumes after the cooldown");
        fields.clear();first.distiller().advance(StygianDistiller.RECOVERY_SECONDS+.1f);second.distiller().advance(StygianDistiller.RECOVERY_SECONDS+.1f);
        first.x=arena.actor().x+4;first.y=arena.actor().y;
        EnemyNavigation enclosed=new EnemyNavigation((x,y)->Math.abs(x-arena.x())>12||Math.abs(y-arena.y())>12);enclosed.update(0,arena.x(),arena.y());
        fields.advance(.05f,List.of(first),arena.x(),arena.y(),enclosed,e->true,true);check(fields.zones().isEmpty(),"A cast cannot be placed in geometry without a walking escape");
        first.x=arena.actor().x+105;
        EnemyNavigation wall=new EnemyNavigation((x,y)->Math.abs(x-(arena.x()+50))<8);wall.update(0,arena.x(),arena.y());
        fields.advance(.05f,List.of(first),arena.x(),arena.y(),wall,e->true,true);check(fields.zones().isEmpty(),"An opaque structure between caster and player rejects the throw");
    }
    private static void verifyPausedWorldAndCheckpoint(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);check(fixture.game.profiles().saveCheckpoint(arena.run(),RunCheckpoint.Stage.ROOM_START),"The terrain test saves a real room-start checkpoint in memory");
        String safe=fixture.game.profiles().profile().checkpoint().toJsonString();Inimigo source=controller(fixture,arena);fixture.frame(.05f);
        fixture.tap(Input.Keys.TAB);String frozen=state(arena);fixture.frames(8);check(frozen.equals(state(arena)),"TAB freezes warnings, caster, cooldown, health and run time");captureNpcDialogue(arena.screen(),"e3-distiller-paused-tab");fixture.tap(Input.Keys.TAB);
        fixture.tap(Input.Keys.F2);frozen=state(arena);fixture.frames(8);check(frozen.equals(state(arena)),"Video settings freeze the same terrain state");fixture.tap(Input.Keys.ESCAPE);
        fixture.game.windowPresenceChanged(false,false);frozen=state(arena);fixture.frames(8);check(frozen.equals(state(arena)),"Focus loss freezes fields before any damage tick");
        fixture.game.windowPresenceChanged(true,false);fixture.frames(8);fixture.tap(Input.Keys.ENTER);check(frozen.equals(state(arena)),"Focus confirmation is consumed without advancing terrain damage");
        arena.player().ganharXP(10);fixture.frame(0);check(field(arena.screen(),"state").toString().equals("LEVEL_UP"),"The level-up fixture opens a protected choice");
        frozen=state(arena);fixture.frames((int)Math.ceil(ChoiceInputGuard.READ_SECONDS/.05f)+3);check(frozen.equals(state(arena)),"Reading a level-up freezes ground fields completely");fixture.tap(Input.Keys.NUM_1);
        if(arena.run().arenaElapsed()<45)arena.run().advance(45-arena.run().arenaElapsed());invoke(arena.screen(),"spawnMiniBoss",new Class<?>[0]);
        check(field(arena.screen(),"arrival")!=null,"A due Carrasco can interrupt active terrain only through its protected presentation");
        frozen=state(arena);fixture.frames(10);check(frozen.equals(state(arena)),"The Carrasco announcement freezes the terrain clock and caster");
        check(safe.equals(fixture.game.profiles().profile().checkpoint().toJsonString()),"Mid-room fields never overwrite the safe checkpoint");
        RunSession resumed=RunCheckpoint.fromJson(safe).restore(fixture.game.campaignRegion());GameScreen next=new GameScreen(fixture.game,resumed);fixture.game.setScreen(next);fixture.frame(0);
        check(((DistillerFields)field(next,"distillerFields")).zones().isEmpty()&&resumed.arenaElapsed()==0&&!source.distiller().casting(),"Resume rebuilds the room without old hazards or a delayed owner callback");
    }
    private static void verifyHordeBoundaryAndSpawns(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);Inimigo source=controller(fixture,arena);activate(fixture,arena);float health=arena.player().getVida();
        float warningStart=HordeSchedule.FIRST_HORDE_SECONDS-HordeSchedule.WARNING_SECONDS;
        arena.run().advance(warningStart-arena.run().arenaElapsed()-.01f);fixture.frame(.02f);
        check(((HordeSchedule)field(arena.screen(),"hordes")).phase()==HordeSchedule.Phase.WARNING&&arena.fields().zones().isEmpty(),"The exact current-frame horde warning clears fields without a one-frame stale-phase hit");near(arena.player().getVida(),health,"The quiet boundary cannot issue an old pool tick");
        arena.run().advance(3);fixture.frame(.01f);check(arena.fields().zones().isEmpty()&&!source.distiller().casting(),"The homogeneous band contains no terrain recast");
        arena.run().advance(5);fixture.frame(.01f);check(arena.fields().zones().isEmpty(),"Recovery also suppresses ground hazards");
        arena=arena(fixture);set(arena.screen(),"waves",new EnemyWaves(new java.util.Random(){@Override public float nextFloat(){return 0;}}));
        arena.run().advance(30);
        set(arena.screen(),"encounterDirector",CompositionSmoke.directorForPattern(EncounterDirector.Pattern.DISTILLERY,arena.run().omen(),List.of(EnemyType.COMMON),30,30));
        set(arena.screen(),"spawnTimer",arena.run().spawnInterval()*9);invoke(arena.screen(),"spawnEnemies",new Class<?>[]{float.class},0f);
        check(arena.enemies().stream().filter(Inimigo::isController).count()==1,"Several due normal waves share the one-controller presence cap");
        check(arena.enemies().stream().filter(e->e.isController()||e.isArcher()).count()<=EnemyWaves.MAX_ARCHERS,"Archers and terrain controllers share the existing ranged budget");
        check(arena.enemies().size()<=arena.run().waveSize()*9&&arena.enemies().stream().filter(Inimigo::isController).allMatch(e->e.getType()==EnemyType.COMMON)&&EnemyType.values().length==3,"A controller replaces a COMMON slot and preserves all three quotas");
    }
    private static void verifyCatalog(Fixture fixture)throws Exception {
        DistillerArt art=fixture.game.visuals().distiller();var pixels=new IdentityHashMap<Texture,Pixmap>();int poses=0;
        try{
            for(Texture texture:art.atlas().getTextures()){var data=texture.getTextureData();if(!data.isPrepared())data.prepare();pixels.put(texture,data.consumePixmap());}
            for(String action:new String[]{"walk","idle","throw","hurt","death"})for(var direction:ActorAnimation.Direction.values())for(int i=0;i<DistillerArt.frames(action);i++){
                TextureRegion region=art.frame(action,direction,i);check(opaque(region,pixels.get(region.getTexture()))>12,"Every authored and mirrored body pose contains real alpha pixels: "+action+"/"+direction+"/"+i);poses++;
            }
            check(poses==168&&art.atlas().getTextures().size==1,"The whole eight-direction roster uses one preloaded atlas page");
            for(String effect:new String[]{"warning","pool","amphora"})for(int i=0;i<DistillerArt.effectFrames(effect);i++){
                TextureRegion region=art.effect(effect,(i+.1f)/DistillerArt.effectFrames(effect));check(opaque(region,pixels.get(region.getTexture()))>4,"Every ground/projectile effect has actual sprite pixels: "+effect+"/"+i);
            }
            var body=art.body();var motion=new ActorAnimation();motion.advance(.2f,-1,-1);motion.advance(.2f,-1,-1);
            SpriteHitbox mask=body.hitbox(motion,.4f,.7f,true,100,100,20);
            check(mask.right()>mask.left()&&mask.top()>mask.bottom()&&mask.left()>84&&mask.right()<116,"Contact uses the opaque central body, excluding the carried and thrown amphora");
            for(String action:new String[]{"walk","idle","throw"}){
                TextureRegion left=art.frame(action,ActorAnimation.Direction.LEFT,0),right=art.frame(action,ActorAnimation.Direction.RIGHT,0);
                check(!left.isFlipX()&&right.isFlipX()&&left.getTexture()==right.getTexture(),"Right facings mirror one authored equipment/body pose: "+action);
            }
        }finally{for(var entry:pixels.entrySet())if(entry.getKey().getTextureData().disposePixmap())entry.getValue().dispose();}
        fixture.game.setScreen(new Catalog(art));fixture.frame(0);captureNpcDialogue(fixture.game.getScreen(),"e3-distiller-catalog");fixture.frame(.3f);captureNpcDialogue(fixture.game.getScreen(),"e3-distiller-catalog-motion");
    }
    private static int opaque(TextureRegion region,Pixmap image){
        int count=0,x=region.getRegionX()-(region.isFlipX()?region.getRegionWidth():0),y=region.getRegionY();
        for(int py=0;py<region.getRegionHeight();py++)for(int px=0;px<region.getRegionWidth();px++)if((image.getPixel(x+px,y+py)&255)>128)count++;return count;
    }
    private static void verifyRemappedWalking()throws Exception {
        ControlSettings bindings=ControlSettings.DEFAULT.withBinding(ControlAction.MOVE_LEFT,0,InputBinding.key(Input.Keys.F4));
        try(Fixture fixture=new Fixture(bindings)){
            Arena arena=arena(fixture);controller(fixture,arena);float health=arena.player().getVida();fixture.frame(.05f);float x=arena.x();
            for(int i=0;i<33;i++)fixture.frame(.05f,Set.of(Input.Keys.F4),Set.of(),Set.of(Input.Buttons.RIGHT),Set.of());
            check(arena.x()<x-DistillerFields.ESCAPE_RADIUS&&!arena.player().isDashing(),"The real remapped movement action escapes while holding the shield");near(arena.player().getVida(),health,"Remapping never bypasses walking escape safety");
        }
    }
    private static final class Catalog extends ScreenAdapter {
        final DistillerArt art;final SpriteBatch batch=new SpriteBatch();final BitmapFont font=UiTheme.bodyFont();final FitViewport viewport=new FitViewport(960,540);float elapsed;
        Catalog(DistillerArt art){this.art=art;viewport.update(960,540,true);}
        @Override public void render(float delta){
            elapsed+=delta;viewport.apply();batch.setProjectionMatrix(viewport.getCamera().combined);ScreenUtils.clear(UiTheme.INK);batch.begin();
            font.setColor(Color.GOLD);font.draw(batch,"DESTILADOR DO ESTIGE — CORPO E EFEITOS",25,522);String[] actions={"walk","idle","throw","hurt","death"};
            for(int row=0;row<actions.length;row++){
                font.getData().setScale(.72f);font.setColor(Color.LIGHT_GRAY);font.draw(batch,actions[row],18,472-row*77);
                for(var direction:ActorAnimation.Direction.values()){
                    float x=135+direction.ordinal()*100,y=452-row*77;batch.setColor(Color.WHITE);
                    batch.draw(art.frame(actions[row],direction,(int)(elapsed*5)%DistillerArt.frames(actions[row])),x-25,y-25,50,50);font.draw(batch,direction.key(),x-28,y-27);
                }
            }
            int i=0;for(String effect:new String[]{"warning","pool","amphora"}){float x=170+i++*270;batch.draw(art.effect(effect,(elapsed*.6f)%1),x,15,52,52);font.draw(batch,effect,x+65,47);}
            batch.setColor(Color.WHITE);font.setColor(Color.WHITE);font.getData().setScale(1);batch.end();
        }
        @Override public void resize(int width,int height){viewport.update(width,height,true);}
        @Override public void dispose(){batch.dispose();font.dispose();}
    }
}
