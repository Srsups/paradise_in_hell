package br.com.srsups.paradiseinhell;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Developer analysis, deliberately outside the shipped game and without graphics or save writes. */
public final class BalanceBaseline {
    private BalanceBaseline() {}
    public static void main(String[] args)throws Exception {
        if(args.length<1||args.length>2)throw new IllegalArgumentException("Expected output directory and optional shared-progress JSON");
        Path directory=Path.of(args[0]).toAbsolutePath();Files.createDirectories(directory);
        write(directory.resolve("classes.csv"),ClassBalanceProbe.csv());
        write(directory.resolve("hordes.csv"),HordeSupplyProbe.csv());
        write(directory.resolve("horde-comparison.csv"),HordeSupplyProbe.comparisonCsv());
        write(directory.resolve("omens.csv"),HordeSupplyProbe.omensCsv());
        String notes="# Baseline técnico do Submundo\n\n"
            +"Esta medição usa os modelos reais em cenários controlados. Não representa uma partida completa, "
            +"habilidade humana, navegação, acertos sob pressão ou taxa de vitórias.\n\n"
            +"## Profissões e armas\n\n"+ClassBalanceProbe.notes()+"\n\n"
            +"## Fornecimento das metas\n\n"+HordeSupplyProbe.notes()+"\n\n"
            +"## Rodada de partidas\n\n"
            +"Comparar a mesma dificuldade e rota, registrando separadamente personagem novo/evoluído. "
            +"Usar o relatório para tempo até a passagem, dano por origem, chefe e moedas; "
            +"Tentativas novas registram automaticamente início UTC, revisão do balanceamento, altar e raridade inicial. "
            +"Anotar manualmente percepção dos rápidos, legibilidade e ritmo; contexto legado continua desconhecido. "
            +"Relatórios novos registram variação efetiva e presságio por sala; nos antigos esses campos continuam vazios, "
            +"sem inferir valores que não foram registrados.\n";
        if(args.length==2)notes+="\n"+historyNotes(SharedProgress.fromJson(Files.readString(Path.of(args[1]),StandardCharsets.UTF_8)).history());
        write(directory.resolve("README.md"),notes);
        System.out.println("BALANCE_BASELINE_OK: "+directory+" (classes.csv, hordes.csv, horde-comparison.csv, omens.csv, README.md)");
    }
    private static void write(Path file,String value)throws Exception {Files.writeString(file,value,StandardCharsets.UTF_8);}

    static String historyNotes(List<RunReport> reports) {
        StringBuilder text=new StringBuilder("## Histórico local disponível\n\n");
        long demos=reports.stream().filter(RunReport::demo).count();
        long known=reports.stream().filter(report->!report.demo()&&report.context()!=null).count();
        text.append("Amostra disponível: ").append(reports.size()).append(" relatórios; ").append(demos)
            .append(" de demo. Campanha: ").append(known).append(" com contexto inicial registrado e ")
            .append(reports.size()-demos-known).append(" sem contexto. Histórico limitado a 20. "
                +"Abandonos são listados separadamente e não contam como derrotas. "
                +"Os dados de origem são somente lidos.\n\n");
        Map<GroupKey,List<RunReport>> groups=new HashMap<>();
        for(RunReport report:reports)if(!report.demo())
            groups.computeIfAbsent(GroupKey.of(report),unused->new ArrayList<>()).add(report);
        text.append("Grupos separam profissão, dificuldade, revisão, seis níveis iniciais do altar e raridade inicial. ")
            .append("Contexto ausente forma um grupo legado, sem presumir altar zero ou revisão atual. ")
            .append("A ordem do altar é Vitalidade/Força/Agilidade/Reserva/Recuperação/Armadura.\n\n")
            .append("| Profissão / dificuldade | Contexto | Revisão | Altar inicial | Arma inicial | Primeiro início UTC | Último início UTC | Tentativas | Vitórias | Mortes | Abandonos | Mediana até saída do Estige (s) | Mediana do chefe alcançado (s) |\n")
            .append("| --- | --- | --- | --- | --- | --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |\n");
        for(var entry:groups.entrySet().stream().sorted(Map.Entry.comparingByKey(Comparator.comparing(GroupKey::sortKey))).toList()) {
            GroupKey key=entry.getKey();
            List<RunReport> group=entry.getValue();
            List<Double> exits=group.stream().flatMap(report->report.rooms().stream())
                .filter(room->room.id().equals("estige")&&room.unlockedAt()!=null).map(room->(double)room.unlockedAt()).toList();
            List<Double> bosses=group.stream().flatMap(report->report.rooms().stream())
                .filter(room->room.bossFight()!=null).map(room->(double)room.duration()).toList();
            List<Instant> starts=group.stream().filter(report->report.context()!=null)
                .map(report->Instant.parse(report.context().startedAtUtc())).sorted().toList();
            text.append("| ").append(key.profession().title).append(" / ").append(key.difficulty().label)
                .append(" | ").append(key.revision()==null?"Legado/desconhecido":"Registrado")
                .append(" | ").append(key.revision()==null?"—":cell(key.revision()))
                .append(" | ").append(altar(key.bonuses()))
                .append(" | ").append(key.rarity()==null?"—":key.rarity().name())
                .append(" | ").append(starts.isEmpty()?"—":starts.getFirst())
                .append(" | ").append(starts.isEmpty()?"—":starts.getLast())
                .append(" | ").append(group.size()).append(" | ")
                .append(count(group,RunOutcome.VICTORY)).append(" | ").append(count(group,RunOutcome.DEATH)).append(" | ")
                .append(count(group,RunOutcome.ABANDONED)).append(" | ").append(median(exits)).append(" | ").append(median(bosses)).append(" |\n");
        }
        Map<String,Integer> causes=new TreeMap<>();
        for(RunReport report:reports)if(!report.demo()&&report.outcome()==RunOutcome.DEATH)
            causes.merge(report.deathCause().isBlank()?"Não registrada":report.deathCause(),1,Integer::sum);
        text.append("\nCausas finais registradas (não são o total de acertos/dano por inimigo):\n\n");
        if(causes.isEmpty())text.append("Nenhuma morte registrada.\n");
        for(var cause:causes.entrySet())text.append("- ").append(cause.getKey().replace('\n',' ').replace('\r',' ')).append(": ").append(cause.getValue()).append(".\n");
        text.append("\nMesmo com contexto inicial separado, cada grupo pode conter rotas, dádivas e experiência do jogador diferentes; ")
            .append("filtrar essas condições nos relatórios/CSVs antes de comparar. O grupo legado pode misturar builds e versões desconhecidas. "
            +"Estes números orientam a próxima coleta; não demonstram que uma profissão está equilibrada ou dominante.\n");
        return text.toString();
    }
    private record GroupKey(Profession profession,GameDifficulty difficulty,String revision,PermanentBonuses bonuses,WeaponRarity rarity) {
        static GroupKey of(RunReport report) {
            RunContext context=report.context();
            return new GroupKey(report.profession(),report.difficulty(),context==null?null:context.balanceRevision(),
                context==null?null:context.initialBonuses(),context==null?null:context.initialRarity());
        }
        String sortKey(){return profession.name()+"/"+difficulty.name()+"/"+(revision==null?"":revision)+"/"+altar(bonuses)+"/"+(rarity==null?"":rarity.name());}
    }
    private static String altar(PermanentBonuses value) {
        return value==null?"—":value.vitality()+"/"+value.strength()+"/"+value.agility()+"/"+value.endurance()+"/"+value.recovery()+"/"+value.armor();
    }
    private static String cell(String value){return value.replace("|","\\|").replace('\n',' ').replace('\r',' ');}
    private static long count(List<RunReport> reports,RunOutcome outcome){return reports.stream().filter(r->r.outcome()==outcome).count();}
    private static String median(List<Double> input) {
        if(input.isEmpty())return "—";
        List<Double> values=input.stream().sorted().toList();int middle=values.size()/2;
        double value=values.size()%2==0?(values.get(middle-1)+values.get(middle))/2:values.get(middle);
        return String.format(Locale.ROOT,"%.2f",value);
    }
}
