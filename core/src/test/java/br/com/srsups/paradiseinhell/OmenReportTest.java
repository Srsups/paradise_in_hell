package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OmenReportTest {
    private static RunReport report(List<RunReport.Room> rooms) {
        return new RunReport(UUID.randomUUID().toString(),1,false,Profession.CACADOR,WeaponRarity.COMMON,
            RunOutcome.ABANDONED,30,2,3,6,20,"",Map.of(),0,rooms,Map.of(),0);
    }
    private static RunReport.Room known(String id,ArenaVariation variation,RoomOmen omen) {
        return new RunReport.Room(id,"Sala de teste",15,1,100,90,10,10,12f,null,variation,omen);
    }
    private static String json(JsonValue value) {return value.toJson(JsonWriter.OutputType.json);}

    @Test void knownContextAndRecordedAbsenceSurviveReportJsonWithoutGuessingOlderRooms() {
        RunReport original=report(List.of(known("estige",ArenaVariation.BALANCED,RoomOmen.NONE),
            known("cinzas",ArenaVariation.TANK,RoomOmen.PROCISSAO),
            new RunReport.Room("boss","Guardião",0,0,90,90,0,0,null)));
        RunReport restored=RunReport.fromJson(new JsonReader().parse(original.toJson()));
        assertEquals(original,restored);
        assertEquals(RoomOmen.NONE,restored.rooms().get(0).omen());
        assertEquals(RoomOmen.PROCISSAO,restored.rooms().get(1).omen());
        assertNull(restored.rooms().get(2).variation());assertNull(restored.rooms().get(2).omen());
        JsonValue rooms=original.json().get("rooms");
        assertEquals("NONE",rooms.get(0).getString("omen"));
        assertFalse(rooms.get(2).has("variation"));assertFalse(rooms.get(2).has("omen"));
    }

    @Test void oldConstructorAndMissingJsonFieldsPreserveUnknownRatherThanInventingNoOmen() {
        RunReport historical=report(List.of(new RunReport.Room("cinzas","Cinzas",15,1,100,90,10,10,12f,null)));
        RunReport restored=RunReport.fromJson(historical.json());
        assertNull(restored.rooms().getFirst().variation());assertNull(restored.rooms().getFirst().omen());
        assertEquals(historical,restored);
        assertFalse(restored.json().get("rooms").get(0).has("omen"));
        JsonValue partial=historical.json();partial.get("rooms").get(0).addChild("variation",new JsonValue("FAST"));
        RunReport.Room knownVariation=RunReport.fromJson(partial).rooms().getFirst();
        assertEquals(ArenaVariation.FAST,knownVariation.variation());assertNull(knownVariation.omen());
    }

    @Test void invalidRecordedEnumsAreRejectedInsteadOfSilentlyBecomingUnknown() {
        RunReport original=report(List.of(known("sombras",ArenaVariation.FAST,RoomOmen.VIGILIA)));
        for(String field:List.of("variation","omen")) {
            JsonValue bad=original.json();bad.get("rooms").get(0).get(field).set("UNKNOWN_VALUE");
            assertThrows(IllegalArgumentException.class,()->RunReport.fromJson(bad));
            JsonValue wrongType=original.json();wrongType.get("rooms").get(0).get(field).set(3L,null);
            assertThrows(IllegalArgumentException.class,()->RunReport.fromJson(wrongType));
        }
    }

    @Test void statisticsCheckpointKeepsPerRoomContextAndReadsLegacyRoomsWithoutInference() {
        RunStatistics original=new RunStatistics();original.enterRoom("estige","Estige",100);
        original.roomContext(ArenaVariation.BALANCED,RoomOmen.NONE);original.advance(12);original.kill();
        original.enterRoom("cinzas","Cinzas",90);original.roomContext(ArenaVariation.TANK,RoomOmen.PROCISSAO);
        original.advance(3);
        RunStatistics restored=new RunStatistics();restored.restoreCheckpointState(original.checkpointState());
        assertEquals(json(original.checkpointState()),json(restored.checkpointState()));
        JsonValue legacy=original.checkpointState();
        for(JsonValue room:legacy.get("rooms")){room.remove("variation");room.remove("omen");}
        restored.restoreCheckpointState(legacy);
        assertEquals(json(legacy),json(restored.checkpointState()));
        restored.roomContext(ArenaVariation.FAST,null);
        JsonValue partial=restored.checkpointState();RunStatistics copied=new RunStatistics();copied.restoreCheckpointState(partial);
        assertEquals(json(partial),json(copied.checkpointState()));
        assertEquals("FAST",partial.get("rooms").get(1).getString("variation"));
        assertFalse(partial.get("rooms").get(1).has("omen"));
    }

    @Test void checkpointContextStillRejectsUnknownDuplicateAndInvalidFields() {
        RunStatistics stats=new RunStatistics();stats.enterRoom("cinzas","Cinzas",100);
        stats.roomContext(ArenaVariation.TANK,RoomOmen.NINHADA);
        JsonValue duplicate=stats.checkpointState();duplicate.get("rooms").get(0).addChild("omen",new JsonValue("VIGILIA"));
        assertThrows(IllegalArgumentException.class,()->new RunStatistics().restoreCheckpointState(duplicate));
        JsonValue unknown=stats.checkpointState();unknown.get("rooms").get(0).addChild("futureField",new JsonValue(true));
        assertThrows(IllegalArgumentException.class,()->new RunStatistics().restoreCheckpointState(unknown));
        JsonValue invalid=stats.checkpointState();invalid.get("rooms").get(0).get("omen").set("UNKNOWN_VALUE");
        assertThrows(IllegalArgumentException.class,()->new RunStatistics().restoreCheckpointState(invalid));
        stats.end(90);assertThrows(IllegalStateException.class,()->stats.roomContext(null,null));
    }

    @Test void exportsAppendKnownContextAndKeepUnknownCellsBlankWithExistingCsvEscaping() {
        var room=new RunReport.Room("=SUM(A1:A2)","Cinzas, \"ação\"\nsegunda linha",15,1,100,90,10,10,12f,null,
            ArenaVariation.TANK,RoomOmen.PROCISSAO);
        RunReport original=report(List.of(known("estige",ArenaVariation.BALANCED,RoomOmen.NONE),room,
            new RunReport.Room("boss","Guardião",0,0,90,90,0,0,null)));
        RunReportExport export=RunReportExport.create(List.of(original),original);
        List<List<String>> rooms=csv(export.roomsCsv()),attempts=csv(export.attemptsCsv());
        assertEquals(List.of("arena_variation","room_omen"),rooms.getFirst().subList(rooms.getFirst().size()-2,rooms.getFirst().size()));
        assertEquals("BALANCED",field(rooms,1,"arena_variation"));assertEquals("NONE",field(rooms,1,"room_omen"));
        assertEquals("TANK",field(rooms,2,"arena_variation"));assertEquals("PROCISSAO",field(rooms,2,"room_omen"));
        assertEquals("'"+room.id(),field(rooms,2,"room_id"));assertEquals(room.title(),field(rooms,2,"room_title"));
        assertEquals("",field(rooms,3,"arena_variation"));assertEquals("",field(rooms,3,"room_omen"));
        assertEquals("estige=BALANCED > =SUM(A1:A2)=TANK",field(attempts,1,"arena_variations"));
        assertEquals(original,RunReport.fromJson(new JsonReader().parse(export.json()).get("reports").get(0)));
    }

    private static String field(List<List<String>> csv,int row,String name) {
        return csv.get(row).get(csv.getFirst().indexOf(name));
    }
    /** Independent CSV reader handles quoted delimiters, newlines and doubled quotes. */
    private static List<List<String>> csv(String text) {
        List<List<String>> rows=new ArrayList<>();List<String> row=new ArrayList<>();StringBuilder cell=new StringBuilder();boolean quoted=false;
        for(int i=0;i<text.length();i++) {
            char ch=text.charAt(i);
            if(ch=='"') {
                if(quoted&&i+1<text.length()&&text.charAt(i+1)=='"'){cell.append('"');i++;}else quoted=!quoted;
            } else if(!quoted&&ch==','){row.add(cell.toString());cell.setLength(0);}
            else if(!quoted&&ch=='\r'&&i+1<text.length()&&text.charAt(i+1)=='\n'){
                row.add(cell.toString());cell.setLength(0);rows.add(List.copyOf(row));row.clear();i++;
            } else cell.append(ch);
        }
        assertFalse(quoted);assertEquals(0,cell.length());assertTrue(row.isEmpty());
        for(List<String> value:rows)assertEquals(rows.getFirst().size(),value.size());return rows;
    }
}
