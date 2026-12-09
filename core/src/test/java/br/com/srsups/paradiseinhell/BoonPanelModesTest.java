package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonWriter;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BoonPanelModesTest {
    private RunSession run(){
        RegionDefinition region=new RegionDefinition(RegionDefinition.PROTOTYPE_ID,"Teste","start",List.of(
            new ArenaDefinition("start","Estige","",ArenaDefinition.Kind.COMBAT,0,Map.of(EnemyType.COMMON,1),List.of("boss")),
            new ArenaDefinition("boss","Guardião","",ArenaDefinition.Kind.BOSS_ROOM,0,Map.of(),List.of())));
        return RunSession.campaign(region,Profession.FERREIRO,PermanentBonuses.NONE,GameDifficulty.MEDIUM,new RunRandom(19));
    }
    @Test void combinationsAreReadOnlyAndHaveOnePageWithoutChangingAcquiredPagination(){
        RunSession run=run();for(Upgrade boon:Upgrade.values())run.applyUpgrade(boon);
        BoonPanel panel=new BoonPanel(run);String before=run.checkpointState().toJson(JsonWriter.OutputType.json);
        panel.toggleSynergies();assertFalse(panel.showingSynergies());
        panel.toggle();assertEquals(5,panel.pageCount());panel.movePage(4);assertEquals(4,panel.page());
        panel.toggleSynergies();assertTrue(panel.showingSynergies());assertEquals(1,panel.pageCount());assertEquals(0,panel.page());
        panel.movePage(10);assertEquals(0,panel.page());
        assertTrue(BoonSynergies.entries(run).stream().allMatch(BoonSynergies.Entry::active));
        panel.toggleSynergies();assertFalse(panel.showingSynergies());assertEquals(5,panel.pageCount());
        assertEquals(before,run.checkpointState().toJson(JsonWriter.OutputType.json));
    }
    @Test void closingAndReopeningNeverLeavesTheCombinationModeActive(){
        BoonPanel panel=new BoonPanel(run());panel.toggle();panel.toggleSynergies();panel.close();
        assertFalse(panel.open());assertFalse(panel.showingSynergies());
        panel.toggle();assertFalse(panel.showingSynergies());assertEquals(0,panel.page());
        panel.toggleSynergies();panel.toggle();assertFalse(panel.showingSynergies());
    }
    @Test void combinationButtonBoundsAreCopiesAndDoNotOverlapTheCharacterSheetButton(){
        BoonPanel panel=new BoonPanel(run());var bounds=panel.boundsSynergies();
        assertFalse(bounds.overlaps(panel.boundsSheet()));bounds.x=0;
        assertEquals(555,panel.boundsSynergies().x);
    }
}
