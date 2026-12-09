package br.com.srsups.paradiseinhell;

/** A visible, interruptible protection chant. It never heals, accelerates or makes an ally invulnerable. */
public final class StygianHerald {
    public static final String NAME="Arauto do Tártaro";
    public static final float HEALTH=18,SPEED=22,CONTACT_DAMAGE=5,SIZE=18,STRENGTH=2;
    public static final int XP=3,SOULS=2,MAX_TARGETS=2;
    public static final float RANGE=96,CHANNEL_SECONDS=.9f,ACTIVE_SECONDS=3,RECOVERY_SECONDS=6;
    public static final float RECEIVED_MULTIPLIER=.7f;
    private static final float CYCLE_SECONDS=CHANNEL_SECONDS+ACTIVE_SECONDS+RECOVERY_SECONDS;
    public enum Phase { SEEKING,CHANNELING,ACTIVE,RECOVERING }
    private Phase phase=Phase.SEEKING;
    private float remaining;
    public Phase phase(){return phase;}
    public boolean chanting(){return phase==Phase.CHANNELING;}
    public boolean active(){return phase==Phase.ACTIVE;}
    public float secondsRemaining(){return remaining;}
    public float progress(){return chanting()?Math.max(0,Math.min(1,1-remaining/CHANNEL_SECONDS)):active()?1:0;}

    /** Visibility/target loss cancels a live chant; the recovery still runs while seeking the fight. */
    public void advance(float delta,boolean visible,boolean canProtect){
        if(!Float.isFinite(delta)||delta<0)throw new IllegalArgumentException("Invalid herald time");
        if(!visible||!canProtect)cancel();
        if(delta==0)return;
        while(delta>0){
            if(phase==Phase.SEEKING){
                if(!visible||!canProtect)return;
                // A suspended/long frame cannot enqueue an unbounded number of expired chants.
                if(delta>=CYCLE_SECONDS)delta%=CYCLE_SECONDS;
                if(delta==0)return;
                phase=Phase.CHANNELING;remaining=CHANNEL_SECONDS;
            }
            float elapsed=Math.min(delta,remaining);remaining=Math.max(0,remaining-elapsed);delta-=elapsed;
            if(remaining>0)return;
            switch(phase){
                case CHANNELING -> {phase=Phase.ACTIVE;remaining=ACTIVE_SECONDS;}
                case ACTIVE -> {phase=Phase.RECOVERING;remaining=RECOVERY_SECONDS;}
                case RECOVERING -> phase=Phase.SEEKING;
                case SEEKING -> throw new IllegalStateException("Missing herald phase");
            }
        }
    }
    public void cancel(){
        if(phase==Phase.CHANNELING||phase==Phase.ACTIVE){phase=Phase.RECOVERING;remaining=RECOVERY_SECONDS;}
    }
}
