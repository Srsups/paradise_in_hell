package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GoalSupplyTest {
    private static final Map<EnemyType, Integer> GOALS = Map.of(
        EnemyType.COMMON, 40, EnemyType.FAST, 30, EnemyType.TANK, 8);
    private static final ToIntFunction<EnemyType> ZERO = type -> 0;
    private static ToIntFunction<EnemyType> counts(int common, int fast, int tank) {
        return type -> switch (type) {
            case COMMON -> common;
            case FAST -> fast;
            case TANK -> tank;
        };
    }

    @Test void missingSlowestGoalReplacesOnlyOneMemberOfTheMostSuppliedGroup() {
        var wave = List.of(EnemyType.COMMON, EnemyType.TANK, EnemyType.COMMON, EnemyType.TANK);
        var result = GoalSupply.balance(wave, GOALS, counts(40, 24, 8), ZERO);
        assertEquals(List.of(EnemyType.COMMON, EnemyType.FAST, EnemyType.COMMON, EnemyType.TANK), result);
        assertEquals(wave.size(), result.size());
    }

    @Test void livingEnemiesAlreadyCoverDemandAndDoNotCauseRedundantPriority() {
        var wave = List.of(EnemyType.COMMON, EnemyType.TANK);
        assertEquals(wave, GoalSupply.balance(wave, GOALS, counts(40, 24, 8), counts(0, 6, 0)));
        var lowestPresent = List.of(EnemyType.FAST, EnemyType.TANK);
        assertEquals(lowestPresent, GoalSupply.balance(lowestPresent, GOALS, counts(40, 0, 8), ZERO));
    }

    @Test void fractionsRatherThanRawCountsDetermineTheLeastSuppliedGroup() {
        // 10/40 common is behind 10/30 fast and 3/8 tanks.
        assertEquals(List.of(EnemyType.COMMON), GoalSupply.balance(List.of(EnemyType.TANK), GOALS, counts(10, 10, 3), ZERO));
        // The other members of a mixed wave stay in place.
        assertEquals(List.of(EnemyType.FAST, EnemyType.COMMON, EnemyType.FAST),
            GoalSupply.balance(List.of(EnemyType.FAST, EnemyType.TANK, EnemyType.FAST), GOALS, counts(10, 10, 3), ZERO));
    }

    @Test void sharedFastCapBlocksInsertionAndAllowsAnotherMissingGoal() {
        var wave = List.of(EnemyType.COMMON, EnemyType.COMMON);
        assertEquals(List.of(EnemyType.TANK, EnemyType.COMMON),
            GoalSupply.balance(wave, GOALS, counts(35, 0, 5), counts(0, EnemyWaves.MAX_FAST, 0)));
        assertEquals(wave, GoalSupply.balance(wave, GOALS, counts(40, 0, 8), counts(0, EnemyWaves.MAX_FAST, 0)));
        assertEquals(List.of(EnemyType.FAST, EnemyType.COMMON),
            GoalSupply.balance(wave, GOALS, counts(40, 0, 8), counts(0, EnemyWaves.MAX_FAST - 1, 0)));
        var cappedWave = List.of(EnemyType.FAST, EnemyType.FAST, EnemyType.TANK);
        assertEquals(cappedWave, GoalSupply.balance(cappedWave, GOALS, counts(40, 0, 8), ZERO));
    }

    @Test void partialGoalsDiscardAnUnrequiredGroupBeforeARequiredOneAndEmptyGoalsDoNothing() {
        var wave = List.of(EnemyType.COMMON, EnemyType.TANK);
        assertEquals(List.of(EnemyType.FAST, EnemyType.TANK),
            GoalSupply.balance(wave, Map.of(EnemyType.FAST, 30, EnemyType.TANK, 8), counts(0, 0, 7), ZERO));
        assertEquals(wave, GoalSupply.balance(wave, Map.of(), ZERO, ZERO));
        assertEquals(List.of(), GoalSupply.balance(List.of(), GOALS, ZERO, ZERO));
    }

    @Test void projectedWaveCountsChooseTheDonorAndTiesStayDeterministic() {
        // Common/tank supply both starts at 25%; the projected wave makes tanks more abundant.
        var wave = List.of(EnemyType.COMMON, EnemyType.TANK, EnemyType.TANK, EnemyType.TANK);
        assertEquals(List.of(EnemyType.COMMON, EnemyType.FAST, EnemyType.TANK, EnemyType.TANK),
            GoalSupply.balance(wave, GOALS, counts(10, 0, 2), ZERO));
        // Missing-group ties follow EnemyType order, and donor ties retain the first position.
        var tied = Map.of(EnemyType.COMMON, 10, EnemyType.FAST, 10, EnemyType.TANK, 10);
        assertEquals(List.of(EnemyType.COMMON, EnemyType.FAST),
            GoalSupply.balance(List.of(EnemyType.TANK, EnemyType.FAST), tied, ZERO, ZERO));
    }

    @Test void countersCanExceedTheIntegerSumWithoutOverflowOrInputMutation() {
        var wave = new ArrayList<>(List.of(EnemyType.COMMON, EnemyType.TANK));
        var goals = new EnumMap<EnemyType, Integer>(EnemyType.class); goals.putAll(GOALS);
        var before = List.copyOf(wave);
        var result = GoalSupply.balance(wave, goals, counts(Integer.MAX_VALUE, 0, Integer.MAX_VALUE),
            counts(Integer.MAX_VALUE, 0, Integer.MAX_VALUE));
        assertEquals(List.of(EnemyType.COMMON, EnemyType.FAST), result);
        assertEquals(before, wave); assertEquals(GOALS, goals);
        assertThrows(UnsupportedOperationException.class, () -> result.add(EnemyType.COMMON));
        assertEquals(List.of(EnemyType.COMMON), GoalSupply.balance(List.of(EnemyType.COMMON),
            Map.of(EnemyType.FAST, Integer.MAX_VALUE), counts(0, Integer.MAX_VALUE, 0), counts(0, Integer.MAX_VALUE, 0)));
        var largeWave = List.of(EnemyType.COMMON, EnemyType.COMMON, EnemyType.COMMON, EnemyType.COMMON,
            EnemyType.TANK, EnemyType.TANK, EnemyType.TANK, EnemyType.TANK, EnemyType.TANK);
        var largeResult = GoalSupply.balance(largeWave,
            Map.of(EnemyType.COMMON, Integer.MAX_VALUE, EnemyType.FAST, 30, EnemyType.TANK, Integer.MAX_VALUE),
            counts(Integer.MAX_VALUE, 0, Integer.MAX_VALUE), counts(Integer.MAX_VALUE, 0, Integer.MAX_VALUE));
        assertEquals(EnemyType.FAST, largeResult.get(4));
        assertEquals(8, java.util.stream.IntStream.range(0, largeWave.size())
            .filter(index -> largeResult.get(index) == largeWave.get(index)).count());
    }

    @Test void invalidCountsGoalsAndAlreadyOverCapWavesAreRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> GoalSupply.balance(List.of(EnemyType.COMMON), GOALS, counts(-1, 0, 0), ZERO));
        assertThrows(IllegalArgumentException.class,
            () -> GoalSupply.balance(List.of(EnemyType.COMMON), GOALS, ZERO, counts(0, -1, 0)));
        assertThrows(IllegalArgumentException.class,
            () -> GoalSupply.balance(List.of(EnemyType.COMMON), Map.of(EnemyType.TANK, 0), ZERO, ZERO));
        assertThrows(IllegalArgumentException.class,
            () -> GoalSupply.balance(List.of(EnemyType.FAST, EnemyType.FAST, EnemyType.FAST), GOALS, ZERO, ZERO));
        assertThrows(IllegalArgumentException.class,
            () -> GoalSupply.balance(List.of(EnemyType.FAST), GOALS, ZERO, counts(0, EnemyWaves.MAX_FAST, 0)));
        assertThrows(NullPointerException.class,
            () -> GoalSupply.balance(List.of(EnemyType.COMMON), GOALS, null, ZERO));
    }
}
