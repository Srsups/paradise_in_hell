package br.com.srsups.paradiseinhell;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

/** Ideal supply floor, not an automated playthrough: every generated enemy is killed immediately. */
public final class HordeSupplyProbe {
    public static final int SAMPLES = 1_000,OMEN_SAMPLES=200;
    private static final float STEP = 1f / 60;
    private static final float LIMIT_SECONDS = 1_800;
    private HordeSupplyProbe() {}

    public record Sample(String arena, ArenaVariation variation, long seed, float seconds,
                         int common, int fast, int tank, int archers, int flyers, int baseXp, int baseSouls,
                         float commonGoalSeconds, float fastGoalSeconds, float tankGoalSeconds,
                         int regularWaves,int regularSlots,int hordeSlots) {
        public int kills() { return common + fast + tank; }
    }

    public static RegionDefinition region() {
        try (InputStream stream = HordeSupplyProbe.class.getClassLoader().getResourceAsStream(RegionDefinition.PROTOTYPE_ASSET)) {
            if (stream == null) throw new IllegalStateException("Missing campaign resource: " + RegionDefinition.PROTOTYPE_ASSET);
            return RegionDefinition.fromJson(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException failure) { throw new IllegalStateException("Cannot read campaign baseline resource", failure); }
    }

    /** Uses the live run's timing/goal methods and EnemyWaves; a fixed variation isolates the room's supply. */
    public static Sample sample(RegionDefinition region, String arenaId, ArenaVariation variation, long seed,
                                GameDifficulty difficulty) {
        return sample(region, arenaId, variation, seed, difficulty, true);
    }

    /** Disabling priority reproduces the previous regular-wave policy for a paired comparison. */
    public static Sample sample(RegionDefinition region, String arenaId, ArenaVariation variation, long seed,
                                GameDifficulty difficulty, boolean priority) {
        return sample(region,arenaId,variation,seed,difficulty,priority,RoomOmen.NONE);
    }

    /** Explicit omens isolate their effects; neutral/default baselines never use the run's random room draw. */
    public static Sample sample(RegionDefinition region, String arenaId, ArenaVariation variation, long seed,
                                GameDifficulty difficulty, boolean priority,RoomOmen omen) {
        RunSession run = RunSession.campaign(region, Profession.CACADOR, PermanentBonuses.NONE, difficulty, new RunRandom(seed));
        if (!arenaId.equals(region.start())) {
            // Reach the optional room without charging it the unrelated duration/rewards of the preceding room.
            for (var goal : run.arena().killGoals().entrySet())
                while (run.kills(goal.getKey()) < goal.getValue()) run.recordKill(goal.getKey());
            run.enterArena(arenaId);
        }
        if (run.arena().kind() != ArenaDefinition.Kind.COMBAT) throw new IllegalArgumentException("The probe requires a combat room");
        java.util.Objects.requireNonNull(variation);java.util.Objects.requireNonNull(omen);
        ArenaVariation effective=omen.effectiveVariation(variation);
        EnemyWaves waves = new EnemyWaves(new Random(seed));
        HordeSchedule hordes=new HordeSchedule(HordeSchedule.seedFor("baseline-"+seed,arenaId),omen);
        int[] generated = new int[EnemyType.values().length];
        float[] goalTimes = new float[EnemyType.values().length];
        Arrays.fill(goalTimes, Float.NaN);
        float timer = 0;
        int archers = 0, flyers=0, xp = 0, souls = 0,regularWaves=0,regularSlots=0,hordeSlots=0;
        while (!run.arenaComplete() && run.arenaElapsed() < LIMIT_SECONDS) {
            run.advance(STEP);
            var packs=hordes.update(run.arenaElapsed(),run.progress().elapsed(),true,effective,0);
            if(!hordes.allowsRegularSpawns())timer=0;else timer+=STEP;
            for(var pack:packs)for(int index=0;index<pack.count();index++){
                hordeSlots++;
                EnemyType type=pack.kind().enemyType();boolean flyer=pack.kind()==HordeSchedule.Kind.FLYER;
                generated[type.ordinal()]++;if(flyer)flyers++;
                xp+=flyer?StygianFlyer.XP:type.xp;
                int reward=flyer?StygianFlyer.SOULS:SoulRewards.enemy(type);souls+=reward;
                run.recordKill(type,reward);
                Integer goal=run.arena().killGoals().get(type);
                if(goal!=null&&Float.isNaN(goalTimes[type.ordinal()])&&run.kills(type)>=goal)
                    goalTimes[type.ordinal()]=run.arenaElapsed();
            }
            while (timer >= run.spawnInterval()) {
                timer -= run.spawnInterval();
                int waveArchers = 0,waveFlyers=0;
                var rawWave = waves.next(run.waveSize(), run.difficultyTime(), true, effective, 0);
                var wave = priority ? run.balanceWave(rawWave, type -> 0) : rawWave;
                if(wave.size()!=rawWave.size())throw new IllegalStateException("Goal assistance changed the normal-wave budget");
                regularWaves++;regularSlots+=wave.size();
                for (EnemyType type : wave) {
                    boolean flyer=waves.flyer(type,omen,waveFlyers,waveFlyers);
                    boolean archer = !flyer&&waves.archer(type, run.progress().elapsed(), true, waveArchers, waveArchers,omen);
                    if(flyer){waveFlyers++;flyers++;}
                    if (archer) { waveArchers++; archers++; }
                    generated[type.ordinal()]++;
                    xp += flyer?StygianFlyer.XP:archer ? ArcherAttack.XP : type.xp;
                    int reward = flyer?StygianFlyer.SOULS:archer ? ArcherAttack.SOULS : SoulRewards.enemy(type);
                    souls += reward;
                    run.recordKill(type, reward);
                    Integer goal = run.arena().killGoals().get(type);
                    if (goal != null && Float.isNaN(goalTimes[type.ordinal()]) && run.kills(type) >= goal)
                        goalTimes[type.ordinal()] = run.arenaElapsed();
                }
            }
        }
        if (!run.arenaComplete()) throw new IllegalStateException("Goals not supplied within " + LIMIT_SECONDS + " seconds: " + arenaId);
        return new Sample(arenaId, variation, seed, run.arenaElapsed(), generated[0], generated[1], generated[2], archers, flyers, xp, souls,
            goalTimes[0], goalTimes[1], goalTimes[2],regularWaves,regularSlots,hordeSlots);
    }

    public static String csv() {
        RegionDefinition region = region();
        StringBuilder result = new StringBuilder("arena,variation,samples,mean_seconds,p50_seconds,p90_seconds,mean_common,mean_fast,mean_tank,mean_archers,mean_flyers,mean_excess_kills,mean_base_xp,mean_base_souls,p50_common_goal_seconds,p50_fast_goal_seconds,p50_tank_goal_seconds\n");
        for (ArenaDefinition arena : region.arenas()) {
            if (arena.kind() != ArenaDefinition.Kind.COMBAT) continue;
            for (ArenaVariation variation : ArenaVariation.values()) {
                Sample[] samples = new Sample[SAMPLES];
                for (int seed = 0; seed < samples.length; seed++) samples[seed] = sample(region, arena.id(), variation, seed, GameDifficulty.MEDIUM);
                double[] times = Arrays.stream(samples).mapToDouble(Sample::seconds).sorted().toArray();
                double[] commonTimes = Arrays.stream(samples).mapToDouble(Sample::commonGoalSeconds).sorted().toArray();
                double[] fastTimes = Arrays.stream(samples).mapToDouble(Sample::fastGoalSeconds).sorted().toArray();
                double[] tankTimes = Arrays.stream(samples).mapToDouble(Sample::tankGoalSeconds).sorted().toArray();
                double goals = arena.killGoals().values().stream().mapToInt(Integer::intValue).sum();
                result.append(String.format(Locale.ROOT,
                    "%s,%s,%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f%n",
                    arena.id(), variation.name(), samples.length, mean(times), percentile(times, .5), percentile(times, .9),
                    Arrays.stream(samples).mapToInt(Sample::common).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::fast).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::tank).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::archers).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::flyers).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::kills).average().orElseThrow() - goals,
                    Arrays.stream(samples).mapToInt(Sample::baseXp).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::baseSouls).average().orElseThrow(),
                    percentile(commonTimes, .5), percentile(fastTimes, .5), percentile(tankTimes, .5)));
            }
        }
        return result.toString();
    }

    public record Comparison(String arena, ArenaVariation variation, int samples,
                             double beforeP50Seconds, double afterP50Seconds,
                             double beforeP90Seconds, double afterP90Seconds,
                             double beforeMeanXp, double afterMeanXp,
                             double beforeMeanExcessKills, double afterMeanExcessKills) {}

    /** Pairs the same seeds/content/clock; only the regular-wave priority switch changes. */
    public static Comparison compare(RegionDefinition region, String arenaId, ArenaVariation variation, int sampleCount) {
        if (sampleCount <= 0) throw new IllegalArgumentException("Missing comparison samples");
        Sample[] before = new Sample[sampleCount], after = new Sample[sampleCount];
        for (int seed = 0; seed < sampleCount; seed++) {
            before[seed] = sample(region, arenaId, variation, seed, GameDifficulty.MEDIUM, false);
            after[seed] = sample(region, arenaId, variation, seed, GameDifficulty.MEDIUM, true);
        }
        double[] beforeTimes = Arrays.stream(before).mapToDouble(Sample::seconds).sorted().toArray();
        double[] afterTimes = Arrays.stream(after).mapToDouble(Sample::seconds).sorted().toArray();
        int goals = region.arena(arenaId).killGoals().values().stream().mapToInt(Integer::intValue).sum();
        return new Comparison(arenaId, variation, sampleCount,
            percentile(beforeTimes, .5), percentile(afterTimes, .5),
            percentile(beforeTimes, .9), percentile(afterTimes, .9),
            Arrays.stream(before).mapToInt(Sample::baseXp).average().orElseThrow(),
            Arrays.stream(after).mapToInt(Sample::baseXp).average().orElseThrow(),
            Arrays.stream(before).mapToInt(Sample::kills).average().orElseThrow() - goals,
            Arrays.stream(after).mapToInt(Sample::kills).average().orElseThrow() - goals);
    }

    public static String comparisonCsv() {
        RegionDefinition region = region();
        StringBuilder result = new StringBuilder("arena,variation,samples,before_p50_seconds,after_p50_seconds,before_p90_seconds,after_p90_seconds,before_mean_base_xp,after_mean_base_xp,before_mean_excess_kills,after_mean_excess_kills\n");
        for (ArenaDefinition arena : region.arenas()) {
            if (arena.kind() != ArenaDefinition.Kind.COMBAT) continue;
            for (ArenaVariation variation : ArenaVariation.values()) {
                Comparison value = compare(region, arena.id(), variation, SAMPLES);
                result.append(String.format(Locale.ROOT, "%s,%s,%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f%n",
                    value.arena(), value.variation().name(), value.samples(),
                    value.beforeP50Seconds(), value.afterP50Seconds(), value.beforeP90Seconds(), value.afterP90Seconds(),
                    value.beforeMeanXp(), value.afterMeanXp(), value.beforeMeanExcessKills(), value.afterMeanExcessKills()));
            }
        }
        return result.toString();
    }

    /** One row per optional room/base variation/omen; completion bonuses remain separate from enemy potential. */
    public static String omensCsv() {
        RegionDefinition region=region();
        StringBuilder result=new StringBuilder("arena,base_variation,effective_variation,omen,samples,p50_seconds,p90_seconds,mean_common,mean_fast,mean_tank,mean_archers,mean_flyers,mean_base_xp,mean_base_souls,mean_regular_waves,mean_regular_slots,mean_horde_slots,bonus_obols_base,bonus_souls_base\n");
        for(ArenaDefinition arena:region.arenas()) {
            if(!RoomOmen.eligible(region,arena))continue;
            for(ArenaVariation variation:ArenaVariation.values())for(RoomOmen omen:RoomOmen.values()) {
                if(omen==RoomOmen.NONE)continue;
                Sample[] samples=new Sample[OMEN_SAMPLES];
                for(int seed=0;seed<samples.length;seed++)samples[seed]=sample(region,arena.id(),variation,seed,GameDifficulty.MEDIUM,true,omen);
                double[] times=Arrays.stream(samples).mapToDouble(Sample::seconds).sorted().toArray();
                result.append(String.format(Locale.ROOT,"%s,%s,%s,%s,%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%d,%d%n",
                    arena.id(),variation.name(),omen.effectiveVariation(variation).name(),omen.name(),samples.length,
                    percentile(times,.5),percentile(times,.9),
                    Arrays.stream(samples).mapToInt(Sample::common).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::fast).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::tank).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::archers).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::flyers).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::baseXp).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::baseSouls).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::regularWaves).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::regularSlots).average().orElseThrow(),
                    Arrays.stream(samples).mapToInt(Sample::hordeSlots).average().orElseThrow(),omen.bonusObols(),omen.bonusSouls()));
            }
        }
        return result.toString();
    }

    private static double mean(double[] values) { return Arrays.stream(values).average().orElseThrow(); }
    /** Nearest-rank percentiles; the definition is stable even when the sample count changes. */
    private static double percentile(double[] sorted, double percentile) { return sorted[Math.max(0, (int) Math.ceil(sorted.length * percentile) - 1)]; }

    public static String notes() {
        return "Piso de fornecimento: 1.000 sementes fixas (0..999), 60 atualizações/s e métodos reais de EnemyWaves/RunSession para tempo e metas.\n"
            + "Cada sala é isolada com tempo total inicial zero; difficultySeconds e waveIntervalMultiplier configurados continuam aplicados.\n"
            + "A variação é fixada explicitamente. O RNG interno de encontros/dádivas nunca é consultado pela medição.\n"
            + "hordes.csv usa a prioridade real de metas nas ondas normais; vivos são zero neste cenário de abates instantâneos.\n"
            + "hordes.csv e horde-comparison.csv fixam RoomOmen.NONE, independentemente do presságio aleatório da sessão criada.\n"
            + "horde-comparison.csv compara 1.000 pares por sala/variação, com as mesmas sementes e prioridade desligada/ligada; os bandos permanecem iguais.\n"
            + "omens.csv usa 200 sementes (0..199) em cada sala opcional/variação base/presságio, com política real de conversão e prioridade.\n"
            + "O presságio pode substituir a variação efetiva, o primeiro papel do bando e comuns por arqueiros/morcegos; não acrescenta membros à onda normal.\n"
            + "regular_slots e horde_slots contam separadamente o orçamento gerado. Vivos de ondas anteriores são zero; membros atuais respeitam os limites por onda.\n"
            + "Bônus de conclusão (bonus_obols_base/bonus_souls_base) ficam em colunas separadas e não integram base_xp/base_souls do potencial de inimigos.\n"
            + "Mudar o tipo pode mudar a elegibilidade do arqueiro e, portanto, o consumo posterior do RNG real das ondas; não se forçam draws artificiais.\n"
            + "Todos os inimigos da última onda são contados/derrotados, mesmo se um anterior já completar as metas.\n"
            + "Inimigos morrem imediatamente, sem voo, mira, dano, colisão ou espera pela coleta; rápidos ativos e arqueiros de ondas anteriores são zero.\n"
            + "Uma partida real conta também os inimigos vivos antes de priorizar uma meta; a medição não testa acúmulo ou habilidade de abate.\n"
            + "A conversão de arqueiros usa o RNG compartilhado real das ondas, tempo mínimo e limites por onda; arqueiros contam como COMMON.\n"
            + "HordeSchedule interrompe as ondas normais por 3s de aviso, 5s de bando e 4s de respiro a cada 40s; primeira horda aos 35s.\n"
            + "Sem presságio, o primeiro bando da campanha é de voadores; em omens.csv, o presságio determina esse primeiro papel. Depois os quatro papéis entram em ciclos embaralhados sem repetição na fronteira.\n"
            + "Voadores contam para COMMON e usam XP/Almas próprios de StygianFlyer; hordas homogêneas não convertem membros em arqueiros.\n"
            + "O timer normal é descartado fora da fase NORMAL, sem reposição acumulada. Os bandos também morrem imediatamente neste piso.\n"
            + "Não há mini-boss, baú, dádiva, forja, aliado, farming nem chefe. XP/Almas são potencial base antes dos multiplicadores de dificuldade.\n"
            + "O fornecimento é igual em Fácil/Média/Difícil: multiplicadores de vida/dano/recompensa não atrasam esses abates instantâneos ideais.\n"
            + "p50/p90 usam percentis por posto mais próximo. São pisos de disponibilidade dos inimigos, não tempos esperados de conclusão nem prova de equilíbrio.\n";
    }
}
