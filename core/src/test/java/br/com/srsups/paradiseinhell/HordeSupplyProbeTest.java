package br.com.srsups.paradiseinhell;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HordeSupplyProbeTest {
    @Test void seedsReproduceActualSuppliesAndAllThreeGoalsAreSatisfied() {
        RegionDefinition region = HordeSupplyProbe.region();
        for (ArenaDefinition arena : region.arenas()) {
            if (arena.kind() != ArenaDefinition.Kind.COMBAT) continue;
            for (ArenaVariation variation : ArenaVariation.values()) {
                HordeSupplyProbe.Sample a = HordeSupplyProbe.sample(region, arena.id(), variation, 17, GameDifficulty.MEDIUM);
                assertEquals(a, HordeSupplyProbe.sample(region, arena.id(), variation, 17, GameDifficulty.MEDIUM));
                assertTrue(a.common() >= arena.killGoals().get(EnemyType.COMMON));
                assertTrue(a.fast() >= arena.killGoals().get(EnemyType.FAST));
                assertTrue(a.tank() >= arena.killGoals().get(EnemyType.TANK));
                assertEquals(a.seconds(), Math.max(a.commonGoalSeconds(), Math.max(a.fastGoalSeconds(), a.tankGoalSeconds())));
                assertTrue(a.archers()+a.flyers() <= a.common());
                assertEquals((a.common() - a.archers()-a.flyers()) * EnemyType.COMMON.xp + a.archers() * ArcherAttack.XP+a.flyers()*StygianFlyer.XP
                    + a.fast() * EnemyType.FAST.xp + a.tank() * EnemyType.TANK.xp, a.baseXp());
                assertEquals((a.common() - a.archers()-a.flyers()) * SoulRewards.enemy(EnemyType.COMMON) + a.archers() * ArcherAttack.SOULS+a.flyers()*StygianFlyer.SOULS
                    + a.fast() * SoulRewards.enemy(EnemyType.FAST) + a.tank() * SoulRewards.enemy(EnemyType.TANK), a.baseSouls());
            }
        }
    }

    @Test void difficultyCannotChangeInstantKillSupply() {
        RegionDefinition region = HordeSupplyProbe.region();
        for (ArenaDefinition arena : region.arenas()) {
            if (arena.kind() != ArenaDefinition.Kind.COMBAT) continue;
            for (ArenaVariation variation : ArenaVariation.values()) {
                HordeSupplyProbe.Sample medium = HordeSupplyProbe.sample(region, arena.id(), variation, 99, GameDifficulty.MEDIUM);
                assertEquals(medium, HordeSupplyProbe.sample(region, arena.id(), variation, 99, GameDifficulty.EASY));
                assertEquals(medium, HordeSupplyProbe.sample(region, arena.id(), variation, 99, GameDifficulty.HARD));
            }
        }
    }

    @Test void bossArenaIsExplicitlyOutsideTheSupplyProbe() {
        assertThrows(IllegalArgumentException.class, () -> HordeSupplyProbe.sample(HordeSupplyProbe.region(), "portoes", ArenaVariation.BALANCED, 0, GameDifficulty.MEDIUM));
        assertTrue(HordeSupplyProbe.notes().contains("não tempos esperados de conclusão"));
    }

    @Test void previousPolicyRemainsReproducibleAndDefaultUsesLivePriority() {
        RegionDefinition region = HordeSupplyProbe.region();
        for (boolean priority : new boolean[]{false, true}) {
            var sample = HordeSupplyProbe.sample(region, "estige", ArenaVariation.TANK, 17, GameDifficulty.MEDIUM, priority);
            assertEquals(sample, HordeSupplyProbe.sample(region, "estige", ArenaVariation.TANK, 17, GameDifficulty.MEDIUM, priority));
            if (priority) assertEquals(sample, HordeSupplyProbe.sample(region, "estige", ArenaVariation.TANK, 17, GameDifficulty.MEDIUM));
        }
    }

    @Test void pairedEstigeSamplesReduceSupplyBottleneckAndExcessRewards() {
        RegionDefinition region = HordeSupplyProbe.region();
        for (ArenaVariation variation : ArenaVariation.values()) {
            var comparison = HordeSupplyProbe.compare(region, "estige", variation, 32);
            assertEquals(32, comparison.samples());
            assertTrue(comparison.afterP50Seconds() < comparison.beforeP50Seconds(), variation.name());
            assertTrue(comparison.afterP90Seconds() < comparison.beforeP90Seconds(), variation.name());
            assertTrue(comparison.afterMeanXp() < comparison.beforeMeanXp(), variation.name());
            assertTrue(comparison.afterMeanExcessKills() < comparison.beforeMeanExcessKills(), variation.name());
        }
        assertThrows(IllegalArgumentException.class, () -> HordeSupplyProbe.compare(region, "estige", ArenaVariation.BALANCED, 0));
    }
    @Test void explicitOmensAreSeededAndTheirEnemyPotentialExcludesCompletionBonuses() {
        RegionDefinition region=HordeSupplyProbe.region();
        for(String arena:java.util.List.of("cinzas","sombras"))for(RoomOmen omen:RoomOmen.values()) {
            var sample=HordeSupplyProbe.sample(region,arena,ArenaVariation.BALANCED,17,GameDifficulty.MEDIUM,true,omen);
            assertEquals(sample,HordeSupplyProbe.sample(region,arena,ArenaVariation.BALANCED,17,GameDifficulty.MEDIUM,true,omen));
            assertEquals(sample,HordeSupplyProbe.sample(region,arena,ArenaVariation.BALANCED,17,GameDifficulty.HARD,true,omen));
            assertEquals(sample.kills(),sample.regularSlots()+sample.hordeSlots());
            assertTrue(sample.regularWaves()>0);assertTrue(sample.regularSlots()>=sample.regularWaves());
            assertTrue(sample.archers()+sample.flyers()<=sample.common());
            assertEquals((sample.common()-sample.archers()-sample.flyers())*EnemyType.COMMON.xp
                +sample.archers()*ArcherAttack.XP+sample.flyers()*StygianFlyer.XP
                +sample.fast()*EnemyType.FAST.xp+sample.tank()*EnemyType.TANK.xp,sample.baseXp());
            assertEquals((sample.common()-sample.archers()-sample.flyers())*SoulRewards.enemy(EnemyType.COMMON)
                +sample.archers()*ArcherAttack.SOULS+sample.flyers()*StygianFlyer.SOULS
                +sample.fast()*SoulRewards.enemy(EnemyType.FAST)+sample.tank()*SoulRewards.enemy(EnemyType.TANK),sample.baseSouls());
            if(omen==RoomOmen.NONE)assertEquals(sample,HordeSupplyProbe.sample(region,arena,ArenaVariation.BALANCED,17,GameDifficulty.MEDIUM));
        }
    }
    @Test void omenConversionsChangeTheSuppliedRolesWithoutAddingMembersToNormalWaves() {
        RegionDefinition region=HordeSupplyProbe.region();
        int neutralFlyers=0,nestFlyers=0,neutralArchers=0,vigilArchers=0;
        for(int seed=0;seed<32;seed++) {
            var neutral=HordeSupplyProbe.sample(region,"sombras",ArenaVariation.BALANCED,seed,GameDifficulty.MEDIUM,true,RoomOmen.NONE);
            var nest=HordeSupplyProbe.sample(region,"sombras",ArenaVariation.BALANCED,seed,GameDifficulty.MEDIUM,true,RoomOmen.NINHADA);
            var vigil=HordeSupplyProbe.sample(region,"sombras",ArenaVariation.BALANCED,seed,GameDifficulty.MEDIUM,true,RoomOmen.VIGILIA);
            neutralFlyers+=neutral.flyers();nestFlyers+=nest.flyers();neutralArchers+=neutral.archers();vigilArchers+=vigil.archers();
            // This room's first 60 seconds have three slots per normal wave, independent of a role conversion.
            for(var sample:java.util.List.of(neutral,nest,vigil)) {
                assertTrue(sample.seconds()<60);assertEquals(3*sample.regularWaves(),sample.regularSlots());
                assertEquals(sample.kills(),sample.regularSlots()+sample.hordeSlots());
            }
            var procession=HordeSupplyProbe.sample(region,"sombras",ArenaVariation.BALANCED,seed,GameDifficulty.MEDIUM,true,RoomOmen.PROCISSAO);
            var forced=HordeSupplyProbe.sample(region,"sombras",ArenaVariation.FAST,seed,GameDifficulty.MEDIUM,true,RoomOmen.PROCISSAO);
            assertEquals(procession.seconds(),forced.seconds());assertEquals(procession.tank(),forced.tank());
            assertEquals(procession.baseXp(),forced.baseXp());assertEquals(procession.regularSlots(),forced.regularSlots());
        }
        assertTrue(nestFlyers>neutralFlyers,"Nest conversion changes common roles even before the first scheduled horde");
        assertTrue(vigilArchers>neutralArchers,"Vigil conversion increases the archer supply over the neutral control");
    }
}
