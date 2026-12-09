package br.com.srsups.paradiseinhell.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import br.com.srsups.paradiseinhell.Main;
import br.com.srsups.paradiseinhell.ProfileStore;
import br.com.srsups.paradiseinhell.RefugeScreen;
import br.com.srsups.paradiseinhell.SaveSelectionScreen;
import br.com.srsups.paradiseinhell.BlacksmithScreen;
import br.com.srsups.paradiseinhell.ArenaRewardScreen;
import br.com.srsups.paradiseinhell.PermanentBonuses;
import br.com.srsups.paradiseinhell.Profession;
import br.com.srsups.paradiseinhell.GameScreen;
import br.com.srsups.paradiseinhell.BossRoomScreen;
import br.com.srsups.paradiseinhell.RegionDefinition;
import br.com.srsups.paradiseinhell.RunSession;
import com.badlogic.gdx.Gdx;
import java.util.Arrays;

/** Launches the desktop (LWJGL3) application. */
public class Lwjgl3Launcher {
    public static void main(String[] args) throws Throwable {
        boolean audioSmoke=Arrays.asList(args).contains("--audio-smoke-test");
        boolean displaySmoke=Arrays.asList(args).contains("--display-smoke-test");
        boolean smoke=audioSmoke||displaySmoke||Arrays.asList(args).contains("--smoke-test");
        var crashLog=smoke?br.com.srsups.paradiseinhell.CrashLog.memory():br.com.srsups.paradiseinhell.CrashLog.file(
            br.com.srsups.paradiseinhell.FileProfileStore.defaultPath().resolveSibling("diagnostics"));
        crashLog.install();
        try {
            if(StartupHelper.startNewJvmIfRequired())return; // Includes startup before the OpenGL application exists.
            createApplication(smoke,audioSmoke,displaySmoke);
        } catch(Throwable failure) {
            crashLog.capture(Thread.currentThread().getName(),failure);
            throw failure; // Preserve the original failure and the launcher's nonzero exit status.
        }
    }

    private static Lwjgl3Application createApplication(boolean smokeTest,boolean audioSmoke,boolean displaySmoke) {
        Main game = smokeTest ? new Main(ProfileStore.memory()) {
            private int frames;
            private boolean rendering;
            @Override public void render() {
                if(rendering)return;
                rendering=true;
                try {
                super.render();
                if(frames==1) {
                    Lwjgl3WindowPlacement placement=new Lwjgl3WindowPlacement();
                    var monitor=placement.display();var window=placement.window();
                    if(monitor.bounds().width()<=0||monitor.workArea().height()<=0||window.width()<=0)
                        throw new IllegalStateException("Native monitor geometry is unavailable");
                    System.out.println("PACKAGED_MONITOR_SMOKE_OK: native monitor, work area and logical window geometry");
                    if(displaySmoke)verifyDisplayModes();
                }
                if (frames == 2) setScreen(new GameScreen(this));
                if (frames == 4) {
                    RegionDefinition region = RegionDefinition.fromJson(
                        Gdx.files.internal(RegionDefinition.PROTOTYPE_ASSET).readString("UTF-8"));
                    GameScreen room=new GameScreen(this,RunSession.campaign(region));setScreen(room);
                    verifyXpCompaction(room);
                }
                if (frames == 6) {
                    RegionDefinition region = RegionDefinition.fromJson(
                        Gdx.files.internal(RegionDefinition.PROTOTYPE_ASSET).readString("UTF-8"));
                    RunSession session = RunSession.campaign(region);
                    for (var goal : session.arena().killGoals().entrySet())
                        for (int count = 0; count < goal.getValue(); count++) session.recordKill(goal.getKey());
                    session.enterArena("portoes");
                    BossRoomScreen room=new BossRoomScreen(this,session);setScreen(room);
                    verifyGuardianScene(room,session);
                }
                if (frames == 8) {
                    br.com.srsups.paradiseinhell.CaronteDialogue.select(profiles().profile());
                    setScreen(new RefugeScreen(this));
                }
                if (frames == 10) setScreen(new SaveSelectionScreen(this, false));
                if (frames == 12) {
                    RegionDefinition region = RegionDefinition.fromJson(
                        Gdx.files.internal(RegionDefinition.PROTOTYPE_ASSET).readString("UTF-8"));
                    RunSession session = RunSession.campaign(region, Profession.CACADOR, PermanentBonuses.NONE,
                        new java.util.Random() { @Override public float nextFloat() { return 0; } });
                    for (var goal : session.arena().killGoals().entrySet())
                        for (int count = 0; count < goal.getValue(); count++) session.recordKill(goal.getKey());
                    session.encounters().openBlacksmith();
                    setScreen(new BlacksmithScreen(this, session));
                }
                if (frames == 14 || frames == 16) {
                    RunSession session = RunSession.campaign(campaignRegion(), Profession.APOSTADOR);
                    for (var goal : session.arena().killGoals().entrySet())
                        for (int count = 0; count < goal.getValue(); count++) session.recordKill(goal.getKey());
                    session.enterArena(frames == 14 ? "cinzas" : "sombras");
                    for (var goal : session.arena().killGoals().entrySet())
                        for (int count = 0; count < goal.getValue(); count++) session.recordKill(goal.getKey());
                    setScreen(new ArenaRewardScreen(this, session));
                }
                if (frames == 18) setScreen(new br.com.srsups.paradiseinhell.ProfessionScreen(this, campaignRegion()));
                if (frames == 19) setScreen(new br.com.srsups.paradiseinhell.DifficultyScreen(this, Profession.CACADOR, campaignRegion()));
                if (frames == 20 || frames == 22 || frames == 24 || frames == 26) {
                    Profession profession = Profession.values()[4 + (frames - 20) / 2];
                    RunSession session = RunSession.campaign(campaignRegion(), profession);
                    session.applyUpgrade(br.com.srsups.paradiseinhell.Upgrade.CHOQUE);
                    session.applyUpgrade(br.com.srsups.paradiseinhell.Upgrade.QUEIMADURA);
                    session.applyUpgrade(br.com.srsups.paradiseinhell.Upgrade.IMPACTO);
                    setScreen(new GameScreen(this, session));
                }
                if(frames==27) setScreen(br.com.srsups.paradiseinhell.FarmerQuestScreen.journal(this));
                if(frames==28) {
                    RunSession session=RunSession.demo(Profession.SACERDOTE);
                    session.applyUpgrade(br.com.srsups.paradiseinhell.Upgrade.CADENCIA); session.advance(4); session.end();
                    br.com.srsups.paradiseinhell.RunReport report=shared().settle(session,br.com.srsups.paradiseinhell.RunOutcome.ABANDONED,0);
                    setScreen(new br.com.srsups.paradiseinhell.RunReportScreen(this,report,()->new RefugeScreen(this)));
                    if(!reportExports().export(shared().progress().history(),report))
                        throw new IllegalStateException("Packaged report export did not complete in memory");
                    getScreen().render(0);
                    System.out.println("PACKAGED_REPORT_EXPORT_SMOKE_OK: report screen, local bundle serialization and memory-only storage");
                    verifyRunReportContext(report);
                }
                if(frames==29) {
                    setScreen(new br.com.srsups.paradiseinhell.VideoSettingsScreen(this,
                        ()->new br.com.srsups.paradiseinhell.MenuScreen(this)));
                    getScreen().render(0); // Render bundled video UI without changing the diagnostic window's mode.
                    setScreen(new br.com.srsups.paradiseinhell.OpeningScreen(this,
                        profiles().profile().characterId(),false,()->new br.com.srsups.paradiseinhell.MenuScreen(this)));
                    getScreen().render(.05f);
                    System.out.println("PACKAGED_OPENING_SMOKE_OK: layered atlas, timeline and subtitles");
                    setScreen(new br.com.srsups.paradiseinhell.ControlsSettingsScreen(this,
                        ()->new br.com.srsups.paradiseinhell.MenuScreen(this)));
                    getScreen().render(0);
                    System.out.println("PACKAGED_CONTROLS_SMOKE_OK: settings panel, default bindings and memory preferences");
                    setScreen(new br.com.srsups.paradiseinhell.VideoSettingsScreen(this,
                        ()->new br.com.srsups.paradiseinhell.MenuScreen(this),true));
                    getScreen().render(0);
                    System.out.println("PACKAGED_HUD_SMOKE_OK: scale panel, sample indicators and memory preferences");
                    verifySceneGallery();
                    verifyCheckpoint();
                    verifyFlyingHorde();
                    verifyLocalDiagnostics();
                    verifyPlayerCornerCollision();
                    verifyCharacterSheet();
                    verifyFocusSuspension();
                }
                if(audioSmoke && frames==31) {
                    if(!Gdx.audio.getClass().getSimpleName().contains("OpenAL") || !audio().available())
                        throw new IllegalStateException("Native audio device is unavailable");
                    for(br.com.srsups.paradiseinhell.SoundCue cue:br.com.srsups.paradiseinhell.SoundCue.values()) {
                        audio().stopEffects();
                        if(!audio().play(cue))throw new IllegalStateException("Audio clip failed: "+cue);
                    }
                    audio().stopEffects();
                    setScreen(new br.com.srsups.paradiseinhell.AudioSettingsScreen(this,()->new br.com.srsups.paradiseinhell.MenuScreen(this)));
                }
                if(audioSmoke && frames==115) {
                    if(!audio().musicPlaying() || audio().musicPosition()<.1f)
                        throw new IllegalStateException("Packaged streaming music did not advance");
                    System.out.println("PACKAGED_AUDIO_SMOKE_OK: 24 native effects, streaming music, audio menu, bundled assets");
                }
                if (++frames >= (audioSmoke?120:30)) Gdx.app.exit();
                } finally {rendering=false;}
            }
            private void verifyFocusSuspension() {
                String personal=profiles().profile().toJson(),global=shared().progress().toJson();
                int[] renders={0};
                var underlying=new com.badlogic.gdx.ScreenAdapter() {
                    @Override public void render(float delta){renders[0]++;}
                };
                setScreen(underlying);
                var bridge=new DesktopFocusListener(this);
                bridge.focusLost();bridge.iconified(true);bridge.focusGained();
                super.render();
                if(focusSuspension().available()||renders[0]!=0||getScreen()!=underlying)
                    throw new IllegalStateException("Packaged focus bridge resumed a minimized screen");
                bridge.iconified(false);
                for(int i=0;i<8;i++)focusSuspension().advance(.05f,false,false);
                super.render();
                if(!focusSuspension().ready()||renders[0]!=0)
                    throw new IllegalStateException("Packaged focus return did not wait for explicit confirmation");
                // Controlled confirmation; real input guards are exercised by the separate OpenGL smoke.
                focusSuspension().advance(0,true,true);super.render();
                if(focusSuspension().blocking()||renders[0]!=0)
                    throw new IllegalStateException("Packaged focus confirmation did not consume its release frame");
                super.render();
                if(renders[0]!=1||!personal.equals(profiles().profile().toJson())||!global.equals(shared().progress().toJson()))
                    throw new IllegalStateException("Packaged focus suspension changed progress or lost its original screen");
                setScreen(new br.com.srsups.paradiseinhell.MenuScreen(this,true));getScreen().render(0);
                System.out.println("PACKAGED_FOCUS_SMOKE_OK: focus/minimization bridge, frozen screen, protected return and unchanged progression");
            }
            private void verifyCharacterSheet() {
                String personal=profiles().profile().toJson(),global=shared().progress().toJson();
                var batch=new com.badlogic.gdx.graphics.g2d.SpriteBatch();
                var shapes=new com.badlogic.gdx.graphics.glutils.ShapeRenderer();
                var font=br.com.srsups.paradiseinhell.UiTheme.bodyFont();
                try {
                    var projection=new com.badlogic.gdx.math.Matrix4().setToOrtho2D(0,0,960,540);
                    batch.setProjectionMatrix(projection);shapes.setProjectionMatrix(projection);
                    var sheet=refugeCharacterSheet();
                    if(!sheet.permanentKnown()||sheet.profession()!=profiles().profile().profession())
                        throw new IllegalStateException("Packaged refuge sheet did not read its actual character");
                    for(int page=0;page<br.com.srsups.paradiseinhell.CharacterSheetView.PAGE_COUNT;page++)
                        br.com.srsups.paradiseinhell.CharacterSheetView.draw(batch,shapes,font,sheet,page,"Diagnóstico em memória");
                    var demo=RunSession.demo(Profession.GUERREIRO);
                    var panel=new br.com.srsups.paradiseinhell.BoonPanel(demo,controls(),()->characterSheet(demo));
                    panel.toggle();panel.toggleSheet();panel.draw(batch,shapes,font,visuals());panel.movePage(1);panel.draw(batch,shapes,font,visuals());
                    if(!panel.showingSheet()||panel.pageCount()!=2||characterSheet(demo).resources().available()
                        ||!personal.equals(profiles().profile().toJson())||!global.equals(shared().progress().toJson()))
                        throw new IllegalStateException("Packaged character sheet changed progression or exposed campaign resources in the demo");
                    panel.close();
                    System.out.println("PACKAGED_CHARACTER_SHEET_SMOKE_OK: refuge attributes/progression and both demo sheet pages without changing saves");
                } finally {font.dispose();shapes.dispose();batch.dispose();}
            }
            private void verifyPlayerCornerCollision() {
                var input=(com.badlogic.gdx.Input)java.lang.reflect.Proxy.newProxyInstance(
                    com.badlogic.gdx.Input.class.getClassLoader(),new Class<?>[]{com.badlogic.gdx.Input.class},
                    (proxy,method,args)->switch(method.getName()) {
                        case "isKeyPressed" -> (int)args[0]==com.badlogic.gdx.Input.Keys.D||(int)args[0]==com.badlogic.gdx.Input.Keys.W;
                        case "isKeyJustPressed","isButtonPressed","isButtonJustPressed" -> false;
                        default -> method.invoke(Gdx.input,args);
                    });
                var controls=new br.com.srsups.paradiseinhell.GameControls(
                    new br.com.srsups.paradiseinhell.ControlSettingsService(br.com.srsups.paradiseinhell.ControlSettingsStore.memory()),()->input);
                var source=new com.badlogic.gdx.graphics.Texture(br.com.srsups.paradiseinhell.Art.ATLAS);
                var map=new br.com.srsups.paradiseinhell.TileMap(source) {
                    @Override public boolean ehSolido(float x,float y){return x>=16&&x<32&&y>=16&&y<32;}
                };
                try {
                    var actor=new br.com.srsups.paradiseinhell.Jogador(0,0,source,
                        new br.com.srsups.paradiseinhell.PlayerState(),(x,y)->{},visuals(),controls);
                    actor.update(.04f,map);
                    if(actor.x<=0||actor.y!=0||map.ehSolido(actor.x+15,actor.y+15))
                        throw new IllegalStateException("Packaged player entered a solid corner while moving diagonally");
                    System.out.println("PACKAGED_PLAYER_MOVEMENT_SMOKE_OK: real player update slides along a corner without entering the structure");
                } finally {map.dispose();source.dispose();}
            }
            private void verifyLocalDiagnostics() {
                String personal=profiles().profile().toJson(),global=shared().progress().toJson();
                if(diagnostics().frames().snapshot().totalFrames()==0)
                    throw new IllegalStateException("Packaged main loop did not collect frame observations");
                openDiagnostics();getScreen().render(.25f);
                var environment=diagnosticEnvironment();
                var report=diagnostics().report(environment);
                if(!diagnostics().export(environment)||diagnostics().directory().isBlank()
                    ||report.snapshot().frames().isEmpty()||!report.json().contains("glRenderer")
                    ||report.json().contains(profiles().profile().characterId())
                    ||!personal.equals(profiles().profile().toJson())||!global.equals(shared().progress().toJson()))
                    throw new IllegalStateException("Packaged diagnostics export failed or changed progression");
                setScreen(new br.com.srsups.paradiseinhell.MenuScreen(this,true));getScreen().render(0);
                System.out.println("PACKAGED_DIAGNOSTICS_SMOKE_OK: main loop observations, menu panel, technical export and memory-only storage");
                var log=br.com.srsups.paradiseinhell.CrashLog.memory();
                if(!log.capture("native-smoke",new IllegalStateException("Packaged synthetic Java failure"))
                    ||!log.latest().contains("Packaged synthetic Java failure"))
                    throw new IllegalStateException("Packaged Java crash formatter failed");
                System.out.println("PACKAGED_CRASH_LOG_SMOKE_OK: bounded Java failure formatting in memory without terminating the app");
            }
            private void verifyGuardianScene(BossRoomScreen room,RunSession session) {
                try {
                    var field=BossRoomScreen.class.getDeclaredField("intro");field.setAccessible(true);
                    var scene=(br.com.srsups.paradiseinhell.CutsceneDirector)field.get(room);
                    if(scene==null||scene.elapsed()!=0||room.sceneMode()!=BossRoomScreen.SceneMode.CUTSCENE)
                        throw new IllegalStateException("Packaged guardian scene did not begin on arena entry");
                    scene.advance(2);room.render(0);
                    var portrait=visuals().expanded().region(br.com.srsups.paradiseinhell.DialoguePortrait.GUARDIAN.regionName());
                    if(scene.dialogue()==null||room.sceneMode()!=BossRoomScreen.SceneMode.CUTSCENE||session.arenaElapsed()!=0)
                        throw new IllegalStateException("Packaged guardian conversation did not suspend combat");
                    scene.skip();
                    var complete=BossRoomScreen.class.getDeclaredMethod("completeIntro");complete.setAccessible(true);complete.invoke(room);
                    room.render(0);
                    if(room.sceneMode()!=BossRoomScreen.SceneMode.COMBAT
                        ||session.guardianIntroState()!=br.com.srsups.paradiseinhell.RunSceneState.SKIPPED||session.arenaElapsed()!=0)
                        throw new IllegalStateException("Packaged guardian conversation did not restore control safely");
                    if(portrait.getRegionWidth()<256||portrait.getRegionWidth()!=portrait.getTexture().getWidth())
                        throw new IllegalStateException("Packaged guardian portrait is missing or cropped from an actor sheet");
                    System.out.println("PACKAGED_GUARDIAN_SCENE_SMOKE_OK: immediate entry, actor sprites, dedicated portrait, dialogue, event director and protected handoff");
                } catch(ReflectiveOperationException failure) {throw new IllegalStateException("Packaged scene diagnostic failed",failure);}
            }
            private void verifyXpCompaction(GameScreen room) {
                try {
                    var orbsField=GameScreen.class.getDeclaredField("orbs");orbsField.setAccessible(true);
                    @SuppressWarnings("unchecked") var orbs=(java.util.List<br.com.srsups.paradiseinhell.OrbeXP>)orbsField.get(room);
                    var atlasField=GameScreen.class.getDeclaredField("atlas");atlasField.setAccessible(true);
                    var atlas=(com.badlogic.gdx.graphics.Texture)atlasField.get(room);
                    var sessionField=GameScreen.class.getDeclaredField("session");sessionField.setAccessible(true);
                    var run=(RunSession)sessionField.get(room);
                    long expected=orbs.stream().mapToLong(orb->orb.valorXP).sum();
                    for(int i=0;i<5000;i++) {
                        int value=i%3+1;expected+=value;
                        orbs.add(new br.com.srsups.paradiseinhell.OrbeXP(300+i%4*.1f,300+i%3*.1f,
                            br.com.srsups.paradiseinhell.Art.cell(atlas,1,3),value));
                    }
                    int count=orbs.size();float xp=run.player().getXpAtual();room.render(.05f);
                    if(orbs.size()>=count||orbs.stream().mapToLong(orb->orb.valorXP).sum()!=expected||run.player().getXpAtual()!=xp)
                        throw new IllegalStateException("Packaged arena did not compact uncollected XP without losing or granting it");
                    System.out.println("PACKAGED_XP_COMPACTION_SMOKE_OK: live arena compacts crystals and preserves uncollected XP");
                } catch(ReflectiveOperationException failure) {throw new IllegalStateException("Packaged XP diagnostic failed",failure);}
            }
            private void verifySceneGallery() {
                String sharedBefore=shared().progress().toJson(),personalBefore=profiles().profile().toJson();
                openScenes();getScreen().render(.25f);
                openGuardianPreview(()->new br.com.srsups.paradiseinhell.SceneGalleryScreen(this,
                    ()->new br.com.srsups.paradiseinhell.MenuScreen(this,true)));
                var room=(BossRoomScreen)getScreen();
                try {
                    var field=BossRoomScreen.class.getDeclaredField("intro");field.setAccessible(true);
                    var scene=(br.com.srsups.paradiseinhell.CutsceneDirector)field.get(room);
                    scene.advance(2);room.render(0);
                    if(!room.preview()||scene.dialogue()==null||!scene.speakerActor().equals("guardian"))
                        throw new IllegalStateException("Packaged guardian preview did not load its authored dialogue");
                    scene.skip();
                    var complete=BossRoomScreen.class.getDeclaredMethod("completeIntro");complete.setAccessible(true);complete.invoke(room);
                    if(!(getScreen() instanceof br.com.srsups.paradiseinhell.SceneGalleryScreen)
                        ||!personalBefore.equals(profiles().profile().toJson())||!sharedBefore.equals(shared().progress().toJson()))
                        throw new IllegalStateException("Packaged gallery preview changed progression or failed to return");
                    getScreen().render(.25f);
                    System.out.println("PACKAGED_SCENE_GALLERY_SMOKE_OK: gallery, packaged JSON script, logical speaker and preview without progression");
                } catch(ReflectiveOperationException failure) {throw new IllegalStateException("Packaged gallery diagnostic failed",failure);}
            }
            private void verifyCheckpoint() {
                if(!createCharacter(Profession.CACADOR,br.com.srsups.paradiseinhell.GameDifficulty.MEDIUM))
                    throw new IllegalStateException("Checkpoint diagnostic character was not created");
                RunSession run=RunSession.campaign(campaignRegion(),Profession.CACADOR);
                profiles().prepareRun(run);
                if(!profiles().saveCheckpoint(run,br.com.srsups.paradiseinhell.RunCheckpoint.Stage.ROOM_START))
                    throw new IllegalStateException("Checkpoint diagnostic could not save its memory profile");
                var loaded=br.com.srsups.paradiseinhell.CampaignProfile.fromJson(profiles().profile().toJson());
                var restored=loaded.checkpoint().restore(campaignRegion());
                if(!restored.id().equals(run.id())||restored.attemptSequence()!=1)
                    throw new IllegalStateException("Checkpoint JSON did not round-trip");
                if(run.context()==null||!run.context().equals(restored.context()))
                    throw new IllegalStateException("Checkpoint did not preserve its initial run context");
                setScreen(new br.com.srsups.paradiseinhell.ResumeRunScreen(this));getScreen().render(0);
                resumeCampaign();getScreen().render(0);
                finishRun(restored,br.com.srsups.paradiseinhell.RunOutcome.ABANDONED);
                if(profiles().profile().checkpoint()!=null||profiles().profile().pendingSettlement()!=null
                    ||profiles().profile().attempts()!=1)
                    throw new IllegalStateException("Checkpoint diagnostic did not complete its settlement");
                setScreen(new br.com.srsups.paradiseinhell.CheckpointSaveErrorScreen(this,"Diagnóstico em memória",()->{}));
                getScreen().render(0);
                System.out.println("PACKAGED_CHECKPOINT_SMOKE_OK: memory JSON, resume screens and terminal settlement");
            }
            private void verifyRunReportContext(br.com.srsups.paradiseinhell.RunReport report) {
                var context=report.context();
                if(context==null||!context.balanceRevision().equals(br.com.srsups.paradiseinhell.RunContext.CURRENT_REVISION)
                    ||!context.initialBonuses().equals(PermanentBonuses.NONE)
                    ||context.initialRarity()!=br.com.srsups.paradiseinhell.WeaponRarity.COMMON)
                    throw new IllegalStateException("Packaged report did not record the demo's actual starting context");
                String personal=profiles().profile().toJson(),global=shared().progress().toJson();
                var bundle=br.com.srsups.paradiseinhell.RunReportExport.create(shared().progress().history(),report);
                var json=new com.badlogic.gdx.utils.JsonReader().parse(bundle.json());
                if(!bundle.reports().stream().allMatch(value->value.equals(br.com.srsups.paradiseinhell.RunReport.fromJson(
                    json.get("reports").get(bundle.reports().indexOf(value))))))
                    throw new IllegalStateException("Packaged report export lost its initial context");
                try {
                    var screen=(br.com.srsups.paradiseinhell.RunReportScreen)getScreen();
                    var page=br.com.srsups.paradiseinhell.RunReportScreen.class.getDeclaredField("page");page.setAccessible(true);
                    page.setInt(screen,screen.pageCount()-1);screen.render(0);
                } catch(ReflectiveOperationException failure) {throw new IllegalStateException("Packaged context page diagnostic failed",failure);}
                if(!personal.equals(profiles().profile().toJson())||!global.equals(shared().progress().toJson()))
                    throw new IllegalStateException("Packaged context page changed progression");
                System.out.println("PACKAGED_RUN_CONTEXT_SMOKE_OK: initial context, JSON export, context page and unchanged progression");
            }
            private void verifyFlyingHorde() {
                var schedule=new br.com.srsups.paradiseinhell.HordeSchedule(42);
                schedule.update(32,32,true,br.com.srsups.paradiseinhell.ArenaVariation.BALANCED,0);
                if(schedule.allowsRegularSpawns())throw new IllegalStateException("Missing pre-horde quiet window");
                var first=schedule.update(35,35,true,br.com.srsups.paradiseinhell.ArenaVariation.BALANCED,0);
                if(first.isEmpty()||first.getFirst().kind()!=br.com.srsups.paradiseinhell.HordeSchedule.Kind.FLYER)
                    throw new IllegalStateException("Missing first flying horde");
                var source=new com.badlogic.gdx.graphics.Texture(br.com.srsups.paradiseinhell.Art.ATLAS);
                var batch=new com.badlogic.gdx.graphics.g2d.SpriteBatch();
                var actor=new br.com.srsups.paradiseinhell.Inimigo(220,130,source,visuals());
                try {
                    actor.configureFlyer();
                    var navigation=new br.com.srsups.paradiseinhell.EnemyNavigation((x,y)->false);navigation.update(0,120,120);
                    batch.getProjectionMatrix().setToOrtho2D(0,0,480,270);batch.begin();
                    for(int frame=0;frame<br.com.srsups.paradiseinhell.FlyerArt.FLIGHT_FRAMES;frame++) {
                        actor.update(br.com.srsups.paradiseinhell.FlyerArt.FRAME_SECONDS,navigation);actor.draw(batch);
                    }
                    actor.sofrerDano(1);actor.draw(batch);
                    visuals().reactions().draw(batch,"flyer",br.com.srsups.paradiseinhell.ActorReaction.State.DEATH,
                        br.com.srsups.paradiseinhell.ActorAnimation.Direction.DOWN_LEFT,1,260,130,actor.drawBodySize());
                    batch.end();
                    if(actor.getXpDrop()!=br.com.srsups.paradiseinhell.StygianFlyer.XP||actor.isArcher())
                        throw new IllegalStateException("Flying role was not configured");
                } finally {actor.dispose();batch.dispose();source.dispose();}
                schedule.update(40,40,true,br.com.srsups.paradiseinhell.ArenaVariation.BALANCED,0);
                if(schedule.allowsRegularSpawns())throw new IllegalStateException("Missing post-horde respite");
                schedule.update(44,44,true,br.com.srsups.paradiseinhell.ArenaVariation.BALANCED,0);
                if(!schedule.allowsRegularSpawns())throw new IllegalStateException("Regular spawning did not resume");
                System.out.println("PACKAGED_FLYING_HORDE_SMOKE_OK: quiet windows, flying role, flight/hurt/death sprites and resumed pacing");
            }
        } : new Main(new br.com.srsups.paradiseinhell.GdxVideoBackend(new Lwjgl3WindowPlacement()));
        Lwjgl3ApplicationConfiguration configuration = getDefaultConfiguration();
        // One tuple-based bridge handles focus and minimization without duplicate pause/resume callbacks.
        configuration.setPauseWhenLostFocus(false);configuration.setPauseWhenMinimized(false);
        if(!smokeTest)configuration.setWindowListener(new DesktopFocusListener(game));
        if (smokeTest) {
            configuration.setInitialVisible(false);
            configuration.disableAudio(!audioSmoke);
        }
        return new Lwjgl3Application(game, configuration);
    }

    /** Hidden diagnostic, with no preference writes. Fullscreen requests the desktop's existing native mode. */
    private static void verifyDisplayModes() {
        var backend=new br.com.srsups.paradiseinhell.GdxVideoBackend(new Lwjgl3WindowPlacement());
        var original=backend.snapshot();
        try {
            for(var mode:br.com.srsups.paradiseinhell.VideoSettings.Mode.values()) {
                var target=backend.adapt(original.settings().withMode(mode));
                if(!backend.apply(target)||!backend.matches(target))
                    throw new IllegalStateException("Native display-mode check failed: "+mode);
            }
        } finally {
            if(!backend.restore(original)||!backend.matches(original.settings()))
                throw new IllegalStateException("Native display-mode check could not restore the original window");
        }
        System.out.println("PACKAGED_DISPLAY_MODES_SMOKE_OK: windowed, borderless, native fullscreen and restored window");
    }

    private static Lwjgl3ApplicationConfiguration getDefaultConfiguration() {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("Paradise in Hell - Em desenvolvimento");
        //// Vsync limits the frames per second to what your hardware can display, and helps eliminate
        //// screen tearing. This setting doesn't always work on Linux, so the line after is a safeguard.
        configuration.useVsync(true);
        //// Limits FPS to the refresh rate of the currently active monitor, plus 1 to try to match fractional
        //// refresh rates. The Vsync setting above should limit the actual FPS to match the monitor.
        configuration.setForegroundFPS(Lwjgl3ApplicationConfiguration.getDisplayMode().refreshRate + 1);
        //// If you remove the above line and set Vsync to false, you can get unlimited FPS, which can be
        //// useful for testing performance, but can also be very stressful to some hardware.
        //// You may also need to configure GPU drivers to fully disable Vsync; this can cause screen tearing.

        configuration.setWindowedMode(960, 540);
        configuration.setWindowSizeLimits(640,360,-1,-1);
        //// You can change these files; they are in lwjgl3/src/main/resources/ .
        //// They can also be loaded from the root of assets/ .
        configuration.setWindowIcon("libgdx128.png", "libgdx64.png", "libgdx32.png", "libgdx16.png");
        return configuration;
    }
}
