package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;

/** Authored portraits and shared dialogue styling; no gameplay or progression lives in this view. */
final class GuardianSceneUi implements com.badlogic.gdx.utils.Disposable {
    final Rectangle skip=new Rectangle(730,492,200,32),yes=new Rectangle(285,228,175,40),no=new Rectangle(500,228,175,40);
    final Rectangle retry=new Rectangle(360,222,240,40);
    final DialoguePanel panel=new DialoguePanel(100,20,760,190,128,1.04f);
    private final BitmapFont title=UiTheme.titleFont();
    private TextureRegion guardianPortrait;

    void draw(SpriteBatch batch,ShapeRenderer shapes,BitmapFont font,PilotArt art,CutsceneDirector scene,
              BossRoomScreen.SceneMode mode,boolean paused,boolean question,String error,boolean ready,String interact,boolean preview){
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(UiTheme.INK);shapes.rect(0,530,960,10);
        if(mode==BossRoomScreen.SceneMode.CUTSCENE){
            UiTheme.panel(shapes,skip.x,skip.y,skip.width,skip.height,false);
            if(scene.dialogue()!=null)panel.background(shapes);
        }
        if(question||mode==BossRoomScreen.SceneMode.SAVE_PENDING||paused){
            shapes.setColor(UiTheme.INK);shapes.rect(220,180,520,180);
            if(question){UiTheme.panel(shapes,yes.x,yes.y,yes.width,yes.height,true);UiTheme.panel(shapes,no.x,no.y,no.width,no.height,false);}
            else if(mode==BossRoomScreen.SceneMode.SAVE_PENDING)UiTheme.panel(shapes,retry.x,retry.y,retry.width,retry.height,true);
        }
        shapes.end();batch.begin();font.setColor(UiTheme.IVORY);font.getData().setScale(1);
        if(mode==BossRoomScreen.SceneMode.CUTSCENE){
            font.getData().setScale(preview?.88f:1);font.draw(batch,preview?"Encerrar prévia [ESC]":"Pular cena [ESC]",753,514);
            if(scene.dialogue()!=null){
                DialoguePlayback line=scene.dialogue();
                if(guardianPortrait==null)guardianPortrait=art.expanded().region(DialoguePortrait.GUARDIAN.regionName());
                TextureRegion portrait=scene.speakerActor().equals("guardian")
                    ?guardianPortrait
                    :art.expanded().region(DialoguePortrait.PROTAGONIST.regionName());
                panel.draw(batch,title,font,portrait,line,
                    ready?"ENTER / "+interact+" / clique: revelar ou continuar":"Aguarde e solte o comando de ataque",
                    "T: texto gradual/instantâneo | ESPAÇO: pausar | ESC: pular");
            }else{
                font.getData().setScale(.85f);font.setColor(Color.LIGHT_GRAY);
                font.draw(batch,"ESPAÇO: pausar | ESC: pular",325,38);
            }
        }
        if(question){
            label(font,batch,preview?"Encerrar a prévia?":"Pular o encontro e iniciar a luta?",262,326,1.15f,UiTheme.IVORY);
            label(font,batch,preview?"Voltar à galeria de cenas.":"O resultado da cena será registrado ao salvar.",262,295,.85f,Color.LIGHT_GRAY);
            label(font,batch,"Sim [ENTER]",yes.x+29,yes.y+27,1,UiTheme.IVORY);
            label(font,batch,"Continuar [ESC]",no.x+15,no.y+27,1,UiTheme.IVORY);
        }else if(mode==BossRoomScreen.SceneMode.SAVE_PENDING){
            label(font,batch,"Não foi possível salvar o encontro",255,327,1.1f,Color.GOLD);
            font.getData().setScale(.85f);font.setColor(Color.LIGHT_GRAY);
            font.draw(batch,error,255,296,450,8,true);
            label(font,batch,"Tentar novamente [ENTER/S]",retry.x+12,retry.y+27,.9f,UiTheme.IVORY);
        }else if(paused){
            label(font,batch,"CENA PAUSADA",365,315,1.3f,Color.GOLD);
            label(font,batch,"ESPAÇO / ESC: continuar",347,278,1,UiTheme.IVORY);
        }
        font.getData().setScale(1);font.setColor(Color.WHITE);batch.end();
    }
    private static void label(BitmapFont font,SpriteBatch batch,String text,float x,float y,float scale,Color color){
        font.getData().setScale(scale);font.setColor(color);font.draw(batch,text,x,y);
    }
    @Override public void dispose(){title.dispose();}
}
