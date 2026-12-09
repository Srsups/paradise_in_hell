package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Actual grouped campaign spawning and modal input; all durable storage is memory-only. */
public final class CompositionSmoke {
    private CompositionSmoke(){}
    private static final class Fixture implements AutoCloseable {
        final Input originalInput=Gdx.input;final Graphics originalGraphics=Gdx.graphics;
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>();
        final Main game;float delta;
        Fixture()throws Exception {
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()){
                case "isKeyPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!held.isEmpty():held.contains((int)args[0]);
                case "isKeyJustPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!pressed.isEmpty():pressed.contains((int)args[0]);
                case "isButtonPressed","isButtonJustPressed","isTouched" -> false;
                case "getX" -> 720;case "getY" -> 270;
                default -> method.invoke(originalInput,args);
            });
            Gdx.graphics=(Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(),new Class<?>[]{Graphics.class},(proxy,method,args)->switch(method.getName()){
                case "getDeltaTime","getRawDeltaTime" -> delta;default -> method.invoke(originalGraphics,args);
            });
            game=new Main(SaveSlots.memory(),AudioSettingsStore.memory(),new RecordedAudio(),VideoSettingsStore.memory(),
                VideoBackend.memory(),ControlSettingsStore.memory(),HudSettingsStore.memory());
            try {
                game.create();game.hudSettings().apply(HudSettings.DEFAULT.withHitStop(false));
                check(game.profiles().createCharacter(Profession.CACADOR,GameDifficulty.MEDIUM,false),"Composition fixture creates only a memory character");
                game.profiles().setTutorialEnabled(game.profiles().profile().characterId(),false);
            }catch(RuntimeException|Error failure){game.dispose();Gdx.input=originalInput;Gdx.graphics=originalGraphics;throw failure;}
        }
        void frame(float seconds){delta=seconds;game.render();pressed.clear();}
        void frames(int count){for(int i=0;i<count;i++)frame(.05f);}
        void tap(int key){held.add(key);pressed.add(key);frame(0);held.clear();frame(0);}
        @Override public void close(){try{game.dispose();}finally{Gdx.input=originalInput;Gdx.graphics=originalGraphics;}}
    }
    private record Arena(GameScreen screen,RunSession run,Jogador player,TileMap map,Texture atlas,
                         EnemyNavigation navigation,FitViewport world,List<Inimigo> enemies){}
    private record Wave(EncounterDirector.Plan plan,List<Inimigo> created,List<EnemyType> expected){}
    private static Object invoke(Object owner,String name,Class<?>[] types,Object...args)throws Exception {
        Method method=owner.getClass().getDeclaredMethod(name,types);method.setAccessible(true);return method.invoke(owner,args);
    }
    @SuppressWarnings("unchecked") private static Arena arena(Fixture fixture,RunSession run)throws Exception {
        GameScreen screen=new GameScreen(fixture.game,run);fixture.game.setScreen(screen);fixture.frame(0);
        Jogador player=(Jogador)field(screen,"player");TileMap map=(TileMap)field(screen,"map");
        map.gerarAreaInicialSegura(player.x,player.y,60);
        EnemyNavigation navigation=(EnemyNavigation)field(screen,"navigation");navigation.update(.5f,player.x+8,player.y+8);
        return new Arena(screen,run,player,map,(Texture)field(screen,"atlas"),navigation,(FitViewport)field(screen,"world"),(List<Inimigo>)field(screen,"enemies"));
    }
    private static Arena arena(Fixture fixture)throws Exception {
        return arena(fixture,RunSession.campaign(fixture.game.campaignRegion(),Profession.CACADOR,PermanentBonuses.NONE,new RunRandom(71)));
    }
    private static void late(Arena arena){
        if(arena.run().arenaElapsed()<125)arena.run().advance(125-arena.run().arenaElapsed());
        if(arena.run().miniBossDue())arena.run().markMiniBossSpawned();
    }
    private static String snapshot(RunSession run){return run.checkpointState().toJson(JsonWriter.OutputType.json);}
    private static EncounterDirector director(Arena arena)throws Exception{return (EncounterDirector)field(arena.screen(),"encounterDirector");}
    private static EncounterDirector.Role role(Inimigo enemy){return enemy.isController()?EncounterDirector.Role.DISTILLER:
        enemy.isSupport()?EncounterDirector.Role.HERALD:enemy.isArcher()?EncounterDirector.Role.ARCHER:
        enemy.isFlyer()?EncounterDirector.Role.FLYER:EncounterDirector.Role.BASE;}
    private static EncounterDirector.Counts counts(Arena arena){
        EncounterDirector.Counts value=EncounterDirector.Counts.ZERO;
        for(Inimigo enemy:arena.enemies())if(!enemy.estaMorto())value=value.added(enemy.getType(),role(enemy));
        return value;
    }
    private static Inimigo resident(Fixture fixture,Arena arena,EnemyType type,EncounterDirector.Role role){
        Inimigo enemy=new Inimigo(arena.player().x+350,arena.player().y+250,arena.atlas(),fixture.game.visuals());
        switch(role){case BASE->enemy.configurarTipo(type);case ARCHER->enemy.configureArcher();case HERALD->enemy.configureSupport();
            case DISTILLER->enemy.configureController();case FLYER->enemy.configureFlyer();}
        arena.enemies().add(enemy);return enemy;
    }
    /** The three representative rolls are valid for all ArenaVariation thresholds. */
    private static void types(Arena arena,List<EnemyType> requested)throws Exception {
        float[] rolls=new float[requested.size()+2];rolls[0]=.9f;rolls[1]=0;
        for(int i=0;i<requested.size();i++)rolls[i+2]=switch(requested.get(i)){case COMMON->0;case FAST->.625f;case TANK->.99f;};
        set(arena.screen(),"waves",new EnemyWaves(new java.util.Random(){int cursor;
            @Override public float nextFloat(){return cursor<rolls.length?rolls[cursor++]:.99f;}}));
    }
    private static Wave spawn(Arena arena,List<EnemyType> requested)throws Exception {
        types(arena,requested);Map<EnemyType,Integer> alive=new EnumMap<>(EnemyType.class);
        for(Inimigo enemy:arena.enemies())if(!enemy.estaMorto())alive.merge(enemy.getType(),1,Integer::sum);
        List<EnemyType> expected=arena.run().balanceWave(requested,t->alive.getOrDefault(t,0));
        int start=arena.enemies().size();String before=snapshot(arena.run());
        set(arena.screen(),"spawnTimer",arena.run().spawnInterval()+.0001f);
        invoke(arena.screen(),"spawnEnemies",new Class<?>[]{float.class},0f);
        List<Inimigo> created=List.copyOf(arena.enemies().subList(start,arena.enemies().size()));
        check(before.equals(snapshot(arena.run())),"Planning/spawning cannot advance clocks, loot, boon RNG, encounter RNG or persistent progression");
        return new Wave((EncounterDirector.Plan)field(arena.screen(),"lastEncounterPlan"),created,expected);
    }
    static EncounterDirector directorForPattern(EncounterDirector.Pattern pattern,RoomOmen omen,List<EnemyType> wave,float room,float total){
        for(long seed=0;seed<20_000;seed++)if(new EncounterDirector(seed,omen).next(wave,room,total,EncounterDirector.Counts.ZERO).pattern()==pattern)return new EncounterDirector(seed,omen);
        throw new AssertionError("No deterministic composition seed found for "+pattern);
    }
    private static void force(Arena arena,EncounterDirector.Pattern pattern,RoomOmen omen,List<EnemyType> wave,float elapsed)throws Exception {
        set(arena.screen(),"encounterDirector",directorForPattern(pattern,omen,wave,elapsed,elapsed));
    }
    private static void valid(Arena arena,List<Inimigo> created){
        check(!created.isEmpty(),"A valid offscreen approach can create its group");
        for(Inimigo enemy:created){
            check(!VisibleArea.sprite(arena.world(),enemy.hitbox()),"New bodies cannot appear inside the camera");
            check(!VisibleArea.sprite(arena.world(),enemy.centerX()-20,enemy.centerY()-20,40,40),"Even equipment/wing-sized bounds stay outside the original view");
            check(enemy.isFlyer()||arena.navigation().reachable(enemy.centerX(),enemy.centerY()),"Every grounded composition member has a route to the player");
            check(!arena.map().ehSolido(enemy.x+1,enemy.y+1)&&!arena.map().ehSolido(enemy.x+15,enemy.y+15),"A composed body starts in occupiable terrain");
        }
    }
    /** Camera-only catalogue view, after original-camera spawn assertions. Draws the real screen renderer. */
    private static void captureFamily(Arena arena,List<Inimigo> members,String name)throws Exception {
        float minX=arena.player().x+8,maxX=minX,minY=arena.player().y+8,maxY=minY;
        for(Inimigo enemy:members){minX=Math.min(minX,enemy.centerX());maxX=Math.max(maxX,enemy.centerX());minY=Math.min(minY,enemy.centerY());maxY=Math.max(maxY,enemy.centerY());}
        final float centerX=(minX+maxX)/2,centerY=(minY+maxY)/2+30;
        final float zoom=Math.max(1.65f,Math.max((maxX-minX+160)/480,(maxY-minY+210)/270));
        Method draw=GameScreen.class.getDeclaredMethod("draw");draw.setAccessible(true);
        captureNpcDialogue(new ScreenAdapter(){
            @Override public void render(float delta){
                OrthographicCamera camera=(OrthographicCamera)arena.world().getCamera();
                camera.zoom=zoom;camera.position.set(centerX,centerY,0);camera.update();arena.map().update(camera);
                try{draw.invoke(arena.screen());}catch(ReflectiveOperationException failure){throw new AssertionError("Cannot render real composition inspection",failure);}
            }
            @Override public void resize(int width,int height){arena.screen().resize(width,height);}
        },name);
    }
    public static void verify()throws Exception {
        try(Fixture fixture=new Fixture()){
            verifyTypedWavesAndFamilies(fixture);verifyBudgetsAndPlacementFailure(fixture);verifyOmenAndPresentation(fixture);
            verifyPausedDirector(fixture);verifyReplayAndDemo(fixture);verifyGoalLiveness(fixture);
        }
        System.out.println("COMPOSITION_SMOKE_OK: exact post-goal types, three-wave families, bounded real roles, offscreen navigable approaches, failed placement quotas, omen decks, frozen modal/scene/horde clocks, reward RNG isolation, room-start replay and live goal supply at 800x600");
    }
    private static void verifyTypedWavesAndFamilies(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);late(arena);List<EnemyType> requested=List.of(EnemyType.COMMON,EnemyType.FAST,EnemyType.TANK);
        var plans=new ArrayList<EncounterDirector.Plan>();
        for(int i=0;i<6;i++){
            Wave wave=spawn(arena,requested);plans.add(wave.plan());valid(arena,wave.created());
            check(wave.created().stream().map(Inimigo::getType).toList().equals(wave.expected()),"Every slot retains the exact post-GoalSupply type/order");
            check(wave.plan().slots().stream().map(EncounterDirector.Slot::type).toList().equals(wave.expected()),"The director cannot replace a missing goal with another type");
            check(wave.created().stream().filter(e->e.getType()==EnemyType.FAST).count()<=EnemyWaves.MAX_FAST_PER_WAVE,"Compositions retain the existing fast limit");
        }
        for(int i=0;i<3;i++){
            check(plans.get(i).packetIndex()==plans.get(0).packetIndex()&&plans.get(i).pattern()==plans.get(0).pattern()
                &&plans.get(i).formationSeed()==plans.get(0).formationSeed()&&plans.get(i).step()==i,"One family keeps its identity and approach for three normal waves");
        }
        check(plans.get(3).packetIndex()==plans.get(0).packetIndex()+1,"The next family begins after the third wave");
        Arena small=arena(fixture);small.run().advance(20);
        force(small,EncounterDirector.Pattern.ESCORT,RoomOmen.NONE,List.of(EnemyType.COMMON),20);
        for(int i=0;i<3;i++)valid(small,spawn(small,List.of(EnemyType.COMMON)).created());
        check(small.enemies().stream().filter(Inimigo::isSupport).count()==1&&director(small).wavesPlanned()==3,"One-slot early waves can establish a family with one real Herald across three pulses");
    }
    private static void verifyBudgetsAndPlacementFailure(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);late(arena);List<EnemyType> common=List.of(EnemyType.COMMON,EnemyType.COMMON,EnemyType.COMMON);
        for(int i=0;i<35;i++){
            Wave wave=spawn(arena,common);check(wave.created().size()==wave.expected().size(),"Composition changes no wave budget in a free approach");
            check(arena.enemies().stream().filter(e->!e.estaMorto()&&e.isArcher()).count()+arena.enemies().stream().filter(e->!e.estaMorto()&&e.isController()).count()<=EnemyWaves.MAX_ARCHERS,"Archers and Distiller share six live ranged slots");
            check(arena.enemies().stream().filter(e->!e.estaMorto()&&e.isController()).count()<=1&&arena.enemies().stream().filter(e->!e.estaMorto()&&e.isSupport()).count()<=1,"Families cannot bypass the unique specialist caps");
            check(wave.created().stream().filter(e->e.isArcher()||e.isController()).count()<=EnemyWaves.MAX_ARCHERS_PER_WAVE,"Ranged pressure stays bounded per normal wave");
            check(counts(arena).fast()<=EnemyWaves.MAX_FAST&&wave.created().stream().filter(e->e.getType()==EnemyType.FAST).count()<=EnemyWaves.MAX_FAST_PER_WAVE,"Normal families preserve both live and per-wave fast ceilings");
        }
        Arena failure=arena(fixture);failure.run().advance(20);
        force(failure,EncounterDirector.Pattern.ESCORT,RoomOmen.NONE,List.of(EnemyType.COMMON),20);
        EnemyNavigation blocked=new EnemyNavigation((x,y)->true);blocked.update(0,failure.player().x+8,failure.player().y+8);
        set(failure.screen(),"navigation",blocked);Wave skipped=spawn(failure,List.of(EnemyType.COMMON));
        check(skipped.created().isEmpty(),"A fully blocked placement never forces an enemy onto terrain or into the view");
        set(failure.screen(),"navigation",failure.navigation());Wave retry=spawn(failure,List.of(EnemyType.COMMON));valid(failure,retry.created());
        check(retry.created().stream().anyMatch(Inimigo::isSupport),"A failed placement did not spend the packet's Herald quota");
        float x=retry.created().getFirst().x,y=retry.created().getFirst().y;
        failure.player().x+=64;failure.player().y+=32;invoke(failure.screen(),"followPlayer",new Class<?>[0]);
        failure.navigation().update(1,failure.player().x+8,failure.player().y+8);valid(failure,spawn(failure,List.of(EnemyType.COMMON)).created());
        check(retry.created().getFirst().x==x&&retry.created().getFirst().y==y,"Rebasing a later approach never teleports already existing enemies");
        Arena pressure=arena(fixture);late(pressure);
        force(pressure,EncounterDirector.Pattern.DISTILLERY,RoomOmen.NONE,common,125);
        var fast=new ArrayList<Inimigo>();for(int i=0;i<9;i++)fast.add(resident(fixture,pressure,EnemyType.FAST,EncounterDirector.Role.BASE));
        Wave fallback=spawn(pressure,common);valid(pressure,fallback.created());
        check(fallback.created().stream().allMatch(e->role(e)==EncounterDirector.Role.BASE),"High fast pressure falls back to the exact base slots without a stronger reroll");
        for(Inimigo enemy:fast){pressure.enemies().remove(enemy);enemy.dispose();}
        Wave released=spawn(pressure,common);
        check(released.created().stream().anyMatch(Inimigo::isController),"An unavailable terrain role retains its family quota when fast pressure clears");
        Arena ranged=arena(fixture);late(ranged);force(ranged,EncounterDirector.Pattern.ARCHERS,RoomOmen.NONE,common,125);
        var archers=new ArrayList<Inimigo>();for(int i=0;i<6;i++)archers.add(resident(fixture,ranged,EnemyType.COMMON,EncounterDirector.Role.ARCHER));
        Wave capped=spawn(ranged,common);
        check(capped.created().stream().allMatch(e->role(e)==EncounterDirector.Role.BASE)&&counts(ranged).ranged()==6,"A full ranged budget produces base bodies with no specialist reroll");
        Inimigo removed=archers.getFirst();ranged.enemies().remove(removed);removed.dispose();
        Wave opened=spawn(ranged,common);
        check(opened.created().stream().filter(Inimigo::isArcher).count()==1&&counts(ranged).ranged()==6,"Only a released real ranged slot can consume the previously capped family quota");
    }
    private static Arena omen(Fixture fixture,RoomOmen omen)throws Exception {
        Arena original=arena(fixture);JsonValue state=original.run().checkpointState();
        state.get("omens").get("cinzas").set(omen.name());
        state.get("omens").get("sombras").set(omen==RoomOmen.VIGILIA?RoomOmen.NINHADA.name():RoomOmen.VIGILIA.name());
        RunSession run=RunSession.fromCheckpointState(fixture.game.campaignRegion(),state);
        for(var goal:run.arena().killGoals().entrySet())for(int i=0;i<goal.getValue();i++)run.recordKill(goal.getKey());
        run.enterArena("cinzas");return arena(fixture,run);
    }
    private static void verifyOmenAndPresentation(Fixture fixture)throws Exception {
        for(var pattern:new EncounterDirector.Pattern[]{EncounterDirector.Pattern.ESCORT,EncounterDirector.Pattern.ARCHERS,EncounterDirector.Pattern.DISTILLERY,EncounterDirector.Pattern.FLOCK}){
            RoomOmen omen=pattern==EncounterDirector.Pattern.FLOCK?RoomOmen.NINHADA:RoomOmen.NONE;
            Arena arena=omen==RoomOmen.NONE?arena(fixture):omen(fixture,omen);late(arena);
            List<EnemyType> common=java.util.Collections.nCopies(arena.run().waveSize(),EnemyType.COMMON);
            force(arena,pattern,omen,common,125);var members=new ArrayList<Inimigo>();
            for(int i=0;i<3;i++){Wave wave=spawn(arena,common);valid(arena,wave.created());members.addAll(wave.created());}
            boolean rolePresent=switch(pattern){case ESCORT->members.stream().anyMatch(Inimigo::isSupport);case ARCHERS->members.stream().anyMatch(Inimigo::isArcher);
                case DISTILLERY->members.stream().anyMatch(Inimigo::isController);case FLOCK->members.stream().anyMatch(Inimigo::isFlyer);default->true;};
            check(rolePresent,"The real family establishes its authored role: "+pattern);
            set(arena.screen(),"spawnTimer",-1000f);
            captureFamily(arena,members,"e3-composition-"+pattern.name().toLowerCase(java.util.Locale.ROOT));
        }
        Arena vigil=omen(fixture,RoomOmen.VIGILIA);late(vigil);
        check(vigil.run().omen()==RoomOmen.VIGILIA,"The composition fixture enters a real disclosed archer-omen room");
        for(RoomOmen omen:new RoomOmen[]{RoomOmen.NONE,RoomOmen.VIGILIA,RoomOmen.NINHADA}){
            EncounterDirector deck=new EncounterDirector(7,omen);var cards=new EnumMap<EncounterDirector.Pattern,Integer>(EncounterDirector.Pattern.class);
            EncounterDirector.Pattern previous=null;int packets=omen==RoomOmen.NONE?4:omen==RoomOmen.VIGILIA?5:6;
            for(int wave=0;wave<packets*3;wave++){
                var plan=deck.next(List.of(EnemyType.COMMON),125,125,EncounterDirector.Counts.ZERO);
                if(plan.step()==0){check(plan.pattern()!=previous,"Each room deck varies adjacent families");cards.merge(plan.pattern(),1,Integer::sum);previous=plan.pattern();}
            }
            check(cards.getOrDefault(EncounterDirector.Pattern.ARCHERS,0)==(omen==RoomOmen.VIGILIA?2:1),"Vigilia adds precisely its disclosed archer card");
            check(cards.getOrDefault(EncounterDirector.Pattern.FLOCK,0)==(omen==RoomOmen.NINHADA?2:0),"Flyer families remain exclusive to Ninhada with its disclosed deck weight");
            for(var standard:new EncounterDirector.Pattern[]{EncounterDirector.Pattern.PATROL,EncounterDirector.Pattern.ESCORT,EncounterDirector.Pattern.DISTILLERY})
                check(cards.getOrDefault(standard,0)==1,"The full room deck retains every standard family");
        }
    }
    private static void verifyPausedDirector(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);late(arena);spawn(arena,List.of(EnemyType.COMMON,EnemyType.COMMON,EnemyType.TANK));
        long index=director(arena).wavesPlanned();set(arena.screen(),"spawnTimer",arena.run().spawnInterval()*3);
        fixture.tap(Input.Keys.TAB);fixture.frames(7);check(director(arena).wavesPlanned()==index,"TAB cannot consume normal composition waves");
        set(arena.screen(),"spawnTimer",-1000f);fixture.tap(Input.Keys.TAB);
        fixture.tap(Input.Keys.F2);set(arena.screen(),"spawnTimer",arena.run().spawnInterval()*3);fixture.frames(7);
        check(director(arena).wavesPlanned()==index,"Video settings cannot consume normal composition waves");
        set(arena.screen(),"spawnTimer",-1000f);fixture.tap(Input.Keys.ESCAPE);
        set(arena.screen(),"spawnTimer",arena.run().spawnInterval()*3);
        fixture.game.windowPresenceChanged(false,false);fixture.frames(7);check(director(arena).wavesPlanned()==index,"Lost focus freezes family selection");
        fixture.game.windowPresenceChanged(true,false);fixture.frames(8);set(arena.screen(),"spawnTimer",-1000f);fixture.tap(Input.Keys.ENTER);fixture.frame(0);
        check(!fixture.game.focusSuspension().blocking(),"The fixture resumes through the real protected focus confirmation");
        // Explicitly exercise all quiet horde phases without stepping gameplay or spawning a mini-boss.
        for(float target:new float[]{152,155,160}){
            if(arena.run().arenaElapsed()<target)arena.run().advance(target-arena.run().arenaElapsed());
            set(arena.screen(),"spawnTimer",100f);invoke(arena.screen(),"spawnEnemies",new Class<?>[]{float.class},.05f);
            check(director(arena).wavesPlanned()==index,"WARNING/HORDE/RECOVERY cannot consume family slots");
            check((float)field(arena.screen(),"spawnTimer")==0,"Quiet intervals discard the regular backlog");
        }
        Arena scene=arena(fixture);scene.run().advance(45);invoke(scene.screen(),"spawnMiniBoss",new Class<?>[0]);
        check(field(scene.screen(),"arrival")!=null,"A real Carrasco announcement is active");long sceneIndex=director(scene).wavesPlanned();
        fixture.frames(8);check(director(scene).wavesPlanned()==sceneIndex,"Carrasco presentation cannot consume a composition");
        Arena level=arena(fixture);level.run().player().ganharXP(10);fixture.frame(0);long levelIndex=director(level).wavesPlanned();fixture.frames(7);
        check(field(level.screen(),"state").toString().equals("LEVEL_UP")&&director(level).wavesPlanned()==levelIndex,"Protected boon selection leaves family state frozen");
    }
    private static void verifyReplayAndDemo(Fixture fixture)throws Exception {
        Arena source=arena(fixture);check(fixture.game.profiles().saveCheckpoint(source.run(),RunCheckpoint.Stage.ROOM_START),"The real room-start checkpoint is saved in memory");
        String checkpoint=fixture.game.profiles().profile().checkpoint().toJsonString();late(source);
        var first=new ArrayList<EncounterDirector.Plan>();
        for(int i=0;i<7;i++)first.add(spawn(source,List.of(EnemyType.COMMON,EnemyType.COMMON,EnemyType.COMMON)).plan());
        RunSession restored=RunCheckpoint.fromJson(checkpoint).restore(fixture.game.campaignRegion());Arena replay=arena(fixture,restored);late(replay);
        var second=new ArrayList<EncounterDirector.Plan>();
        for(int i=0;i<7;i++)second.add(spawn(replay,List.of(EnemyType.COMMON,EnemyType.COMMON,EnemyType.COMMON)).plan());
        check(first.equals(second),"Room-start JSON reload reproduces the family order, roles, offsets and approach seeds");
        check(!RunCheckpoint.fromJson(checkpoint).state().has("encounterDirector"),"Room-local families need no new checkpoint field");
        Arena demo=arena(fixture,RunSession.demo(Profession.CACADOR));demo.run().advance(20);
        types(demo,List.of(EnemyType.COMMON));set(demo.screen(),"spawnTimer",demo.run().spawnInterval());invoke(demo.screen(),"spawnEnemies",new Class<?>[]{float.class},0f);
        check(field(demo.screen(),"lastEncounterPlan")==null&&!demo.enemies().isEmpty()&&demo.enemies().stream().noneMatch(e->e.isSupport()||e.isController()),"The timed demo retains its original spawn path without campaign families");
    }
    private static void verifyGoalLiveness(Fixture fixture)throws Exception {
        Arena arena=arena(fixture);late(arena);int originalTotal=arena.run().arena().killGoals().values().stream().mapToInt(Integer::intValue).sum();
        for(int wave=0;wave<180&&!arena.run().arenaComplete();wave++){
            Wave generated=spawn(arena,List.of(EnemyType.COMMON,EnemyType.COMMON,EnemyType.COMMON));
            check(generated.created().stream().map(Inimigo::getType).toList().equals(generated.expected()),"Goal assistance survives every composed role");
            for(Inimigo enemy:generated.created()){arena.run().recordKill(enemy.getType(),enemy.getSoulDrop());enemy.dispose();}
            arena.enemies().clear();
        }
        check(arena.run().arenaComplete()&&arena.run().goalsMet()&&originalTotal==78,"Authored roles cannot starve the original 40/30/8 exit goals");
        int before=arena.enemies().size();spawn(arena,List.of(EnemyType.COMMON,EnemyType.COMMON,EnemyType.COMMON));
        check(arena.enemies().size()>before,"Composed normal generation continues after unlocking until the player leaves");
    }
}
