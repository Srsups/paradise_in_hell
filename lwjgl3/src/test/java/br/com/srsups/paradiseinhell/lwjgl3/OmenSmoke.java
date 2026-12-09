package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.JsonValue;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Random;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Live optional-room modifiers and their disclosed UI, without touching player files. */
public final class OmenSmoke {
    private OmenSmoke() {}
    private static final Method SPAWN;
    static {
        try {SPAWN=GameScreen.class.getDeclaredMethod("spawnEnemies",float.class);SPAWN.setAccessible(true);}
        catch(ReflectiveOperationException failure){throw new ExceptionInInitializerError(failure);}
    }
    private static final class Fixture implements AutoCloseable {
        final Main game=new Main(SaveSlots.memory(),AudioSettingsStore.memory(),new RecordedAudio());
        final Input actual=Gdx.input;
        Fixture() {
            game.create();check(game.createCharacter(Profession.CACADOR,GameDifficulty.MEDIUM),"The omen fixture creates an in-memory character");
            String character=game.profiles().profile().characterId();game.profiles().markOpening(character,true);
            game.profiles().setTutorialEnabled(character,false);
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()) {
                case "isKeyJustPressed","isKeyPressed","isButtonPressed","isButtonJustPressed" -> false;
                default -> method.invoke(actual,args);
            });
        }
        RunSession run(RoomOmen ashes,RoomOmen shadows) {
            RunSession original=RunSession.campaign(game.campaignRegion(),Profession.CACADOR);
            original.bindCharacter(game.profiles().profile().characterId());
            JsonValue state=original.checkpointState();
            if(ashes==null)state.remove("omens");
            else {
                state.get("omens").get("cinzas").set(ashes.name());state.get("omens").get("sombras").set(shadows.name());
            }
            // Known base compositions make forecast checks reproducible; the pressage may override them.
            state.get("variations").get("cinzas").set(ArenaVariation.BALANCED.name());
            state.get("variations").get("sombras").set(ArenaVariation.BALANCED.name());
            RunSession run=RunSession.fromCheckpointState(game.campaignRegion(),state);run.bindAttemptSequence(1);return run;
        }
        GameScreen room(RunSession run,float advance)throws Exception {
            if(advance>0)run.advance(advance);
            GameScreen screen=new GameScreen(game,run);game.setScreen(screen);
            Jogador actor=(Jogador)field(screen,"player");((TileMap)field(screen,"map")).gerarAreaInicialSegura(actor.x,actor.y,60);
            ((EnemyNavigation)field(screen,"navigation")).update(.25f,actor.x+8,actor.y+8);
            return screen;
        }
        @Override public void close(){try{game.dispose();}finally{Gdx.input=actual;}}
    }
    public static void verify()throws Exception {
        verifyRouteForecasts();verifyLiveConversions();verifyFirstHorde();verifyRewardAndReportPresentation();
        System.out.println("OMEN_SMOKE_OK: disclosed optional-room forecasts, compact route/reward/report layouts, live flyer/archer limits, unchanged horde timing and legacy rooms");
    }
    private static void complete(RunSession run) {
        for(var goal:run.arena().killGoals().entrySet())while(run.kills(goal.getKey())<goal.getValue())run.recordKill(goal.getKey());
    }
    private static void verifyRouteForecasts()throws Exception {
        try(Fixture fixture=new Fixture()) {
            RoomOmen[] omens={RoomOmen.NINHADA,RoomOmen.PROCISSAO,RoomOmen.VIGILIA};int pairs=0;
            for(RoomOmen ashes:omens)for(RoomOmen shadows:omens)if(ashes!=shadows) {
                RunSession run=fixture.run(ashes,shadows);complete(run);RouteScreen screen=new RouteScreen(fixture.game,run);fixture.game.setScreen(screen);
                for(int[] resolution:new int[][]{{960,540},{800,600}}) {
                    screen.resize(resolution[0],resolution[1]);screen.render(.25f);verifyRouteCopy(screen,run);
                }
                for(String destination:List.of("cinzas","sombras")) {
                    String copy=String.join("\n",RouteScreen.details(run,run.region().arena(destination)));RoomOmen omen=run.omen(destination);
                    check(copy.contains(omen.label)&&copy.contains(omen.description)&&copy.contains(omen.bonusLabel()),
                        "Both optional routes disclose their actual modifier and completion bonus before selection");
                    check(copy.contains(run.waveVariation(destination).label)&&copy.contains(omen.firstHorde().label()),
                        "The forecast uses the effective wave composition and actual first horde");
                }
                check(!String.join("\n",RouteScreen.details(run,run.region().arena("portoes"))).contains("Extra:"),
                    "The direct Guardian route does not advertise an optional-room bonus");
                if(ashes==RoomOmen.NINHADA&&shadows==RoomOmen.PROCISSAO)captureNpcDialogue(screen,"m7-omens-route");
                pairs++;
            }
            check(pairs==6,"Every distinct pair of optional-room omens is inspected");
            RunSession legacy=fixture.run(null,null);complete(legacy);RouteScreen screen=new RouteScreen(fixture.game,legacy);fixture.game.setScreen(screen);
            for(int[] resolution:new int[][]{{960,540},{800,600}}){screen.resize(resolution[0],resolution[1]);screen.render(.25f);verifyRouteCopy(screen,legacy);}
            check(legacy.omen("cinzas")==RoomOmen.NONE&&legacy.omen("sombras")==RoomOmen.NONE,
                "A legacy attempt keeps its original rooms without added modifiers");
        }
    }
    private static void verifyRouteCopy(RouteScreen screen,RunSession run)throws Exception {
        Rectangle[] cards=(Rectangle[])field(screen,"cards");TextureRegion[] previews=(TextureRegion[])field(screen,"previews");
        BitmapFont font=(BitmapFont)field(screen,"font");
        for(int i=0;i<cards.length;i++) {
            Rectangle card=cards[i];float y=screen.textTop();
            check(card.y+card.height-screen.previewHeight()-14-y>=19.9f,"The route forecast starts below its image");
            float target=(card.width-24)/screen.previewHeight();
            check(Math.abs(previews[i].getRegionWidth()/(float)previews[i].getRegionHeight()-target)<.025f,"Route previews retain their cropped aspect ratio");
            List<String> text=RouteScreen.details(run,run.region().arena(run.arena().exits().get(i)));
            check(text.size()==5,"Route cards retain all five information sections");
            for(int section=0;section<text.size();section++) {
                font.getData().setScale(section==0?RouteScreen.TITLE_SCALE:RouteScreen.BODY_SCALE);
                GlyphLayout layout=new GlyphLayout(font,text.get(section),Color.WHITE,card.width-28,Align.left,true);
                check(layout.width<=card.width-28+.1f,"Wrapped omen forecast stays within the route card");
                y-=layout.height+RouteScreen.TEXT_GAP;
            }
            check(y+RouteScreen.TEXT_GAP>card.y+43,"The complete omen forecast clears its route action button: "+run.arena().exits().get(i));
        }
        font.getData().setScale(1);
    }
    @SuppressWarnings("unchecked") private static List<Inimigo> enemies(GameScreen room)throws Exception{return (List<Inimigo>)field(room,"enemies");}
    private static void fixedRoll(GameScreen room,float roll)throws Exception {
        set(field(room,"waves"),"random",new Random(){@Override public float nextFloat(){return roll;}});
    }
    private static void spawn(GameScreen room,RunSession run)throws Exception {
        set(room,"spawnTimer",run.spawnInterval());SPAWN.invoke(room,0f);
    }
    private static void verifyLiveConversions()throws Exception {
        try(Fixture fixture=new Fixture()) {
            RunSession nesting=fixture.run(RoomOmen.NINHADA,RoomOmen.PROCISSAO);complete(nesting);nesting.enterArena("cinzas");
            GameScreen nest=fixture.room(nesting,15);fixedRoll(nest,0);
            // Natural six-card family cycles need more waves than the old per-slot chance.
            // Defeated ground bodies make room while live flyers/archers continue occupying their actual caps.
            for(int wave=0;wave<180;wave++) {
                long before=enemies(nest).stream().filter(Inimigo::isFlyer).count();spawn(nest,nesting);
                long after=enemies(nest).stream().filter(Inimigo::isFlyer).count();
                check(after-before<=RoomOmen.MAX_FLYERS_PER_WAVE,"A normal nesting wave converts at most one common into a flyer");
                check(after<=RoomOmen.MAX_FLYERS,"Normal-wave nesting conversions respect the live flyer limit");
                for(var iterator=enemies(nest).iterator();iterator.hasNext();){
                    Inimigo enemy=iterator.next();if(enemy.isFlyer()||enemy.isArcher())continue;
                    nesting.recordKill(enemy.getType(),enemy.getSoulDrop());iterator.remove();enemy.dispose();
                }
            }
            check(enemies(nest).stream().filter(Inimigo::isFlyer).count()==RoomOmen.MAX_FLYERS,"The actual nesting screen reaches its ten-live-flyer limit");
            check(enemies(nest).stream().filter(Inimigo::isArcher).count()==EnemyWaves.MAX_ARCHERS,"Natural archer families occupy their separate ranged budget alongside capped nesting flyers");
            check(enemies(nest).stream().noneMatch(enemy->enemy.isFlyer()&&enemy.isArcher()),"A common cannot become both a flyer and an archer");

            for(boolean vigilia:new boolean[]{true,false}) {
                RunSession run=vigilia?fixture.run(RoomOmen.PROCISSAO,RoomOmen.VIGILIA):fixture.run(null,null);
                complete(run);run.enterArena("sombras");GameScreen room=fixture.room(run,15);fixedRoll(room,.3f);
                int firstDeckWaves=(vigilia?5:4)*EncounterDirector.WAVES_PER_PACKET,archerFamilies=0;
                for(int wave=0;wave<60;wave++) {
                    long before=enemies(room).stream().filter(Inimigo::isArcher).count();spawn(room,run);
                    long after=enemies(room).stream().filter(Inimigo::isArcher).count();
                    check(after-before<=EnemyWaves.MAX_ARCHERS_PER_WAVE,"Vigil archers preserve the two-per-normal-wave cap");
                    check(after<=EnemyWaves.MAX_ARCHERS,"Vigil archers preserve the six-live-archer cap");
                    var plan=(EncounterDirector.Plan)field(room,"lastEncounterPlan");
                    if(wave<firstDeckWaves&&plan.step()==0&&plan.pattern()==EncounterDirector.Pattern.ARCHERS)archerFamilies++;
                }
                check(enemies(room).stream().filter(Inimigo::isArcher).count()==EnemyWaves.MAX_ARCHERS,
                    "Natural ordinary and Vigil families both respect and can reach the actual six-live-archer cap");
                check(archerFamilies==(vigilia?2:1),"The disclosed Vigil deck has one extra archer family without changing types or ranged caps");
                check(enemies(room).stream().noneMatch(Inimigo::isFlyer),"Vigil and legacy normal waves do not use nesting flyer conversions");
            }
        }
    }
    private static void verifyFirstHorde()throws Exception {
        try(Fixture fixture=new Fixture()) {
            RunSession run=fixture.run(RoomOmen.PROCISSAO,RoomOmen.NINHADA);complete(run);run.enterArena("cinzas");
            check(run.variation()==ArenaVariation.BALANCED&&run.waveVariation()==ArenaVariation.TANK,
                "The procession overrides the effective wave composition without rerolling the saved base variation");
            GameScreen room=fixture.room(run,32);HordeSchedule hordes=(HordeSchedule)field(room,"hordes");
            SPAWN.invoke(room,0f);
            check(hordes.phase()==HordeSchedule.Phase.WARNING&&hordes.kind()==HordeSchedule.Kind.TANK&&enemies(room).isEmpty(),
                "The real procession screen warns about tanks at the unchanged thirty-two-second boundary");
            run.advance(3);SPAWN.invoke(room,0f);
            check(hordes.phase()==HordeSchedule.Phase.HORDE&&!enemies(room).isEmpty()
                &&enemies(room).stream().allMatch(enemy->enemy.getType()==EnemyType.TANK&&!enemy.isFlyer()&&!enemy.isArcher()),
                "The announced first procession horde starts at thirty-five seconds with only tanks");
            run.advance(5);SPAWN.invoke(room,0f);
            check(hordes.phase()==HordeSchedule.Phase.RECOVERY,"The procession retains the five-second horde entrance and recovery window");
        }
    }
    private static void verifyRewardAndReportPresentation()throws Exception {
        try(Fixture fixture=new Fixture()) {
            RunSession run=fixture.run(RoomOmen.NINHADA,RoomOmen.PROCISSAO);complete(run);run.enterArena("cinzas");
            run.player().sofrerDano(25);complete(run);
            ArenaRewardScreen screen=new ArenaRewardScreen(fixture.game,run);fixture.game.setScreen(screen);
            for(int[] resolution:new int[][]{{960,540},{800,600}}) {
                screen.resize(resolution[0],resolution[1]);screen.render(.25f);verifyRecoveryCopy(screen,run);
            }
            check(run.omenBonusDescription(0).equals("+6 Óbolos ao retornar"),"The reward screen's extra uses the actual marginal difficulty-scaled reward");
            captureNpcDialogue(screen,"m7-omens-reward");
            run.claimRecoveryReward(true);run.end();RunReport report=run.report(RunOutcome.ABANDONED,0);
            RunReport.Room ashes=report.rooms().getLast();
            check(ashes.omen()==RoomOmen.NINHADA&&ashes.variation()==run.waveVariation(),"The completed report carries the room's actual modifier and effective composition");
            RunReportScreen summary=new RunReportScreen(fixture.game,report,()->new MenuScreen(fixture.game));set(summary,"page",1);fixture.game.setScreen(summary);
            captureNpcDialogue(summary,"m7-omens-report");

            RunSession shadows=fixture.run(RoomOmen.PROCISSAO,RoomOmen.VIGILIA);complete(shadows);shadows.enterArena("sombras");complete(shadows);
            ArenaRewardScreen boon=new ArenaRewardScreen(fixture.game,shadows);fixture.game.setScreen(boon);boon.render(2);
            BitmapFont font=(BitmapFont)field(boon,"font");font.getData().setScale(.95f);
            String footer="Dádiva extra Rara ou superior. Extra: "+shadows.omenBonusDescription(0);
            check(new GlyphLayout(font,footer).width<=870,"The rare-boon reward and soul bonus fit the existing footer width");font.getData().setScale(1);
            captureNpcDialogue(boon,"m7-omens-boon-reward");
        }
    }
    private static void verifyRecoveryCopy(ArenaRewardScreen screen,RunSession run)throws Exception {
        Rectangle[] cards=(Rectangle[])field(screen,"cards");BitmapFont font=(BitmapFont)field(screen,"font");font.getData().setScale(1);
        for(int i=0;i<cards.length;i++) {
            String text=i==0?"Recupere até 40 de vida para a próxima luta.\nExtra: "+run.omenBonusDescription(0)+"."
                :"Receba "+run.previewChestObols(5+run.omen().bonusObols())+" Óbolos ao retornar.";
            GlyphLayout layout=new GlyphLayout(font,text,Color.WHITE,cards[i].width-36,Align.left,true);
            check(layout.width<=cards[i].width-36+.1f&&cards[i].y+65-layout.height>=cards[i].y+10,
                "Recovery choice and omen bonus stay inside their actual card");
        }
        font.getData().setScale(.9f);
        GlyphLayout notice=new GlyphLayout(font,run.omen().label+": bônus incluído nas escolhas.",Color.WHITE,640,Align.center,true);
        check(296-notice.height>=cards[0].y+cards[0].height,"The omen notice clears the recovery choice cards");font.getData().setScale(1);
        Object safeExit=field(screen,"safeExit");Rectangle button=(Rectangle)field(safeExit,"button");
        for(Rectangle card:cards)check(!button.overlaps(card),"The save-and-exit control remains separate from reward cards");
    }
}
