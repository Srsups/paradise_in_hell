package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.util.ArrayList;
import java.util.List;

/** Boss arena owns graphics/entities; the same session supplies player progression. */
public final class BossRoomScreen extends ScreenAdapter implements FocusInputScreen {
    public enum SceneMode { CUTSCENE, SAVE_PENDING, COMBAT }
    private SceneMode sceneMode;
    private CutsceneDirector intro;
    private final GuardianSceneUi sceneUi=new GuardianSceneUi();
    private EquippedArt.Body scenePlayerBody;
    private float sceneInputDelay=.2f,handoffDelay;
    private boolean sceneReleased,skipQuestion,handoff;
    public SceneMode sceneMode(){return sceneMode;}
    private final Main game;
    private final java.util.function.Supplier<com.badlogic.gdx.Screen> previewReturn;
    public boolean preview(){return previewReturn!=null;}
    private final RunSession session;
    private final PlayerState stats;
    private final BoonPanel boonPanel;
    private float sheetDelay;
    private boolean sheetMouseReleased;
    private final AudioPanel audioPanel;
    private final TutorialGuide tutorial;
    private final TutorialPanel tutorialPanel;
    private final VideoPanel videoPanel;
    private final ControlsPanel controlsPanel;
    private final CombatFeedback feedback;
    private final SparkCast sparkCast = new SparkCast();
    private final com.badlogic.gdx.math.Matrix4 impactProjection = new com.badlogic.gdx.math.Matrix4();
    private SpriteHitbox[] hitboxes;
    private EquippedArt.Body bossBody;
    private final ActorAnimation bossMotion=new ActorAnimation();
    private final ActorReaction bossReaction=new ActorReaction(.18f,1);
    private ReactionArt.Body bossReactionBody;
    private ActorAnimation.Direction bossReactionDirection=ActorAnimation.Direction.DOWN;
    private final BossEncounter boss;
    private final GuardianArena guardianArena;
    private final CombatEffects effects;
    private final java.util.Random combatRandom = new java.util.Random();
    private EnemyNavigation navigation;
    private final FitViewport world = new FitViewport(480, 270), hud = new FitViewport(960, 540);
    private final HudScaleRenderer hudScaleRenderer=new HudScaleRenderer();
    private final List<Projetil> projectiles = new ArrayList<>();
    private final List<DamageNumber> damageNumbers = new ArrayList<>();
    private SpriteBatch batch;
    private ShapeRenderer shapes;
    private BitmapFont font;
    private Texture atlas;
    private Animation<TextureRegion> animation;
    private TileMap map;
    private Jogador player;
    private boolean paused, disposed,endingStarted,hideEndingPlayer,hideEndingBoss;
    private float stateTime, hitCooldown, slashTimer, slashAngle, slashX, slashY;
    private WeaponType slashWeapon;
    private float slashReach;

    public BossRoomScreen(Main game, RunSession session) {
        this(game,session,null);
    }
    public static BossRoomScreen preview(Main game,Profession profession,java.util.function.Supplier<com.badlogic.gdx.Screen> returnTo){
        return new BossRoomScreen(game,GuardianPreview.session(profession),java.util.Objects.requireNonNull(returnTo));
    }
    private BossRoomScreen(Main game,RunSession session,java.util.function.Supplier<com.badlogic.gdx.Screen> returnTo) {
        if (session.isDemo() || session.arena().kind() != ArenaDefinition.Kind.BOSS_ROOM)
            throw new IllegalStateException("Not a boss room");
        this.game = game; this.session = session; this.stats = session.player();
        previewReturn=returnTo;
        videoPanel = new VideoPanel(game);
        controlsPanel = new ControlsPanel(game);
        tutorial = session.tutorial();
        tutorialPanel = preview()?null:new TutorialPanel(game, tutorial, session.characterId(), false, stats.getProfession());
        audioPanel=new AudioPanel(game);feedback=new CombatFeedback(game.audio());
        effects=new CombatEffects(session.statistics());
        boonPanel = new BoonPanel(session,game.controls(),()->game.characterSheet(session));
        boss = new BossEncounter(session.enemyDifficulty());
        guardianArena=new GuardianArena(session.enemyDifficulty().damageMultiplier());
        sceneMode=entryMode(session.guardianIntroState(),preview());
    }
    static SceneMode entryMode(RunSceneState state,boolean preview){
        return preview||java.util.Objects.requireNonNull(state)==RunSceneState.PENDING?SceneMode.CUTSCENE:SceneMode.COMBAT;
    }
    @Override public void show() {
        Gdx.input.setInputProcessor(null);
        boss.divineWard().enable(!preview()&&session.spark().unlocked());
        batch = new SpriteBatch(); shapes = new ShapeRenderer(); font = UiTheme.bodyFont();
        atlas = new Texture(Art.ATLAS);
        atlas.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        animation = new Animation<>(0.25f, Art.cell(atlas, 2, 1), Art.cell(atlas, 3, 1));
        animation.setPlayMode(Animation.PlayMode.LOOP);
        hitboxes = new SpriteHitbox[]{Art.hitbox(animation.getKeyFrames()[0]), Art.hitbox(animation.getKeyFrames()[1])};
        bossBody=game.visuals().equipped().body("guardian");
        bossReactionBody=game.visuals().reactions().body("guardian");
        map = new TileMap(atlas,game.visuals().scenery(),SceneryTheme.GUARDIAN);
        map.gerarAreaInicialSegura(240, 112, 64);
        map.setBounds(BossEncounter.MIN_X, BossEncounter.MIN_Y,
            BossEncounter.MAX_X - BossEncounter.MIN_X, BossEncounter.MAX_Y - BossEncounter.MIN_Y);
        boolean seen=session.guardianIntroState()==RunSceneState.COMPLETED||session.guardianIntroState()==RunSceneState.SKIPPED;
        player = new Jogador(232, seen?88:sceneMode==SceneMode.CUTSCENE?64:48, atlas, stats, this::attack, game.visuals(), game.controls());
        scenePlayerBody=game.visuals().equipped().body(EquippedArt.actor(stats.getProfession(),stats.getWeapon()));
        if(sceneMode==SceneMode.CUTSCENE)stats.stopDirectedMotion();
        if(seen){player.directed(.2f,240,96,ActorAnimation.Direction.UP,false);player.directed(.2f,240,96,ActorAnimation.Direction.UP,false);}
        navigation = new EnemyNavigation(map::ehSolido);
        session.necromancy().enterRoom(player.x + 8, player.y + 8);
        world.getCamera().position.set(240, 135, 0); world.getCamera().update();
        map.update(world.getCamera());
        session.statistics().observeBoss(boss);
        game.controls().blockUntilReleased();
        if(sceneMode==SceneMode.CUTSCENE)beginIntro();
    }
    @Override public void resize(int width, int height) {
        world.update(width, height); hud.update(width, height, true);
        applySceneCamera();
        if (map != null) map.update(world.getCamera());
    }
    @Override public void render(float delta) {
        if (disposed) return;
        if (controlsPanel.input(delta,hud.unproject(new Vector2(Gdx.input.getX(),Gdx.input.getY())))) { videoPanel.suspendInput();suspendSceneInput();draw(); return; }
        if (videoPanel.input(delta,hud.unproject(new Vector2(Gdx.input.getX(),Gdx.input.getY())))) { suspendSceneInput();draw(); return; }
        if (tutorialPanel!=null&&tutorialPanel.input(hud.unproject(new Vector2(Gdx.input.getX(), Gdx.input.getY())))) { suspendSceneInput();draw(); return; }
        boolean audioWasOpen=audioPanel.open();
        if(audioWasOpen)audioPanel.input(hud.unproject(new Vector2(Gdx.input.getX(),Gdx.input.getY())));
        else if(!boonPanel.open() && Gdx.input.isKeyJustPressed(Input.Keys.O))audioPanel.toggle();
        if(audioWasOpen || audioPanel.open()){suspendSceneInput();draw();return;}
        boolean panelWasOpen = boonPanel.open();
        if (game.controls().justPressed(ControlAction.BOONS)) boonPanel.toggle();
        else if (boonPanel.open() && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) boonPanel.close();
        if(!panelWasOpen&&boonPanel.open()){sheetDelay=.2f;sheetMouseReleased=false;}
        if (boonPanel.open()) {
            sheetDelay=Math.max(0,sheetDelay-(Float.isFinite(delta)?Math.max(0,delta):0));
            sheetMouseReleased|=!Gdx.input.isButtonPressed(Input.Buttons.LEFT)&&!game.controls().physicallyPressed(ControlAction.ATTACK);
            Vector2 pointer=hud.unproject(new Vector2(Gdx.input.getX(),Gdx.input.getY()));
            if(panelWasOpen&&sheetDelay==0&&(Gdx.input.isKeyJustPressed(Input.Keys.C)
                ||sheetMouseReleased&&Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)&&boonPanel.boundsSheet().contains(pointer)))
                boonPanel.toggleSheet();
            else if(panelWasOpen&&sheetDelay==0&&(Gdx.input.isKeyJustPressed(Input.Keys.J)
                ||sheetMouseReleased&&Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)&&boonPanel.boundsSynergies().contains(pointer)))
                boonPanel.toggleSynergies();
            if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) boonPanel.movePage(-1);
            if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) boonPanel.movePage(1);
        }
        if(panelWasOpen&&!boonPanel.open())game.controls().blockUntilReleased();
        if (panelWasOpen || boonPanel.open()) { suspendSceneInput();draw(); return; }
        delta = Math.min(delta, 0.05f);
        if(sceneMode!=SceneMode.COMBAT){
            updateScene(delta);
            if(game.getScreen()==this)draw();
            return;
        }
        if(handoff){
            handoffDelay=Math.max(0,handoffDelay-delta);
            if(handoffDelay==0&&!sceneInputsHeld()){handoff=false;game.controls().blockUntilReleased();}
            draw();return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) paused = !paused;
        if (paused) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
                game.finishRun(session, RunOutcome.ABANDONED); return;
            }
        } else {
            game.controls().bufferCombatPresses();
            float simulationDelta = feedback.impact().advance(delta, game.hudSettings().value());
            if (simulationDelta > 0 || delta == 0 && feedback.impact().remaining() == 0) {
                update(simulationDelta);
                game.controls().discardBufferedCombatPresses();
            }
        }
        if (game.getScreen() != this) return;
        draw();
    }
    private void applySceneCamera(){
        OrthographicCamera camera=(OrthographicCamera)world.getCamera();
        if(sceneMode==SceneMode.CUTSCENE&&intro!=null){var pose=intro.camera();camera.position.set(pose.x(),pose.y(),0);camera.zoom=pose.zoom();}
        else {camera.position.set(240,135,0);camera.zoom=1;}
        camera.update();
    }
    private boolean sceneInputsHeld(){
        return Gdx.input.isButtonPressed(Input.Buttons.LEFT)||Gdx.input.isKeyPressed(Input.Keys.ENTER)
            ||Gdx.input.isKeyPressed(Input.Keys.ESCAPE)||Gdx.input.isKeyPressed(Input.Keys.SPACE)
            ||game.controls().physicallyPressed(ControlAction.ATTACK)||game.controls().physicallyPressed(ControlAction.INTERACT);
    }
    private void resetSceneInput(){sceneInputDelay=.2f;sceneReleased=false;game.controls().blockUntilReleased();}
    private void suspendSceneInput(){
        if(sceneMode!=SceneMode.COMBAT){resetSceneInput();if(intro!=null)intro.pause(true);game.audio().stopEmitter(this);}
    }
    private void updateScene(float delta){
        Vector2 pointer=hud.unproject(new Vector2(Gdx.input.getX(),Gdx.input.getY()));
        sceneInputDelay=Math.max(0,sceneInputDelay-delta);sceneReleased|=!sceneInputsHeld();
        boolean ready=sceneReleased&&sceneInputDelay==0;
        boolean click=Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if(sceneMode==SceneMode.SAVE_PENDING){
            if(ready&&(Gdx.input.isKeyJustPressed(Input.Keys.ENTER)||Gdx.input.isKeyJustPressed(Input.Keys.S)
                ||click&&sceneUi.retry.contains(pointer))){resetSceneInput();saveIntroResult();}
            return;
        }
        if(skipQuestion){
            if(ready&&(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)||click&&sceneUi.no.contains(pointer))){skipQuestion=false;resetSceneInput();}
            else if(ready&&(Gdx.input.isKeyJustPressed(Input.Keys.ENTER)||click&&sceneUi.yes.contains(pointer))){
                skipQuestion=false;intro.skip();completeIntro();
            }
            return;
        }
        if(paused){
            if(ready&&(Gdx.input.isKeyJustPressed(Input.Keys.SPACE)||Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE))){paused=false;resetSceneInput();}
            return;
        }
        intro.pause(false);
        if(ready&&(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)||click&&sceneUi.skip.contains(pointer))){
            skipQuestion=true;intro.pause(true);resetSceneInput();game.audio().stopEmitter(this);return;
        }
        if(ready&&Gdx.input.isKeyJustPressed(Input.Keys.SPACE)){paused=true;intro.pause(true);resetSceneInput();game.audio().stopEmitter(this);return;}
        if(Gdx.input.isKeyJustPressed(Input.Keys.T)&&intro.dialogue()!=null)intro.instantText(!intro.dialogue().instant());
        if(ready&&(Gdx.input.isKeyJustPressed(Input.Keys.ENTER)||game.controls().justPressed(ControlAction.INTERACT)
            ||click&&sceneUi.panel.contains(pointer))){intro.accept();resetSceneInput();}
        String before=intro.currentActionId();intro.advance(delta);
        var actor=intro.player();player.directed(delta,actor.x(),actor.y(),actor.direction(),actor.moving());
        applySceneCamera();map.update(world.getCamera());
        SoundCue sound;while((sound=intro.pollSound())!=null)game.audio().play(sound,this);
        if(!java.util.Objects.equals(before,intro.currentActionId()))resetSceneInput();
        if(intro.finished())completeIntro();
    }
    private void beginIntro(){
        guardianArena.clear();game.audio().stopEmitter(guardianArena);
        intro=new CutsceneDirector(GuardianIntro.script(),player.x+8,player.y+8,boss.x(),boss.y());
        sceneMode=SceneMode.CUTSCENE;stats.stopDirectedMotion();resetSceneInput();
        game.audio().stopEmitter(this);projectiles.clear();effects.clear();feedback.clear();
    }
    private void completeIntro(){
        if(sceneMode!=SceneMode.CUTSCENE||!intro.finished())return;
        if(preview()){closePreview();return;}
        var actor=intro.player();player.directed(.2f,actor.x(),actor.y(),actor.direction(),false);
        stats.stopDirectedMotion();stats.setWalkingSpeedLimit(Float.POSITIVE_INFINITY);
        session.finishGuardianIntro(intro.skipped());sceneMode=SceneMode.SAVE_PENDING;resetSceneInput();
        game.audio().stopEmitter(this);applySceneCamera();map.update(world.getCamera());saveIntroResult();
    }
    private void saveIntroResult(){
        if(preview()){closePreview();return;}
        if(session.attemptSequence()>0&&!game.profiles().saveCheckpoint(session,RunCheckpoint.Stage.ROOM_START))return;
        sceneMode=SceneMode.COMBAT;paused=false;handoff=true;handoffDelay=.2f;stateTime=0;
        game.controls().blockUntilReleased();
    }
    private void update(float delta) {
        if(preview())return;
        float bossHealthBefore=boss.health();
        bossReaction.advance(delta);
        session.advance(delta);feedback.advance(delta);
        sparkCast.advance(delta);
        if (game.controls().justPressedOrBuffered(ControlAction.SWITCH_TOOL)) stats.switchTool();
        boolean wasEnraged=boss.enraged(),wasLocked=boss.leapLocked();
        BossEncounter.State beforeState=boss.state();
        stateTime += delta;
        hitCooldown = Math.max(0, hitCooldown - delta);
        slashTimer = Math.max(0, slashTimer - delta);
        stats.setWalkingSpeedLimit(boss.walkingSpeedLimit());
        effects.update(delta,java.util.List.of(boss),navigation::clearLine);
        Vector2 guardAim = world.unproject(new Vector2(Gdx.input.getX(), Gdx.input.getY()));
        stats.setGuard(game.controls().pressed(ControlAction.GUARD), guardAim.x - player.x - 8, guardAim.y - player.y - 8);
        player.aim(guardAim.x-player.x-8,guardAim.y-player.y-8);
        if(!stats.estaMorto()&&game.controls().justPressedOrBuffered(ControlAction.SPARK)
            &&sparkCast.tryCast(session.spark(),player.x+8,player.y+8,guardAim.x,guardAim.y,java.util.List.of(boss),navigation::clearLine)==SparkCast.Result.CAST)
            game.audio().play(SoundCue.RETALIATION);
        boolean wasDashing=stats.isDashing();float motionX=player.x+8,motionY=player.y+8;
        player.update(delta,map);
        if (Vector2.dst2(motionX, motionY, player.x + 8, player.y + 8) > .0001f) tutorialPanel.observe(TutorialTopic.MOVE);
        if (!wasDashing && stats.isDashing()) tutorialPanel.observe(TutorialTopic.DASH);
        feedback.dash(stats.getWeapon(),motionX,motionY,player.x+8,player.y+8,!wasDashing && stats.isDashing(),stats.isDashing());
        if(!wasDashing&&stats.isDashing())effects.dash(stats,motionX,motionY,player.x+8,player.y+8,java.util.List.of(boss),navigation::clearLine);
        for (Projetil projectile : projectiles) {
            float beforeX = projectile.x, beforeY = projectile.y;
            projectile.update(delta, map);
            if(!projectile.deveSerRemovido)feedback.trail(stats.getWeapon(),projectile.x,projectile.y,beforeX,beforeY);
            if (boss.targetable() && !projectile.deveSerRemovido && bossHitbox().sweptHits(beforeX, beforeY,
                    projectile.x, projectile.y, projectile.hitRadius())) {
                hurtBoss(projectile.dano,projectile.bonus); projectile.deveSerRemovido = true;
            }
        }
        projectiles.removeIf(projectile -> projectile.deveSerRemovido);
        if (stats.possuiAura() && boss.targetable()) {
            float radius = stats.getRaioAura() + BossEncounter.RADIUS;
            if (Vector2.dst2(player.x + 8, player.y + 8, boss.x(), boss.y()) <= radius * radius) {
                session.statistics().deal(boss,stats.getDanoAura() * delta,DamageSource.AURA);
                effects.onHit(stats, boss, java.util.List.of(boss), player.x + 8, player.y + 8, navigation::clearLine, false);
            }
        }
        session.necromancy().update(delta, player.x + 8, player.y + 8, java.util.List.of(boss), map::ehSolido, navigation::clearLine);
        float beforeBossX=boss.x(),beforeBossY=boss.y();
        boss.update(delta, player.x + 8, player.y + 8, player.hitbox().overlaps(bossHitbox()));
        long arenaWarning=guardianArena.warningId();
        var arenaPhase=guardianArena.phase();
        guardianArena.advance(delta,!boss.defeated()&&boss.enraged(),boss.attack()==BossEncounter.Attack.LEAP);
        if(guardianArena.phase()==GuardianArena.Phase.WARNING&&guardianArena.warningId()!=arenaWarning)
            game.audio().play(SoundCue.ARCHER_WARNING,guardianArena);
        if(arenaPhase!=GuardianArena.Phase.DORMANT&&guardianArena.phase()==GuardianArena.Phase.DORMANT)
            game.audio().stopEmitter(guardianArena);
        bossMotion.advance(delta,boss.x()-beforeBossX,boss.y()-beforeBossY);
        stats.setWalkingSpeedLimit(boss.walkingSpeedLimit());
        if(beforeState!=BossEncounter.State.TELEGRAPH && boss.state()==BossEncounter.State.TELEGRAPH || !wasEnraged && boss.enraged())
            game.audio().play(SoundCue.BOSS_WARNING);
        if(!wasLocked && boss.leapLocked())game.audio().play(SoundCue.RED_LOCK);
        if (hitCooldown <= 0) {
            List<CombatHit> hits=boss.hits();
            CombatHit floorHit=guardianArena.pollHit(player.hitbox()::overlapsCircle);
            if(floorHit!=null){hits=new ArrayList<>(hits);hits.add(floorHit);}
            if(!hits.isEmpty()){
                CombatDefense.resolve(stats, hits, player.x + 8, player.y + 8, boss, combatRandom,session.statistics(),
                    feedback.defenseObserver(stats.getWeapon(),player.x+8,player.y+8,boss.x(),boss.y()));
                hitCooldown = 0.35f;
            }
        }
        for (DamageNumber number : damageNumbers) number.update(delta);
        damageNumbers.removeIf(DamageNumber::deveSerRemovido);
        if(!boss.defeated() && boss.health()<bossHealthBefore && bossReaction.hurt())
            bossReactionDirection=EncounterAnimation.boss(boss,bossMotion).direction();
        player.syncReaction();
        if (stats.estaMorto()) {
            if (stats.possuiRessurreicao()) { stats.usarRessurreicao(); player.syncReaction();feedback.resurrect(player.x+8,player.y+8); hitCooldown = 0.35f; }
            else { finish(false); return; }
        }
        if (boss.defeated()) finish(true);
        else tutorialPanel.advance(delta, tutorialContext());
    }
    private TutorialGuide.Context tutorialContext() {
        boolean active = !paused && !endingStarted && !controlsPanel.open() && !videoPanel.open() && !tutorialPanel.open() && !boonPanel.open() && !audioPanel.open();
        return new TutorialGuide.Context(TutorialGuide.Place.GUARDIAN, active,
            boss.state() != BossEncounter.State.RECOVERY || !game.profiles().error().isEmpty(), false,
            stats.getXpAtual() > 0 || stats.getNivel() > 1, false);
    }
    private void attack(float x, float y) {
        if (preview()||sceneMode!=SceneMode.COMBAT||handoff||paused||boss.defeated()) return;
        Vector2 direction = world.unproject(new Vector2(Gdx.input.getX(), Gdx.input.getY())).sub(x, y);
        if (direction.isZero()) return;
        tutorialPanel.observe(TutorialTopic.ATTACK);
        WeaponType weapon = stats.getWeapon();
        feedback.attack(weapon,x,y,direction.x,direction.y);
        if (weapon.isMelee()) {
            WeaponBonus bonus=stats.boons().beginAttack();
            slashX = x; slashY = y; slashAngle = direction.angleDeg();
            slashWeapon = weapon; slashReach = stats.meleeReach(); slashTimer = DivineVisuals.slashDuration(weapon);
            if (WeaponAttack.hits(weapon, x, y, direction.x, direction.y, boss.x(), boss.y(),
                    stats.meleeReach(), BossEncounter.RADIUS, navigation::clearLine)) hurtBoss(stats.getDano(),bonus);
        } else {
            Projetil projectile = new Projetil(x, y, direction.nor(), weapon == WeaponType.BOW ? game.visuals().region("arrow-0") : Art.cell(atlas, 0, 3), weapon);
            projectile.configure(stats);projectile.visuals(game.visuals()); projectiles.add(projectile);
        }
    }
    private void hurtBoss(float damage,WeaponBonus bonus) {
        if (!boss.targetable()) return;
        float before=Math.max(0,boss.health());
        session.statistics().deal(boss,damage,DamageSource.WEAPON);
        float actual = Math.max(0,before-Math.max(0,boss.health()));
        feedback.hit(stats.getWeapon(),boss.x(),boss.y(),actual,true,boss.defeated());
        effects.weaponBonus(boss,bonus);
        effects.onHit(stats, boss, java.util.List.of(boss), player.x + 8, player.y + 8, navigation::clearLine, true);
        if(actual > 0) DamageNumber.add(damageNumbers, DamageNumber.weapon(actual,boss.x(),boss.y()+28,stats.getWeapon()));
    }
    private void finish(boolean victory) {
        if(preview()){closePreview();return;}
        if(endingStarted)return;
        endingStarted=true;
        guardianArena.clear();game.audio().stopEmitter(guardianArena);
        String actor;
        ActorAnimation.Direction direction;
        float x,y,size,duration;
        if(victory) {
            tutorialPanel.observe(TutorialTopic.GUARDIAN);
            session.recordBossDefeat();hideEndingBoss=true;
            actor="guardian";direction=EncounterAnimation.boss(boss,bossMotion).direction();
            x=boss.x();y=boss.y();size=BossEncounter.DRAW_SIZE;duration=1;
        } else {
            hideEndingPlayer=true;
            actor=player.deathActor();direction=player.deathDirection();
            x=player.x+8;y=player.y+8;size=player.drawBodySize();duration=ActorReaction.DEATH_SECONDS;
        }
        feedback.clear();
        RunEndingScreen.Frame frame=RunEndingScreen.capture(world,this::draw,actor,direction,x,y,size);
        game.finishRun(session,victory?RunOutcome.VICTORY:RunOutcome.DEATH,next->new RunEndingScreen(game,frame,duration,next));
    }
    private SpriteHitbox bossHitbox() {
        if(bossHurtVisible())return bossReactionBody.hitbox(bossReaction,bossReactionDirection,boss.x(),boss.y(),BossEncounter.DRAW_SIZE);
        return bossBody.hitbox(EncounterAnimation.boss(boss,bossMotion),boss.x(),boss.y(),BossEncounter.DRAW_SIZE);
    }
    private boolean bossHurtVisible() {
        return (boss.state()==BossEncounter.State.INTRO||boss.state()==BossEncounter.State.RECOVERY)
            && bossReaction.state()==ActorReaction.State.HURT;
    }
    private void draw() {
        boolean active = sceneMode==SceneMode.COMBAT && !paused && !handoff && !endingStarted
            && !boonPanel.open() && !audioPanel.open() && !tutorialPanel.open() && !videoPanel.open() && !controlsPanel.open();
        if(!active){game.controls().discardBufferedCombatPresses();game.audio().stopEmitter(guardianArena);}
        ScreenUtils.clear(0.045f, 0.055f, 0.085f, 1);
        world.apply();
        impactProjection.set(world.getCamera().combined);
        if(active) impactProjection.translate(feedback.impact().offsetX(game.hudSettings().value()),
            feedback.impact().offsetY(game.hudSettings().value()),0);
        batch.setProjectionMatrix(impactProjection);
        batch.begin(); map.draw(batch);
        GuardianArenaVisuals.ground(batch,game.visuals(),guardianArena);
        DivineVisuals.ground(batch,game.visuals(),effects,stateTime);batch.end();
        shapes.setProjectionMatrix(impactProjection);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.03f, 0.04f, 0.06f, 0.9f);
        shapes.rect(0, 0, 480, BossEncounter.MIN_Y);
        shapes.rect(0, BossEncounter.MAX_Y, 480, 270 - BossEncounter.MAX_Y);
        shapes.rect(0, BossEncounter.MIN_Y, BossEncounter.MIN_X, BossEncounter.MAX_Y - BossEncounter.MIN_Y);
        shapes.rect(BossEncounter.MAX_X, BossEncounter.MIN_Y, 480 - BossEncounter.MAX_X, BossEncounter.MAX_Y - BossEncounter.MIN_Y);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        batch.begin();
        SceneryVisuals.boundary(batch,game.visuals().scenery(),SceneryTheme.GUARDIAN,BossEncounter.MIN_X,BossEncounter.MIN_Y,
            BossEncounter.MAX_X-BossEncounter.MIN_X,BossEncounter.MAX_Y-BossEncounter.MIN_Y);
        if(sceneMode!=SceneMode.COMBAT){
            if(intro==null){
                bossBody.draw(batch,bossBody.pose("idle",ActorAnimation.Direction.DOWN,(stateTime/1.6f)%1),boss.x(),boss.y(),BossEncounter.DRAW_SIZE);
                player.draw(batch);
            }else{
                var guardian=intro.guardian();var hero=intro.player();
                bossBody.draw(batch,bossBody.pose(guardian.clip(),guardian.direction(),guardian.progress()),guardian.x(),guardian.y(),BossEncounter.DRAW_SIZE);
                scenePlayerBody.draw(batch,scenePlayerBody.pose(hero.clip(),hero.direction(),hero.progress()),hero.x(),hero.y(),18);
                for(var prop:intro.props())batch.draw(Art.cell(atlas,3,2),prop.x()-10,prop.y()-10,20,20);
            }
            batch.end();drawHud();return;
        }
        SparkVisuals.ward(batch,game.visuals(),boss,stateTime);
        for(BossEncounter.Shot shot:boss.shots()) {
            batch.setColor(boss.enraged()?Color.SALMON:Color.WHITE);
            batch.draw(game.visuals().expanded().effect("attack-wand",(stateTime*5)%1),shot.x-5,shot.y-5,10,10);
        }
        batch.setColor(boss.flashing()?Color.SALMON:Color.WHITE);
        if(!hideEndingBoss && boss.spriteVisible()) {
            if(bossHurtVisible())bossReactionBody.draw(batch,bossReaction,bossReactionDirection,boss.x(),boss.y(),BossEncounter.DRAW_SIZE);
            else bossBody.draw(batch,EncounterAnimation.boss(boss,bossMotion),boss.spriteX(),boss.spriteY(),BossEncounter.DRAW_SIZE);
        }
        batch.setColor(Color.WHITE);
        if(!hideEndingPlayer)DivineVisuals.player(batch,game.visuals(),stats,player.x+8,player.y+8,stateTime);
        FeedbackVisuals.sprites(batch,game.visuals(),feedback);
        if(!hideEndingPlayer){player.syncReaction();player.draw(batch);}
        CombatVisuals.allies(batch, game.visuals(), session.necromancy());
        for (Projetil projectile : projectiles) projectile.draw(batch);
        DivineVisuals.effects(batch,game.visuals(),effects,java.util.List.of(boss),stateTime);
        if(!hideEndingPlayer)DivineVisuals.slash(batch,game.visuals(),slashWeapon,slashReach,slashX,slashY,slashAngle,slashTimer);
        font.getData().setScale(0.65f); font.setColor(Color.WHITE);
        DamageNumber.drawAll(damageNumbers,batch,font,game.hudSettings().value().damageNumbers());
        FeedbackVisuals.labels(batch,font,feedback);
        batch.end();
        batch.setProjectionMatrix(world.getCamera().combined);batch.begin();
        SparkVisuals.label(batch,font,boss);
        SparkVisuals.rupture(batch,game.visuals(),sparkCast);
        TacticalVisuals.boss(batch,game.visuals(),boss);
        batch.end();
        drawHud();
    }
    private void drawHud() {
        hud.apply();
        shapes.setProjectionMatrix(hud.getCamera().combined);
        batch.setProjectionMatrix(hud.getCamera().combined);
        if(sceneMode!=SceneMode.COMBAT){
            sceneUi.draw(batch,shapes,font,game.visuals(),intro,sceneMode,paused,skipQuestion,game.profiles().error(),
                sceneReleased&&sceneInputDelay==0&&(intro==null||intro.dialogue()==null||intro.canAccept()),game.controls().label(ControlAction.INTERACT),preview());
            drawPanels();return;
        }
        HudSettings hudSettings=game.hudSettings().value();
        hudScaleRenderer.begin(batch,shapes,hudSettings,HudLayout.Anchor.LEFT);
        try {CombatHud.player(batch,shapes,font,stats,game.visuals());
            SparkVisuals.hud(batch,shapes,font,game.visuals(),session,game.controls());
            BoonBehaviorVisuals.hud(batch,shapes,font,game.visuals(),session,game.controls());}finally {hudScaleRenderer.end();}
        hudScaleRenderer.begin(batch,shapes,hudSettings,HudLayout.Anchor.RIGHT);
        try {CombatHud.boss(batch,shapes,font,boss);}finally {hudScaleRenderer.end();}
        FeedbackVisuals.damageBorder(shapes,feedback);
        batch.begin();tutorialPanel.footer(batch,font,tutorialContext());
        if(!sparkCast.notice().isEmpty())UiTheme.caption(batch,font,sparkCast.notice(),320,108,Color.GOLD);
        batch.end();
        String cue=boss.state()==BossEncounter.State.INTRO?"Guardião: Credencial de morto, por favor."
            :boss.state()==BossEncounter.State.TELEGRAPH?boss.attack().label:"";
        if(boss.airborne()) cue=boss.leapLocked()
            ?Float.isFinite(boss.walkingSpeedLimit())?"Pressão divina — "+game.controlSettings().value().bindings(ControlAction.DASH).get(0).label()+" + direção!":"Área travada — saia do vermelho!"
            :"Queda — o círculo segue você";
        if(!cue.isEmpty()) {
            hudScaleRenderer.begin(batch,shapes,hudSettings,HudLayout.Anchor.RIGHT);
            try {CombatHud.bossWarning(batch,shapes,font,cue,boss.leapLocked());}finally {hudScaleRenderer.end();}
        }
        if (paused) {
            Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            shapes.setColor(0, 0, 0, 0.85f); shapes.rect(0, 0, 960, 458); shapes.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
            batch.begin();
            font.getData().setScale(1.5f); font.setColor(Color.GOLD); font.draw(batch, "PAUSA", 435, 325);
            font.getData().setScale(.95f); font.setColor(Color.WHITE); font.draw(batch, "ESC: continuar | F1: guia | F2: vídeo | F3: controles | O: áudio | M: menu", 225, 265);
            batch.end();
        }
        drawPanels();
    }
    private void drawPanels(){
        if (boonPanel.open()) boonPanel.draw(batch, shapes, font,game.visuals());
        if(audioPanel.open())audioPanel.draw(batch,shapes,font);
        if(tutorialPanel!=null&&tutorialPanel.open())tutorialPanel.draw(batch,shapes,font);
        if(videoPanel.open())videoPanel.draw(batch,shapes,font);
        if(controlsPanel.open())controlsPanel.draw(batch,shapes,font);
    }
    private void closePreview(){
        guardianArena.clear();game.audio().stopEmitter(guardianArena);
        if(disposed)return;
        game.audio().stopEmitter(this);game.controls().blockUntilReleased();
        game.setScreen(previewReturn.get());
    }
    @Override public void suspendFocusInput() {
        game.audio().stopEmitter(guardianArena);
        videoPanel.suspendInput();controlsPanel.suspendInput();audioPanel.suspendInput();
        if(boonPanel.open()){sheetDelay=.2f;sheetMouseReleased=false;}
        if(sceneMode!=SceneMode.COMBAT)resetSceneInput();
    }
    @Override public void pause() { videoPanel.suspendInput();paused = true;suspendSceneInput(); }
    @Override public void dispose() {
        if (disposed) return;
        disposed = true;
        guardianArena.clear();game.audio().stopEmitter(guardianArena);
        if(intro!=null)intro.cancel();
        videoPanel.close();
        controlsPanel.close();
        game.audio().stopEmitter(this);sceneUi.dispose();
        stats.setWalkingSpeedLimit(Float.POSITIVE_INFINITY);
        batch.dispose(); shapes.dispose(); font.dispose(); atlas.dispose(); map.dispose();
        projectiles.clear(); damageNumbers.clear();bossReaction.clear();effects.clear(); feedback.clear();sparkCast.clear(); audioPanel.close();if(tutorialPanel!=null)tutorialPanel.close();
    }
}
