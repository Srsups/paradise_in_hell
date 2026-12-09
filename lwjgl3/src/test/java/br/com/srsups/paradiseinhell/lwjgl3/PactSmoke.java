package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Real optional-route decisions and JSON reloads. Every personal/shared/preference store is memory-only. */
public final class PactSmoke {
    private static final float EPS=.001f;
    private PactSmoke(){}
    private static final class Store implements ProfileStore {
        String saved=new CampaignProfile().toJson();int writes;boolean fail;String failPactStatus;
        @Override public CampaignProfile load(){return CampaignProfile.fromJson(saved);}
        @Override public void save(CampaignProfile profile)throws IOException {
            writes++;
            RunCheckpoint checkpoint=profile.checkpoint();
            JsonValue pact=checkpoint==null?null:checkpoint.state().get("pact");
            if(fail||failPactStatus!=null&&pact!=null&&failPactStatus.equals(pact.getString("status")))
                throw new IOException("pact fixture save failure");
            saved=profile.toJson();
        }
    }
    private static final class Fixture implements AutoCloseable {
        final Input originalInput=Gdx.input;final Graphics originalGraphics=Gdx.graphics;
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>(),buttons=new HashSet<>(),clicks=new HashSet<>();
        final Store store=new Store();final SaveSlots saves=new SaveSlots(store);
        Main game;float delta;
        Fixture(GameDifficulty difficulty)throws Exception {
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()){
                case "isKeyPressed"->(int)args[0]==Input.Keys.ANY_KEY?!held.isEmpty():held.contains((int)args[0]);
                case "isKeyJustPressed"->(int)args[0]==Input.Keys.ANY_KEY?!pressed.isEmpty():pressed.contains((int)args[0]);
                case "isButtonPressed"->buttons.contains((int)args[0]);
                case "isButtonJustPressed"->clicks.contains((int)args[0]);
                case "isTouched"->!buttons.isEmpty();case "getX"->480;case "getY"->270;
                default->method.invoke(originalInput,args);
            });
            Gdx.graphics=(Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(),new Class<?>[]{Graphics.class},(proxy,method,args)->switch(method.getName()){
                case "getDeltaTime","getRawDeltaTime"->delta;default->method.invoke(originalGraphics,args);
            });
            try {
                open();check(game.profiles().createCharacter(Profession.CACADOR,difficulty,false),"Pact fixture creates a real memory character");
                String id=game.profiles().profile().characterId();game.profiles().markOpening(id,true);game.profiles().setTutorialEnabled(id,false);
                game.instantDialogue(true);
            }catch(Exception|Error failure){if(game!=null)game.dispose();Gdx.input=originalInput;Gdx.graphics=originalGraphics;throw failure;}
        }
        void open(){
            game=new Main(saves,AudioSettingsStore.memory(),new RecordedAudio(),VideoSettingsStore.memory(),VideoBackend.memory(),
                ControlSettingsStore.memory(),HudSettingsStore.memory());game.create();
        }
        void frame(float seconds,Set<Integer> keys,Set<Integer> taps,Set<Integer> down,Set<Integer> fresh){
            delta=seconds;held.clear();held.addAll(keys);pressed.clear();pressed.addAll(taps);buttons.clear();buttons.addAll(down);clicks.clear();clicks.addAll(fresh);
            game.render();pressed.clear();clicks.clear();
        }
        void frame(float seconds){frame(seconds,Set.of(),Set.of(),Set.of(),Set.of());}
        void frames(int count){for(int i=0;i<count;i++)frame(.05f);}
        void tap(int key){frame(0,Set.of(key),Set.of(key),Set.of(),Set.of());frame(0);}
        void key(int key){frames(7);tap(key);}
        void ready(){frames(34);}
        void reload(){held.clear();pressed.clear();buttons.clear();clicks.clear();game.dispose();open();frame(0);}
        @Override public void close(){try{game.dispose();}finally{Gdx.input=originalInput;Gdx.graphics=originalGraphics;}}
    }
    private static Object invoke(Object owner,String name,Class<?>[] types,Object...args)throws Exception {
        Method method=owner.getClass().getDeclaredMethod(name,types);method.setAccessible(true);return method.invoke(owner,args);
    }
    private static RunSession session(Main game)throws Exception {return (RunSession)field(game.getScreen(),"session");}
    private static String json(JsonValue value){return value.toJson(JsonWriter.OutputType.json);}
    private static void near(float actual,float expected,String message){check(Math.abs(actual-expected)<EPS,message+" ("+actual+" / "+expected+")");}
    private static void complete(RunSession run){
        for(var goal:run.arena().killGoals().entrySet())while(run.kills(goal.getKey())<goal.getValue())run.recordKill(goal.getKey());
    }
    private static void noNpc(RunSession run){
        JsonValue encounters=run.encounters().checkpointState();
        encounters.get("blacksmithScheduled").set(false);encounters.get("blacksmithOpen").set(false);encounters.get("blacksmithVisited").set(false);
        encounters.get("farmerRolled").set(true);encounters.get("farmerScheduled").set(false);encounters.get("farmerOpen").set(false);encounters.get("farmerVisited").set(false);
        run.encounters().restoreCheckpointState(encounters);
    }
    private static RunSession route(Fixture fixture)throws Exception {
        fixture.game.startCampaign();check(fixture.game.getScreen() instanceof GameScreen,"A real checkpointed campaign starts before the voluntary pact");
        fixture.frame(0);RunSession run=session(fixture.game);noNpc(run);complete(run);fixture.tap(Input.Keys.E);
        check(fixture.game.getScreen() instanceof RouteScreen,"The ordinary three-goal exit reaches its real route screen");return run;
    }
    private static void offer(Fixture fixture,RunSession run,String destination){
        int index=run.arena().exits().indexOf(destination);check(index>=0,"The pact uses an existing authored destination");
        fixture.key(Input.Keys.NUM_1+index);
        check(fixture.game.getScreen() instanceof PactScreen&&run.pact().status()==PactTrial.Status.OFFERED,
            "Choosing an optional route offers a voluntary pact before entering its room");
        check(run.arena().id().equals("estige")&&run.pact().destination().equals(destination),"The offer does not already enter or replace the selected arena");
    }
    private static RunSession accept(Fixture fixture,String destination)throws Exception {
        RunSession run=route(fixture);offer(fixture,run,destination);fixture.ready();fixture.tap(Input.Keys.ENTER);
        check(fixture.game.getScreen() instanceof GameScreen&&run.arena().id().equals(destination)&&run.pact().status()==PactTrial.Status.ACTIVE,
            "A protected accepted decision enters exactly its announced combat room");return run;
    }
    private static EnemyDifficulty ordinary(RunSession run){
        EnemyDifficulty base=run.difficulty().apply(EnemyDifficulty.at(run.progress().elapsed(),run.arena().difficultySeconds()));
        return new EnemyDifficulty(base.healthMultiplier()*run.fury().healthMultiplier(),base.damageMultiplier()*run.fury().damageMultiplier());
    }
    private static void verifyBirthDifficulty(Fixture fixture,RunSession run)throws Exception {
        EnemyDifficulty expected=ordinary(run),actual=run.enemyDifficulty();
        near(actual.healthMultiplier(),expected.healthMultiplier(),"The voluntary pact does not inflate enemy health");
        near(actual.damageMultiplier(),expected.damageMultiplier()*1.25f,"The announced damage risk applies in its active room");
        GameScreen screen=(GameScreen)fixture.game.getScreen();TileMap map=(TileMap)field(screen,"map");Jogador player=(Jogador)field(screen,"player");
        map.gerarAreaInicialSegura(player.x+8,player.y+8,30);
        set(field(screen,"waves"),"random",new java.util.Random(){@Override public float nextFloat(){return 0;}});
        set(screen,"spawnTimer",run.spawnInterval());invoke(screen,"spawnEnemies",new Class<?>[]{float.class},0f);
        @SuppressWarnings("unchecked") List<Inimigo> enemies=(List<Inimigo>)field(screen,"enemies");
        check(!enemies.isEmpty(),"The pact fixture includes a real normally spawned enemy");
        for(Inimigo enemy:enemies){
            near(enemy.getDano(),enemy.getType().damage*actual.damageMultiplier(),"Enemy birth captures the one-room pact damage");
            near(enemy.health(),enemy.getType().health*actual.healthMultiplier(),"Enemy birth retains the original health curve");
        }
    }
    public static void verify()throws Exception {
        verifyProtectedOfferAndDecline();verifyAcceptedCheckpointAndBirth();verifyClaimRetryAndContinuation();verifyDeathForfeitsReward();
        verifyTraversalAndLegacy();
        System.out.println("PACT_SMOKE_OK: protected voluntary route offers, explicit refusal, atomic decision/claim retries, exact fixed reward, one-room birth difficulty, checkpoint replay, terminal forfeiture, personal traversal unlock and legacy snapshots at 800x600");
    }
    private static void verifyProtectedOfferAndDecline()throws Exception {
        try(Fixture fixture=new Fixture(GameDifficulty.MEDIUM)){
            RunSession run=route(fixture);String before=json(run.checkpointState());
            String rewardRandom=json(run.checkpointState().get("rewardRandom")),boonRandom=json(run.checkpointState().get("boonRandom"));
            offer(fixture,run,"cinzas");
            check(rewardRandom.equals(json(run.checkpointState().get("rewardRandom")))&&boonRandom.equals(json(run.checkpointState().get("boonRandom"))),
                "A deterministic voluntary offer does not consume boon or arena-reward draws");
            int coins=run.earnedObols();float elapsed=run.progress().elapsed();
            for(int frame=0;frame<38;frame++)fixture.frame(.05f,Set.of(Input.Keys.ENTER),Set.of(Input.Keys.ENTER),
                Set.of(Input.Buttons.LEFT,Input.Buttons.RIGHT),Set.of(Input.Buttons.LEFT));
            check(fixture.game.getScreen() instanceof PactScreen&&run.pact().status()==PactTrial.Status.OFFERED,
                "Held combat buttons and repeated clicks cannot accept the incoming offer");
            for(int frame=0;frame<8;frame++)fixture.frame(.05f,Set.of(Input.Keys.ENTER),Set.of(Input.Keys.ENTER),Set.of(Input.Buttons.RIGHT),Set.of());
            check(fixture.game.getScreen() instanceof PactScreen&&run.pact().status()==PactTrial.Status.OFFERED,
                "Releasing attack while the incoming guard remains held cannot accept the pact");
            check(fixture.game.controlSettings().apply(ControlSettings.DEFAULT.withBinding(ControlAction.GUARD,0,InputBinding.key(Input.Keys.G))),
                "The pact fixture remaps the guard action through the real memory settings service");
            for(int frame=0;frame<8;frame++)fixture.frame(.05f,Set.of(Input.Keys.G,Input.Keys.ENTER),Set.of(Input.Keys.ENTER),Set.of(),Set.of());
            check(fixture.game.getScreen() instanceof PactScreen&&run.pact().status()==PactTrial.Status.OFFERED,
                "The release gate also recognizes a remapped held guard key");
            near(run.progress().elapsed(),elapsed,"Reading the offer advances no combat time");
            check(run.earnedObols()==coins,"An unchosen offer credits no reward");fixture.ready();
            captureNpcDialogue(fixture.game.getScreen(),"e4-pact-offer");
            long sequence=run.attemptSequence();String id=run.id();fixture.key(Input.Keys.F5);
            check(fixture.game.getScreen() instanceof MenuScreen,"A pending offer can save and exit through its real safe shortcut");
            fixture.reload();fixture.game.resumeCampaign();check(fixture.game.getScreen() instanceof PactScreen,"JSON resume restores the pending offer without rerolling");
            run=session(fixture.game);check(run.id().equals(id)&&run.attemptSequence()==sequence&&run.pact().destination().equals("cinzas"),"Pending offer identity and announced room survive reload");
            fixture.ready();fixture.tap(Input.Keys.ESCAPE);
            check(fixture.game.getScreen() instanceof RouteScreen&&run.pact().status()==PactTrial.Status.DECLINED&&!run.finished(),
                "Refusing returns to a fresh route screen rather than abandoning the attempt");
            fixture.key(Input.Keys.NUM_1+run.arena().exits().indexOf("sombras"));
            check(fixture.game.getScreen() instanceof GameScreen&&run.arena().id().equals("sombras")&&run.pact().status()==PactTrial.Status.DECLINED,
                "After refusal a different optional route remains available without another offer");
            near(run.enemyDifficulty().damageMultiplier(),ordinary(run).damageMultiplier(),"Refusal preserves ordinary room difficulty");
            check(!before.equals(json(run.checkpointState())),"The real route and decision are persisted in the same attempt");
        }
    }
    private static void verifyAcceptedCheckpointAndBirth()throws Exception {
        try(Fixture fixture=new Fixture(GameDifficulty.MEDIUM)){
            RunSession run=route(fixture);offer(fixture,run,"cinzas");fixture.ready();String durable=fixture.store.saved;
            fixture.store.fail=true;fixture.tap(Input.Keys.ENTER);
            check(!(fixture.game.getScreen() instanceof GameScreen)&&run.pact().status()==PactTrial.Status.OFFERED&&fixture.store.saved.equals(durable),
                "Failed decision saving cannot enter combat or mutate the durable offer");
            fixture.store.fail=false;fixture.ready();fixture.tap(Input.Keys.ENTER);
            check(fixture.game.getScreen() instanceof GameScreen&&run.pact().status()==PactTrial.Status.ACTIVE,"Retry commits the decision before gameplay becomes available");
            verifyBirthDifficulty(fixture,run);
        }
        try(Fixture fixture=new Fixture(GameDifficulty.HARD)){
            RunSession run=route(fixture);offer(fixture,run,"sombras");fixture.ready();String id=run.id();long sequence=run.attemptSequence();
            fixture.store.failPactStatus="ACTIVE";fixture.tap(Input.Keys.ENTER);
            check(fixture.game.getScreen() instanceof CheckpointSaveErrorScreen,"Failure after acceptance blocks the unsaved room start");
            check(fixture.game.profiles().profile().checkpoint().state().get("pact").getString("status").equals("ACCEPTED"),
                "The durable checkpoint retains the committed accepted decision before room entry");
            captureNpcDialogue(fixture.game.getScreen(),"e4-pact-entry-save-retry");
            fixture.store.failPactStatus=null;fixture.reload();fixture.game.resumeCampaign();
            check(fixture.game.getScreen() instanceof GameScreen,"Resuming an accepted checkpoint enters its room without repeating the offer");
            RunSession restored=session(fixture.game);
            check(restored.id().equals(id)&&restored.attemptSequence()==sequence&&restored.pact().status()==PactTrial.Status.ACTIVE
                &&restored.arena().id().equals("sombras")&&restored.arenaElapsed()==0,"Accepted replay preserves identity and begins the selected room once");
            verifyBirthDifficulty(fixture,restored);
        }
    }
    private static void verifyClaimRetryAndContinuation()throws Exception {
        try(Fixture fixture=new Fixture(GameDifficulty.HARD)){
            RunSession run=accept(fixture,"cinzas");noNpc(run);complete(run);
            check(run.pact().status()==PactTrial.Status.READY,"Meeting all three goals makes the pact ready without paying it inside combat");
            int before=run.earnedObols(),materials=fixture.game.profiles().profile().forgeMaterials();
            boolean materialEligible=fixture.game.profiles().profile().canClaimForgeMaterial(run.region().id());
            fixture.store.fail=true;fixture.tap(Input.Keys.E);
            check(!(fixture.game.getScreen() instanceof ArenaRewardScreen)&&run.pact().status()==PactTrial.Status.READY
                &&run.earnedObols()==before,"Failed claim commit blocks rewards and leaves the ready entitlement unconsumed");
            fixture.store.fail=false;fixture.ready();fixture.tap(Input.Keys.ENTER);
            check(fixture.game.getScreen() instanceof ArenaRewardScreen&&run.pact().status()==PactTrial.Status.CLAIMED,
                "Successful retry claims the pact before the original recovery reward");
            check(run.earnedObols()==before+15,"The pact adds exactly fifteen coins after hard-difficulty scaling");
            check(fixture.game.profiles().profile().forgeMaterials()==materials&&run.pendingForgeMaterials()==0
                &&fixture.game.profiles().profile().canClaimForgeMaterial(run.region().id())==materialEligible,
                "The fixed pact prize neither grants forge material nor changes its personal region entitlement");
            check(fixture.game.profiles().profile().obols()==0,"The fifteen coins remain attempt earnings until ordinary settlement");
            int claimed=run.earnedObols();check(!run.claimPactReward()&&run.earnedObols()==claimed,"Repeated claim cannot mint another fixed reward");
            fixture.key(Input.Keys.NUM_1);check(fixture.game.getScreen() instanceof RouteScreen,"The original arena reward remains available once after the pact");
            claimed=run.earnedObols();fixture.key(Input.Keys.F5);fixture.reload();fixture.game.resumeCampaign();
            check(fixture.game.getScreen() instanceof RouteScreen,"A consumed pact resumes at the ordinary safe route");
            run=session(fixture.game);check(run.pact().status()==PactTrial.Status.CLAIMED&&run.earnedObols()==claimed,"Reload cannot duplicate the pact or recovery entitlement");
            fixture.key(Input.Keys.NUM_1+run.arena().exits().indexOf("portoes"));
            check(fixture.game.getScreen() instanceof BossRoomScreen,"The accepted optional room still leads to the actual Guardian arena");
            near(run.enemyDifficulty().damageMultiplier(),ordinary(run).damageMultiplier(),"The pact modifier expires outside its announced room");
            fixture.game.finishRun(run,RunOutcome.ABANDONED);int total=fixture.game.profiles().profile().obols();
            check(total==claimed&&fixture.game.profiles().profile().attempts()==1,"Ordinary settlement credits the complete earned total once");
            fixture.game.finishRun(run,RunOutcome.ABANDONED);check(fixture.game.profiles().profile().obols()==total,"Repeated settlement cannot repay the pact");
        }
    }
    private static void verifyDeathForfeitsReward()throws Exception {
        try(Fixture fixture=new Fixture(GameDifficulty.EASY)){
            RunSession run=accept(fixture,"cinzas");complete(run);int earned=run.earnedObols();
            run.player().sofrerDano(10000);fixture.frame(.01f);
            check(run.finished()&&run.pact().status()==PactTrial.Status.FAILED,"Death after unlocking the exit forfeits a pact that was not left alive");
            check(run.earnedObols()==earned&&fixture.game.profiles().profile().obols()==earned,"Death pays only ordinary earnings with no unclaimed pact bonus");
            check(!fixture.game.profiles().profile().traversalUnlocked(),"An unresolved death cannot grant the permanent traversal unlock");
        }
    }
    private static void verifyTraversalAndLegacy()throws Exception {
        try(Fixture fixture=new Fixture(GameDifficulty.MEDIUM)){
            RunSession run=accept(fixture,"cinzas");noNpc(run);complete(run);fixture.tap(Input.Keys.E);
            check(fixture.game.profiles().profile().traversalUnlocked(),"Leaving the completed pact alive durably unlocks the personal side choice");
            check(!fixture.game.profiles().selectTraversalStyle(TraversalStyle.TRAVESSIA),"An existing checkpoint prevents changing the active attempt's chosen style");
            fixture.game.finishRun(run,RunOutcome.ABANDONED);
            check(fixture.game.getScreen() instanceof RefugeScreen,"The ordinary settled return exposes the permanent altar page");
            int money=fixture.game.profiles().profile().obols();fixture.key(Input.Keys.L);fixture.key(Input.Keys.RIGHT);
            fixture.frame(.05f,Set.of(Input.Keys.RIGHT),Set.of(Input.Keys.RIGHT),Set.of(Input.Buttons.LEFT),Set.of(Input.Buttons.LEFT));
            check(((RefugeScreen)fixture.game.getScreen()).shopPage()==2,"The real altar navigates to its new traversal page");
            for(int frame=0;frame<8;frame++)fixture.frame(.05f,Set.of(Input.Keys.NUM_2),Set.of(Input.Keys.NUM_2),Set.of(Input.Buttons.LEFT),Set.of(Input.Buttons.LEFT));
            check(fixture.game.profiles().profile().traversalStyle()==TraversalStyle.NORMAL,"An incoming held attack cannot accidentally select a side choice");
            fixture.frames(7);fixture.tap(Input.Keys.NUM_2);
            check(fixture.game.profiles().profile().traversalStyle()==TraversalStyle.TRAVESSIA&&fixture.game.profiles().profile().obols()==money,
                "The real altar selects the unlocked traversal freely without spending attribute currency");
            captureNpcDialogue(fixture.game.getScreen(),"e4-traversal-unlocked");
            fixture.store.fail=true;fixture.key(Input.Keys.NUM_1);
            check(fixture.game.profiles().profile().traversalStyle()==TraversalStyle.TRAVESSIA,"A failed preference save cannot replace the durable selected style");
            fixture.store.fail=false;fixture.key(Input.Keys.NUM_1);fixture.key(Input.Keys.NUM_2);fixture.key(Input.Keys.ESCAPE);
            fixture.game.startDemo();RunSession demo=session(fixture.game);
            check(demo.isDemo()&&demo.player().traversalStyle()==TraversalStyle.NORMAL,"The timed demo keeps its original normal dash even for an unlocked character");
            check(fixture.game.profiles().profile().traversalStyle()==TraversalStyle.TRAVESSIA,"Viewing the demo cannot overwrite the personal campaign choice");
            fixture.game.setScreen(new RefugeScreen(fixture.game));fixture.game.startCampaign();RunSession next=session(fixture.game);
            check(next.player().traversalStyle()==TraversalStyle.TRAVESSIA,"A fresh real campaign snapshots the selected permanent style");
            near(next.player().dashDuration(),.1875f,"Traversal dashes last twenty-five percent longer");
            near(next.player().dashCooldown(),1.5f,"Traversal dashes trade distance for fifty-percent longer recovery");
            float stamina=next.player().getEstaminaAtual();next.player().tryDash();
            check(next.player().isDashing(),"The selected side choice uses the actual player dash state");
            near(stamina-next.player().getEstaminaAtual(),20,"Traversal preserves the normal dash stamina price");
            near(next.player().checkpointState().getFloat("dashTimer"),.1875f,"The running dash uses the selected duration");
            near(next.player().dashCooldownRemaining(),1.5f,"The actual cooldown captures the announced tradeoff");
            check(!fixture.game.profiles().selectTraversalStyle(TraversalStyle.NORMAL),"A started checkpoint locks later altar changes");
            JsonValue stored=new JsonReader().parse(fixture.store.saved);stored.get("traversalStyle").set("NORMAL");
            fixture.store.saved=json(stored);fixture.reload();fixture.game.resumeCampaign();RunSession restored=session(fixture.game);
            check(restored.player().traversalStyle()==TraversalStyle.TRAVESSIA&&fixture.game.profiles().profile().traversalStyle()==TraversalStyle.NORMAL,
                "Resume preserves its player's chosen style rather than replacing it with a later profile preference");
            restored.player().sofrerDano(10000);fixture.frame(.01f);
            check(fixture.game.profiles().profile().traversalUnlocked(),"A later death preserves the already committed personal unlock");
            check(fixture.game.profiles().selectTraversalStyle(TraversalStyle.TRAVESSIA),"A settled return can select the side choice again");
            fixture.reload();check(fixture.game.profiles().profile().traversalUnlocked()&&fixture.game.profiles().profile().traversalStyle()==TraversalStyle.TRAVESSIA,
                "The personal unlock and selection survive JSON reload after death");
            check(fixture.game.profileAt(1).createCharacter(Profession.CACADOR,GameDifficulty.MEDIUM,false),"A distinct save slot can create its own character");
            check(!fixture.game.profileAt(1).profile().traversalUnlocked()&&fixture.game.profileAt(1).profile().traversalStyle()==TraversalStyle.NORMAL,
                "A new character does not inherit another save's personal traversal unlock");
            int souls=fixture.game.shared().progress().souls();check(fixture.game.profiles().reset(),"Resetting the completed character clears its personal slot");
            check(!fixture.game.profiles().profile().traversalUnlocked()&&fixture.game.profiles().profile().traversalStyle()==TraversalStyle.NORMAL
                &&fixture.game.shared().progress().souls()==souls,"Slot reset clears the personal side choice while preserving shared progress");
        }
        try(Fixture fixture=new Fixture(GameDifficulty.MEDIUM)){
            fixture.game.setScreen(new RefugeScreen(fixture.game));fixture.key(Input.Keys.L);fixture.key(Input.Keys.RIGHT);fixture.key(Input.Keys.RIGHT);fixture.frames(7);
            captureNpcDialogue(fixture.game.getScreen(),"e4-traversal-locked");fixture.key(Input.Keys.NUM_2);
            check(!fixture.game.profiles().profile().traversalUnlocked()&&fixture.game.profiles().profile().traversalStyle()==TraversalStyle.NORMAL,
                "The locked altar page cannot grant the side choice before the encounter");
        }
        try(Fixture fixture=new Fixture(GameDifficulty.MEDIUM)){
            route(fixture);JsonValue profile=new JsonReader().parse(fixture.store.saved);profile.remove("traversalStyle");
            JsonValue checkpoint=profile.get("checkpoint");check(checkpoint!=null,"The legacy scenario starts with a real durable safe checkpoint");
            checkpoint.get("version").set(3L,null);JsonValue state=checkpoint.get("state");state.remove("pact");state.remove("context");
            JsonValue player=state.get("player");player.get("version").set(2L,null);player.remove("traversalStyle");
            fixture.store.saved=json(profile);fixture.reload();fixture.game.resumeCampaign();
            check(fixture.game.getScreen() instanceof RouteScreen,"A pre-pact safe checkpoint still returns through the real route flow");
            RunSession legacy=session(fixture.game);
            check(legacy.pact().status()==PactTrial.Status.LEGACY&&legacy.player().traversalStyle()==TraversalStyle.NORMAL,
                "Missing pact and version-two player data restore neutral legacy defaults");
            fixture.key(Input.Keys.NUM_1+legacy.arena().exits().indexOf("cinzas"));
            check(fixture.game.getScreen() instanceof GameScreen&&legacy.arena().id().equals("cinzas")&&legacy.pact().status()==PactTrial.Status.LEGACY,
                "An older resumed attempt never receives an event that did not exist in its snapshot");
        }
    }
}
