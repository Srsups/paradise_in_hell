package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * No total wave/enemy budget. Campaign types are available from the first wave.
 * EncounterDirector schedules current campaign roles; conversion helpers below serve legacy callers and the demo.
 */
public final class EnemyWaves {
    public static final int MAX_FAST = 16, MAX_FAST_PER_WAVE = 2;
    public static final int MAX_ARCHERS = 6, MAX_ARCHERS_PER_WAVE = 2;
    public static final float ARCHER_CHANCE = .20f;
    public static final int MAX_SUPPORTS=1,MAX_SUPPORTS_PER_WAVE=1;
    public static final float SUPPORT_CHANCE=.18f,SUPPORT_START_SECONDS=20;
    public static final int MAX_CONTROLLERS=1,MAX_CONTROLLERS_PER_WAVE=1;
    public static final float CONTROLLER_CHANCE=.14f,CONTROLLER_START_SECONDS=30;
    private final Random random;
    public EnemyWaves() { this(new Random()); }
    public EnemyWaves(Random random) { this.random = random; }
    public List<EnemyType> next(int size, float difficulty, boolean campaign) {
        return next(size, difficulty, campaign, ArenaVariation.BALANCED);
    }
    public List<EnemyType> next(int size, float difficulty, boolean campaign, ArenaVariation variation) {
        return next(size, difficulty, campaign, variation, 0);
    }
    public List<EnemyType> next(int size, float difficulty, boolean campaign, ArenaVariation variation, int activeFast) {
        if (activeFast < 0) throw new IllegalArgumentException("Invalid active enemies");
        if (variation == null) throw new IllegalArgumentException("Missing variation");
        if (size <= 0) throw new IllegalArgumentException("Empty wave");
        List<EnemyType> wave = new ArrayList<>(size);
        boolean sameType = random.nextFloat() < 0.35f;
        EnemyType groupType = choose(difficulty, campaign, variation);
        int fast = 0;
        for (int index = 0; index < size; index++) {
            EnemyType type = sameType ? groupType : choose(difficulty, campaign, variation);
            if (type == EnemyType.FAST && (fast >= MAX_FAST_PER_WAVE || activeFast + fast >= MAX_FAST)) {
                // Redistribute surplus spawns instead of discarding the horde or changing the goals.
                type = !campaign && difficulty < 120 ? EnemyType.COMMON
                    : variation.chooseWithoutFast(random.nextFloat());
            }
            if (type == EnemyType.FAST) fast++;
            wave.add(type);
        }
        return wave;
    }
    /** Converts only common enemies; the existing three kill-goal groups remain intact. */
    public boolean archer(EnemyType type, float elapsed, boolean campaign, int active, int inWave) {
        return archer(type,elapsed,campaign,active,inWave,RoomOmen.NONE);
    }
    public boolean archer(EnemyType type, float elapsed, boolean campaign, int active, int inWave,RoomOmen omen) {
        java.util.Objects.requireNonNull(omen);
        return type == EnemyType.COMMON && elapsed >= (campaign ? 15 : 60)
            && active < MAX_ARCHERS && inWave < MAX_ARCHERS_PER_WAVE
            && random.nextFloat() < (campaign&&omen==RoomOmen.VIGILIA?RoomOmen.ARCHER_CHANCE:ARCHER_CHANCE);
    }
    /** Normal-wave conversion only. Dedicated flyer hordes keep their own slots and size. */
    public boolean flyer(EnemyType type,RoomOmen omen,int active,int inWave) {
        java.util.Objects.requireNonNull(omen);
        return omen==RoomOmen.NINHADA && type==EnemyType.COMMON && active<RoomOmen.MAX_FLYERS
            && inWave<RoomOmen.MAX_FLYERS_PER_WAVE && random.nextFloat()<RoomOmen.FLYER_CHANCE;
    }
    /** A COMMON role in a normal campaign wave: does not consume RNG for ineligible slots. */
    public boolean support(EnemyType type,float roomElapsed,boolean campaign,int active,int inWave){
        if(!Float.isFinite(roomElapsed)||roomElapsed<0||active<0||inWave<0)throw new IllegalArgumentException("Invalid support spawn state");
        return campaign&&type==EnemyType.COMMON&&roomElapsed>=SUPPORT_START_SECONDS
            &&active<MAX_SUPPORTS&&inWave<MAX_SUPPORTS_PER_WAVE&&random.nextFloat()<SUPPORT_CHANCE;
    }
    public boolean controller(EnemyType type,float roomElapsed,boolean campaign,int active,int inWave){
        return controller(type,roomElapsed,campaign,active,inWave,active,inWave);
    }
    /** Controllers consume existing ranged capacity rather than adding a seventh ranged source. */
    public boolean controller(EnemyType type,float roomElapsed,boolean campaign,int active,int inWave,int activeRanged,int inWaveRanged){
        if(!Float.isFinite(roomElapsed)||roomElapsed<0||active<0||inWave<0||activeRanged<0||inWaveRanged<0)
            throw new IllegalArgumentException("Invalid controller spawn state");
        return campaign&&type==EnemyType.COMMON&&roomElapsed>=CONTROLLER_START_SECONDS
            &&active<MAX_CONTROLLERS&&inWave<MAX_CONTROLLERS_PER_WAVE&&activeRanged<MAX_ARCHERS&&inWaveRanged<MAX_ARCHERS_PER_WAVE
            &&random.nextFloat()<CONTROLLER_CHANCE;
    }
    private EnemyType choose(float difficulty, boolean campaign, ArenaVariation variation) {
        if (!campaign && difficulty < 60) return EnemyType.COMMON;
        if (!campaign && difficulty < 120) return random.nextBoolean() ? EnemyType.COMMON : EnemyType.FAST;
        float value = random.nextFloat();
        return (!campaign ? ArenaVariation.BALANCED : variation).choose(value);
    }
}
