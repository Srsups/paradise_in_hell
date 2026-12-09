package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Temporary phase-two edge seals. Time, geometry and collision remain local to the current fight. */
public final class GuardianArena {
    public static final float RADIUS=22,WARNING_SECONDS=2.4f,ACTIVE_SECONDS=3,REST_SECONDS=2.2f;
    public static final float DAMAGE=10,HIT_INTERVAL=.8f,MAX_DELTA=.05f,PLAYER_CLEARANCE=16;
    public static final int MAX_ZONES=22;
    private static final float EPSILON=.00001f;
    public enum Phase { DORMANT,WARNING,ACTIVE,REST }
    public enum Pattern { SIDES,ENDS }
    @FunctionalInterface public interface Footprint {boolean overlaps(float x,float y,float radius);}
    public record Zone(float x,float y,float radius) {
        public Zone {
            if(!Float.isFinite(x)||!Float.isFinite(y)||!Float.isFinite(radius)||radius<=0)
                throw new IllegalArgumentException("Invalid guardian arena zone");
        }
    }
    private static final List<Zone> SIDES=edges(Pattern.SIDES),ENDS=edges(Pattern.ENDS);
    private final float damage;
    private Phase phase=Phase.DORMANT;
    private Pattern pattern=Pattern.SIDES,nextPattern=Pattern.SIDES;
    private List<Zone> zones=List.of();
    private float age,hitCooldown;
    private long warningId;

    public GuardianArena(){this(1);}
    public GuardianArena(float damageMultiplier){
        if(!Float.isFinite(damageMultiplier)||damageMultiplier<=0||!Float.isFinite(DAMAGE*damageMultiplier))
            throw new IllegalArgumentException("Invalid guardian arena damage multiplier");
        damage=DAMAGE*damageMultiplier;
    }
    public Phase phase(){return phase;}
    public Pattern pattern(){return pattern;}
    public List<Zone> zones(){return zones;}
    public long warningId(){return warningId;}
    public float hitCooldownRemaining(){return hitCooldown;}
    public float progress(){
        return switch(phase){
            case DORMANT->0;
            case WARNING->age/WARNING_SECONDS;
            case ACTIVE->age/ACTIVE_SECONDS;
            case REST->age/REST_SECONDS;
        };
    }
    /**
     * One visible step only: suspended/long frames cannot consume an unseen warning or replay cycles.
     * A leap discards coverage instead of saving an active field for the landing frame.
     */
    public void advance(float delta,boolean enabled,boolean leapBusy){
        if(!Float.isFinite(delta)||delta<0)throw new IllegalArgumentException("Invalid guardian arena time");
        if(!enabled){clear();return;}
        if(leapBusy){suspend();return;}
        if(delta==0)return;
        float step=Math.min(delta,MAX_DELTA);
        hitCooldown=Math.max(0,hitCooldown-step);
        if(hitCooldown<EPSILON)hitCooldown=0;
        switch(phase){
            case DORMANT->beginWarning();
            case WARNING->{
                age=Math.min(WARNING_SECONDS,age+step);
                if(age>=WARNING_SECONDS-EPSILON){phase=Phase.ACTIVE;age=0;}
            }
            case ACTIVE->{
                age=Math.min(ACTIVE_SECONDS,age+step);
                if(age>=ACTIVE_SECONDS-EPSILON){phase=Phase.REST;age=0;zones=List.of();}
            }
            case REST->{
                age=Math.min(REST_SECONDS,age+step);
                if(age>=REST_SECONDS-EPSILON)beginWarning();
            }
        }
    }
    /** At most one ground tick, including where neighboring seal circles overlap. */
    public CombatHit pollHit(Footprint footprint){
        Objects.requireNonNull(footprint);
        if(phase!=Phase.ACTIVE||hitCooldown>0)return null;
        for(Zone zone:zones)if(footprint.overlaps(zone.x(),zone.y(),zone.radius())){
            hitCooldown=HIT_INTERVAL;
            return new CombatHit(damage,zone.x(),zone.y(),CombatHit.Kind.GROUND,
                BossEncounter.NAME+" / Selos do Tártaro");
        }
        return null;
    }
    public void clear(){
        suspend();pattern=Pattern.SIDES;nextPattern=Pattern.SIDES;warningId=0;
    }
    private void suspend(){phase=Phase.DORMANT;age=0;hitCooldown=0;zones=List.of();}
    private void beginWarning(){
        phase=Phase.WARNING;age=0;hitCooldown=0;pattern=nextPattern;
        nextPattern=pattern==Pattern.SIDES?Pattern.ENDS:Pattern.SIDES;
        zones=pattern==Pattern.SIDES?SIDES:ENDS;warningId++;
    }
    private static List<Zone> edges(Pattern pattern){
        List<Zone> result=new ArrayList<>();
        int count=pattern==Pattern.SIDES?6:11;
        float minimum=pattern==Pattern.SIDES?BossEncounter.MIN_Y:BossEncounter.MIN_X;
        float maximum=pattern==Pattern.SIDES?BossEncounter.MAX_Y:BossEncounter.MAX_X;
        for(int edge=0;edge<2;edge++)for(int slot=0;slot<count;slot++){
            float along=minimum+RADIUS+(maximum-minimum-2*RADIUS)*slot/(count-1);
            float across=pattern==Pattern.SIDES?(edge==0?BossEncounter.MIN_X:BossEncounter.MAX_X)
                :(edge==0?BossEncounter.MIN_Y:BossEncounter.MAX_Y);
            result.add(pattern==Pattern.SIDES?new Zone(across,along,RADIUS):new Zone(along,across,RADIUS));
        }
        return List.copyOf(result);
    }
}
