package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;
import static br.com.srsups.paradiseinhell.lwjgl3.DemoSmokeTest.*;

/** Real boss-room input, damage, modal clocks and sprite-backed arena rendering; all stores are memory-only. */
public final class GuardianArenaSmoke {
    private static final float EPS=.001f;
    private GuardianArenaSmoke(){}
    private static final class Fixture implements AutoCloseable {
        final Input originalInput=Gdx.input;final Graphics originalGraphics=Gdx.graphics;
        final Set<Integer> held=new HashSet<>(),pressed=new HashSet<>(),buttons=new HashSet<>(),clicks=new HashSet<>();
        final SaveSlots saves=SaveSlots.memory();final RecordedAudio audio=new RecordedAudio();final Main game;
        float delta;int mouseX=480,mouseY=270;
        Fixture()throws Exception {
            Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},(proxy,method,args)->switch(method.getName()){
                case "isKeyPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!held.isEmpty():held.contains((int)args[0]);
                case "isKeyJustPressed" -> (int)args[0]==Input.Keys.ANY_KEY?!pressed.isEmpty():pressed.contains((int)args[0]);
                case "isButtonPressed" -> buttons.contains((int)args[0]);
                case "isButtonJustPressed" -> clicks.contains((int)args[0]);
                case "isTouched" -> !buttons.isEmpty();
                case "getX" -> mouseX;case "getY" -> mouseY;
                default -> method.invoke(originalInput,args);
            });
            Gdx.graphics=(Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(),new Class<?>[]{Graphics.class},(proxy,method,args)->switch(method.getName()){
                case "getDeltaTime","getRawDeltaTime" -> delta;default -> method.invoke(originalGraphics,args);
            });
            game=new Main(saves,AudioSettingsStore.memory(),audio,VideoSettingsStore.memory(),VideoBackend.memory(),
                ControlSettingsStore.memory(),HudSettingsStore.memory());
            try {
                game.create();check(game.profiles().createCharacter(Profession.GUERREIRO,GameDifficulty.MEDIUM,false),"Arena fixture creates only a memory character");
                game.profiles().setTutorialEnabled(game.profiles().profile().characterId(),false);
            } catch(Exception|Error failure){game.dispose();Gdx.input=originalInput;Gdx.graphics=originalGraphics;throw failure;}
        }
        void frame(float seconds,Set<Integer> keys,Set<Integer> taps,Set<Integer> down,Set<Integer> fresh){
            delta=seconds;held.clear();held.addAll(keys);pressed.clear();pressed.addAll(taps);
            buttons.clear();buttons.addAll(down);clicks.clear();clicks.addAll(fresh);game.render();pressed.clear();clicks.clear();
        }
        void frame(float seconds){frame(seconds,Set.of(),Set.of(),Set.of(),Set.of());}
        void frames(int count){for(int i=0;i<count;i++)frame(.05f);}
        void tap(int key){frame(0,Set.of(key),Set.of(key),Set.of(),Set.of());frame(0);}
        void point(Screen screen,float x,float y)throws Exception {
            Vector2 pointer=((FitViewport)field(screen,"world")).project(new Vector2(x,y));
            mouseX=Math.round(pointer.x);mouseY=Gdx.graphics.getHeight()-Math.round(pointer.y);
        }
        @Override public void close(){try{game.dispose();}finally{Gdx.input=originalInput;Gdx.graphics=originalGraphics;}}
    }
    private record Room(BossRoomScreen screen,RunSession run,BossEncounter boss,Jogador actor,GuardianArena floor,float damage){
        PlayerState player(){return run.player();}
        void position(float x,float y){actor.x=x-8;actor.y=y-8;}
    }
    private static Room room(Fixture fixture)throws Exception {
        RunSession run=bossSession(Profession.GUERREIRO);
        fixture.game.profiles().prepareRun(run);
        BossRoomScreen screen=new BossRoomScreen(fixture.game,run);fixture.game.setScreen(screen);
        Room room=new Room(screen,run,(BossEncounter)field(screen,"boss"),(Jogador)field(screen,"player"),(GuardianArena)field(screen,"guardianArena"),
            10*run.enemyDifficulty().damageMultiplier());
        room.position(240,120);holdBoss(room);fixture.frame(0);return room;
    }
    private static void holdBoss(Room room)throws Exception {
        set(room.boss(),"state",BossEncounter.State.RECOVERY);set(room.boss(),"attack",BossEncounter.Attack.MARKS);
        set(room.boss(),"timer",1000f);
    }
    private static void enrage(Fixture fixture,Room room){room.boss().hurt(room.boss().maxHealth()/2);fixture.frame(.01f);}
    private static void activate(Fixture fixture,Room room){
        for(int i=0;i<80&&room.floor().phase()!=GuardianArena.Phase.ACTIVE;i++)fixture.frame(.05f);
        check(room.floor().phase()==GuardianArena.Phase.ACTIVE,"The actual second-phase floor reaches its active seals");
    }
    private static void warning(Fixture fixture,Room room,GuardianArena.Pattern pattern){
        for(int i=0;i<200&&(room.floor().phase()!=GuardianArena.Phase.WARNING||room.floor().pattern()!=pattern);i++)fixture.frame(.05f);
        check(room.floor().phase()==GuardianArena.Phase.WARNING&&room.floor().pattern()==pattern,"The natural floor cycle announces the requested orientation");
    }
    private static String state(Room room)throws Exception {
        return room.run().checkpointState().toJson(JsonWriter.OutputType.json)+"|"+room.boss().elapsed()+"|"+room.boss().state()
            +"|"+room.boss().health()+"|"+room.floor().phase()+"|"+room.floor().pattern()+"|"+room.floor().progress()
            +"|"+room.floor().warningId()+"|"+room.floor().hitCooldownRemaining()+"|"+room.floor().zones()+"|"+field(room.screen(),"hitCooldown");
    }
    private static void near(float actual,float expected,String message){check(Math.abs(actual-expected)<EPS,message+" ("+actual+" / "+expected+")");}
    private static void clearImpact(Room room)throws Exception {((CombatFeedback)field(room.screen(),"feedback")).impact().clear();}
    public static void verify()throws Exception {
        try(Fixture fixture=new Fixture()){
            verifyPhaseGateAndCatalog(fixture);verifyWalkingEscape(fixture);verifyMaskDamageAndDefenses(fixture);
            verifySharedProjectileResolution(fixture);verifyFrozenWorld(fixture);verifyLeapAndFreshWarning(fixture);
            verifyCheckpointAndSettlement(fixture);verifySceneAndPreview(fixture);
        }
        System.out.println("GUARDIAN_ARENA_SMOKE_OK: real phase-two seal cycle and sprites at 800x600, guarded/exhausted walking from four edges and corners, opaque-mask damage, ground guard/parry exclusion, shared projectile resolution, paused/focus/scene clocks, complete leap cancellation and fresh warning, checkpoint reset and exact settlement");
    }
    private static void verifyPhaseGateAndCatalog(Fixture fixture)throws Exception {
        Room room=room(fixture);fixture.frames(160);
        check(room.floor().phase()==GuardianArena.Phase.DORMANT&&room.floor().zones().isEmpty(),"Phase one never gains floor damage or seal visuals");
        int kills=room.run().progress().kills(),obols=room.run().earnedObols(),souls=room.run().earnedSouls();
        enrage(fixture,room);check(room.floor().phase()==GuardianArena.Phase.WARNING,"Half health starts an announced phase-two arena");
        check(room.floor().zones().size()==12,"Sides show twelve fixed seals rather than invisible rectangles");
        captureNpcDialogue(room.screen(),"e3-guardian-arena-sides-warning");
        activate(fixture,room);captureNpcDialogue(room.screen(),"e3-guardian-arena-sides-active");
        room.position(240,120);warning(fixture,room,GuardianArena.Pattern.ENDS);
        check(room.floor().zones().size()==22,"Ends show twenty-two seals while leaving the middle route open");
        captureNpcDialogue(room.screen(),"e3-guardian-arena-ends-warning");
        activate(fixture,room);captureNpcDialogue(room.screen(),"e3-guardian-arena-ends-active");
        check(room.run().progress().kills()==kills&&room.run().earnedObols()==obols&&room.run().earnedSouls()==souls,
            "Arena cycles create no extra enemies, rewards or progression");
    }
    private static void verifyWalkingEscape(Fixture fixture)throws Exception {
        int[][] starts={{24,120,Input.Keys.D,0},{456,120,Input.Keys.A,0},{340,24,Input.Keys.W,0},{340,216,Input.Keys.S,0},
            {24,24,Input.Keys.D,Input.Keys.W},{456,24,Input.Keys.A,Input.Keys.W},{24,216,Input.Keys.D,Input.Keys.S},{456,216,Input.Keys.A,Input.Keys.S}};
        for(boolean exhausted:new boolean[]{false,true})for(int index=0;index<starts.length;index++){
            Room room=room(fixture);enrage(fixture,room);
            if(index==2||index==3)warning(fixture,room,GuardianArena.Pattern.ENDS);
            int[] start=starts[index];room.position(start[0],start[1]);
            if(exhausted){set(room.player(),"exausto",true);set(room.player(),"estaminaAtual",0f);}
            Set<Integer> movement=start[3]==0?Set.of(start[2]):Set.of(start[2],start[3]);
            Set<Integer> guard=exhausted?Set.of():Set.of(Input.Buttons.RIGHT);
            float health=room.player().getVida();fixture.point(room.screen(),room.boss().x(),room.boss().y());
            for(int frame=0;frame<53;frame++){
                fixture.frame(.05f,movement,Set.of(),guard,Set.of());
                check(!room.player().isDashing(),"Every seal escape uses walking without dash or speed boons");
                if(frame==0)check(exhausted?room.player().isExausto():room.player().guarding(),"Escape begins with the real slow movement state");
            }
            near(room.player().getVida(),health,"A guarded or exhausted Warrior can leave each marked edge/corner before damage");
            check(room.floor().phase()==GuardianArena.Phase.ACTIVE,"The escape is checked after the seals actually activate");
            check(room.floor().zones().stream().noneMatch(zone->room.actor().hitbox().overlapsCircle(zone.x(),zone.y(),zone.radius())),"The opaque body finishes outside every active seal");
        }
    }
    private static void verifyMaskDamageAndDefenses(Fixture fixture)throws Exception {
        Room room=room(fixture);enrage(fixture,room);activate(fixture,room);
        boolean transparent=false;
        outer:for(float x=35;x<=51;x+=.5f)for(float y=25;y<215;y+=2){
            room.position(x,y);
            boolean box=room.floor().zones().stream().anyMatch(zone->{
                float dx=Math.max(Math.abs(room.actor().x+8-zone.x())-8,0),dy=Math.max(Math.abs(room.actor().y+8-zone.y())-8,0);
                return dx*dx+dy*dy<=zone.radius()*zone.radius();
            });
            if(box&&room.floor().zones().stream().noneMatch(zone->room.actor().hitbox().overlapsCircle(zone.x(),zone.y(),zone.radius()))){transparent=true;break outer;}
        }
        check(transparent,"The sprite has a transparent bounding-box contact to inspect independently of its opaque body");
        float health=room.player().getVida();fixture.frame(0);near(room.player().getVida(),health,"Transparent sprite pixels touching the seal box cause no damage");
        room.position(24,38);fixture.point(room.screen(),room.boss().x(),room.boss().y());
        fixture.frame(0,Set.of(),Set.of(),Set.of(Input.Buttons.RIGHT),Set.of());
        float expected=room.damage();
        near(health-room.player().getVida(),expected,"Held shield cannot block the real ground seal");
        check(room.floor().hitCooldownRemaining()>0,"A real seal hit starts the shared terrain tick");
        float after=room.player().getVida();clearImpact(room);fixture.frame(0);fixture.frame(0);
        near(room.player().getVida(),after,"Overlapping seals and zero-time frames cannot multiply damage");

        Room parryRoom=room(fixture);parryRoom.run().applyUpgrade(Upgrade.APARO);enrage(fixture,parryRoom);activate(fixture,parryRoom);parryRoom.position(24,38);
        fixture.point(parryRoom.screen(),parryRoom.boss().x(),parryRoom.boss().y());health=parryRoom.player().getVida();
        fixture.frame(0,Set.of(),Set.of(),Set.of(Input.Buttons.RIGHT),Set.of(Input.Buttons.RIGHT));
        check(parryRoom.player().parry().active()&&parryRoom.player().parry().successes()==0,"A real parry window does not absorb ground seals");
        near(health-parryRoom.player().getVida(),parryRoom.damage(),"Ground damage survives the timed-parry attempt");
    }
    private static void verifySharedProjectileResolution(Fixture fixture)throws Exception {
        Room room=room(fixture);enrage(fixture,room);activate(fixture,room);room.position(24,38);
        set(room.boss(),"attack",BossEncounter.Attack.VOLLEY);set(room.boss(),"state",BossEncounter.State.TELEGRAPH);
        set(room.boss(),"timer",.001f);set(room.boss(),"poweredAttack",true);
        room.boss().update(.01f,room.actor().x+8,room.actor().y+8,false);
        check(!room.boss().shots().isEmpty(),"The collision fixture includes an actual Guardian volley projectile");
        BossEncounter.Shot shot=room.boss().shots().getFirst();shot.x=room.actor().x+8;shot.y=room.actor().y+8;
        fixture.point(room.screen(),room.boss().x(),room.boss().y());float health=room.player().getVida();
        fixture.frame(.01f,Set.of(),Set.of(),Set.of(Input.Buttons.RIGHT),Set.of());
        near(health-room.player().getVida(),room.damage(),"A blocked overlapping projectile cannot mask ground damage or cause two unblocked hits");
        check(room.run().checkpointState().get("statistics").getString("lastCause").contains("Selos"),"The damage report identifies the arena rather than the blocked projectile");
    }
    private static void verifyFrozenWorld(Fixture fixture)throws Exception {
        Room room=room(fixture);enrage(fixture,room);activate(fixture,room);
        room.position(24,38);fixture.frame(0);room.position(240,120);clearImpact(room);
        check(room.floor().hitCooldownRemaining()>0,"The freeze scenario includes a running terrain damage cooldown");
        for(int key:new int[]{Input.Keys.TAB,Input.Keys.F2,Input.Keys.O,Input.Keys.ESCAPE}){
            fixture.tap(key);String frozen=state(room);fixture.frames(8);room.screen().resize(800,600);fixture.frame(0);
            check(frozen.equals(state(room)),"Overlays and resize freeze every arena timer and progression: "+key);
            room.screen().resize(960,540);fixture.tap(key==Input.Keys.F2||key==Input.Keys.O?Input.Keys.ESCAPE:key);
        }
        fixture.game.windowPresenceChanged(false,false);String frozen=state(room);fixture.frames(8);
        check(frozen.equals(state(room)),"Lost focus freezes the actual arena and its hit cooldown");
        fixture.game.windowPresenceChanged(true,false);fixture.frames(8);fixture.tap(Input.Keys.ENTER);
        check(!fixture.game.focusSuspension().blocking()&&frozen.equals(state(room)),"Fresh focus confirmation is consumed before terrain can advance");
    }
    private static void verifyLeapAndFreshWarning(Fixture fixture)throws Exception {
        Room room=room(fixture);enrage(fixture,room);activate(fixture,room);room.position(180,100);
        long beforeWarning=room.floor().warningId();GuardianArena.Pattern previous=room.floor().pattern();
        set(room.boss(),"nextAttack",3);set(room.boss(),"timer",.001f);fixture.frame(.02f);
        check(room.boss().airborne()&&room.floor().zones().isEmpty()&&room.floor().phase()==GuardianArena.Phase.DORMANT,"Real takeoff immediately removes the active arena");
        for(int i=0;i<300&&!room.boss().leapLocked();i++){
            fixture.frame(.01f);check(room.floor().zones().isEmpty(),"Tracking never overlaps a secondary ground seal");
        }
        check(room.boss().leapLocked(),"The real second-phase marker reaches its red lock");
        captureNpcDialogue(room.screen(),"e3-guardian-arena-leap-red-clear");
        float health=room.player().getVida(),markerX=room.boss().leapX(),markerY=room.boss().leapY();
        for(int i=0;i<25&&room.boss().airborne();i++){
            fixture.frame(.05f,Set.of(Input.Keys.D),i==0?Set.of(Input.Keys.SHIFT_LEFT):Set.of(),Set.of(),Set.of());
            check(room.floor().zones().isEmpty(),"The red warning and landing have no hidden arena damage");
        }
        check(!room.boss().airborne(),"The leap actually lands");near(room.player().getVida(),health,"Dash at red lock retains its approved safe escape");
        near(room.boss().leapX(),markerX,"The red marker remains fixed");near(room.boss().leapY(),markerY,"The red marker remains fixed");
        for(int i=0;i<100&&room.boss().attack()==BossEncounter.Attack.LEAP;i++){
            fixture.frame(.01f);if(room.boss().attack()==BossEncounter.Attack.LEAP)check(room.floor().zones().isEmpty(),"Landing recovery keeps the arena suspended");
        }
        check(room.floor().phase()==GuardianArena.Phase.WARNING&&room.floor().warningId()==beforeWarning+1&&room.floor().pattern()!=previous,
            "After the complete leap the arena returns through a new alternating warning");
        check(room.floor().progress()<.02f,"The post-leap warning begins with its full duration");holdBoss(room);
        fixture.frames(35);check(room.floor().phase()==GuardianArena.Phase.WARNING,"The floor cannot resume directly as an active leftover hazard");
    }
    private static void verifyCheckpointAndSettlement(Fixture fixture)throws Exception {
        Room room=room(fixture);check(fixture.game.profiles().saveCheckpoint(room.run(),RunCheckpoint.Stage.ROOM_START),"A real safe boss checkpoint is stored only in memory: "+fixture.game.profiles().error());
        String checkpoint=fixture.game.profiles().profile().checkpoint().toJsonString();
        enrage(fixture,room);activate(fixture,room);
        check(!checkpoint.contains("guardianArena"),"Room-local floor phases add no checkpoint schema field");
        fixture.game.resumeCampaign();check(fixture.game.getScreen() instanceof BossRoomScreen,"The actual resume path returns to the Guardian room");
        BossRoomScreen restored=(BossRoomScreen)fixture.game.getScreen();
        GuardianArena fresh=(GuardianArena)field(restored,"guardianArena");BossEncounter boss=(BossEncounter)field(restored,"boss");
        check(fresh.phase()==GuardianArena.Phase.DORMANT&&fresh.zones().isEmpty()&&fresh.warningId()==0&&boss.health()==boss.maxHealth(),"Checkpoint resume starts a fresh arena without resurrecting old seals");

        RunSession restoredRun=(RunSession)field(restored,"session");
        room=new Room(restored,restoredRun,boss,(Jogador)field(restored,"player"),fresh,10*restoredRun.enemyDifficulty().damageMultiplier());
        room.position(240,120);holdBoss(room);fixture.frame(0);
        enrage(fixture,room);activate(fixture,room);int kills=room.run().progress().kills();
        room.boss().hurt(room.boss().health());fixture.frame(0);
        check(room.floor().zones().isEmpty()&&room.run().bossDefeated()&&room.run().progress().kills()==kills+1,"Defeat clears ground danger and credits the existing boss reward exactly once");
        int obols=room.run().earnedObols(),souls=room.run().earnedSouls();room.screen().render(0);room.screen().dispose();room.screen().dispose();
        check(room.floor().zones().isEmpty()&&room.run().progress().kills()==kills+1&&room.run().earnedObols()==obols&&room.run().earnedSouls()==souls,"Ending/disposal cannot reactivate seals or duplicate rewards");
    }
    private static void verifySceneAndPreview(Fixture fixture)throws Exception {
        RunSession run=RunSession.campaign(fixture.game.campaignRegion(),Profession.GUERREIRO);meetGoals(run);run.enterArena("portoes");
        BossRoomScreen scene=new BossRoomScreen(fixture.game,run);fixture.game.setScreen(scene);
        BossEncounter boss=(BossEncounter)field(scene,"boss");GuardianArena floor=(GuardianArena)field(scene,"guardianArena");boss.hurt(boss.maxHealth()/2);
        fixture.frames(12);check(scene.sceneMode()==BossRoomScreen.SceneMode.CUTSCENE&&floor.zones().isEmpty()&&floor.warningId()==0,"An actual pending introduction cannot begin phase-two floor clocks");
        BossRoomScreen preview=BossRoomScreen.preview(fixture.game,Profession.GUERREIRO,()->new MenuScreen(fixture.game));fixture.game.setScreen(preview);
        boss=(BossEncounter)field(preview,"boss");floor=(GuardianArena)field(preview,"guardianArena");boss.hurt(boss.maxHealth()/2);fixture.frames(12);
        check(preview.preview()&&floor.phase()==GuardianArena.Phase.DORMANT&&floor.warningId()==0,"The isolated scene preview never starts arena gameplay");
    }
}
