package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/** Borrows existing body/effect/portrait sprites. No world movement, combat or save writes. */
public final class CarrascoArrivalView implements com.badlogic.gdx.utils.Disposable {
    private final CarrascoArrival arrival;
    private final DialoguePanel panel=new DialoguePanel(100,20,760,190,128,1.04f);
    private final BitmapFont title=UiTheme.titleFont();
    public CarrascoArrivalView(CarrascoArrival arrival){this.arrival=java.util.Objects.requireNonNull(arrival);}

    public void input(GameControls controls) {
        if(!arrival.active())return;
        boolean held=Gdx.input.isButtonPressed(Input.Buttons.LEFT)||controls.physicallyPressed(ControlAction.ATTACK);
        arrival.observeAttackHeld(held);
        if(arrival.paused()) {
            if(!held&&(Gdx.input.isKeyJustPressed(Input.Keys.SPACE)||Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE))) {
                arrival.togglePause();arrival.suspendInput();
            }
            return;
        }
        if(!arrival.ready())return;
        if(Gdx.input.isKeyJustPressed(Input.Keys.SPACE)){arrival.togglePause();return;}
        if(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)){arrival.skipToLanding();return;}
        if(Gdx.input.isKeyJustPressed(Input.Keys.T)){arrival.instantText(!arrival.instantText());return;}
        if(arrival.phase()==CarrascoArrival.Phase.DIALOGUE&&(Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
            ||controls.justPressed(ControlAction.INTERACT)||Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)))arrival.accept();
    }
    /** Caller owns an open world-space batch and a stable camera projection. */
    public void drawWorld(SpriteBatch batch,PilotArt art) {
        if(!arrival.active()||arrival.phase()==CarrascoArrival.Phase.DIALOGUE)return;
        CarrascoArrival.Visual pose=arrival.visual();
        boolean flying=arrival.phase()==CarrascoArrival.Phase.FLIGHT;
        float progress=pose.progress();
        if(flying)DivineVisuals.ring(batch,art,"quake",arrival.landingX(),arrival.landingY(),22,.15f+progress*.15f,.16f);
        else DivineVisuals.ring(batch,art,"quake",arrival.landingX(),arrival.landingY(),28+progress*10,progress,.7f*(1-progress));
        int frame=flying?Math.min(3,(int)(progress*4)):progress<.4f?1:0;
        TextureRegion body=art.equipped().frame("carrasco-walk",pose.direction(),frame);
        float size=32*EquippedArt.DRAW_SCALE;
        float settling=flying?0:(1-progress)*(float)Math.sin(progress*Math.PI);
        batch.setColor(Color.WHITE);
        batch.draw(body,pose.x()-size/2,pose.y()-size/2-settling*3,size/2,size/2,size,size,
            1+settling*.12f,1-settling*.10f,pose.rotation());
        batch.setColor(Color.WHITE);
    }
    /** Caller supplies HUD projection. This method owns its shape/sprite passes. */
    public void drawHud(SpriteBatch batch,ShapeRenderer shapes,BitmapFont font,PilotArt art,GameControls controls) {
        if(!arrival.active())return;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if(arrival.dialogue()!=null)panel.background(shapes);
        if(arrival.paused()){shapes.setColor(UiTheme.INK);shapes.rect(220,220,520,120);}
        shapes.end();batch.begin();
        String advance=controls.label(ControlAction.INTERACT);
        if(!advance.toLowerCase(java.util.Locale.ROOT).contains("enter"))advance="Enter / "+advance;
        if(arrival.dialogue()!=null)panel.draw(batch,title,font,art,arrival.dialogue(),
            arrival.ready()?advance+" / clique: revelar ou continuar":"Aguarde e solte o comando de ataque",
            "T: texto gradual/instantâneo | ESPAÇO: pausar | ESC: pular para o pouso");
        else {
            font.getData().setScale(.85f);font.setColor(Color.LIGHT_GRAY);
            font.draw(batch,"ESPAÇO: pausar | ESC: pular para o pouso",305,38);
        }
        if(arrival.paused()) {
            font.getData().setScale(1.3f);font.setColor(Color.GOLD);font.draw(batch,"CENA PAUSADA",365,310);
            font.getData().setScale(.95f);font.setColor(UiTheme.IVORY);font.draw(batch,"ESPAÇO / ESC: continuar",350,275);
        }
        font.getData().setScale(1);font.setColor(Color.WHITE);batch.setColor(Color.WHITE);batch.end();
    }
    @Override public void dispose(){title.dispose();}
}
