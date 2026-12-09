package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/** Room-local role packets. Goal groups arrive already balanced and are never replaced here. */
public final class EncounterDirector {
    private static final long DECK_SALT=0x454e434f554e5445L,FORMATION_SALT=0x415050524f414348L;
    public static final int WAVES_PER_PACKET=3,MAX_DISTILLER_FAST=8;
    public enum Role { BASE,HERALD,ARCHER,DISTILLER,FLYER }
    public enum Pattern {
        PATROL("Patrulha"),ESCORT("Escolta do Arauto"),ARCHERS("Vigília"),
        DISTILLERY("Destilaria"),FLOCK("Revoada");
        public final String label;
        Pattern(String label){this.label=label;}
    }
    public record Counts(int fast,int archers,int heralds,int distillers,int flyers) {
        public static final Counts ZERO=new Counts(0,0,0,0,0);
        public Counts {
            if(fast<0||archers<0||heralds<0||distillers<0||flyers<0)
                throw new IllegalArgumentException("Invalid encounter counts");
        }
        public long ranged(){return (long)archers+distillers;}
        public Counts added(EnemyType type,Role role){
            Objects.requireNonNull(type);Objects.requireNonNull(role);
            if(role!=Role.BASE&&type!=EnemyType.COMMON)throw new IllegalArgumentException("Specialist requires COMMON");
            return new Counts(add(fast,type==EnemyType.FAST?1:0),add(archers,role==Role.ARCHER?1:0),
                add(heralds,role==Role.HERALD?1:0),add(distillers,role==Role.DISTILLER?1:0),add(flyers,role==Role.FLYER?1:0));
        }
        private static int add(int count,int value){return (int)Math.min(Integer.MAX_VALUE,(long)count+value);}
    }
    public record Slot(EnemyType type,Role role) {
        public Slot {
            Objects.requireNonNull(type);Objects.requireNonNull(role);
            if(role!=Role.BASE&&type!=EnemyType.COMMON)throw new IllegalArgumentException("Specialist requires COMMON");
        }
    }
    public record Plan(long waveIndex,long packetIndex,int step,Pattern pattern,long formationSeed,int slotOffset,List<Slot> slots) {
        public Plan {
            if(waveIndex<0||packetIndex<0||step<0||step>=WAVES_PER_PACKET||slotOffset<0)
                throw new IllegalArgumentException("Invalid encounter plan identity");
            Objects.requireNonNull(pattern);slots=List.copyOf(slots);
        }
    }
    private final long seed;
    private final RoomOmen omen;
    private List<Pattern> deck=List.of();
    private int deckPosition,slotOffset,successful;
    private long deckIndex,wavesPlanned;
    private Pattern pattern;
    private Plan lastPlan;
    private boolean[] recorded=new boolean[0];

    public EncounterDirector(String runId,String arenaId,RoomOmen omen){this(HordeSchedule.seedFor(runId,arenaId),omen);}
    public EncounterDirector(long seed,RoomOmen omen){this.seed=seed^DECK_SALT;this.omen=Objects.requireNonNull(omen);}
    public Pattern currentPattern(){return pattern;}
    public long wavesPlanned(){return wavesPlanned;}
    public long packetIndex(){return lastPlan==null?-1:lastPlan.packetIndex();}
    public Plan next(List<EnemyType> balanced,float roomElapsed,float totalElapsed,Counts alive){
        Objects.requireNonNull(balanced);Objects.requireNonNull(alive);
        validTime(roomElapsed,totalElapsed);
        List<EnemyType> wave=List.copyOf(balanced);
        if(wave.size()>256)throw new IllegalArgumentException("Encounter wave is too large");
        if(wavesPlanned==Long.MAX_VALUE)throw new IllegalStateException("Encounter index exhausted");
        int step=(int)(wavesPlanned%WAVES_PER_PACKET);
        long packet=wavesPlanned/WAVES_PER_PACKET;
        if(step==0){pattern=draw();successful=0;slotOffset=0;}
        int fast=(int)wave.stream().filter(type->type==EnemyType.FAST).count();
        // All scheduled FAST slots count towards the pressure ceiling before any specialist is chosen.
        Counts plannedAlive=new Counts((int)Math.min(Integer.MAX_VALUE,(long)alive.fast()+fast),
            alive.archers(),alive.heralds(),alive.distillers(),alive.flyers());
        Counts inWave=new Counts(fast,0,0,0,0);
        Role requested=requested(pattern);int reserved=0;
        List<Slot> slots=new ArrayList<>(wave.size());
        for(EnemyType type:wave){
            Role actual=Role.BASE;
            if(type==EnemyType.COMMON&&requested!=Role.BASE&&successful+reserved<quota(pattern)
                &&allowed(requested,roomElapsed,totalElapsed,plannedAlive,inWave)){
                actual=requested;reserved++;
                plannedAlive=plannedAlive.added(type,actual);inWave=inWave.added(type,actual);
            }
            slots.add(new Slot(type,actual));
        }
        lastPlan=new Plan(wavesPlanned,packet,step,pattern,mix(seed^FORMATION_SALT,packet),slotOffset,slots);
        recorded=new boolean[slots.size()];slotOffset=Math.addExact(slotOffset,slots.size());wavesPlanned++;
        return lastPlan;
    }
    /** Only actual created entities spend the packet's specialist quota. A BASE fallback spends none. */
    public void recordSpawn(Plan plan,int slotIndex,Role actualRole){
        Objects.requireNonNull(plan);Objects.requireNonNull(actualRole);
        if(plan!=lastPlan||slotIndex<0||slotIndex>=recorded.length||recorded[slotIndex])
            throw new IllegalArgumentException("Stale or repeated encounter spawn");
        Role scheduled=plan.slots().get(slotIndex).role();
        if(actualRole!=Role.BASE&&actualRole!=scheduled)throw new IllegalArgumentException("Unscheduled encounter role");
        if(actualRole!=Role.BASE){
            if(successful>=quota(pattern))throw new IllegalStateException("Encounter quota exceeded");
            successful++;
        }
        recorded[slotIndex]=true;
    }
    /** alive already includes previous successful spawns of this wave; inWave is only its per-wave subset. */
    public static boolean allowed(Role role,float roomElapsed,float totalElapsed,Counts alive,Counts inWave){
        Objects.requireNonNull(role);Objects.requireNonNull(alive);Objects.requireNonNull(inWave);validTime(roomElapsed,totalElapsed);
        return switch(role){
            case BASE -> true;
            case HERALD -> roomElapsed>=EnemyWaves.SUPPORT_START_SECONDS
                &&alive.heralds()<EnemyWaves.MAX_SUPPORTS&&inWave.heralds()<EnemyWaves.MAX_SUPPORTS_PER_WAVE
                &&alive.distillers()==0&&inWave.distillers()==0;
            case ARCHER -> totalElapsed>=15&&alive.ranged()<EnemyWaves.MAX_ARCHERS&&inWave.ranged()<EnemyWaves.MAX_ARCHERS_PER_WAVE;
            case DISTILLER -> roomElapsed>=EnemyWaves.CONTROLLER_START_SECONDS
                &&alive.distillers()<EnemyWaves.MAX_CONTROLLERS&&inWave.distillers()<EnemyWaves.MAX_CONTROLLERS_PER_WAVE
                &&alive.ranged()<EnemyWaves.MAX_ARCHERS&&inWave.ranged()<EnemyWaves.MAX_ARCHERS_PER_WAVE
                &&alive.heralds()==0&&inWave.heralds()==0&&alive.fast()<=MAX_DISTILLER_FAST&&inWave.fast()<=1;
            case FLYER -> alive.flyers()<RoomOmen.MAX_FLYERS&&inWave.flyers()<RoomOmen.MAX_FLYERS_PER_WAVE;
        };
    }
    private Pattern draw(){
        if(deckPosition>=deck.size()){
            var next=new ArrayList<>(List.of(Pattern.PATROL,Pattern.ESCORT,Pattern.ARCHERS,Pattern.DISTILLERY));
            if(omen==RoomOmen.NINHADA){next.add(Pattern.FLOCK);next.add(Pattern.FLOCK);}
            else if(omen==RoomOmen.VIGILIA)next.add(Pattern.ARCHERS);
            Collections.shuffle(next,new Random(mix(seed,deckIndex++)));
            separate(next,0,pattern);
            deck=List.copyOf(next);deckPosition=0;
        }
        return deck.get(deckPosition++);
    }
    private static boolean separate(List<Pattern> order,int index,Pattern previous){
        if(index==order.size())return true;
        for(int other=index;other<order.size();other++){
            if(order.get(other)==previous)continue;
            Collections.swap(order,index,other);
            if(separate(order,index+1,order.get(index)))return true;
            Collections.swap(order,index,other);
        }
        return false;
    }
    private static Role requested(Pattern pattern){return switch(pattern){
        case PATROL->Role.BASE;case ESCORT->Role.HERALD;case ARCHERS->Role.ARCHER;
        case DISTILLERY->Role.DISTILLER;case FLOCK->Role.FLYER;
    };}
    private static int quota(Pattern pattern){return switch(pattern){case PATROL->0;case ARCHERS->2;default->1;};}
    private static void validTime(float room,float total){
        if(!Float.isFinite(room)||!Float.isFinite(total)||room<0||total<room)
            throw new IllegalArgumentException("Invalid encounter time");
    }
    private static long mix(long seed,long index){
        long value=seed+0x9e3779b97f4a7c15L*(index+1);
        value=(value^(value>>>30))*0xbf58476d1ce4e5b9L;
        value=(value^(value>>>27))*0x94d049bb133111ebL;
        return value^(value>>>31);
    }
}
