package br.com.srsups.paradiseinhell;

/** One fixed-target throw. Ground entities belong to the room's DistillerFields, never to progression. */
public final class StygianDistiller {
    public static final String NAME="Destilador do Estige";
    public static final float HEALTH=22,SPEED=20,CONTACT_DAMAGE=4,FIELD_DAMAGE=8,SIZE=18,STRENGTH=2.2f;
    public static final int XP=4,SOULS=3;
    public static final float CAST_SECONDS=1.5f,RECOVERY_SECONDS=2,RANGE=160;
    public enum Phase { SEEKING,CASTING,RECOVERING }
    private Phase phase=Phase.SEEKING;
    private float remaining,aimX,aimY;
    private boolean suspended;
    private long generation,castsStarted;
    public Phase phase(){return phase;}
    public boolean casting(){return phase==Phase.CASTING;}
    public boolean ready(){return phase==Phase.SEEKING&&!suspended;}
    public boolean suspended(){return suspended;}
    public float progress(){return casting()?Math.max(0,Math.min(1,1-remaining/CAST_SECONDS)):0;}
    public float secondsRemaining(){return remaining;}
    public float aimX(){return aimX;}
    public float aimY(){return aimY;}
    public long castsStarted(){return castsStarted;}
    /** A cancellation revision: beginning another throw must not erase a still-live older pool. */
    public long generation(){return generation;}
    public boolean tryCast(float x,float y){
        if(!Float.isFinite(x)||!Float.isFinite(y))throw new IllegalArgumentException("Invalid distiller aim");
        if(!ready())return false;
        aimX=x;aimY=y;phase=Phase.CASTING;remaining=CAST_SECONDS;castsStarted++;return true;
    }
    public void advance(float delta){
        if(!Float.isFinite(delta)||delta<0)throw new IllegalArgumentException("Invalid distiller time");
        while(delta>0&&phase!=Phase.SEEKING){
            float step=Math.min(delta,remaining);remaining=Math.max(0,remaining-step);delta-=step;
            if(remaining>0)return;
            if(phase==Phase.CASTING){phase=Phase.RECOVERING;remaining=RECOVERY_SECONDS;}
            else phase=Phase.SEEKING;
        }
    }
    /** Invalidates already emitted fields immediately, including subsequent hits in the same weapon queue. */
    public void cancel(){
        generation++;
        if(phase!=Phase.RECOVERING){phase=Phase.RECOVERING;remaining=RECOVERY_SECONDS;}
    }
    /** Repeated hidden/horde frames consume recovery instead of restarting it forever. */
    public void suspend(){if(!suspended){cancel();suspended=true;}}
    public void resume(){suspended=false;}
}
