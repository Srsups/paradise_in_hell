package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Enemy ground threats use the same fixed circle as collision; floor effects render beneath actors. */
public final class DistillerVisuals {
    private DistillerVisuals(){}
    public static void ground(SpriteBatch batch,PilotArt art,DistillerFields fields){
        for(var zone:fields.zones()){
            if(!zone.valid())continue;
            float size=zone.radius()*64/DistillerArt.FIELD_OUTER_RADIUS;
            float progress=zone.progress();
            if(zone.active()){
                batch.setColor(.86f,.72f,1,.8f-.4f*progress);
                WeaponVisuals.sprite(batch,art.distiller().effect("pool",progress),zone.x(),zone.y(),size,size,0);
            }
            boolean red=zone.active()||progress>=.75f;
            batch.setColor(1,red?.28f:.95f,red?.24f:.65f,zone.active()?.65f:.95f);
            WeaponVisuals.sprite(batch,art.distiller().effect("warning",zone.active()?1:progress),zone.x(),zone.y(),size,size,0);
        }
        batch.setColor(Color.WHITE);
    }
    public static void projectiles(SpriteBatch batch,PilotArt art,DistillerFields fields){
        for(var zone:fields.zones()){
            if(!zone.warning()||zone.progress()<.5f)continue;
            float flight=(zone.progress()-.5f)*2;
            float x=zone.originX()+(zone.x()-zone.originX())*flight;
            float y=zone.originY()+(zone.y()-zone.originY())*flight+20*(float)Math.sin(Math.PI*flight);
            batch.setColor(Color.WHITE);
            WeaponVisuals.sprite(batch,art.distiller().effect("amphora",flight),x,y,12,12,-300*flight);
        }
        batch.setColor(Color.WHITE);
    }
}
