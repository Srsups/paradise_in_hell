package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Separate synthetic workload and lifecycle test. It is neither a player bot nor a hardware FPS benchmark. */
public final class StabilitySmoke {
    private static Throwable failure;
    private static final float SIMULATED_SECONDS=600,STEP=.05f;
    private static final int CYCLES=10;
    private StabilitySmoke() {}
    private record Resources(int textures,int shaders) {
        static Resources read(){return new Resources(Texture.getNumManagedTextures(),ShaderProgram.getNumManagedShaderPrograms());}
    }
    private static final class Samples {
        final StringBuilder csv=new StringBuilder("phase,cycle,profession,simulated_seconds,update_steps,draw_calls,choice_render_calls,enemies,fast,archers,flyers,xp_sprites,raw_xp,projectiles,damage_numbers,corpses,effect_flashes,effect_echoes,status_targets,allies,audio_voices,cached_tiles,managed_textures,managed_shaders,render_call_cpu_ms,java_heap_used_bytes\r\n");
        int updates,draws,choiceRenders,maxEnemies,maxOrbs,maxTiles;double lastDrawMs=Double.NaN;
        @SuppressWarnings("unchecked") void add(String phase,int cycle,XpCompactionSmoke.Fixture fixture,GameScreen room)throws Exception {
            List<Inimigo> enemies=room==null?List.of():(List<Inimigo>)field(room,"enemies");
            List<OrbeXP> orbs=room==null?List.of():(List<OrbeXP>)field(room,"orbs");
            int fast=(int)enemies.stream().filter(e->e.getType()==EnemyType.FAST).count();
            int archers=(int)enemies.stream().filter(Inimigo::isArcher).count(),flyers=(int)enemies.stream().filter(Inimigo::isFlyer).count();
            int projectiles=room==null?0:((List<?>)field(room,"projectiles")).size();
            int numbers=room==null?0:((List<?>)field(room,"damageNumbers")).size();
            int corpses=room==null?0:((DeathVisuals)field(room,"deaths")).size();
            CombatEffects effects=room==null?null:(CombatEffects)field(room,"effects");
            CombatFeedback feedback=room==null?null:(CombatFeedback)field(room,"feedback");
            int tiles=room==null?0:((TileMap)field(room,"map")).cachedTileCount();
            check(enemies.size()<=160&&fast<=EnemyWaves.MAX_FAST&&archers<=EnemyWaves.MAX_ARCHERS,"Live ordinary and horde spawn caps remain bounded");
            check(corpses<=DeathVisuals.MAX_CORPSES&&tiles<=TileMap.MAX_CACHED_TILES,"Corpse and map caches remain within their declared bounds");
            check(effects==null||effects.flashes().size()<=64&&effects.echoes().size()<=4&&effects.trackedTargets()<=161,"Status/effect collections remain bounded by live targets and effect limits");
            check(feedback==null||feedback.pulses().size()<=CombatFeedback.LIMIT,"Cosmetic feedback remains bounded under repeated hits and pickups");
            check(fixture.run.necromancy().allies().size()<=Necromancy.MAX_ALLIES&&fixture.game.audio().activeVoices()<=GameAudio.MAX_VOICES,"Allies and effect voices retain their limits");
            check(orbs.size()<4096,"The controlled repeated-cell XP load cannot grow into an unbounded sprite backlog");
            maxEnemies=Math.max(maxEnemies,enemies.size());maxOrbs=Math.max(maxOrbs,orbs.size());maxTiles=Math.max(maxTiles,tiles);
            Resources resources=Resources.read();
            row(csv,phase,cycle,room==null?"":((PlayerState)field(room,"stats")).getProfession().name(),fixture.run.progress().elapsed(),
                updates,draws,choiceRenders,enemies.size(),fast,archers,flyers,orbs.size(),XpCompactionSmoke.xp(orbs),projectiles,numbers,corpses,
                effects==null?0:effects.flashes().size(),effects==null?0:effects.echoes().size(),effects==null?0:effects.trackedTargets(),
                fixture.run.necromancy().allies().size(),fixture.game.audio().activeVoices(),tiles,resources.textures(),resources.shaders(),
                Double.isNaN(lastDrawMs)?"":String.format(Locale.ROOT,"%.6f",lastDrawMs),Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory());
            lastDrawMs=Double.NaN;
        }
        void draw(XpCompactionSmoke.Fixture fixture)throws Exception {
            long before=System.nanoTime();XpCompactionSmoke.DRAW.invoke(fixture.room);lastDrawMs=(System.nanoTime()-before)/1_000_000d;draws++;
        }
    }
    public static void main(String[] args)throws Exception {
        if(StartupHelper.startNewJvmIfRequired())return;
        if(args.length>1)throw new IllegalArgumentException("Expected an optional output directory");
        Path directory=Path.of(args.length==0?"build/stability":args[0]).toAbsolutePath();
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(960,540);config.setInitialVisible(false);config.disableAudio(true);config.useVsync(false);config.setForegroundFPS(60);
        new Lwjgl3Application(new Main(SaveSlots.memory(),AudioSettingsStore.memory(),new RecordedAudio()) {
            @Override public void render(){
                try{verify(directory);}catch(Throwable problem){failure=problem;}finally{Gdx.app.exit();}
            }
        },config);
        if(failure!=null)throw new AssertionError("Synthetic stability check failed",failure);
    }
    private static RegionDefinition region(){
        return new RegionDefinition("stability-fixture","Carga sintética","load",List.of(
            new ArenaDefinition("load","Carga controlada","",ArenaDefinition.Kind.COMBAT,0,
                Map.of(EnemyType.COMMON,1_000_000,EnemyType.FAST,1_000_000,EnemyType.TANK,1_000_000),List.of("boss")),
            new ArenaDefinition("boss","Chefe de teste","",ArenaDefinition.Kind.BOSS_ROOM,0,Map.of(),List.of())));
    }
    @SuppressWarnings("unchecked") private static void seed(XpCompactionSmoke.Fixture fixture)throws Exception {
        set(fixture.room,"hordes",new HordeSchedule(0x5EED));
        ((Random)field(field(fixture.room,"waves"),"random")).setSeed(0x5EED);
        Field source=EnemySpawner.class.getDeclaredField("RANDOM");source.setAccessible(true);((Random)source.get(null)).setSeed(0x5EED);
        ((Map<String,ArenaVariation>)field(fixture.run,"variations")).replaceAll((id,variation)->ArenaVariation.BALANCED);
        TileMap map=(TileMap)field(fixture.room,"map");set(map,"seed",0x5EEDL);map.gerarAreaInicialSegura(fixture.player.x,fixture.player.y,64);
        Texture atlas=(Texture)field(fixture.room,"atlas");
        for(int i=0;i<160;i++){
            Inimigo enemy=new Inimigo(fixture.player.x+120+(i%16)*12,fixture.player.y-70+(i/16)*14,atlas,fixture.game.visuals());
            enemy.configurarTipo(i%12==0?EnemyType.FAST:i%5==0?EnemyType.TANK:EnemyType.COMMON);
            if(i>0&&i%29==0)enemy.configureArcher();else if(i%23==0)enemy.configureFlyer();
            enemy.applyDifficulty(fixture.run.enemyDifficulty());fixture.enemies.add(enemy);
        }
    }
    private static void verify(Path directory)throws Exception {
        Files.createDirectories(directory);Samples samples=new Samples();Resources outer=Resources.read();
        long started=System.nanoTime();String summary;
        try(XpCompactionSmoke.Fixture fixture=new XpCompactionSmoke.Fixture(Profession.NECROMANTE,region())){
            seed(fixture);fixture.run.applyUpgrade(Upgrade.CHOQUE);fixture.run.applyUpgrade(Upgrade.QUEIMADURA);fixture.run.applyUpgrade(Upgrade.IMPACTO);
            fixture.attack=true;samples.draw(fixture);samples.add("load-start",0,fixture,fixture.room);
            int nextSample=20,nextProgress=1200;
            while(fixture.run.progress().elapsed()<SIMULATED_SECONDS){
                check(samples.updates<13000,"The bounded synthetic fixture must advance its simulated clock");
                resolveChoices(fixture,samples);
                finishScheduledArrival(fixture);
                if(samples.updates>0&&samples.updates%200==0){
                    for(int i=0;i<Math.min(40,fixture.enemies.size());i++){
                        Inimigo enemy=fixture.enemies.get(i);enemy.x=fixture.player.x+200+(i%4)*8;enemy.y=fixture.player.y+32+(i%3)*8;enemy.hurt(Float.MAX_VALUE);
                    }
                }
                if(samples.updates>0&&samples.updates%1200==0){
                    fixture.player.x+=64;fixture.player.y+=32;
                    ((TileMap)field(fixture.room,"map")).gerarAreaInicialSegura(fixture.player.x,fixture.player.y,64);
                }
                fixture.farCluster(4,1);set(fixture.run.player(),"protecaoRessurreicao",2f);
                float delta=Math.min(STEP,SIMULATED_SECONDS-fixture.run.progress().elapsed());
                fixture.game.audio().advance(delta);XpCompactionSmoke.UPDATE.invoke(fixture.room,delta);samples.updates++;
                finishScheduledArrival(fixture);
                check(fixture.game.getScreen()==fixture.room,"The protected workload remains in its live campaign arena");
                if(samples.updates%40==0)samples.draw(fixture);
                if(samples.updates>=nextSample){samples.add("load-sample",0,fixture,fixture.room);nextSample+=20;}
                if(samples.updates>=nextProgress){System.out.println("STABILITY_PROGRESS: simulated="+fixture.run.progress().elapsed()+"s, updateSteps="+samples.updates);nextProgress+=1200;}
            }
            resolveChoices(fixture,samples);samples.draw(fixture);samples.add("load-end",0,fixture,fixture.room);
            check(Math.abs(fixture.run.progress().elapsed()-SIMULATED_SECONDS)<.001f&&samples.maxEnemies==160,
                "The workload exercises a full ten simulated minutes and the real simultaneous enemy cap");
            GameScreen old=fixture.room;TileMap oldMap=(TileMap)field(old,"map");
            fixture.attack=false;fixture.game.setScreen(new MenuScreen(fixture.game,true));fixture.game.getScreen().render(0);
            check((boolean)field(old,"disposed")&&fixture.enemies.isEmpty()&&fixture.orbs.isEmpty()&&oldMap.cachedTileCount()==0,
                "Leaving the sustained arena disposes its world and clears entities, drops and map tiles");
            check(((List<?>)field(old,"projectiles")).isEmpty()&&((CombatEffects)field(old,"effects")).trackedTargets()==0,
                "Arena disposal also clears projectiles and retained status targets");
            fixture.game.visuals().expanded().region(DialoguePortrait.GUARDIAN.regionName());
            cycle(fixture,Profession.CACADOR);Resources warm=Resources.read();String profiles=profiles(fixture.game),shared=fixture.game.shared().progress().toJson();
            samples.add("warm-menu",0,fixture,null);
            for(int cycle=1;cycle<=CYCLES;cycle++){
                Profession profession=Profession.values()[(cycle-1)%Profession.values().length];cycle(fixture,profession);
                check(Resources.read().equals(warm),"Managed texture/shader counts return to the warmed menu baseline after each lifecycle cycle");
                check(profiles.equals(profiles(fixture.game))&&shared.equals(fixture.game.shared().progress().toJson()),
                    "Preview/menu navigation changes no profile, checkpoint, currency or shared reward");
                samples.add("cycle-menu",cycle,fixture,null);
                System.out.println("STABILITY_CYCLE_OK: "+cycle+"/"+CYCLES+", profession="+profession.name()+", textures="+warm.textures()+", shaders="+warm.shaders());
            }
            summary="Simulated campaign time: "+fixture.run.progress().elapsed()+" seconds.\nNonzero production update steps: "+samples.updates
                +".\nExplicit gameplay draw calls: "+samples.draws+".\nAutomated choice render calls: "+samples.choiceRenders
                +".\nLifecycle cycles after one warmup: "+CYCLES+".\nPeak enemy count: "+samples.maxEnemies
                +".\nPeak sampled XP sprites: "+samples.maxOrbs+".\nPeak sampled cached tiles: "+samples.maxTiles+".\n";
        } finally {Files.writeString(directory.resolve("samples.csv"),samples.csv,StandardCharsets.UTF_8);}
        check(Resources.read().equals(outer),"Closing the fixture releases its shared atlas and every managed texture/shader it created");
        String environment="OS: "+System.getProperty("os.name")+" "+System.getProperty("os.version")+" / "+System.getProperty("os.arch")
            +"\nJava: "+System.getProperty("java.runtime.version")+"\nOpenGL renderer: "+Gdx.gl.glGetString(GL20.GL_RENDERER)
            +"\nOpenGL version: "+Gdx.gl.glGetString(GL20.GL_VERSION)+"\n";
        String notes="# Synthetic stability workload\n\n"+summary+"\nWall execution time: "+String.format(Locale.ROOT,"%.3f",(System.nanoTime()-started)/1e9)+" seconds.\n\n"
            +"## Scope and controls\n\nA hidden OpenGL window runs the real GameScreen update/draw paths. The fixture starts with 160 enemies, "
            +"uses fixed horde/wave/spawner seeds and balanced composition, keeps its actor invulnerable, injects four one-XP drops per update, "
            +"and relocates/defeats up to 40 enemies every ten simulated seconds. Ordinary spawning, navigation, arrows, effects, allies, pickup "
            +"and XP compaction still execute. The actor moves by fixture-controlled jumps every sixty seconds. Boon choices select their first card "
            +"through the normal protected UI. These are synthetic load controls, not representative player tactics or evidence of class balance.\n\n"
            +"The update loop uses nonzero steps <=0.05 seconds; drawing occurs every forty steps and at the boundaries. Choice render calls are "
            +"counted separately and do not advance the combat clock. A scheduled Carrasco announcement is explicitly completed through its real skip-to-landing "
            +"render path before further production updates; its presentation calls are outside the sampled gameplay draw measurements. "
            +"Lifecycle cycles create/dispose an arena, boss combat, Guardian preview "
            +"and opening before returning to a fresh menu. All personal/shared/settings/audio data stay in memory; no real saves are read or written.\n\n"
            +"## Measurements\n\nEach CSV row is a sampled instant, not a per-frame event log. render_call_cpu_ms measures only the explicit Java draw call "
            +"and driver work; an empty value means no new measured draw since the last sample. It excludes buffer swaps, presentation and VSync. "
            +"It is not FPS, GPU timing or a hardware pass threshold. java_heap_used_bytes is a raw Runtime heap observation with no forced GC; "
            +"it does not measure native memory, VRAM or prove a leak. Managed texture/shader counts are asserted only at equivalent warmed menu points. "
            +"No total XP-sprite cap is claimed: this workload intentionally repeats nearby cells to verify compaction; sparse or protected drops may remain separate.\n\n"
            +"## Environment\n\n```text\n"+environment+"```\n\nSTABILITY_SMOKE_OK\n";
        Files.writeString(directory.resolve("README.md"),notes,StandardCharsets.UTF_8);
        System.out.println("STABILITY_SMOKE_OK: 600 simulated seconds, bounded live workload, exact disposal, warmed graphics counts and "+CYCLES+" lifecycle cycles; artifacts="+directory);
    }
    private static void resolveChoices(XpCompactionSmoke.Fixture fixture,Samples samples)throws Exception {
        boolean attacking=fixture.attack;fixture.attack=false;
        try {
            for(int count=0;field(fixture.room,"state").toString().equals("LEVEL_UP");count++){
                check(count<50,"The synthetic XP choice queue must finish");press(fixture.room,com.badlogic.gdx.Input.Keys.NUM_1);samples.choiceRenders+=2;
            }
        } finally {fixture.attack=attacking;}
        check(field(fixture.room,"state").toString().equals("PLAYING"),"Production updates run only while the fixture is actively playing");
    }
    private static void finishScheduledArrival(XpCompactionSmoke.Fixture fixture)throws Exception {
        if(field(fixture.room,"arrival")==null)return;
        boolean attacking=fixture.attack;fixture.attack=false;
        try{completeCarrascoArrival(fixture.room);}finally{fixture.attack=attacking;}
    }
    private static void cycle(XpCompactionSmoke.Fixture fixture,Profession profession)throws Exception {
        RunSession arena=RunSession.campaign(fixture.game.campaignRegion(),profession);
        GameScreen room=new GameScreen(fixture.game,arena);fixture.game.setScreen(room);room.render(.05f);
        fixture.game.setScreen(new MenuScreen(fixture.game,true));check((boolean)field(room,"disposed"),"Every cycle releases its arena");
        RunSession fight=RunSession.campaign(fixture.game.campaignRegion(),profession);meetGoals(fight);fight.enterArena("portoes");legacyBossFixture(fight);
        BossRoomScreen boss=new BossRoomScreen(fixture.game,fight);fixture.game.setScreen(boss);set(fight.player(),"protecaoRessurreicao",2f);boss.render(.05f);
        check(((BossEncounter)field(boss,"boss")).shots().size()<=BossEncounter.MAX_SHOTS,"The boss hazard fan retains its cap");
        fixture.game.openGuardianPreview(()->new MenuScreen(fixture.game,true));check((boolean)field(boss,"disposed"),"Preview transition releases the previous boss arena");
        BossRoomScreen preview=(BossRoomScreen)fixture.game.getScreen();CutsceneDirector scene=(CutsceneDirector)field(preview,"intro");scene.advance(2);preview.render(0);
        fixture.game.setScreen(new MenuScreen(fixture.game,true));check((boolean)field(preview,"disposed")&&scene.cancelled(),"Closing the preview cancels its director and releases its resources");
        fixture.game.openOpening(()->new MenuScreen(fixture.game,true),false);Screen opening=fixture.game.getScreen();opening.render(.05f);
        fixture.game.setScreen(new MenuScreen(fixture.game,true));fixture.game.getScreen().render(0);
        check((boolean)field(opening,"disposed"),"The opening's own atlas is released on interrupted replay");
    }
    private static String profiles(Main game){StringBuilder value=new StringBuilder();for(int i=0;i<SaveSlots.COUNT;i++)value.append(game.profileAt(i).profile().toJson());return value.toString();}
    private static void row(StringBuilder out,Object... values){
        for(int i=0;i<values.length;i++){if(i>0)out.append(',');out.append('"').append(String.valueOf(values[i]).replace("\"","\"\"")).append('"');}
        out.append("\r\n");
    }
}
