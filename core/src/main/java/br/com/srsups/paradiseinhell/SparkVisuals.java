package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/** Pilot assembled from existing animated sprites; logical telegraphs stay on the stable projection. */
public final class SparkVisuals {
    private SparkVisuals(){}
    public static void ward(SpriteBatch batch,PilotArt art,CombatTarget target,float time) {
        DivineWard ward=target.divineWard();
        if(ward==null||!ward.enabled()||!target.targetable()||!ward.protectedNow()&&ward.exposedRemaining()==0)return;
        float size=(target.floorBoss()?BossEncounter.DRAW_SIZE:32)*1.35f;
        boolean protectedNow=ward.protectedNow();
        batch.setColor(protectedNow?1:.4f,protectedNow?.82f:1,protectedNow?.36f:.85f,protectedNow?.55f:.35f);
        WeaponVisuals.sprite(batch,art.expanded().effect("aegis",(time*.8f)%1),target.centerX(),target.centerY(),size,size,0);
        batch.setColor(Color.WHITE);
    }
    public static void rupture(SpriteBatch batch,PilotArt art,SparkCast cast) {
        if(!cast.visible())return;
        float progress=cast.progress();
        batch.setColor(1,.88f,.55f,(1-progress)*.85f);
        WeaponVisuals.sprite(batch,art.expanded().effect("resurrect",progress),cast.x(),cast.y(),30+progress*16,30+progress*16,0);
        for(SparkCast.Crack crack:cast.cracks()) {
            float dx=crack.x()-cast.x(),dy=crack.y()-cast.y();
            WeaponVisuals.sprite(batch,art.expanded().effect("lightning",progress),(cast.x()+crack.x())/2,(cast.y()+crack.y())/2,
                Math.max(8,(float)Math.sqrt(dx*dx+dy*dy)),12,(float)Math.toDegrees(Math.atan2(dy,dx)));
            WeaponVisuals.sprite(batch,art.expanded().effect("resurrect",progress),crack.x(),crack.y(),crack.size()*1.6f,crack.size()*1.6f,0);
        }
        batch.setColor(Color.WHITE);
    }
    public static void label(SpriteBatch batch,BitmapFont font,CombatTarget target) {
        DivineWard ward=target.divineWard();
        if(ward==null||!target.targetable()||!ward.enabled())return;
        String text=ward.protectedNow()?"PROTEÇÃO":ward.exposedRemaining()>0?"RUPTURA":"";
        if(text.isEmpty())return;
        font.getData().setScale(.53f);font.setColor(ward.protectedNow()?Color.GOLD:Color.CYAN);
        font.draw(batch,text,target.centerX()-20,target.centerY()+(target.floorBoss()?34:29));
        font.setColor(Color.WHITE);font.getData().setScale(1);
    }
    public static void hud(SpriteBatch batch,ShapeRenderer shapes,BitmapFont font,PilotArt art,RunSession run,GameControls controls) {
        InsurgenceSpark spark=run.spark();
        if(!spark.unlocked())return;
        CombatHud.panel(shapes,14,398,250,30);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        CombatHud.bar(shapes,46,400,202,2,1-spark.cooldownRemaining()/InsurgenceSpark.COOLDOWN,Color.GOLD);
        shapes.end();
        batch.begin();batch.draw(art.boonIcon(Upgrade.CONVERGENCIA),22,405,17,17);
        font.getData().setScale(.78f);font.setColor(spark.ready()?Color.GOLD:Color.LIGHT_GRAY);
        String binding=controls.label(ControlAction.SPARK);int separator=binding.indexOf(" / ");
        if(separator>=0)binding=binding.substring(0,separator);
        String text=binding+": Centelha "+(spark.ready()?"pronta":(int)Math.ceil(spark.cooldownRemaining())+"s");
        font.draw(batch,text,46,419,202,com.badlogic.gdx.utils.Align.left,false);
        font.getData().setScale(1);font.setColor(Color.WHITE);batch.end();
    }
}
