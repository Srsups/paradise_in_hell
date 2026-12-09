package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Fixed floor circles share the model's centers/radii and animate only on its combat clock. */
public final class GuardianArenaVisuals {
    private GuardianArenaVisuals(){}
    public static void ground(SpriteBatch batch,PilotArt art,GuardianArena arena){
        boolean active=arena.phase()==GuardianArena.Phase.ACTIVE;
        if(!active&&arena.phase()!=GuardianArena.Phase.WARNING)return;
        float progress=arena.progress();
        for(var zone:arena.zones()){
            float size=zone.radius()*64/DistillerArt.FIELD_OUTER_RADIUS;
            if(active){
                batch.setColor(1,.48f,.22f,.85f);
                WeaponVisuals.sprite(batch,art.distiller().effect("pool",(progress*6)%1),zone.x(),zone.y(),size,size,0);
            }
            boolean red=active||progress>=.75f;
            batch.setColor(1,red?.3f:.85f,red?.16f:.35f,active?.8f:.95f);
            WeaponVisuals.sprite(batch,art.distiller().effect("warning",active?1:progress),zone.x(),zone.y(),size,size,0);
        }
        batch.setColor(Color.WHITE);
    }
}
