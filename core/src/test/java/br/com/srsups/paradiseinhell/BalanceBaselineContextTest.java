package br.com.srsups.paradiseinhell;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BalanceBaselineContextTest {
    private static final String REVISION="submundo-2026-11-21-r1";
    private static RunContext context(String revision,PermanentBonuses bonuses,WeaponRarity rarity,String date) {
        return new RunContext(date,revision,bonuses,rarity);
    }
    private static RunContext common(){return context(REVISION,PermanentBonuses.NONE,WeaponRarity.COMMON,"2026-11-21T12:00:00Z");}
    private static RunReport report(int id,RunContext context,RunOutcome outcome,boolean demo,float exit) {
        List<RunReport.Room> rooms=List.of(
            new RunReport.Room("estige","Margem do Estige",100,10,100,90,20,10,exit),
            new RunReport.Room("portoes","Guardião",20,0,90,90,0,0,null,new BossFightSummary(15,5,Map.of(BossEncounter.Attack.CHARGE,1))));
        return new RunReport(UUID.nameUUIDFromBytes(("baseline-context-"+id).getBytes(StandardCharsets.UTF_8)).toString(),
            1,demo,Profession.CACADOR,WeaponRarity.RARE,outcome,120,1,10,0,0,outcome==RunOutcome.DEATH?"Rápido":"",
            Map.of(),10,rooms,Map.of(),0,"",GameDifficulty.MEDIUM,context);
    }
    private static List<Map<String,String>> rows(String markdown) {
        var result=new ArrayList<Map<String,String>>();String[] header=null;
        for(String line:markdown.split("\n")) {
            if(line.startsWith("| Profissão / dificuldade |")){header=columns(line);continue;}
            if(!line.startsWith("| Caçador / Média |"))continue;
            assertNotNull(header);String[] values=columns(line);assertEquals(header.length,values.length);
            Map<String,String> row=new HashMap<>();for(int i=0;i<header.length;i++)row.put(header[i],values[i]);result.add(row);
        }
        return result;
    }
    private static String[] columns(String value) {
        return java.util.Arrays.stream(value.substring(1,value.length()-1).split("\\|",-1)).map(String::strip).toArray(String[]::new);
    }
    private static Map<String,String> row(List<Map<String,String>> rows,String revision,String altar,String rarity) {
        return rows.stream().filter(value->value.get("Revisão").equals(revision)&&value.get("Altar inicial").equals(altar)
            &&value.get("Arma inicial").equals(rarity)).findFirst().orElseThrow();
    }

    @Test void historySeparatesRevisionInitialAltarAndRarityWhileKeepingLegacyUnknown() {
        List<RunReport> reports=List.of(report(1,common(),RunOutcome.VICTORY,false,40),report(2,common(),RunOutcome.DEATH,false,60),
            report(3,context("submundo-2026-11-22-r1",PermanentBonuses.NONE,WeaponRarity.COMMON,"2026-11-22T12:00:00Z"),RunOutcome.VICTORY,false,50),
            report(4,context(REVISION,new PermanentBonuses(0,0,0,0,0,1),WeaponRarity.COMMON,"2026-11-21T13:00:00Z"),RunOutcome.VICTORY,false,50),
            report(5,context(REVISION,PermanentBonuses.NONE,WeaponRarity.RARE,"2026-11-21T14:00:00Z"),RunOutcome.VICTORY,false,50),
            report(6,null,RunOutcome.DEATH,false,50));
        List<String> before=reports.stream().map(RunReport::toJson).toList();
        String notes=BalanceBaseline.historyNotes(reports);List<Map<String,String>> rows=rows(notes);
        assertEquals(5,rows.size());assertTrue(notes.contains("Campanha: 5 com contexto inicial registrado e 1 sem contexto"));
        Map<String,String> same=row(rows,REVISION,"0/0/0/0/0/0","COMMON");
        assertEquals("2",same.get("Tentativas"));assertEquals("1",same.get("Vitórias"));assertEquals("1",same.get("Mortes"));
        assertEquals("50.00",same.get("Mediana até saída do Estige (s)"));
        assertEquals("1",row(rows,REVISION,"0/0/0/0/0/1","COMMON").get("Tentativas"));
        assertEquals("1",row(rows,REVISION,"0/0/0/0/0/0","RARE").get("Tentativas"));
        Map<String,String> legacy=row(rows,"—","—","—");assertEquals("Legado/desconhecido",legacy.get("Contexto"));
        assertEquals("—",legacy.get("Primeiro início UTC"));assertEquals("—",legacy.get("Último início UTC"));
        assertEquals(before,reports.stream().map(RunReport::toJson).toList());
    }

    @Test void eachOfTheSixInitialAltarRanksDefinesItsOwnComparisonGroup() {
        List<PermanentBonuses> bonuses=List.of(PermanentBonuses.NONE,new PermanentBonuses(1,0,0,0,0,0),
            new PermanentBonuses(0,1,0,0,0,0),new PermanentBonuses(0,0,1,0,0,0),new PermanentBonuses(0,0,0,1,0,0),
            new PermanentBonuses(0,0,0,0,1,0),new PermanentBonuses(0,0,0,0,0,1));
        List<RunReport> reports=new ArrayList<>();
        for(int i=0;i<bonuses.size();i++)reports.add(report(i,context(REVISION,bonuses.get(i),WeaponRarity.COMMON,
            "2026-11-21T12:00:00Z"),RunOutcome.VICTORY,false,50));
        List<Map<String,String>> rows=rows(BalanceBaseline.historyNotes(reports));
        assertEquals(7,rows.size());assertEquals(7,rows.stream().map(row->row.get("Altar inicial")).distinct().count());
        assertTrue(rows.stream().allMatch(row->row.get("Tentativas").equals("1")));
    }

    @Test void datesDescribeTheKnownGroupWithoutSplittingItOrUsingLexicographicTimestampOrder() {
        RunContext later=context(REVISION,PermanentBonuses.NONE,WeaponRarity.COMMON,"2026-11-21T12:00:00.500Z");
        List<Map<String,String>> rows=rows(BalanceBaseline.historyNotes(List.of(report(1,later,RunOutcome.VICTORY,false,60),
            report(2,common(),RunOutcome.VICTORY,false,40))));
        assertEquals(1,rows.size());assertEquals("2",rows.getFirst().get("Tentativas"));
        assertEquals("2026-11-21T12:00:00Z",rows.getFirst().get("Primeiro início UTC"));
        assertEquals("2026-11-21T12:00:00.500Z",rows.getFirst().get("Último início UTC"));
    }

    @Test void demosStayOutOfCampaignGroupsAndAbandonmentIsNotCountedAsDeath() {
        String notes=BalanceBaseline.historyNotes(List.of(report(1,common(),RunOutcome.ABANDONED,false,50),
            report(2,common(),RunOutcome.VICTORY,true,50),report(3,null,RunOutcome.DEATH,true,50)));
        List<Map<String,String>> rows=rows(notes);assertEquals(1,rows.size());
        assertEquals("1",rows.getFirst().get("Tentativas"));assertEquals("1",rows.getFirst().get("Abandonos"));
        assertEquals("0",rows.getFirst().get("Mortes"));assertEquals("0",rows.getFirst().get("Vitórias"));
        assertTrue(notes.contains("2 de demo. Campanha: 1 com contexto inicial registrado e 0 sem contexto"));
        assertTrue(notes.contains("Nenhuma morte registrada."));
    }

    @Test void anEmptyOrLegacyOnlyHistoryMakesNoClaimOfCurrentRevisionOrInitialAltar() {
        String empty=BalanceBaseline.historyNotes(List.of());assertTrue(rows(empty).isEmpty());assertFalse(empty.contains(REVISION));
        String legacy=BalanceBaseline.historyNotes(List.of(report(1,null,RunOutcome.DEATH,false,50)));
        assertFalse(legacy.contains(REVISION));assertEquals("—",rows(legacy).getFirst().get("Altar inicial"));
        assertTrue(legacy.contains("O grupo legado pode misturar builds e versões desconhecidas"));
    }
}
