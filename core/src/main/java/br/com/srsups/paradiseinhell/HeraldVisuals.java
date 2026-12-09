package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.List;

/** Small sprite cues on the affected bodies; no permanent HUD counter or offscreen indicator. */
public final class HeraldVisuals {
    private HeraldVisuals(){}
    public static void draw(SpriteBatch batch,PilotArt art,List<Inimigo> enemies,float time) {
        float cycle=(time*2)%1;
        for(Inimigo enemy:enemies) {
            if(enemy.estaMorto())continue;
            if(enemy.supportProtected())
                DivineVisuals.ring(batch,art,"aegis",enemy.centerX(),enemy.centerY(),enemy.drawBodySize()*.65f,cycle,.48f);
            if(enemy.isSupport()&&enemy.herald().chanting())
                DivineVisuals.ring(batch,art,"resurrect",enemy.centerX(),enemy.centerY(),13,enemy.herald().progress(),.55f);
        }
    }
}
