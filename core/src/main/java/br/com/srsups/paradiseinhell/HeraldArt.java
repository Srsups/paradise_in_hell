package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.HashMap;
import java.util.Map;

/** Five authored facings, shared equipment and alpha-derived body contact for the Herald. */
public final class HeraldArt implements com.badlogic.gdx.utils.Disposable {
    public static final int WALK_FRAMES=4,IDLE_FRAMES=4,CHANNEL_FRAMES=6;
    public static final float WALK_FRAME_SECONDS=.14f,IDLE_FRAME_SECONDS=.26f;
    private final TextureAtlas atlas=new TextureAtlas(Gdx.files.internal("visual/e3-herald.atlas"));
    private record Clip(TextureRegion[] frames,SpriteHitbox.Shape[] masks,int count){}
    private final Map<String,Clip> clips=new HashMap<>();
    private boolean disposed;
    public HeraldArt(){
        var pixels=new java.util.IdentityHashMap<Texture,Pixmap>();
        try {
            for(Texture texture:atlas.getTextures()){
                var data=texture.getTextureData();if(!data.isPrepared())data.prepare();pixels.put(texture,data.consumePixmap());
            }
            for(String action:new String[]{"walk","idle","channel","hurt","death"}) {
                int count=frames(action);var regions=new TextureRegion[8*count];var masks=new SpriteHitbox.Shape[regions.length];
                var shapes=new HashMap<String,SpriteHitbox.Shape>();
                for(var direction:ActorAnimation.Direction.values())for(int frame=0;frame<count;frame++){
                    String key="herald-"+action+"-"+direction.authored().key()+"-"+frame;
                    TextureRegion source=atlas.findRegion(key);if(source==null)throw new IllegalStateException("Missing Herald frame "+key);
                    TextureRegion sample=source;
                    if(direction.mirrored()){sample=new TextureRegion(source);sample.flip(true,false);}
                    int index=direction.ordinal()*count+frame;regions[index]=sample;
                    Pixmap image=pixels.get(source.getTexture());
                    masks[index]=shapes.computeIfAbsent(key,ignored->SpriteHitbox.Shape.fromAlpha(source.getRegionWidth(),source.getRegionHeight(),
                        (x,y)->bodyPixel(x,y,source.getRegionWidth(),source.getRegionHeight())?image.getPixel(source.getRegionX()+x,source.getRegionY()+y)&255:0));
                }
                clips.put(action,new Clip(regions,masks,count));
            }
        } finally {for(var entry:pixels.entrySet())if(entry.getKey().getTextureData().disposePixmap())entry.getValue().dispose();}
    }
    /** The horn and back pennant are cosmetic; they never enlarge body contact. */
    public static boolean bodyPixel(int x,int y,int width,int height){return EquippedArt.bodyPixel(x,y,width,height);}
    public static int frames(String action){return switch(action){case "walk"->WALK_FRAMES;case "idle"->IDLE_FRAMES;
        case "channel"->CHANNEL_FRAMES;case "hurt"->3;case "death"->4;default->throw new IllegalArgumentException("Unknown Herald action "+action);};}
    public TextureAtlas atlas(){return atlas;}
    private Clip clip(String action){if(disposed)throw new IllegalStateException("Disposed Herald art");
        Clip clip=clips.get(action);if(clip==null)throw new IllegalArgumentException("Unknown Herald action "+action);return clip;}
    public TextureRegion frame(String action,ActorAnimation.Direction direction,int frame){
        Clip clip=clip(action);return clip.frames[direction.ordinal()*clip.count+Math.floorMod(frame,clip.count)];
    }
    public Body body(){return new Body();}
    public final class Body {
        private final Map<String,SpriteHitbox[]> masks=new HashMap<>();
        private Body(){for(var entry:clips.entrySet()){
            var shapes=entry.getValue().masks;var placed=new SpriteHitbox[shapes.length];
            for(int i=0;i<shapes.length;i++)placed[i]=new SpriteHitbox(shapes[i]);masks.put(entry.getKey(),placed);
        }}
        private String action(ActorAnimation motion,boolean chanting){return chanting?"channel":motion.moving()?"walk":"idle";}
        private int frame(ActorAnimation motion,float elapsed,float chantProgress,boolean chanting){
            if(chanting)return chantProgress>=1?CHANNEL_FRAMES-3+Math.floorMod((int)(elapsed/.22f),2)
                :Math.min(3,Math.max(0,(int)(chantProgress*4)));
            return motion.moving()?motion.frame(WALK_FRAMES,WALK_FRAME_SECONDS):Math.floorMod((int)(elapsed/IDLE_FRAME_SECONDS),IDLE_FRAMES);
        }
        public SpriteHitbox hitbox(ActorAnimation motion,float elapsed,float chantProgress,boolean chanting,float x,float y,float bodySize){
            String action=action(motion,chanting);Clip clip=clip(action);int f=frame(motion,elapsed,chantProgress,chanting);
            ActorAnimation.Direction direction=motion.dominantDirection();int index=direction.ordinal()*clip.count+f;float size=bodySize*EquippedArt.DRAW_SCALE;
            return masks.get(action)[index].place(x-size/2,y-size/2,size,size,clip.frames[index].isFlipX(),false);
        }
        public void draw(SpriteBatch batch,ActorAnimation motion,float elapsed,float chantProgress,boolean chanting,float x,float y,float bodySize){
            String action=action(motion,chanting);int f=frame(motion,elapsed,chantProgress,chanting);float size=bodySize*EquippedArt.DRAW_SCALE;
            float blend=motion.turnBlend();var color=batch.getColor();float r=color.r,g=color.g,b=color.b,a=color.a;
            if(blend<1){batch.setColor(r,g,b,a*(1-blend));batch.draw(HeraldArt.this.frame(action,motion.previousDirection(),f),x-size/2,y-size/2,size,size);}
            batch.setColor(r,g,b,a*blend);batch.draw(HeraldArt.this.frame(action,motion.direction(),f),x-size/2,y-size/2,size,size);batch.setColor(r,g,b,a);
        }
    }
    @Override public void dispose(){if(disposed)return;disposed=true;atlas.dispose();clips.clear();}
}
