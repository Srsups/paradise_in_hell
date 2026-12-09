package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.util.List;

/** A safe, persisted offer. Both accepting and declining commit before leaving this screen. */
public final class PactScreen extends ScreenAdapter {
    private final Main game;
    private final RunSession session;
    private final FitViewport viewport=new FitViewport(960,540);
    private final SpriteBatch batch=new SpriteBatch();
    private final ShapeRenderer shapes=new ShapeRenderer();
    private final BitmapFont font=UiTheme.bodyFont(),titleFont=UiTheme.titleFont();
    private final Rectangle accept=new Rectangle(280,78,310,50),decline=new Rectangle(610,78,320,50);
    private final Rectangle risk=new Rectangle(30,160,438,126),reward=new Rectangle(486,160,444,126);
    private final DialoguePanel dialoguePanel=new DialoguePanel(30,300,900,180,148,.95f);
    private final ChoiceInputGuard guard=new ChoiceInputGuard();
    private final SafeRunExit safeExit;
    private final DialoguePlayback playback;

    public PactScreen(Main game,RunSession session){
        if(session.isDemo()||session.finished()||!session.arenaComplete()||session.pact().status()!=PactTrial.Status.OFFERED)
            throw new IllegalStateException("No pact offer");
        this.game=game;this.session=session;
        safeExit=new SafeRunExit(game,session,RunCheckpoint.Stage.ROUTE,new Rectangle(30,20,225,36));
        playback=new DialoguePlayback(List.of(new DialogueLine("Caronte",
            "A maldição garante a volta. Eu cobro a pressa: arrisque a próxima sala e ganhe um passo novo... se sair vivo.",
            DialoguePortrait.CHARON_AMUSED)),game.instantDialogue());
        game.controls().blockUntilReleased();
    }
    @Override public void show(){Gdx.input.setInputProcessor(null);}
    @Override public void resize(int width,int height){viewport.update(width,height,true);}
    @Override public void render(float delta){
        float elapsed=Float.isFinite(delta)?Math.max(0,delta):0;
        playback.advance(elapsed);
        boolean combatHeld=Gdx.input.isButtonPressed(Input.Buttons.LEFT)||Gdx.input.isButtonPressed(Input.Buttons.RIGHT)
            ||game.controls().physicallyPressed(ControlAction.ATTACK)||game.controls().physicallyPressed(ControlAction.GUARD);
        guard.advance(elapsed,combatHeld);
        Vector2 pointer=viewport.unproject(new Vector2(Gdx.input.getX(),Gdx.input.getY()));
        if(safeExit.input(elapsed,pointer))return;
        if(Gdx.input.isKeyJustPressed(Input.Keys.T)){
            game.instantDialogue(!game.instantDialogue());playback.instant(game.instantDialogue());
        }
        boolean click=Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean confirm=Gdx.input.isKeyJustPressed(Input.Keys.ENTER)||game.controls().justPressed(ControlAction.INTERACT);
        boolean wasComplete=playback.complete();
        if(guard.ready()&&(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)||click&&decline.contains(pointer))){decide(false);return;}
        if(guard.ready()&&click&&accept.contains(pointer)){decide(true);return;}
        if(!wasComplete&&(confirm||click&&dialoguePanel.contains(pointer)))playback.accept();
        else if(guard.ready()&&wasComplete&&confirm){decide(true);return;}
        draw(pointer);
    }
    private void decide(boolean accepted){
        if(!game.profiles().decidePact(session,accepted)){
            guard.reset();game.controls().blockUntilReleased();return;
        }
        game.controls().blockUntilReleased();
        if(accepted)game.enterNextArena(session,session.pact().destination());
        else game.setScreen(new RouteScreen(game,session));
    }
    private void draw(Vector2 pointer){
        ScreenUtils.clear(UiTheme.INK);viewport.apply();
        shapes.setProjectionMatrix(viewport.getCamera().combined);shapes.begin(ShapeRenderer.ShapeType.Filled);
        dialoguePanel.background(shapes);
        UiTheme.panel(shapes,risk.x,risk.y,risk.width,risk.height,false);
        UiTheme.panel(shapes,reward.x,reward.y,reward.width,reward.height,false);
        UiTheme.panel(shapes,accept.x,accept.y,accept.width,accept.height,guard.ready()&&accept.contains(pointer));
        UiTheme.panel(shapes,decline.x,decline.y,decline.width,decline.height,guard.ready()&&decline.contains(pointer));
        shapes.end();batch.setProjectionMatrix(viewport.getCamera().combined);batch.begin();
        titleFont.getData().setScale(.9f);titleFont.setColor(UiTheme.IVORY);
        titleFont.draw(batch,"PACTO DE CARONTE",260,518);
        dialoguePanel.draw(batch,titleFont,font,game.visuals(),playback,"Uma oferta opcional. Recusar mantém seus caminhos.",
            "ENTER / interagir / clique: revelar fala | T: texto gradual/instantâneo");
        paragraph("RISCO — SÓ NA PRÓXIMA SALA",risk.x+14,269,risk.width-28,1,Color.SALMON);
        paragraph("Inimigos causam 25% mais dano em "+session.region().arena(session.pact().destination()).title()
            +".\nCumpra as três metas e saia vivo. O risco termina ao deixar essa sala.",risk.x+14,242,risk.width-28,.9f,UiTheme.IVORY);
        paragraph("RECOMPENSA AO SAIR VIVO",reward.x+14,269,reward.width-28,1,Color.GOLD);
        paragraph("15 Óbolos extras fixos + Passo da Travessia permanente neste personagem.\nDash 25% mais longo; recarga 50% maior. Escolha no refúgio para próximas tentativas.",
            reward.x+14,242,reward.width-28,.85f,UiTheme.IVORY);
        font.getData().setScale(.95f);font.setColor(guard.ready()?UiTheme.IVORY:Color.GRAY);
        font.draw(batch,"ENTER: aceitar e entrar",accept.x+18,accept.y+32);
        font.draw(batch,"ESC: recusar e voltar",decline.x+18,decline.y+32);
        String notice=!game.profiles().error().isEmpty()?game.profiles().error():guard.remaining()>0
            ?"Leia a proposta: escolha em "+CombatNumbers.format(guard.remaining())+"s."
            :!guard.ready()?"Solte as teclas/botões de ataque e defesa para escolher.":"Você pode salvar esta oferta e decidir ao retomar.";
        paragraph(notice,280,57,650,.82f,game.profiles().error().isEmpty()?UiTheme.TEAL:Color.SALMON);
        font.setColor(Color.WHITE);font.getData().setScale(1);batch.end();
        safeExit.draw(batch,shapes,font,pointer);
    }
    private void paragraph(String text,float x,float y,float width,float scale,Color color){
        font.getData().setScale(scale);font.setColor(color);font.draw(batch,text,x,y,width,8,true);
    }
    @Override public void dispose(){batch.dispose();shapes.dispose();font.dispose();titleFont.dispose();}
}
