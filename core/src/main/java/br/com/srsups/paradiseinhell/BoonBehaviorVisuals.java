package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/** Only acquired timing abilities occupy HUD space. Uses the existing left HUD scale. */
public final class BoonBehaviorVisuals {
    private BoonBehaviorVisuals(){}
    public static void hud(SpriteBatch batch,ShapeRenderer shapes,BitmapFont font,PilotArt art,
                           RunSession run,GameControls controls) {
        PlayerState player=run.player();
        boolean parry=player.boons().rank(Upgrade.APARO)>0,focus=player.boons().rank(Upgrade.FOCO_DE_APOLO)>0;
        if(!parry&&!focus)return;
        float top=run.spark().unlocked()?394:428;
        if(parry) {
            ParryState state=player.parry();
            String binding=controls.label(ControlAction.GUARD).split(" / ")[0];
            String status=state.active()?"aparando":!state.ready()?(int)Math.ceil(state.cooldownRemaining())+"s"
                :player.getEstaminaAtual()<ParryState.STAMINA_COST?"sem estamina":"pronto";
            row(batch,shapes,font,art,Upgrade.APARO,top,binding+": Aparo "+status,
                1-state.cooldownRemaining()/ParryState.COOLDOWN_SECONDS,state.ready());
            top-=24;
        }
        if(focus) {
            BoonState state=player.boons();
            String status=state.focusReady()?"pronto":state.focusCooldownRemaining()>0?
                (int)Math.ceil(state.focusCooldownRemaining())+"s":"fique parado";
            row(batch,shapes,font,art,Upgrade.FOCO_DE_APOLO,top,"Foco: "+status,
                state.focusCooldownRemaining()>0?1-state.focusCooldownRemaining()/BoonState.FOCUS_COOLDOWN:state.focusProgress(),state.focusReady());
        }
    }
    private static void row(SpriteBatch batch,ShapeRenderer shapes,BitmapFont font,PilotArt art,
                            Upgrade boon,float top,String text,float progress,boolean ready) {
        CombatHud.panel(shapes,14,top-22,250,22);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        CombatHud.bar(shapes,44,top-21,204,2,progress,Color.GOLD);shapes.end();
        batch.begin();batch.draw(art.boonIcon(boon),22,top-18,16,16);
        font.getData().setScale(.72f);font.setColor(ready?Color.GOLD:Color.LIGHT_GRAY);
        font.draw(batch,text,44,top-5,204,com.badlogic.gdx.utils.Align.left,false);
        font.getData().setScale(1);font.setColor(Color.WHITE);batch.end();
    }
}
