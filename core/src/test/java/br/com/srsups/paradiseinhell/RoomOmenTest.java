package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RoomOmenTest {
    private static RegionDefinition region(String id,boolean reverse) {
        List<ArenaDefinition> rooms=new ArrayList<>(List.of(
            new ArenaDefinition("start","Start","",ArenaDefinition.Kind.COMBAT,0,Map.of(EnemyType.COMMON,1),List.of("a","c","plain"),ArenaReward.RECOVERY_CHEST,1),
            new ArenaDefinition("a","A","",ArenaDefinition.Kind.COMBAT,0,Map.of(EnemyType.COMMON,1),List.of("b"),ArenaReward.RECOVERY_CHEST,1),
            new ArenaDefinition("b","B","",ArenaDefinition.Kind.COMBAT,0,Map.of(EnemyType.COMMON,1),List.of("boss"),ArenaReward.RARE_BOON,1),
            new ArenaDefinition("c","C","",ArenaDefinition.Kind.COMBAT,0,Map.of(EnemyType.COMMON,1),List.of("d"),ArenaReward.RARE_BOON,1),
            new ArenaDefinition("d","D","",ArenaDefinition.Kind.COMBAT,0,Map.of(EnemyType.COMMON,1),List.of("boss"),ArenaReward.RECOVERY_CHEST,1),
            new ArenaDefinition("plain","Plain","",ArenaDefinition.Kind.COMBAT,0,Map.of(EnemyType.COMMON,1),List.of("boss")),
            new ArenaDefinition("boss","Boss","",ArenaDefinition.Kind.BOSS_ROOM,0,Map.of(),List.of())));
        if(reverse)Collections.reverse(rooms);
        return new RegionDefinition(id,"Test","start",rooms);
    }
    @Test void onlyRewardedOptionalCombatRoomsInTheSubmundoReceiveOmens() {
        RegionDefinition region=region(RegionDefinition.PROTOTYPE_ID,false);
        assertFalse(RoomOmen.eligible(region,region.arena("start")));
        assertFalse(RoomOmen.eligible(region,region.arena("plain")));
        assertFalse(RoomOmen.eligible(region,region.arena("boss")));
        for(String id:List.of("a","b","c","d"))assertTrue(RoomOmen.eligible(region,region.arena(id)));
        var draws=RoomOmen.draw(region,42);
        assertEquals(List.of("a","b","c","d"),new ArrayList<>(draws.keySet()));
        assertFalse(draws.containsValue(RoomOmen.NONE));
        assertTrue(RoomOmen.draw(region("other-region",false),42).isEmpty());
    }
    @Test void seededDrawsIgnoreContentOrderAndDoNotRepeatWithinADeck() {
        var region=region(RegionDefinition.PROTOTYPE_ID,false);var reordered=region(RegionDefinition.PROTOTYPE_ID,true);
        var combinations=new HashSet<Map<String,RoomOmen>>();
        for(int seed=0;seed<100;seed++) {
            var draws=RoomOmen.draw(region,seed);assertEquals(draws,RoomOmen.draw(region,seed));
            assertEquals(draws,RoomOmen.draw(reordered,seed));
            assertEquals(3,new HashSet<>(List.of(draws.get("a"),draws.get("b"),draws.get("c"))).size());
            assertNotNull(draws.get("d"));combinations.add(draws);
        }
        assertTrue(combinations.size()>6,"Different seeds offer more than one fixed pair of optional-room omens");
        assertThrows(UnsupportedOperationException.class,()->RoomOmen.draw(region,0).put("a",RoomOmen.NONE));
    }
    @Test void effectsAndBonusesStayBoundedWithoutChangingTheBaseVariation() {
        assertEquals(.35f,RoomOmen.FLYER_CHANCE);assertEquals(10,RoomOmen.MAX_FLYERS);assertEquals(1,RoomOmen.MAX_FLYERS_PER_WAVE);
        assertEquals(.40f,RoomOmen.ARCHER_CHANCE);
        assertEquals(6,RoomOmen.NINHADA.bonusObols());assertEquals(0,RoomOmen.NINHADA.bonusSouls());
        assertEquals(8,RoomOmen.PROCISSAO.bonusObols());assertEquals(0,RoomOmen.PROCISSAO.bonusSouls());
        assertEquals(0,RoomOmen.VIGILIA.bonusObols());assertEquals(20,RoomOmen.VIGILIA.bonusSouls());
        assertEquals(0,RoomOmen.NONE.bonusObols());assertEquals(0,RoomOmen.NONE.bonusSouls());
        for(ArenaVariation variation:ArenaVariation.values())for(RoomOmen omen:RoomOmen.values()) {
            assertEquals(omen==RoomOmen.PROCISSAO?ArenaVariation.TANK:variation,omen.effectiveVariation(variation));
            assertFalse(omen.label.isBlank());assertFalse(omen.description.isBlank());
        }
        assertEquals(HordeSchedule.Kind.FLYER,RoomOmen.NONE.firstHorde());
        assertEquals(HordeSchedule.Kind.FLYER,RoomOmen.NINHADA.firstHorde());
        assertEquals(HordeSchedule.Kind.TANK,RoomOmen.PROCISSAO.firstHorde());
        assertEquals(HordeSchedule.Kind.COMMON,RoomOmen.VIGILIA.firstHorde());
        assertThrows(NullPointerException.class,()->RoomOmen.NONE.effectiveVariation(null));
    }
}
