package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RunContextTest {
    private static final String START="2026-11-21T13:02:03.123Z";
    private static RunContext context(){return new RunContext(START,"submundo-previous-r1",new PermanentBonuses(1,2,3,4,5,1),WeaponRarity.RARE);}
    private static JsonValue value(String json){return new JsonReader().parse(json);}
    private static void replace(JsonValue object,String name,String json){object.remove(name);object.addChild(name,value(json));}
    private static RunReport report(RunContext context){
        return new RunReport(java.util.UUID.randomUUID().toString(),1,false,Profession.CACADOR,WeaponRarity.RARE,
            RunOutcome.ABANDONED,10,1,0,0,0,"",Map.of(),0,
            List.of(new RunReport.Room("estige","Estige",10,0,100,100,0,0,null)),Map.of(),0,"",GameDifficulty.MEDIUM,context);
    }

    @Test void startingConditionsRoundTripWithoutGraphicsOrChangingTheirRecordedRevision(){
        RunContext original=context();
        assertEquals(original,RunContext.fromJson(original.json()));
        assertEquals(START,original.startedAtUtc());assertEquals("submundo-previous-r1",original.balanceRevision());
        assertNotEquals(RunContext.CURRENT_REVISION,original.balanceRevision());
        RunReport report=report(original);assertEquals(original,report.context());
        assertEquals(report,RunReport.fromJson(value(report.toJson())));
    }

    @Test void malformedDateRevisionAndMissingStartingConditionsCannotMasqueradeAsKnownData(){
        for(String invalid:new String[]{null,"","2026-11-21","2026-11-21T13:02:03","2026-11-21T14:02:03+01:00",
            "2026-02-30T13:02:03Z","not-a-date","2026-11-21T13:02:03Z".repeat(4),
            java.time.Instant.MIN.toString(),java.time.Instant.MAX.toString()})
            assertThrows(IllegalArgumentException.class,()->new RunContext(invalid,"r1",PermanentBonuses.NONE,WeaponRarity.COMMON));
        for(String invalid:new String[]{null,""," ","r".repeat(101),"=formula","revision with spaces","revisão"})
            assertThrows(IllegalArgumentException.class,()->new RunContext(START,invalid,PermanentBonuses.NONE,WeaponRarity.COMMON));
        assertThrows(IllegalArgumentException.class,()->new RunContext(START,"r1",null,WeaponRarity.COMMON));
        assertThrows(IllegalArgumentException.class,()->new RunContext(START,"r1",PermanentBonuses.NONE,null));
    }

    @Test void everyContextObjectRequiresItsExactFieldsAndRejectsMissingExtraAndDuplicateFields(){
        for(String name:List.of("startedAtUtc","balanceRevision","initialBonuses","initialRarity")){
            JsonValue absent=context().json();absent.remove(name);assertThrows(IllegalArgumentException.class,()->RunContext.fromJson(absent));
            JsonValue duplicate=context().json();duplicate.addChild(name,new JsonValue(0L));assertThrows(IllegalArgumentException.class,()->RunContext.fromJson(duplicate));
        }
        JsonValue extra=context().json();extra.addChild("currency",new JsonValue(100L));assertThrows(IllegalArgumentException.class,()->RunContext.fromJson(extra));
        for(String name:List.of("vitality","strength","agility","endurance","recovery","armor")){
            JsonValue absent=context().json();absent.get("initialBonuses").remove(name);assertThrows(IllegalArgumentException.class,()->RunContext.fromJson(absent));
            JsonValue duplicate=context().json();duplicate.get("initialBonuses").addChild(name,new JsonValue(0L));assertThrows(IllegalArgumentException.class,()->RunContext.fromJson(duplicate));
        }
        JsonValue extraBonus=context().json();extraBonus.get("initialBonuses").addChild("luck",new JsonValue(1L));
        assertThrows(IllegalArgumentException.class,()->RunContext.fromJson(extraBonus));
    }

    @Test void presentInvalidContextTypesEnumsAndRanksFailInsteadOfBeingTreatedAsLegacy(){
        for(String invalid:List.of("null","[]","42","true","\"context\""))
            assertThrows(IllegalArgumentException.class,()->RunContext.fromJson(value(invalid)));
        for(String name:List.of("startedAtUtc","balanceRevision","initialRarity","initialBonuses"))
            for(String invalid:List.of("null","[]","42","true")){
                JsonValue root=context().json();replace(root,name,invalid);assertThrows(IllegalArgumentException.class,()->RunContext.fromJson(root));
            }
        for(String name:List.of("vitality","strength","agility","endurance","recovery","armor"))
            for(String invalid:List.of("-1","6","1.0","1e100","true","null","\"1\"","[]")){
                JsonValue root=context().json();replace(root.get("initialBonuses"),name,invalid);
                assertThrows(IllegalArgumentException.class,()->RunContext.fromJson(root),name+"="+invalid);
            }
        JsonValue unknown=context().json();replace(unknown,"initialRarity","\"LEGENDARY\"");
        assertThrows(IllegalArgumentException.class,()->RunContext.fromJson(unknown));
    }

    @Test void legacyReportConstructorsAndAbsentJsonNeverInventStartingFacts(){
        RunReport original=report(null);
        assertNull(original.context());assertFalse(original.json().has("context"));
        assertNull(RunReport.fromJson(original.json()).context());
        RunReport withIdentity=new RunReport(original.id(),1,false,original.profession(),original.rarity(),original.outcome(),
            original.duration(),1,0,0,0,"",Map.of(),0,original.rooms(),Map.of(),0,"");
        RunReport oldest=new RunReport(original.id(),1,false,original.profession(),original.rarity(),original.outcome(),
            original.duration(),1,0,0,0,"",Map.of(),0,original.rooms(),Map.of(),0);
        assertNull(withIdentity.context());assertNull(oldest.context());
        for(String invalid:List.of("null","{}","[]","\"unknown\"")){
            JsonValue root=original.json();replace(root,"context",invalid);assertThrows(IllegalArgumentException.class,()->RunReport.fromJson(root));
        }
        JsonValue duplicate=report(context()).json();duplicate.addChild("context",context().json());
        assertThrows(IllegalArgumentException.class,()->RunReport.fromJson(duplicate));
    }

    @Test void reportContextCannotClaimBonusesForDemoOrDowngradeAnInitiallyRareWeapon(){
        RunReport original=report(context());
        JsonValue downgrade=original.json();replace(downgrade,"rarity","\"COMMON\"");
        assertThrows(IllegalArgumentException.class,()->RunReport.fromJson(downgrade));
        JsonValue demo=original.json();replace(demo,"demo","true");
        assertThrows(IllegalArgumentException.class,()->RunReport.fromJson(demo));
    }
}
