package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.HashMap;
import java.util.Map;

/** Distiller body, equipped amphora and field sprites share one preloaded page. */
public final class DistillerArt implements com.badlogic.gdx.utils.Disposable {
    public static final int WALK_FRAMES=4,IDLE_FRAMES=4,THROW_FRAMES=6;
    public static final float WALK_FRAME_SECONDS=.16f,IDLE_FRAME_SECONDS=.28f;
    /** The field sheet's outer circular border occupies 60px of the 64px cell. */
    public static final float FIELD_OUTER_RADIUS=30;
    private final TextureAtlas atlas=new TextureAtlas(Gdx.files.internal("visual/e3-distiller.atlas"));
    private record Clip(TextureRegion[] frames,SpriteHitbox.Shape[] masks,int count){}
    private final Map<String,Clip> clips=new HashMap<>();
    private boolean disposed;
    public DistillerArt(){
        var pixels=new java.util.IdentityHashMap<Texture,Pixmap>();
        try {
            for(Texture texture:atlas.getTextures()){
                var data=texture.getTextureData();if(!data.isPrepared())data.prepare();pixels.put(texture,data.consumePixmap());
            }
            for(String action:new String[]{"walk","idle","throw","hurt","death"}) {
                int count=frames(action);var regions=new TextureRegion[8*count];var masks=new SpriteHitbox.Shape[regions.length];
                var shapes=new HashMap<String,SpriteHitbox.Shape>();
                for(var direction:ActorAnimation.Direction.values())for(int frame=0;frame<count;frame++){
                    String key="distiller-"+action+"-"+direction.authored().key()+"-"+frame;
                    TextureRegion source=atlas.findRegion(key);if(source==null)throw new IllegalStateException("Missing Distiller frame "+key);
                    TextureRegion sample=source;
                    if(direction.mirrored()){sample=new TextureRegion(source);sample.flip(true,false);}
                    int index=direction.ordinal()*count+frame;regions[index]=sample;Pixmap image=pixels.get(source.getTexture());
                    masks[index]=shapes.computeIfAbsent(key,ignored->SpriteHitbox.Shape.fromAlpha(source.getRegionWidth(),source.getRegionHeight(),
                        (x,y)->bodyPixel(x,y,source.getRegionWidth(),source.getRegionHeight())?image.getPixel(source.getRegionX()+x,source.getRegionY()+y)&255:0));
                }
                clips.put(action,new Clip(regions,masks,count));
            }
            for(String effect:new String[]{"warning","pool","amphora"})for(int frame=0;frame<effectFrames(effect);frame++)
                if(atlas.findRegion("distiller-"+effect+"-"+frame)==null)throw new IllegalStateException("Missing Distiller effect "+effect+"-"+frame);
        }finally{for(var entry:pixels.entrySet())if(entry.getKey().getTextureData().disposePixmap())entry.getValue().dispose();}
    }
    /** Equipment and airborne amphora pixels never enlarge living body contact. */
    public static boolean bodyPixel(int x,int y,int width,int height){return EquippedArt.bodyPixel(x,y,width,height);}
    public static int frames(String action){return switch(action){case "walk"->WALK_FRAMES;case "idle"->IDLE_FRAMES;
        case "throw"->THROW_FRAMES;case "hurt"->3;case "death"->4;default->throw new IllegalArgumentException("Unknown Distiller action "+action);};}
    public static int effectFrames(String effect){return switch(effect){case "warning"->6;case "pool","amphora","projectile"->4;
        default->throw new IllegalArgumentException("Unknown Distiller effect "+effect);};}
    public TextureAtlas atlas(){return atlas;}
    private Clip clip(String action){if(disposed)throw new IllegalStateException("Disposed Distiller art");
        Clip clip=clips.get(action);if(clip==null)throw new IllegalArgumentException("Unknown Distiller action "+action);return clip;}
    public TextureRegion frame(String action,ActorAnimation.Direction direction,int frame){
        Clip clip=clip(action);return clip.frames[direction.ordinal()*clip.count+Math.floorMod(frame,clip.count)];
    }
    public TextureRegion effect(String effect,float progress){
        if(disposed)throw new IllegalStateException("Disposed Distiller art");
        if(!Float.isFinite(progress))throw new IllegalArgumentException("Invalid effect progress");
        int count=effectFrames(effect),index=Math.min(count-1,Math.max(0,(int)(progress*count)));
        return atlas.findRegion("distiller-"+(effect.equals("projectile")?"amphora":effect)+"-"+index);
    }
    public Body body(){return new Body();}
    public final class Body {
        private final Map<String,SpriteHitbox[]> masks=new HashMap<>();
        private Body(){for(var entry:clips.entrySet()){
            var shapes=entry.getValue().masks;var placed=new SpriteHitbox[shapes.length];
            for(int i=0;i<shapes.length;i++)placed[i]=new SpriteHitbox(shapes[i]);masks.put(entry.getKey(),placed);
        }}
        private String action(ActorAnimation motion,boolean casting){return casting?"throw":motion.moving()?"walk":"idle";}
        private int selectedFrame(ActorAnimation motion,float elapsed,float progress,boolean casting){
            if(casting)return Math.min(THROW_FRAMES-1,Math.max(0,(int)(progress*THROW_FRAMES)));
            return motion.moving()?motion.frame(WALK_FRAMES,WALK_FRAME_SECONDS):Math.floorMod((int)(elapsed/IDLE_FRAME_SECONDS),IDLE_FRAMES);
        }
        public SpriteHitbox hitbox(ActorAnimation motion,float elapsed,float progress,boolean casting,float x,float y,float bodySize){
            return hitbox(motion,elapsed,progress,casting,motion.dominantDirection(),x,y,bodySize);
        }
        public SpriteHitbox hitbox(ActorAnimation motion,float elapsed,float progress,boolean casting,ActorAnimation.Direction facing,float x,float y,float bodySize){
            String action=action(motion,casting);Clip clip=clip(action);int frame=selectedFrame(motion,elapsed,progress,casting);
            var direction=casting?facing:motion.dominantDirection();int index=direction.ordinal()*clip.count+frame;float size=bodySize*EquippedArt.DRAW_SCALE;
            return masks.get(action)[index].place(x-size/2,y-size/2,size,size,clip.frames[index].isFlipX(),false);
        }
        public void draw(SpriteBatch batch,ActorAnimation motion,float elapsed,float progress,boolean casting,float x,float y,float bodySize){
            draw(batch,motion,elapsed,progress,casting,motion.direction(),x,y,bodySize);
        }
        public void draw(SpriteBatch batch,ActorAnimation motion,float elapsed,float progress,boolean casting,ActorAnimation.Direction facing,float x,float y,float bodySize){
            String action=action(motion,casting);int frame=selectedFrame(motion,elapsed,progress,casting);float size=bodySize*EquippedArt.DRAW_SCALE;
            float blend=casting?1:motion.turnBlend();var color=batch.getColor();float r=color.r,g=color.g,b=color.b,a=color.a;
            if(blend<1){batch.setColor(r,g,b,a*(1-blend));batch.draw(DistillerArt.this.frame(action,motion.previousDirection(),frame),x-size/2,y-size/2,size,size);}
            batch.setColor(r,g,b,a*blend);batch.draw(DistillerArt.this.frame(action,casting?facing:motion.direction(),frame),x-size/2,y-size/2,size,size);batch.setColor(r,g,b,a);
        }
    }
    @Override public void dispose(){if(disposed)return;disposed=true;atlas.dispose();clips.clear();}
}
