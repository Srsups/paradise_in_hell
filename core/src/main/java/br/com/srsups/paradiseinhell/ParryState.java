package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonValue;

/** One timed defensive attempt. It owns no input, target, reward or rendering resource. */
public final class ParryState {
    public static final float WINDOW_SECONDS=.18f,COOLDOWN_SECONDS=1.8f;
    public static final float STAMINA_COST=15f,SUCCESS_REFUND=8f;
    public static final class UnsupportedVersion extends IllegalArgumentException {
        public UnsupportedVersion(){super("Versão de aparar não suportada.");}
    }
    private float window,cooldown,directionX=1,directionY;
    private long successes;

    public boolean active(){return window>0;}
    public boolean ready(){return cooldown==0;}
    public float cooldownRemaining(){return cooldown;}
    public float windowRemaining(){return window;}
    public float angle(){return (float)Math.toDegrees(Math.atan2(directionY,directionX));}
    /** Local observer revision only; it is deliberately not checkpointed as progression. */
    public long successes(){return successes;}
    public boolean start(float dx,float dy){
        if(!ready()||!Float.isFinite(dx)||!Float.isFinite(dy))return false;
        double length=Math.hypot(dx,dy);
        if(length<.001)return false;
        directionX=(float)(dx/length);directionY=(float)(dy/length);
        window=WINDOW_SECONDS;cooldown=COOLDOWN_SECONDS;
        return true;
    }
    public void advance(float delta){
        if(!Float.isFinite(delta)||delta<0)throw new IllegalArgumentException("Invalid parry time");
        window=Math.max(0,window-delta);cooldown=Math.max(0,cooldown-delta);
    }
    public void cancelWindow(){window=0;}
    public boolean absorb(CombatHit hit,float x,float y){
        if(!active()||hit.kind()==CombatHit.Kind.GROUND||!Float.isFinite(hit.damage())||hit.damage()<=0)return false;
        float dx=hit.x()-x,dy=hit.y()-y;
        double length=Math.hypot(dx,dy);
        if(!Double.isFinite(length)||length>=.001&&(dx*directionX+dy*directionY)/length<.5-0.000001)return false;
        window=0;successes++;
        return true;
    }
    public JsonValue checkpointState(){
        JsonValue value=new JsonValue(JsonValue.ValueType.object);
        SnapshotJson.put(value,"version",1L);SnapshotJson.put(value,"window",window);
        SnapshotJson.put(value,"cooldown",cooldown);SnapshotJson.put(value,"directionX",directionX);SnapshotJson.put(value,"directionY",directionY);
        return value;
    }
    public void restoreCheckpointState(JsonValue value){
        if(SnapshotJson.longInteger(value,"version",1,Long.MAX_VALUE)!=1)throw new UnsupportedVersion();
        SnapshotJson.object(value,"version","window","cooldown","directionX","directionY");
        float nextWindow=SnapshotJson.number(value,"window",0,WINDOW_SECONDS);
        float nextCooldown=SnapshotJson.number(value,"cooldown",0,COOLDOWN_SECONDS);
        float nextX=SnapshotJson.number(value,"directionX",-1,1),nextY=SnapshotJson.number(value,"directionY",-1,1);
        if(nextWindow>nextCooldown||Math.abs(nextX*nextX+nextY*nextY-1)>.0001f)
            throw SnapshotJson.invalid("janela ou direção de aparar");
        window=nextWindow;cooldown=nextCooldown;directionX=nextX;directionY=nextY;successes=0;
    }
}
