package br.com.srsups.paradiseinhell;

import java.math.BigInteger;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.ToIntFunction;

/** Replenishes one missing goal group without adding enemies or changing a horde. */
public final class GoalSupply {
    private GoalSupply() { }

    public static List<EnemyType> balance(List<EnemyType> wave, Map<EnemyType, Integer> goals,
                                         ToIntFunction<EnemyType> kills, ToIntFunction<EnemyType> alive) {
        Objects.requireNonNull(wave); Objects.requireNonNull(goals);
        Objects.requireNonNull(kills); Objects.requireNonNull(alive);
        List<EnemyType> original = List.copyOf(wave);
        EnumMap<EnemyType, Integer> targets = new EnumMap<>(EnemyType.class);
        for (var goal : goals.entrySet()) {
            if (goal.getKey() == null || goal.getValue() == null || goal.getValue() <= 0)
                throw new IllegalArgumentException("Invalid kill goal");
            targets.put(goal.getKey(), goal.getValue());
        }
        long[] supplied = new long[EnemyType.values().length];
        int[] present = new int[supplied.length];
        int activeFast = 0;
        for (EnemyType type : EnemyType.values()) {
            int killed = kills.applyAsInt(type), active = alive.applyAsInt(type);
            if (killed < 0 || active < 0) throw new IllegalArgumentException("Invalid enemy count");
            supplied[type.ordinal()] = (long) killed + active;
            if (type == EnemyType.FAST) activeFast = active;
        }
        for (EnemyType type : original) present[type.ordinal()]++;
        int fast = present[EnemyType.FAST.ordinal()];
        if (fast > EnemyWaves.MAX_FAST_PER_WAVE || fast > Math.max(0, EnemyWaves.MAX_FAST - activeFast))
            throw new IllegalArgumentException("Wave exceeds fast enemy limit");
        if (original.isEmpty()) return original;

        EnemyType missing = null;
        for (EnemyType type : EnemyType.values()) {
            Integer target = targets.get(type);
            if (target == null || supplied[type.ordinal()] >= target) continue;
            if (type == EnemyType.FAST && present[type.ordinal()] == 0
                && (activeFast >= EnemyWaves.MAX_FAST || fast >= EnemyWaves.MAX_FAST_PER_WAVE)) continue;
            if (missing == null || compare(supplied[type.ordinal()], target,
                supplied[missing.ordinal()], targets.get(missing)) < 0) missing = type;
        }
        if (missing == null || present[missing.ordinal()] > 0) return original;

        int replace = 0;
        for (int index = 1; index < original.size(); index++) {
            EnemyType candidate = original.get(index), selected = original.get(replace);
            Integer candidateGoal = targets.get(candidate), selectedGoal = targets.get(selected);
            // Groups absent from the goal map have no remaining demand.
            if (selectedGoal != null && (candidateGoal == null
                || compare(supplied[candidate.ordinal()] + present[candidate.ordinal()], candidateGoal,
                    supplied[selected.ordinal()] + present[selected.ordinal()], selectedGoal) > 0)) replace = index;
        }
        var balanced = new java.util.ArrayList<>(original);
        balanced.set(replace, missing);
        return List.copyOf(balanced);
    }

    private static int compare(long first, int firstGoal, long second, int secondGoal) {
        try {
            return Long.compare(Math.multiplyExact(first, (long) secondGoal), Math.multiplyExact(second, (long) firstGoal));
        } catch (ArithmeticException largeCounts) {
            return BigInteger.valueOf(first).multiply(BigInteger.valueOf(secondGoal))
                .compareTo(BigInteger.valueOf(second).multiply(BigInteger.valueOf(firstGoal)));
        }
    }
}
