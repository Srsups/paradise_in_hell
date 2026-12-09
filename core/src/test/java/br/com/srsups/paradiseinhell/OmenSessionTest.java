package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OmenSessionTest {
    private static final List<RoomOmen> ACTIVE = List.of(RoomOmen.NINHADA, RoomOmen.PROCISSAO, RoomOmen.VIGILIA);

    private static RunSession fresh(GameDifficulty difficulty) {
        RunSession run = RunSession.campaign(HordeSupplyProbe.region(), Profession.CACADOR,
            PermanentBonuses.NONE, difficulty, new RunRandom(9));
        run.bindCharacter(UUID.randomUUID().toString());
        return run;
    }
    private static RunSession forced(GameDifficulty difficulty, RoomOmen cinzas, RoomOmen sombras) {
        JsonValue state = fresh(difficulty).checkpointState();
        state.get("omens").get("cinzas").set(cinzas.name());
        state.get("omens").get("sombras").set(sombras.name());
        return RunSession.fromCheckpointState(HordeSupplyProbe.region(), state);
    }
    private static void complete(RunSession run) {
        for (var goal : run.arena().killGoals().entrySet())
            while (run.kills(goal.getKey()) < goal.getValue()) run.recordKill(goal.getKey());
    }
    private static RunSession side(String arena, RoomOmen omen, GameDifficulty difficulty) {
        RoomOmen other = omen == RoomOmen.NINHADA ? RoomOmen.PROCISSAO : RoomOmen.NINHADA;
        RunSession run = forced(difficulty, arena.equals("cinzas") ? omen : other, arena.equals("sombras") ? omen : other);
        complete(run); run.enterArena(arena); return run;
    }
    private static RunSession copy(RunSession run, RunCheckpoint.Stage stage) {
        long sequence = run.attemptSequence() == 0 ? 1 : run.attemptSequence();
        return RunCheckpoint.fromJson(RunCheckpoint.capture(run, stage, sequence, 1).toJsonString()).restore(run.region());
    }
    private static String json(JsonValue value) { return value.toJson(JsonWriter.OutputType.json); }
    private static void rejectState(Consumer<JsonValue> damage) {
        JsonValue state = forced(GameDifficulty.MEDIUM, RoomOmen.NINHADA, RoomOmen.PROCISSAO).checkpointState();
        damage.accept(state);
        assertThrows(IllegalArgumentException.class, () -> RunSession.fromCheckpointState(HordeSupplyProbe.region(), state));
    }

    @Test void newAttemptsDiscloseDistinctFixedOmensBeforeVisitingAndKeepNonOptionalRoomsNeutral() {
        RunSession run = fresh(GameDifficulty.MEDIUM);
        RoomOmen ash = run.omen("cinzas"), shadow = run.omen("sombras");
        assertTrue(ACTIVE.contains(ash)); assertTrue(ACTIVE.contains(shadow)); assertNotEquals(ash, shadow);
        for (int i = 0; i < 20; i++) {
            assertEquals(ash, run.omen("cinzas")); assertEquals(shadow, run.omen("sombras"));
        }
        assertEquals(RoomOmen.NONE, run.omen()); assertEquals(RoomOmen.NONE, run.omen("portoes"));
        assertEquals(RoomOmen.NONE, RunSession.demo().omen());
        complete(run); run.enterArena("cinzas");
        assertEquals(ash, run.omen()); assertEquals(shadow, run.omen("sombras"));
        assertEquals(ash.effectiveVariation(run.variation()), run.waveVariation());
        RunSession next = run.newAttempt();
        assertNotEquals(run.id(), next.id()); assertEquals(RoomOmen.NONE, next.omen());
        assertTrue(ACTIVE.contains(next.omen("cinzas"))); assertNotEquals(next.omen("cinzas"), next.omen("sombras"));
    }

    @Test void checkpointsKeepForecastsAtRoomStartRouteAndTheChosenOptionalRoom() {
        RunSession run = forced(GameDifficulty.HARD, RoomOmen.PROCISSAO, RoomOmen.VIGILIA);
        RunSession start = copy(run, RunCheckpoint.Stage.ROOM_START);
        assertEquals(RoomOmen.PROCISSAO, start.omen("cinzas")); assertEquals(RoomOmen.VIGILIA, start.omen("sombras"));
        complete(start);
        RunSession route = copy(start, RunCheckpoint.Stage.ROUTE);
        route.enterArena("cinzas");
        RunSession room = copy(route, RunCheckpoint.Stage.ROOM_START);
        assertEquals(RoomOmen.PROCISSAO, room.omen()); assertEquals(ArenaVariation.TANK, room.waveVariation());
        assertEquals(RoomOmen.VIGILIA, room.omen("sombras"));
        assertEquals(json(route.checkpointState()), json(room.checkpointState()));
    }

    @Test void oldRouteCheckpointsRemainNeutralAfterSavingAgainAndEnteringTheirOptionalRoom() {
        RunSession run = forced(GameDifficulty.MEDIUM, RoomOmen.NINHADA, RoomOmen.VIGILIA); complete(run);
        JsonValue envelope = RunCheckpoint.capture(run, RunCheckpoint.Stage.ROUTE, 1, 1).json();
        JsonValue state = envelope.get("state"); state.remove("omens");
        for (JsonValue room : state.get("statistics").get("rooms")) { room.remove("variation"); room.remove("omen"); }
        RunSession legacy = RunCheckpoint.fromJson(envelope).restore(run.region());
        assertEquals(RoomOmen.NONE, legacy.omen("cinzas")); assertEquals(RoomOmen.NONE, legacy.omen("sombras"));
        RunSession savedAgain = copy(legacy, RunCheckpoint.Stage.ROUTE);
        assertEquals("NONE", savedAgain.checkpointState().get("omens").getString("cinzas"));
        assertEquals(RoomOmen.NONE, savedAgain.omen("sombras"));
        savedAgain.enterArena("cinzas");
        assertEquals(RoomOmen.NONE, savedAgain.omen()); assertEquals(savedAgain.variation(), savedAgain.waveVariation());
    }

    @Test void incompleteIneligibleRepeatedAndMalformedAssignmentsAreRejectedRatherThanRerolled() {
        rejectState(state -> state.get("omens").remove("cinzas"));
        rejectState(state -> state.get("omens").addChild("estige", new JsonValue("NINHADA")));
        rejectState(state -> state.get("omens").addChild("unknown-room", new JsonValue("VIGILIA")));
        rejectState(state -> state.get("omens").get("cinzas").set("FUTURE_OMEN"));
        rejectState(state -> state.get("omens").get("sombras").set("NINHADA"));
        rejectState(state -> state.get("omens").addChild("cinzas", new JsonValue("VIGILIA")));
        rejectState(state -> { state.remove("omens"); state.addChild("omens", new JsonValue(JsonValue.ValueType.array)); });
        rejectState(state -> { state.remove("omens"); state.addChild("omens", new JsonValue(JsonValue.ValueType.nullValue)); });
        RunSession neutral = forced(GameDifficulty.MEDIUM, RoomOmen.NONE, RoomOmen.NONE);
        assertEquals(RoomOmen.NONE, copy(neutral, RunCheckpoint.Stage.ROOM_START).omen("cinzas"));
    }

    @Test void recoveryChoicesCombineCurrencyBeforeRoundingAndPersistTheBonusAsConsumed() {
        for (GameDifficulty difficulty : GameDifficulty.values()) for (RoomOmen omen : ACTIVE)
            for (boolean preferHealth : new boolean[]{false, true}) for (boolean fullHealth : new boolean[]{false, true}) {
                RunSession run = side("cinzas", omen, difficulty); complete(run); run.addChestObols(3);
                if (!fullHealth) run.player().sofrerDano(40);
                int base = preferHealth && !fullHealth ? 0 : 5;
                int expectedObols = run.earnedObols() + run.previewChestObols(base + omen.bonusObols());
                long soulHundredths = run.checkpointState().getLong("soulHundredths");
                if (difficulty == GameDifficulty.EASY) assertNotEquals(0, soulHundredths % 100,
                    "This fixture must preserve a fractional Soul remainder before adding the omen reward");
                int expectedSouls = GameDifficulty.wholeReward(soulHundredths + difficulty.rewardHundredths(omen.bonusSouls()));
                int level = run.player().getNivel(); float xp = run.player().getXpAtual();
                run.claimRecoveryReward(preferHealth);
                assertEquals(expectedObols, run.earnedObols(), difficulty + "/" + omen);
                assertEquals(expectedSouls, run.earnedSouls());
                assertEquals(fullHealth || preferHealth ? 100 : 60, run.player().getVida(), .001f);
                assertEquals(level, run.player().getNivel()); assertEquals(xp, run.player().getXpAtual());
                assertThrows(IllegalStateException.class, () -> run.claimRecoveryReward(preferHealth));
                RunSession restored = copy(run, RunCheckpoint.Stage.ROUTE);
                assertFalse(restored.canClaimArenaReward());
                assertThrows(IllegalStateException.class, () -> restored.claimRecoveryReward(preferHealth));
                assertEquals(expectedObols, restored.earnedObols()); assertEquals(expectedSouls, restored.earnedSouls());
            }
    }

    @Test void rareChoicesAndExhaustedFallbackAwardExactlyOneBonusAcrossReloadInEveryDifficulty() {
        for (GameDifficulty difficulty : GameDifficulty.values()) for (RoomOmen omen : ACTIVE)
            for (boolean exhausted : new boolean[]{false, true}) {
                RunSession original = side("sombras", omen, difficulty);
                if (exhausted) for (Upgrade boon : Upgrade.values()) if (boon.rarity != BoonRarity.COMMON && boon.availableIn(original))
                    for (int i = 0; i < boon.maxRank; i++) original.applyUpgrade(boon);
                complete(original); var choices = original.arenaRewardChoices();
                assertEquals(exhausted, choices.isEmpty());
                RunSession run = copy(original, RunCheckpoint.Stage.ARENA_REWARD);
                assertEquals(choices, run.arenaRewardChoices());
                int expectedObols = run.earnedObols() + run.previewChestObols((exhausted ? 8 : 0) + omen.bonusObols());
                int expectedSouls = GameDifficulty.wholeReward(run.checkpointState().getLong("soulHundredths")
                    + difficulty.rewardHundredths(omen.bonusSouls()));
                assertThrows(IllegalArgumentException.class, () -> run.claimBoonReward(Upgrade.FORCA));
                assertTrue(run.canClaimArenaReward());
                Upgrade selected = choices.isEmpty() ? null : choices.getFirst();
                run.claimBoonReward(selected);
                assertEquals(expectedObols, run.earnedObols()); assertEquals(expectedSouls, run.earnedSouls());
                if (selected != null) assertEquals(1, run.rank(selected));
                assertThrows(IllegalStateException.class, () -> run.claimBoonReward(selected));
                RunSession restored = copy(run, RunCheckpoint.Stage.ROUTE);
                assertFalse(restored.canClaimArenaReward());
                assertThrows(IllegalStateException.class, () -> restored.claimBoonReward(selected));
                assertEquals(expectedObols, restored.earnedObols()); assertEquals(expectedSouls, restored.earnedSouls());
            }
    }

    @Test void noBonusIsGrantedBeforeGoalsOrForAnUnclaimedRewardAtAbandonment() {
        for (RoomOmen omen : ACTIVE) for (String arena : List.of("cinzas", "sombras")) {
            RunSession run = side(arena, omen, GameDifficulty.EASY);
            int beforeObols = run.earnedObols(), beforeSouls = run.earnedSouls();
            assertThrows(IllegalStateException.class, () -> run.claimRecoveryReward(false));
            assertThrows(IllegalStateException.class, () -> run.claimBoonReward(null));
            assertEquals(beforeObols, run.earnedObols()); assertEquals(beforeSouls, run.earnedSouls());
            complete(run); beforeObols = run.earnedObols(); beforeSouls = run.earnedSouls(); run.end();
            assertFalse(run.canClaimArenaReward());
            assertThrows(IllegalStateException.class, () -> run.claimRecoveryReward(false));
            assertThrows(IllegalStateException.class, () -> run.claimBoonReward(null));
            RunReport report = run.report(RunOutcome.ABANDONED, 0);
            assertEquals(beforeObols, report.obols()); assertEquals(beforeSouls, report.souls());
        }
    }

    @Test void forecastQueriesAndOmenChangesDoNotConsumeBoonEncounterOrMaterialRandomness() {
        RunSession initial = fresh(GameDifficulty.MEDIUM); JsonValue state = initial.checkpointState();
        state.get("omens").get("cinzas").set("NINHADA"); state.get("omens").get("sombras").set("PROCISSAO");
        RunSession first = RunSession.fromCheckpointState(initial.region(), state);
        state.get("omens").get("cinzas").set("PROCISSAO"); state.get("omens").get("sombras").set("VIGILIA");
        RunSession second = RunSession.fromCheckpointState(initial.region(), state);
        for (int i = 0; i < 20; i++) { first.omen("sombras"); first.waveVariation("sombras"); }
        for (String key : List.of("boonRandom", "rewardRandom", "farmerRandom", "encounters"))
            assertEquals(json(first.checkpointState().get(key)), json(second.checkpointState().get(key)), key);
        for (RunSession run : List.of(first, second)) { complete(run); run.enterArena("sombras"); complete(run); }
        assertEquals(first.arenaRewardChoices(), second.arenaRewardChoices());
        for (int i = 0; i < 20; i++) assertEquals(first.boonRandom().nextLong(), second.boonRandom().nextLong());
        for (RunSession run : List.of(first, second)) { run.advance(45); run.markMiniBossSpawned(); }
        assertEquals(first.recordMiniBossDefeat(), second.recordMiniBossDefeat());
        assertEquals(first.encounters().openBlacksmith(), second.encounters().openBlacksmith());
        assertEquals(first.openFarmerEncounter(true), second.openFarmerEncounter(true));
    }
}
