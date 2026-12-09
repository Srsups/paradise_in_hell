package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.utils.JsonValue;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Whole campaign UI/transaction journeys with explicit synthetic combat and JSON-only memory stores. */
public final class CampaignJourneySmoke {
    private CampaignJourneySmoke() {}

    private record Scenario(String name,Profession profession,GameDifficulty difficulty,String optional,
                            boolean forge,boolean victory,boolean naturalIntro) {}
    private static final class Personal implements ProfileStore {
        String saved=new CampaignProfile().toJson();
        int writes;
        @Override public CampaignProfile load(){return CampaignProfile.fromJson(saved);}
        @Override public void save(CampaignProfile profile){saved=profile.toJson();writes++;}
    }
    private static final class Global implements SharedProgressStore {
        String saved=new SharedProgress().toJson();
        @Override public SharedProgress load(){return SharedProgress.fromJson(saved);}
        @Override public void save(SharedProgress progress){saved=progress.toJson();}
    }
    private static final class Fixture implements AutoCloseable {
        final Input actual=Gdx.input;
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>();
        final Personal[] personal=new Personal[SaveSlots.COUNT];
        final Global global=new Global();
        final SaveSlots saves;
        final String[] untouched=new String[SaveSlots.COUNT];
        Main game;
        Fixture() {
            for(int i=0;i<personal.length;i++){personal[i]=new Personal();untouched[i]=personal[i].saved;}
            saves=new SaveSlots(global,personal);
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()) {
                case "isKeyPressed" -> held.contains((int)args[0]);
                case "isKeyJustPressed" -> pressed.contains((int)args[0]);
                case "isButtonPressed","isButtonJustPressed" -> false;
                case "getX" -> Gdx.graphics.getWidth()/2;
                case "getY" -> Gdx.graphics.getHeight()/2;
                default -> method.invoke(actual,args);
            });
            try{open();}catch(Exception|Error failure){if(game!=null)game.dispose();Gdx.input=actual;throw failure;}
        }
        void open(){game=new Main(saves,AudioSettingsStore.memory(),new RecordedAudio());game.create();}
        void reload(){held.clear();pressed.clear();game.dispose();open();}
        void quiet(float delta){held.clear();pressed.clear();game.getScreen().render(delta);}
        void tap(int key){
            held.clear();pressed.clear();held.add(key);pressed.add(key);game.getScreen().render(.01f);
            quiet(0);
        }
        void key(int key){quiet(.51f);tap(key);}
        void waitSeconds(float seconds){for(int i=0;i<(int)Math.ceil(seconds/.05f);i++)quiet(.05f);}
        RunSession run()throws Exception{return (RunSession)field(game.getScreen(),"session");}
        void resume(Class<? extends Screen> expected){
            game.enterCampaign();check(game.getScreen() instanceof ResumeRunScreen,"A recreated Main offers its durable campaign checkpoint");
            key(Input.Keys.ENTER);check(expected.isInstance(game.getScreen()),"The journey resumes "+expected.getSimpleName());
        }
        void othersUnchanged(){
            for(int i=1;i<personal.length;i++)check(personal[i].writes==0&&personal[i].saved.equals(untouched[i]),
                "Campaign journey never writes or changes the other seven slots");
        }
        @Override public void close(){try{if(game!=null)game.dispose();}finally{Gdx.input=actual;}}
    }

    public static void verify()throws Exception {
        Path directory=Path.of("build","campaign-journey");Files.createDirectories(directory);
        StringBuilder rows=new StringBuilder("scenario,profession,difficulty,route,outcome,rooms,sequence,kills,obols,souls,initial_weapon,final_weapon,next_weapon,next_sequence\r\n");
        List<Scenario> scenarios=List.of(
            new Scenario("direct",Profession.CACADOR,GameDifficulty.MEDIUM,null,false,true,true),
            new Scenario("ashes-forged",Profession.GUERREIRO,GameDifficulty.HARD,"cinzas",true,true,false),
            new Scenario("shadows",Profession.FEITICEIRA,GameDifficulty.EASY,"sombras",false,true,false),
            new Scenario("death-forged",Profession.SACERDOTE,GameDifficulty.MEDIUM,"sombras",true,false,false));
        try {
            for(Scenario scenario:scenarios)journey(scenario,rows);
        } finally {Files.writeString(directory.resolve("journeys.csv"),rows,StandardCharsets.UTF_8);}
        Files.writeString(directory.resolve("README.md"),"""
            # Synthetic campaign journeys

            Four real OpenGL/UI journeys: Caçador/Medium/direct victory, Guerreiro/Hard/Cinzas victory,
            Feiticeira/Easy/Sombras victory and Sacerdote/Medium/death after forging and entering Sombras.
            Every scenario creates an empty memory save, chooses a character through Main.createCharacter,
            acknowledges the existing opening and disables tutorials through ProfileService, grants Caronte's
            documented five coins through the conversation API, and buys one Strength rank through the shop service.

            Main.startCampaign creates sequence 1 and its actual initial checkpoint. Combat is synthetic:
            goal kills are supplied through RunSession.recordKill, one temporary Strength boon is applied directly,
            and timers may advance through RunSession.advance. Forge cases force a scheduled blacksmith and a
            deterministic material RNG state, mark one mini-boss defeat in the model, collect its material through
            ProfileService, and buy the permanent upgrade using the real BlacksmithScreen key action.
            No artificial progression is written to a real profile or AppData.

            Arena exits use the actual interact input, route choices, recovery/boon rewards, F5 save-and-exit,
            recreated Main/services with JSON reload, ResumeRunScreen, automatic boss introduction and durable
            introduction acknowledgement. The direct case completes the authored dialogue through actual inputs;
            the other victories use the protected skip-confirmation UI. The boss receives synthetic lethal damage,
            or the living actor receives synthetic lethal damage in the death case. Real screen update, death pose,
            settlement, epilogue reading, result/report/export and refuge paths then execute.

            Assertions cover attempt/character/context identity, health/build/reward preservation at checkpoint,
            all room IDs, exact personal/shared credits once, consumed sequences and cleared receipts/checkpoints,
            JSON-reloaded results, permanent altar/forging, reset temporary boons and a fresh sequence 2.
            Other seven save slots stay unchanged. CSV values describe these controlled fixtures only.
            This is flow/transaction coverage, not human play, combat AI, difficulty balance, FPS or hardware certification.

            CAMPAIGN_JOURNEY_SMOKE_OK
            """,StandardCharsets.UTF_8);
        System.out.println("CAMPAIGN_JOURNEY_SMOKE_OK: three complete campaign victories, two optional rewards, JSON checkpoint resume, authored/skip boss introduction, permanent forge through victory/death, exact settlement and fresh attempts; artifacts="+directory);
    }

    private static void journey(Scenario scenario,StringBuilder rows)throws Exception {
        try(Fixture fixture=new Fixture()) {
            Main game=fixture.game;
            check(!game.profiles().profile().professionChosen(),"The journey begins with an empty slot");
            check(game.createCharacter(scenario.profession(),scenario.difficulty()),"The real creation API commits profession and difficulty together");
            String character=game.profiles().profile().characterId();
            check(game.profiles().markOpening(character,true)&&game.profiles().setTutorialEnabled(character,false),"Fixture acknowledges opening/tutorial setup through profile APIs");
            check(game.profiles().finishConversation(CampaignProfile.Event.CARONTE_MET)
                &&game.profiles().buy(PermanentAttribute.STRENGTH),"Caronte's five coins pay for the first real permanent Strength purchase");
            PermanentBonuses altar=game.profiles().profile().bonuses();
            check(altar.strength()==1&&game.profiles().profile().obols()==0,"Only the documented starting gift funds fixture progression");
            game.enterCampaign();check(game.getScreen() instanceof RefugeScreen,"A newly prepared character reaches the refuge");
            fixture.key(Input.Keys.ENTER);
            check(game.getScreen() instanceof GameScreen,"The refuge's real departure input starts combat");
            RunSession run=fixture.run();String runId=run.id();RunContext initial=run.context();
            check(run.attemptSequence()==1&&game.profiles().profile().checkpoint().stage()==RunCheckpoint.Stage.ROOM_START
                &&initial!=null&&initial.initialBonuses().equals(altar)&&initial.initialRarity()==WeaponRarity.COMMON,
                "Main.startCampaign durably creates sequence 1 with actual altar/weapon context");
            int initialObols=game.profiles().profile().obols(),initialSouls=game.shared().progress().souls();
            run.applyUpgrade(Upgrade.FORCA); // Explicit test build; combat performance is outside this journey's scope.
            configureEncounters(run,scenario.forge());
            if(scenario.forge())earnForgeMaterial(game,run);
            completeAndExit(fixture,run);
            if(scenario.forge()) {
                check(game.getScreen() instanceof BlacksmithScreen,"The controlled rare encounter opens its real forge UI");
                fixture.key(Input.Keys.NUM_1);
                check(run.player().getWeaponRarity()==WeaponRarity.RARE&&game.profiles().profile().weaponRarity()==WeaponRarity.RARE
                    &&game.profiles().profile().forgeMaterials()==0&&run.context().equals(initial),
                    "Real forging consumes one material, persists Rare and preserves the Common starting context");
                fixture.key(Input.Keys.ENTER);
            }
            check(game.getScreen() instanceof RouteScreen,"Completion and encounters converge on the route UI");
            if(scenario.optional()!=null) {
                chooseRoute(fixture,run,scenario.optional());
                if(!scenario.victory()) {finishDeath(fixture,run);}
                else {
                    configureEncounters(run,false);
                    if(scenario.optional().equals("cinzas"))run.player().sofrerDano(30);
                    completeAndExit(fixture,run);
                    check(game.getScreen() instanceof ArenaRewardScreen,"Optional completion offers its actual safe reward screen");
                    fixture.quiet(1.6f);fixture.tap(Input.Keys.NUM_1);
                    check(!run.canClaimArenaReward()&&game.getScreen() instanceof RouteScreen,"An actual protected input claims the optional reward once");
                }
            }
            if(scenario.victory()) {
                float health=run.player().getVida();int boon=run.rank(Upgrade.FORCA),earned=run.earnedObols();
                fixture.key(Input.Keys.F5);
                check(game.getScreen() instanceof MenuScreen,"F5 saves and exits the real route without settling");
                fixture.reload();game=fixture.game;fixture.resume(RouteScreen.class);run=fixture.run();
                check(run.id().equals(runId)&&run.characterId().equals(character)&&run.attemptSequence()==1&&run.context().equals(initial)
                    &&run.player().getVida()==health&&run.rank(Upgrade.FORCA)==boon&&run.earnedObols()==earned,
                    "JSON recreation preserves the same attempt, context, health, build and pending currency");
                chooseRoute(fixture,run,"portoes");
                BossRoomScreen room=(BossRoomScreen)game.getScreen();
                check(room.sceneMode()==BossRoomScreen.SceneMode.CUTSCENE&&run.guardianIntroState()==RunSceneState.PENDING,
                    "A completed live journey enters its automatic pending guardian introduction");
                finishIntro(fixture,scenario.naturalIntro());
                check(game.profiles().profile().checkpoint().restore(game.campaignRegion()).guardianIntroState()==run.guardianIntroState(),
                    "The introduction acknowledgement is durable before combat is released");
                BossEncounter boss=(BossEncounter)field(room,"boss");
                boss.hurt(boss.health());fixture.quiet(0);
                check(game.getScreen() instanceof RunEndingScreen&&run.bossDefeated(),"Synthetic lethal boss damage goes through real update, victory and final pose");
            }
            RunOutcome outcome=scenario.victory()?RunOutcome.VICTORY:RunOutcome.DEATH;
            int expectedObols=initialObols+run.earnedObols(),expectedSouls=initialSouls+run.earnedSouls();
            verifySettled(game,run,outcome,expectedObols,expectedSouls);
            RunReport report=game.latestReport();
            check(report.context().equals(initial)&&report.boons().get(Upgrade.FORCA)>=1
                &&report.rooms().stream().map(RunReport.Room::id).toList().equals(expectedRooms(scenario)),
                "The terminal report retains its complete actual room path, temporary build and immutable starting context");
            fixture.waitSeconds(1.5f);
            if(scenario.victory()) {
                check(game.getScreen() instanceof UnderworldEndingScreen&&game.hasUnderworldEpilogue(),"The first settled victory reaches its earned Centelha story");
                fixture.quiet(1.6f);
                for(int i=0;i<UnderworldStory.lines().size()*2+2&&game.getScreen() instanceof UnderworldEndingScreen;i++)fixture.tap(Input.Keys.ENTER);
                check(game.profiles().profile().has(CampaignProfile.Event.UNDERWORLD_EPILOGUE_READ),"Actual dialogue inputs durably complete the earned epilogue");
            }
            check(game.getScreen() instanceof GameOverScreen,"The final presentation reaches the real result screen");
            fixture.key(Input.Keys.R);
            check(game.getScreen() instanceof RunReportScreen,"The result opens its detailed report");
            fixture.key(Input.Keys.E);check(game.reportExports().error().isEmpty()&&!game.reportExports().directory().isBlank(),
                "The journey's report exports only to its injected memory store");
            fixture.key(Input.Keys.ESCAPE);fixture.key(Input.Keys.ENTER);
            check(game.getScreen() instanceof RefugeScreen,"The result returns to the refuge through its actual input");
            verifySettled(game,run,outcome,expectedObols,expectedSouls);
            game.finishRun(run,outcome); // Repeat a terminal callback after presentation; no extra credit is permitted.
            verifySettled(game,run,outcome,expectedObols,expectedSouls);
            fixture.reload();game=fixture.game;game.enterCampaign();
            check(game.getScreen() instanceof RefugeScreen,"Recreated services offer the refuge rather than the consumed checkpoint");
            verifySettled(game,run,outcome,expectedObols,expectedSouls);
            check(game.profiles().profile().bonuses().equals(altar)&&game.profiles().profile().profession()==scenario.profession()
                &&game.profiles().profile().difficulty()==scenario.difficulty(),"Permanent altar, profession and difficulty survive the entire return/reload");
            fixture.key(Input.Keys.ENTER);RunSession next=fixture.run();
            WeaponRarity expectedRarity=scenario.forge()?WeaponRarity.RARE:WeaponRarity.COMMON;
            check(!next.id().equals(runId)&&next.characterId().equals(character)&&next.attemptSequence()==2
                &&next.player().getProfession()==scenario.profession()&&next.difficulty()==scenario.difficulty()
                &&next.context()!=null&&next.context().initialBonuses().equals(altar)&&next.context().initialRarity()==expectedRarity
                &&next.player().getWeaponRarity()==expectedRarity&&next.player().getNivel()==1&&next.player().getXpAtual()==0,
                "A fresh sequence 2 preserves permanent progression and starts a new healthy level-one character");
            for(Upgrade upgrade:Upgrade.values())check(next.rank(upgrade)==0,"Temporary boon ranks reset for the next actual attempt");
            check(next.player().getVida()==next.player().getVidaMaxima(),"The fresh attempt restores its class-based maximum health");
            if(scenario.forge())check(next.encounters().materialChance()==0&&game.profiles().profile().forgeMaterials()==0,
                "Spending the permanent forge material does not rearm its per-region drop eligibility on the next attempt");
            check(game.shared().progress().history().size()==1&&game.profiles().profile().attempts()==1,
                "Starting another attempt does not settle or duplicate the completed one");
            fixture.othersUnchanged();
            rows.append(scenario.name()).append(',').append(scenario.profession()).append(',').append(scenario.difficulty()).append(',')
                .append(scenario.optional()==null?"direct":scenario.optional()).append(',').append(outcome).append(',')
                .append(report.rooms().size()).append(",1,").append(report.kills()).append(',').append(report.obols()).append(',')
                .append(report.souls()).append(',').append(initial.initialRarity()).append(',').append(report.rarity()).append(',')
                .append(next.player().getWeaponRarity()).append(",2\r\n");
        }
    }

    private static void configureEncounters(RunSession run,boolean smith) {
        JsonValue state=run.encounters().checkpointState();
        state.get("blacksmithScheduled").set(smith);state.get("blacksmithVisited").set(false);state.get("blacksmithOpen").set(false);
        state.get("farmerRolled").set(true);state.get("farmerScheduled").set(false);
        state.get("farmerVisited").set(false);state.get("farmerOpen").set(false);
        run.encounters().restoreCheckpointState(state);
    }
    private static void earnForgeMaterial(Main game,RunSession run) {
        long seed=0;for(;seed<100_000;seed++)if(new RunRandom(seed).nextFloat()<RunEncounters.MATERIAL_CHANCE)break;
        check(seed<100_000,"A deterministic fixture seed provides its synthetic mini-boss material drop");
        JsonValue state=run.encounters().checkpointState();state.get("random").get("state").set(new RunRandom(seed).state(),null);
        run.encounters().restoreCheckpointState(state);run.advance(RunEncounters.MINI_BOSS_TIME);run.markMiniBossSpawned();
        check(run.recordMiniBossDefeat()&&game.profiles().collectForgeMaterials(run)==1,"The scripted mini-boss supplies exactly one material through the real persistent collection API");
    }
    private static void completeAndExit(Fixture fixture,RunSession run) {
        for(var goal:run.arena().killGoals().entrySet())while(run.kills(goal.getKey())<goal.getValue())run.recordKill(goal.getKey());
        check(run.arenaComplete(),"Scripted model kills satisfy all three real arena quotas");
        fixture.tap(Input.Keys.E);
    }
    private static void chooseRoute(Fixture fixture,RunSession run,String destination) {
        check(fixture.game.getScreen() instanceof RouteScreen,"The real route menu is available for "+destination);
        int index=run.arena().exits().indexOf(destination);check(index>=0,"The selected destination is an authored exit");
        fixture.key(Input.Keys.NUM_1+index);
        if(fixture.game.getScreen() instanceof PactScreen){
            fixture.waitSeconds(1.7f);fixture.key(Input.Keys.ESCAPE);
            check(fixture.game.getScreen() instanceof RouteScreen,"The existing journey explicitly refuses the voluntary pact and keeps its ordinary route");
            fixture.key(Input.Keys.NUM_1+index);
        }
        check(run.arena().id().equals(destination),"Route input enters the authored destination "+destination);
    }
    private static void finishIntro(Fixture fixture,boolean natural)throws Exception {
        BossRoomScreen room=(BossRoomScreen)fixture.game.getScreen();float before=fixture.run().progress().elapsed();
        if(natural) {
            for(int i=0;i<2_000&&room.sceneMode()==BossRoomScreen.SceneMode.CUTSCENE;i++) {
                fixture.quiet(.05f);CutsceneDirector intro=(CutsceneDirector)field(room,"intro");
                if(intro.dialogue()!=null&&intro.canAccept())fixture.tap(Input.Keys.ENTER);
            }
        } else {
            fixture.waitSeconds(.3f);fixture.tap(Input.Keys.ESCAPE);fixture.waitSeconds(.3f);fixture.tap(Input.Keys.ENTER);
        }
        check(room.sceneMode()==BossRoomScreen.SceneMode.COMBAT&&fixture.run().progress().elapsed()==before,
            "Authored/skip scene inputs persist their result and release combat without advancing the attempt clock");
        fixture.waitSeconds(.3f);
    }
    private static void finishDeath(Fixture fixture,RunSession run) {
        check(fixture.game.getScreen() instanceof GameScreen,"The controlled death occurs in a real optional combat room");
        run.player().sofrerDano(100_000);fixture.quiet(0);
        check(fixture.game.getScreen() instanceof RunEndingScreen&&!run.bossDefeated(),"Synthetic lethal player damage goes through actual death update and final pose");
    }
    private static void verifySettled(Main game,RunSession run,RunOutcome outcome,int expectedObols,int expectedSouls) {
        CampaignProfile profile=game.profiles().profile();SharedProgress shared=game.shared().progress();
        check(profile.obols()==expectedObols&&shared.souls()==expectedSouls&&profile.attempts()==1
            &&profile.victories()==(outcome==RunOutcome.VICTORY?1:0)&&profile.deaths()==(outcome==RunOutcome.DEATH?1:0),
            "The whole journey credits exact personal/shared rewards and its return counter only once");
        check(profile.checkpoint()==null&&profile.pendingSettlement()==null&&profile.lastSettledSequence()==1
            &&shared.highestCompletedSequence(run.characterId())==1&&shared.history().size()==1
            &&shared.history().getFirst().id().equals(run.id())&&shared.history().getFirst().outcome()==outcome,
            "Both JSON stores consume sequence 1, clear checkpoint/receipt and retain exactly one matching terminal report");
        check(game.profiles().error().isEmpty()&&game.shared().error().isEmpty(),"No fixture persistence failure is silently ignored");
    }
    private static List<String> expectedRooms(Scenario scenario) {
        List<String> rooms=new ArrayList<>();rooms.add("estige");
        if(scenario.optional()!=null)rooms.add(scenario.optional());if(scenario.victory())rooms.add("portoes");return rooms;
    }
}
